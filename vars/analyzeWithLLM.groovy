// vars/analyzeWithLLM.groovy
// Shared Library: анализ логов упавшей сборки через LLM

def call(Map config = [:]) {
    def maxLines = config.maxLines ?: 150
    def llmUrl = config.llmUrl ?: 'https://api.openai.com/v1/chat/completions'
    def model = config.model ?: 'gpt-4o-mini'

    echo "🤖 Запуск анализа логов через LLM (${model})..."

    try {
        // 1. Получаем логи сборки
        def buildLog = currentBuild.rawBuild.getLog(maxLines).join('\n')

        // 2. Формируем промпт
        def prompt = """Проанализируй логи упавшей сборки Jenkins.
Найди причину сбоя и предложи решение.
Отвечай на русском языке, кратко и по делу.

Логи сборки:
${buildLog}"""

        // 3. Получаем API-ключ из Jenkins Credentials
        def apiKey = ''
        withCredentials([string(credentialsId: 'llm-api-key', variable: 'API_KEY')]) {
            apiKey = env.API_KEY
        }

        // 4. Отправляем запрос к LLM
        def response = httpRequest(
            url: llmUrl,
            httpMode: 'POST',
            contentType: 'APPLICATION_JSON',
            customHeaders: [
                [name: 'Authorization', value: "Bearer ${apiKey}"],
                [name: 'Content-Type', value: 'application/json']
            ],
            requestBody: groovy.json.JsonOutput.toJson([
                model: model,
                messages: [[role: 'user', content: prompt]],
                max_tokens: 500
            ])
        )

        // 5. Парсим ответ
        def json = new groovy.json.JsonSlurper().parseText(response.content)
        def analysis = json.choices[0].message.content

        // 6. Выводим в лог сборки
        echo ""
        echo "=========================================="
        echo "🤖 АНАЛИЗ СБОЯ ОТ LLM (${model})"
        echo "=========================================="
        echo analysis
        echo "=========================================="
        echo ""

    } catch (Exception e) {
        echo "⚠️ Ошибка при обращении к LLM: ${e.message}"
    }
}
