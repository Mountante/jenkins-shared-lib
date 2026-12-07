package com.omgtu.llm

class LogAnalyzer implements Serializable {
    def maxLines

    LogAnalyzer(int maxLines = 150) {
        this.maxLines = maxLines
    }

    String filterErrors(List<String> logs) {
        return logs.findAll { 
            it.toLowerCase().contains('error') || 
            it.toLowerCase().contains('fail')
        }.take(maxLines).join('\n')
    }
}
