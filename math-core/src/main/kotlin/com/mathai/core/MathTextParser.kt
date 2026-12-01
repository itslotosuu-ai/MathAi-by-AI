package com.mathai.core

/**
 * Offline Russian math phrase normalizer.
 *
 * This is a rule-based parser, not a general language model. It accepts common
 * spoken/written formulations and converts them into the syntax understood by
 * EquationSolver and ExpressionEngine.
 */
object MathTextParser {
    private val numberWords = linkedMapOf(
        "двадцать один" to "21", "двадцать одна" to "21", "двадцать два" to "22",
        "двадцать три" to "23", "двадцать четыре" to "24", "двадцать пять" to "25",
        "двадцать шесть" to "26", "двадцать семь" to "27", "двадцать восемь" to "28",
        "двадцать девять" to "29", "тридцать один" to "31", "тридцать два" to "32",
        "тридцать три" to "33", "тридцать четыре" to "34", "тридцать пять" to "35",
        "тридцать шесть" to "36", "тридцать семь" to "37", "тридцать восемь" to "38",
        "тридцать девять" to "39", "сорок" to "40", "пятьдесят" to "50",
        "шестьдесят" to "60", "семьдесят" to "70", "восемьдесят" to "80",
        "девяносто" to "90", "двадцать" to "20", "тридцать" to "30",
        "одиннадцать" to "11", "двенадцать" to "12", "тринадцать" to "13",
        "четырнадцать" to "14", "пятнадцать" to "15", "шестнадцать" to "16",
        "семнадцать" to "17", "восемнадцать" to "18", "девятнадцать" to "19",
        "десять" to "10", "девять" to "9", "восемь" to "8", "семь" to "7",
        "шесть" to "6", "пять" to "5", "четыре" to "4", "три" to "3",
        "две" to "2", "два" to "2", "двух" to "2", "двум" to "2",
        "одна" to "1", "одно" to "1", "один" to "1", "одного" to "1",
        "одной" to "1", "ноль" to "0", "нуля" to "0", "сто" to "100"
    )

    private val phraseRules = listOf(
        Regex("\\b(открой|открыть|открываем|открывающая)\\s+скобк[уаеи]\\b") to "(",
        Regex("\\b(закрой|закрыть|закрываем|закрывающая)\\s+скобк[уаеи]\\b") to ")",
        Regex("\\b(умноженное на|умноженный на|умножить на|умножить)\\b") to "*",
        Regex("\\b(разделить на|деленное на|делённое на|делить на|разделить)\\b") to "/",
        Regex("\\b(плюс|прибавить|сложить|увеличить на)\\b") to "+",
        Regex("\\b(вычесть из|убавить на|вычесть|отнять|минус)\\b") to "-",
        Regex("\\b(равно|равен|равна|равны|равняется|получается)\\b") to "="
    )

