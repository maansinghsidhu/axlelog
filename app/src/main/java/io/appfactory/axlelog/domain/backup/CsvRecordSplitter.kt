package io.appfactory.axlelog.domain.backup

internal object CsvRecordSplitter {
    private const val MAX_CSV_RECORDS = 50_000
    private const val MAX_RECORD_CHARS = 8_192
    private const val MAX_QUOTED_NEWLINES = 20

    fun split(raw: String): List<String> {
        val state = SplitState(raw)
        while (state.index < raw.length && state.records.size < MAX_CSV_RECORDS) {
            state.advance()
        }
        state.finish(this)
        return state.records
    }

    private class SplitState(private val raw: String) {
        val records = mutableListOf<String>()
        private val current = StringBuilder()
        private var inQuotes = false
        private var quotedNewlines = 0
        private var recoveryStreamIdx = -1
        private var recoveryBufLen = 0
        var index = 0
            private set

        fun advance() {
            val ch = raw[index]
            val next = raw.getOrNull(index + 1)
            when {
                ch == '"' -> handleQuote(next)
                ch == '\n' || ch == '\r' -> handleNewline(ch, next)
                else -> {
                    appendBounded(ch)
                    index++
                }
            }
        }

        fun finish(splitter: CsvRecordSplitter) {
            if (inQuotes && recoveryStreamIdx >= 0 && records.size < MAX_CSV_RECORDS) {
                recoverToFirstNewline()
                splitter.split(raw.substring(index)).forEach { rec ->
                    if (records.size < MAX_CSV_RECORDS) records += rec
                }
            } else {
                flush()
            }
        }

        private fun handleQuote(next: Char?) {
            appendBounded('"')
            if (inQuotes && next == '"') {
                appendBounded('"')
                index += 2
            } else {
                inQuotes = !inQuotes
                if (!inQuotes) {
                    quotedNewlines = 0
                    recoveryStreamIdx = -1
                }
                index++
            }
        }

        private fun handleNewline(ch: Char, next: Char?) {
            val step = if (ch == '\r' && next == '\n') 2 else 1
            if (!inQuotes) {
                flush()
                index += step
            } else {
                recordQuotedNewline(index + step)
                if (quotedNewlines > MAX_QUOTED_NEWLINES || current.length >= MAX_RECORD_CHARS) {
                    recoverToFirstNewline()
                } else {
                    appendBounded('\n')
                    index += step
                }
            }
        }

        private fun recordQuotedNewline(afterNewlineIdx: Int) {
            if (quotedNewlines == 0) {
                recoveryStreamIdx = afterNewlineIdx
                recoveryBufLen = current.length
            }
            quotedNewlines++
        }

        private fun recoverToFirstNewline() {
            current.setLength(recoveryBufLen.coerceAtMost(current.length))
            flush()
            inQuotes = false
            quotedNewlines = 0
            index = recoveryStreamIdx
            recoveryStreamIdx = -1
        }

        private fun appendBounded(ch: Char) {
            if (current.length < MAX_RECORD_CHARS) current.append(ch)
        }

        private fun flush() {
            val trimmed = current.toString().trim()
            if (trimmed.isNotEmpty()) records += trimmed
            current.clear()
        }
    }
}
