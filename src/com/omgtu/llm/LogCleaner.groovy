package com.omgtu.llm

class LogCleaner {

    // Убирает повторяющиеся подряд строки (оставляет первые 2 + сообщение о количестве удалённых)
    String deduplicate(String log) {
        if (!log) return log

        def lines = log.split('\n', -1)
        def result = []
        String prevLine = null
        int repeatCount = 0

        for (String line : lines) {
            if (line == prevLine) {
                repeatCount++
            } else {
                if (repeatCount >= 2) {
                    result.add("  ... [${repeatCount} повторяющихся строк удалено]")
                }
                result.add(line)
                prevLine = line
                repeatCount = 0
            }
        }
        // Хвостовые повторы
        if (repeatCount >= 2) {
            result.add("  ... [${repeatCount} повторяющихся строк удалено]")
        }

        return result.join('\n')
    }

    // Пока только дедупликация. Позже добавим маскировку секретов.
    String clean(String log) {
        return deduplicate(log)
    }
}
