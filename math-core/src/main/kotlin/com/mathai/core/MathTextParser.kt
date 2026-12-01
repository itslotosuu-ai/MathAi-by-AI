package com.mathai.core

/**
 * Converts common Russian mathematical wording into compact solver syntax.
 * This deterministic offline parser is not general-purpose language recognition.
 */
object MathTextParser {
    private val numberWords = linkedMapOf(
        "ноль" to "0", "один" to "1", "одна" to "1", "одно" to "1",
        "два" to "2", "две" to "2", "три" to "3", "четыре" to "4",
        "пять" to "5", "шесть" to "6", "семь" to "7", "восемь" to "8",
        "девять" to "9", "десять" to "10", "одиннадцать" to "11",
        "двенадцать" to "12", "двадцать" to "20", "тридцать" to "30",
        "сто" to "100"
    )

    fun normalize(source: String): String {
        var s = source.lowercase().replace('ё', 'е').replace('−', '-')
            .replace('–', '-').replace('×', '*').replace('·', '*')
            .replace('÷', '/').trim()

        s = s.replace(Regex("^(пожалуйста\\s+)?(реши|решить|вычисли|вычислить|посчитай|найди|найти)\\s+"), "")
        s = s.replace(Regex("^значение\\s+(выражения\\s+)?"), "")
        s = s.replace(Regex("^(математическое\\s+)?уравнение\\s+"), "")
        for ((word, value) in numberWords.entries.sortedByDescending { it.key.length }) {
            s = s.replace(Regex("\\b" + Regex.escape(word) + "\\b"), value)
        }

        s = s.replace(Regex("логарифм\\s+по\\s+основанию\\s+([0-9.]+)\\s+от\\s+([0-9.]+)"), "log($1;$2)")
        s = s.replace(Regex("логарифм\\s+([0-9.]+)\\s+от\\s+([0-9.]+)"), "log($1;$2)")
        s = s.replace(Regex("корень\\s+квадратный\\s+из\\s*([0-9.]+)"), "sqrt($1)")
        s = s.replace(Regex("корень\\s+из\\s*([0-9.]+)"), "sqrt($1)")
        s = s.replace(Regex("([0-9.]+)\\s+в\\s+квадрате"), "$1^2")
        s = s.replace(Regex("([0-9.]+)\\s+в\\s+кубе"), "$1^3")
        s = s.replace(Regex("([0-9.]+)\\s+в\\s+степени\\s+([0-9.]+)"), "$1^$2")

        val phrases = listOf(
            "умножить на" to "*", "умноженное на" to "*", "умножить" to "*",
            "разделить на" to "/", "деленное на" to "/", "делить на" to "/",
            "плюс" to "+", "прибавить" to "+", "минус" to "-", "вычесть" to "-",
            "равно" to "=", "равен" to "=", "равна" to "=", "равняется" to "=", "открыть скобку" to "(", "закрыть скобку" to ")",
            "открывающая скобка" to "(", "закрывающая скобка" to ")"
        )
        for ((word, symbol) in phrases) {
            s = s.replace(Regex("\\b" + Regex.escape(word) + "\\b"), symbol)
        }
        for ((word, value) in numberWords.entries.sortedByDescending { it.key.length }) {
            s = s.replace(Regex("\\b" + Regex.escape(word) + "\\b"), value)
        }
        s = s.replace(Regex("\\bикс\\b"), "x")
        return s.replace(',', '.').replace(Regex("\\s+"), "")
    }
}
