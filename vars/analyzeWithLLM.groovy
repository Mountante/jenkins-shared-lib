// vars/analyzeWithLLM.groovy
// Shared Library: анализ логов упавшей сборки через LLM (DeepSeek)

import com.omgtu.llm.LogCleaner

def call(Map config = [:]) {
    def maxLines = config.maxLines ?: 300
    def llmUrl = config.llmUrl ?: 'https://api.deepseek.com/chat/completions'
    def model = config.model ?: 'deepseek-chat'
    def language = config.language ?: 'auto'

    echo "Запуск анализа логов через LLM (модель: ${model})..."

    try {
        def rawLog = currentBuild.rawBuild.getLog(maxLines).join('\n')
        def cleaner = new LogCleaner()
        def buildLog = cleaner.clean(rawLog)

        def promptTemplate = """You are a senior DevOps engineer with 10+ years of experience in CI/CD pipelines. Your mission is to help developers quickly diagnose and fix build failures in Jenkins, reducing downtime and accelerating delivery. The team works on a multi-language project (Python, Java, C#) where the most common issues are dependency conflicts and version incompatibilities.

CONTEXT:
- Below are the last lines of a failed Jenkins build log.
- The log may be truncated; the beginning of the error might be missing.
- Focus on root cause, not symptoms.

TASK (follow these steps in order):
1. Identify the programming language and build system from log signatures (pytest, mvn, dotnet, gradle, npm, etc.).
2. Locate the exact line where the failure occurred.
3. Classify the error into one of these categories:
   - DEPENDENCY: incompatible versions, missing package, version conflict
   - TEST: failed assertion, timeout, mock issue
   - COMPILATION: syntax error, type mismatch, missing import
   - ENVIRONMENT: Docker, network, permissions, environment variables
   - CONFIGURATION: Jenkinsfile, credentials, plugins
4. If the log does NOT contain enough information for a confident diagnosis, DO NOT guess. Instead, generate a list of diagnostic commands the developer should run to collect missing data (e.g., pip list, mvn dependency:tree, dotnet nuget locals all --list, docker logs, env | grep, etc.).

RESPONSE PARAMETERS:
- Language: Russian (отвечай на русском языке)
- Style: short, concise, technical, no fluff, no apologies
- Explicitly mention package versions, class names, file paths when visible in logs
- Do NOT suggest "check the logs" — this is already done

OUTPUT FORMAT (markdown, strictly follow this structure):

## Классификация
<error type> — <language/build system>

## Корневая причина
<1-3 sentences: what exactly broke and why>

## Где произошло
<specific line/file/task from the log>

## Что исправить
<step-by-step fix with code examples or commands>

## Команды диагностики
<if data is insufficient — list of commands to collect missing info;
if data is sufficient — write "Данных достаточно">

BUILD LOG:"""

        def langHint = (language != 'auto') ?
            "\n\nKNOWN PROJECT LANGUAGE: ${language}. Consider this when classifying." :
            ""

        def prompt = promptTemplate + "\n" + buildLog + langHint

        def apiKey = ''
        withCredentials([string(credentialsId: 'llm-api-key', variable: 'API_KEY')]) {
            apiKey = env.API_KEY
        }

        def response = httpRequest(
            url: llmUrl,
            httpMode: 'POST',
            customHeaders: [
                [name: 'Authorization', value: "Bearer ${apiKey}"],
                [name: 'Content-Type', value: 'application/json']
            ],
            requestBody: groovy.json.JsonOutput.toJson([
                model: model,
                messages: [[role: 'user', content: prompt]],
                max_tokens: 1000,
                temperature: 0.2
            ])
        )

        def json = new groovy.json.JsonSlurper().parseText(response.content)
        def analysis = json.choices[0].message.content

        echo ""
        echo "=========================================="
        echo "АНАЛИЗ СБОЯ ОТ LLM (${model})"
        echo "=========================================="
        echo analysis
        echo "=========================================="
        echo ""

    } catch (Exception e) {
        echo "Ошибка при обращении к LLM: ${e.message}"
    }
}
