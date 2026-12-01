package com.mathai.core

import kotlin.math.*

/**
 * Offline expression evaluator.
 * Supports arithmetic, right-associative powers, parentheses, implicit multiplication,
 * roots, logarithms, common trigonometric functions and constants.
 */
object ExpressionEngine {
    fun evaluate(source: String): Double {
        val normalized = source.trim()
            .replace("×", "*").replace("·", "*").replace("÷", "/")
            .replace('−', '-').replace('–', '-').replace(',', '.')
            .replace(Regex("(?i)корень\\s+из\\s*"), "sqrt")
            .replace("π", "pi")
        require(normalized.isNotBlank()) { "Введи математическое выражение" }
        val parser = Parser(normalized)
        val result = parser.expression()
        parser.skipSpaces()
        require(parser.atEnd()) { "Неожиданный символ «${parser.current()}» в позиции ${parser.position + 1}" }
        require(result.isFinite()) { "Результат не является конечным числом" }
        return result
    }

    private class Parser(private val input: String) {
        var position = 0
            private set

        fun atEnd() = position >= input.length
        fun current(): Char = if (atEnd()) '\u0000' else input[position]
        fun skipSpaces() { while (!atEnd() && current().isWhitespace()) position++ }

        private fun take(c: Char): Boolean {
            skipSpaces()
            if (!atEnd() && current() == c) { position++; return true }
            return false
        }

        fun expression(): Double {
            var value = term()
            while (true) {
                value = when {
                    take('+') -> value + term()
                    take('-') -> value - term()
                    else -> return value
                }
            }
        }

        private fun term(): Double {
            var value = unary()
            while (true) {
                when {
                    take('*') -> value *= unary()
                    take('/') -> {
                        val divisor = unary()
                        require(divisor != 0.0) { "Деление на ноль" }
                        value /= divisor
                    }
                    startsPrimary() -> value *= unary() // implicit multiplication: 2(3+4), 2sqrt(9)
                    else -> return value
                }
            }
        }

        private fun startsPrimary(): Boolean {
            skipSpaces()
            if (atEnd()) return false
            val c = current()
            return c.isDigit() || c == '.' || c == '(' || c == '√' || c.isLetter()
        }

        private fun unary(): Double {
            if (take('+')) return unary()
            if (take('-')) return -unary()
            return power()
        }

        private fun power(): Double {
            val base = primary()
            val powered = if (take('^')) base.pow(unary()) else base
            return if (take('%')) powered / 100.0 else powered
        }

        private fun primary(): Double {
            skipSpaces()
            if (take('(')) {
                val value = expression()
                require(take(')')) { "Не закрыта скобка" }
                return value
            }
            if (take('√')) return sqrtChecked(unary())
            if (current().isDigit() || current() == '.') return number()

            val name = identifier()
            return when (name) {
                "pi" -> PI
                "e" -> E
                "sqrt", "корень" -> sqrtChecked(argument())
                "abs", "модуль" -> abs(argument())
                "sin" -> sin(toRadiansIfDegrees(argument()))
                "cos" -> cos(toRadiansIfDegrees(argument()))
                "tan" -> tan(toRadiansIfDegrees(argument()))
                "asin" -> Math.toDegrees(asin(argument()))
                "acos" -> Math.toDegrees(acos(argument()))
                "atan" -> Math.toDegrees(atan(argument()))
                "ln" -> lnPositive(argument())
                "log10" -> log10Positive(argument())
                "log" -> logarithm()
                else -> error("Неизвестная функция или символ: $name")
            }
        }

        private fun argument(): Double {
            require(take('(')) { "После названия функции нужны скобки" }
            val value = expression()
            require(take(')')) { "Не закрыта скобка функции" }
            return value
        }

        private fun logarithm(): Double {
            require(take('(')) { "После log нужна скобка (" }
            val base = expression()
            require(take(';') || take(',')) { "Укажи основание и аргумент через ;" }
            val value = expression()
            require(take(')')) { "Не закрыта скобка логарифма" }
            require(base > 0.0 && base != 1.0 && value > 0.0) { "Для логарифма: основание > 0, не равно 1; аргумент > 0" }
            return ln(value) / ln(base)
        }

        private fun sqrtChecked(value: Double): Double {
            require(value >= 0.0) { "Нельзя извлечь действительный квадратный корень из отрицательного числа" }
            return sqrt(value)
        }

        private fun lnPositive(value: Double): Double {
            require(value > 0.0) { "Аргумент ln должен быть больше нуля" }
            return ln(value)
        }

        private fun log10Positive(value: Double): Double {
            require(value > 0.0) { "Аргумент log10 должен быть больше нуля" }
            return log10(value)
        }

        private fun toRadiansIfDegrees(value: Double) = Math.toRadians(value)

        private fun identifier(): String {
            skipSpaces()
            val start = position
            while (!atEnd() && current().isLetter()) position++
            require(position > start) { "Ожидалось число или функция в позиции ${start + 1}" }
            return input.substring(start, position).lowercase()
        }

        private fun number(): Double {
            skipSpaces()
            val start = position
            var dots = 0
            while (!atEnd() && (current().isDigit() || current() == '.')) {
                if (current() == '.') dots++
                position++
            }
            require(position > start && dots <= 1) { "Неверное число в позиции ${start + 1}" }
            return input.substring(start, position).toDouble()
        }
    }
}