    fun normalize(source: String): String {
        var s = source.lowercase()
            .replace('ё', 'е')
            .replace('−', '-').replace('–', '-').replace('—', '-')
            .replace('×', '*').replace('·', '*').replace('÷', '/')
            .replace(Regex("[!?;:]+$"), "")
            .trim()

        // Remove natural-language task introductions and filler.
        s = s.replace(
            Regex("^(пожалуйста\\s+)?(реши|решить|вычисли|вычислить|посчитай|посчитать|найди|найти|рассчитай|определи)\\s+"),
            ""
        )
        s = s.replace(Regex("^(значение\\s+(выражения\\s+)?)"), "")
        s = s.replace(Regex("^(математическое\\s+)?уравнение\\s+"), "")
        s = s.replace(Regex("\\b(сколько будет|чему равно|чему равен|чему равна)\\b"), "")

        // Convert number words before matching operations that take arguments.
        for ((word, value) in numberWords.entries.sortedByDescending { it.key.length }) {
            s = s.replace(Regex("(?<![\\p{L}])" + Regex.escape(word) + "(?![\\p{L}])"), value)
        }

        s = s.replace(Regex("([0-9]+|x)²"), "$1^2")
            .replace(Regex("([0-9]+|x)³"), "$1^3")

        // Convert a standalone Cyrillic handwritten x without corrupting Russian words.
        s = s.replace(Regex("(?<![\\p{L}])[хХ](?![\\p{L}])"), "x")

        // Common spoken names for the variable must be normalized before powers.
        s = s.replace(Regex("\\b(икс|икса|иксу|иксом)\\b"), "x")

        // Named operations with numeric or parenthesized arguments.
        s = s.replace(
            Regex("логарифм\\s+(по\\s+основанию\\s+)?([0-9]+(?:[.,][0-9]+)?)\\s+(от|числа)\\s+([0-9]+(?:[.,][0-9]+)?)"),
            "log($2;$4)"
        )
        s = s.replace(
            Regex("(квадратный\\s+)?корень(\\s+квадратный)?\\s+(из|от)\\s*([0-9]+(?:[.,][0-9]+)?|\\([^()]*\\))"),
            "sqrt($4)"
        )

        // Percentage phrases: "15 процентов от 200" -> 200*15/100.
        s = s.replace(
            Regex("([0-9]+(?:[.,][0-9]+)?)\\\\s+процент(?:а|ов)?\\\\s+от\\\\s+([0-9]+(?:[.,][0-9]+)?)"),
            "$2*$1/100"
        )
        s = s.replace(
            Regex("([0-9]+(?:[.,][0-9]+)?)%\\\\s*от\\\\s*([0-9]+(?:[.,][0-9]+)?)"),
            "$2*$1/100"
        )

        // Spoken trigonometric and logarithmic functions.
        s = s.replace(
            Regex("\\bсинус\\s+([0-9]+(?:[.,][0-9]+)?)\\s*(градусов|градуса|градус|°)?"),
            "sin($1)"
        )
        s = s.replace(
            Regex("\\bкосинус\\s+([0-9]+(?:[.,][0-9]+)?)\\s*(градусов|градуса|градус|°)?"),
            "cos($1)"
        )
        s = s.replace(
            Regex("\\bтангенс\\s+([0-9]+(?:[.,][0-9]+)?)\\s*(градусов|градуса|градус|°)?"),
            "tan($1)"
        )
        s = s.replace(
            Regex("\\bдесятичный\\s+логарифм\\s+(числа\\s+)?([0-9]+(?:[.,][0-9]+)?)"),
            "log10($2)"
        )
        s = s.replace(
            Regex("\\bнатуральный\\s+логарифм\\s+(числа\\s+)?([0-9]+(?:[.,][0-9]+)?)"),
            "ln($2)"
        )
        s = s.replace(
            Regex("\\bмодуль\\s+(от\\s+)?(-?[0-9]+(?:[.,][0-9]+)?)"),
            "abs($2)"
        )

        // Powers: "икс в квадрате", "пять в третьей степени".
        s = s.replace(Regex("([0-9]+(?:[.,][0-9]+)?|x|\\([^()]*\\))\\s+в\\s+(квадрате|второй\\s+степени)"), "$1^2")
        s = s.replace(Regex("([0-9]+(?:[.,][0-9]+)?|x|\\([^()]*\\))\\s+в\\s+(кубе|третьей\\s+степени)"), "$1^3")
        s = s.replace(Regex("([0-9]+(?:[.,][0-9]+)?|x|\\([^()]*\\))\\s+в\\s+степени\\s+([0-9]+)"), "$1^$2")

        for ((pattern, replacement) in phraseRules) s = s.replace(pattern, replacement)

        // A few natural formulations of multiplication by a variable.
        s = s.replace(Regex("([0-9])\\s+(x)\\b"), "$1$2")
        s = s.replace(Regex("\\s+"), "")
        s = s.replace(',', '.')
        return s
    }
}
