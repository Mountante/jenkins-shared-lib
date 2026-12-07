# Jenkins Shared Library - LLM Build Log Analyzer

Библиотека для анализа логов упавших сборок через LLM.

## Использование в Jenkinsfile

В начале Jenkinsfile добавь строку:

    @Library('my-shared-lib') _

Используй функцию analyzeWithLLM() в секции post.failure:

    pipeline {
        agent any
        stages {
            stage('Test') {
                steps {
                    sh 'python -m pytest'
                }
            }
        }
        post {
            failure {
                analyzeWithLLM()
            }
        }
    }

## Параметры функции analyzeWithLLM()

- maxLines - кол-во строк лога для анализа (по умолчанию 150)
- llmUrl - URL LLM API (по умолчанию OpenAI)
- model - модель LLM (по умолчанию gpt-4o-mini)

## Требования

- Jenkins плагины: HTTP Request, Credentials Binding
- Jenkins Credentials с ID llm-api-key (Secret text с API-ключом LLM)

## Структура библиотеки

    vars/analyzeWithLLM.groovy      - главная функция
    src/com/omgtu/llm/LogAnalyzer.groovy - вспомогательный класс
    resources/                       - шаблоны промптов
