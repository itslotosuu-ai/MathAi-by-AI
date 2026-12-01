package com.mathai.core

import kotlin.math.sqrt
import kotlin.math.abs

/** Step-by-step solvers for standard one-variable linear and quadratic equations. */
object EquationSolver {
    fun solve(source: String): String {
        val s = source.replace(" ", "").replace("−", "-").replace("²", "^2")
        require(s.count { it == '=' } == 1) { "В уравнении должен быть один знак =" }
        return if (s.contains("x^2")) solveQuadratic(s) else solveLinear(s)
    }

    private fun solveLinear(s: String): String {
        val sides = s.split("=")
        val left = parseLinearSide(sides[0])
        val right = parseLinearSide(sides[1])
        val a = left.first - right.first
        val b = right.second - left.second
        require(abs(a) > 1e-12) {
            if (abs(b) < 1e-12) "Бесконечно много решений" else "Решений нет"
        }
        val x = b / a
        return "Линейное уравнение\n\n$s\n\n1. Переносим слагаемые с x влево, числа вправо.\nПолучаем: ${fmt(a)}x = ${fmt(b)}\n\n2. Делим обе части на ${fmt(a)}.\n\nx = ${fmt(x)}\n\nОтвет: x = ${fmt(x)}"
    }

    private fun parseLinearSide(part: String): Pair<Double, Double> {
        val tokens = Regex("[+-]?[^+-]+").findAll(part).map { it.value }.toList()
        var a = 0.0
        var b = 0.0
        for (token in tokens) {
            if (token.contains('x')) {
                val coefficient = token.substringBefore('x')
                a += parseCoefficient(coefficient)
            } else {
                b += token.toDouble()
            }
        }
        return a to b
    }

    private fun solveQuadratic(s: String): String {
        val sides = s.split("=")
        val left = parseQuadraticSide(sides[0])
        val right = parseQuadraticSide(sides[1])
        val a = left.a - right.a
        val b = left.b - right.b
        val c = left.c - right.c
        require(abs(a) > 1e-12) { "После упрощения коэффициент при x² равен нулю — это не квадратное уравнение" }

        var d = b * b - 4.0 * a * c
        if (abs(d) < 1e-10) d = 0.0
        val canonical = "${fmt(a)}x² + (${fmt(b)})x + (${fmt(c)}) = 0"
        val start = "Квадратное уравнение\n\nИсходное: $s\nПриведённая форма: $canonical\n\n1. Коэффициенты: a = ${fmt(a)}, b = ${fmt(b)}, c = ${fmt(c)}\n\n2. Дискриминант: D = b² − 4ac\nD = ${fmt(b)}² − 4 · ${fmt(a)} · ${fmt(c)} = ${fmt(d)}\n"
        return when {
            d < 0 -> start + "\nD < 0, действительных корней нет."
            d == 0.0 -> {
                val x = -b / (2.0 * a)
                start + "\n3. Так как D = 0, один корень:\nx = −b / (2a) = ${fmt(x)}\n\nОтвет: x = ${fmt(x)}"
            }
            else -> {
                val rootD = sqrt(d)
                val x1 = (-b + rootD) / (2.0 * a)
                val x2 = (-b - rootD) / (2.0 * a)
                start + "\n3. Находим корни:\nx₁ = (−b + √D) / (2a) = ${fmt(x1)}\nx₂ = (−b − √D) / (2a) = ${fmt(x2)}\n\nОтвет: x₁ = ${fmt(x1)}, x₂ = ${fmt(x2)}"
            }
        }
    }

    private data class QuadraticCoefficients(val a: Double, val b: Double, val c: Double)

    private fun parseQuadraticSide(part: String): QuadraticCoefficients {
        val tokens = Regex("[+-]?[^+-]+").findAll(part).map { it.value }.toList()
        var a = 0.0
        var b = 0.0
        var c = 0.0
        for (token in tokens) {
            when {
                token.contains("x^2") -> a += parseCoefficient(token.substringBefore("x^2"))
                token.contains('x') -> b += parseCoefficient(token.substringBefore('x'))
                else -> c += token.toDouble()
            }
        }
        return QuadraticCoefficients(a, b, c)
    }

    private fun parseCoefficient(value: String): Double = when (value) {
        "", "+" -> 1.0
        "-" -> -1.0
        else -> value.toDouble()
    }

    private fun fmt(value: Double): String =
        if (value.isFinite() && abs(value - value.toLong().toDouble()) < 1e-10) {
            value.toLong().toString()
        } else {
            "%.4f".format(java.util.Locale.US, value).trimEnd('0').trimEnd('.')
        }
}
