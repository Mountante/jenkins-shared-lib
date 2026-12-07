// vars/analyzeWithLLM.groovy
// Shared Library: анализ логов упавшей сборки через LLM

def call(Map config = [:]) {
    def maxLines = config.maxLines ?: 150
    def llmUrl   = config.llmUrl   ?: 'http://192.168.56.1:1234/v1/chat'
    def model    = config.model    ?: 'inkling-2-mini-uncensored'

    echo "Запуск анализа логов через LLM (модель: ${model})..."
    echo "URL: ${llmUrl}"

    try {
        def buildLog = currentBuild.rawBuild.getLog(maxLines).join('\n')

        def prompt = """Проанализируй логи упавшей сборки Jenkins.
Найди причину сбоя и предложи решение.
Отвечай на русском языке, кратко и по делу.

Логи сборки:
${buildLog}"""

        def response = httpRequest(
            url: llmUrl,
            httpMode: 'POST',
            contentType: 'APPLICATION_JSON',
            acceptType: 'APPLICATION_JSON',
            requestBody: groovy.json.JsonOutput.toJson([
                model: model,
                messages: [[role: 'user', content: prompt]],
                max_tokens: 500
            ]),
            returnResponse: true,
            validResponseCodes: '100:399'
        )

        echo "LLM HTTP status: ${response.status}"
        def raw = response.content ?: ''
        echo "LLM raw response (первые 500 символов): ${raw.take(500)}"

        def json = new groovy.json.JsonSlurper().parseText(raw)

        if (!json?.choices) {
            error "Ответ LLM не содержит 'choices'. Сырой ответ: ${raw}"
        }

        def analysis = json.choices[0]?.message?.content
        if (!analysis) {
            error "В ответе LLM нет choices[0].message.content. Сырой ответ: ${raw}"
        }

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
