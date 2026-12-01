package com.mathai.core

import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.ln

/** Small offline expression evaluator. Supported: + - * / ^, parentheses, sqrt(...), decimals. */
object ExpressionEngine {
    fun evaluate(source: String): Double {
        val normalized = source.replace("×", "*").replace("÷", "/").replace(',', '.')
            .replace(Regex("(?i)корень\\s+из\\s*"), "√")
        val parser = Parser(normalized)
        val result = parser.expression()
        parser.skipSpaces()
        require(parser.atEnd()) { "Unexpected input at position ${parser.position + 1}" }
        require(result.isFinite()) { "Result is not finite" }
        return result
    }

    private class Parser(private val input: String) {
        var position = 0
        fun atEnd() = position >= input.length
        fun skipSpaces() { while (!atEnd() && input[position].isWhitespace()) position++ }
        private fun take(c: Char): Boolean { skipSpaces(); if (!atEnd() && input[position] == c) { position++; return true }; return false }
        fun expression(): Double {
            var value = term()
            while (true) value = when { take('+') -> value + term(); take('-') -> value - term(); else -> return value }
        }
        private fun term(): Double {
            var value = power()
            while (true) value = when { take('*') -> value * power(); take('/') -> value / power(); else -> return value }
        }
        private fun power(): Double {
            val base = unary()
            return if (take('^')) base.pow(power()) else base
        }
        private fun unary(): Double {
            if (take('+')) return unary()
            if (take('-')) return -unary()
            skipSpaces()
            if (take('√')) {
                val value = unary()
                require(value >= 0) { "Квадратный корень из отрицательного числа" }
                return sqrt(value)
            }
            if (input.startsWith("sqrt", position)) {
                position += 4
                require(take('(')) { "После sqrt нужна скобка (" }
                val value = expression()
                require(take(')')) { "Не закрыта скобка" }
                require(value >= 0) { "Квадратный корень из отрицательного числа" }
                return sqrt(value)
            }
            if (input.startsWith("log", position)) {
                position += 3
                require(take('(')) { "После log нужна скобка (" }
                val base = expression()
                require(take(';')) { "В логарифме укажи основание и аргумент через разделитель" }
                val argument = expression()
                require(take(')')) { "Не закрыта скобка логарифма" }
                require(base > 0 && base != 1.0 && argument > 0) { "Некорректные значения логарифма" }
                return ln(argument) / ln(base)
            }
            return if (take('(')) expression().also { require(take(')')) { "Expected ')'" } } else number()
        }
        private fun number(): Double {
            skipSpaces()
            val start = position
            var dots = 0
            while (!atEnd() && (input[position].isDigit() || input[position] == '.')) {
                if (input[position] == '.') dots++
                position++
            }
            require(position > start && dots <= 1) { "Expected a number at position ${start + 1}" }
            return input.substring(start, position).toDouble()
        }
    }
}
