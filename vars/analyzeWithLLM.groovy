// vars/analyzeWithLLM.groovy
// Shared Library: анализ логов упавшей сборки через LLM

def call(Map config = [:]) {
    def maxLines = config.maxLines ?: 150
    def llmUrl = config.llmUrl ?: 'http://192.168.56.1:1234/v1/chat/completions'
    def model = config.model ?: 'inkling-2-mini-uncensored'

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
            customHeaders: [
                [name: 'Content-Type', value: 'application/json']
            ],
            requestBody: groovy.json.JsonOutput.toJson([
                model: model,
                messages: [[role: 'user', content: prompt]],
                max_tokens: 500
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
