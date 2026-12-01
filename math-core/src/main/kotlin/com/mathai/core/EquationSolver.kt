package com.mathai.core

import kotlin.math.sqrt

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
        require(kotlin.math.abs(a) > 1e-12) { if (kotlin.math.abs(b) < 1e-12) "Бесконечно много решений" else "Решений нет" }
        val x = b / a
        return "Линейное уравнение\n\n$s\n\n1. Переносим слагаемые с x влево, числа вправо.\nПолучаем: ${fmt(a)}x = ${fmt(b)}\n\n2. Делим обе части на ${fmt(a)}.\n\nx = ${fmt(x)}\n\nОтвет: x = ${fmt(x)}"
    }

    private fun parseLinearSide(part: String): Pair<Double, Double> {
        val tokens = Regex("[+-]?[^+-]+").findAll(part).map { it.value }.toList()
        var a = 0.0; var b = 0.0
        for (t in tokens) {
            if (t.contains('x')) {
                val c = t.replace("x", "")
                a += when (c) { "", "+" -> 1.0; "-" -> -1.0; else -> c.toDouble() }
            } else b += t.toDouble()
        }
        return a to b
    }

    private fun solveQuadratic(s: String): String {
        val sides = s.split("=")
        require(sides[1] == "0") { "Пока поддерживается стандартная форма ax² + bx + c = 0" }
        val terms = Regex("[+-]?[^+-]+").findAll(sides[0]).map { it.value }.toList()
        var a=0.0; var b=0.0; var c=0.0
        for(t in terms) when {
            t.contains("x^2") -> { val k=t.substringBefore("x^2"); a += when(k) { "", "+" -> 1.0; "-" -> -1.0; else -> k.toDouble() } }
            t.contains("x") -> { val k=t.substringBefore("x"); b += when(k) { "", "+" -> 1.0; "-" -> -1.0; else -> k.toDouble() } }
            else -> c += t.toDouble()
        }
        require(kotlin.math.abs(a) > 1e-12) { "Коэффициент a не должен быть равен нулю" }
        val d=b*b-4*a*c
        val start="Квадратное уравнение\n\n$s\n\n1. Коэффициенты: a = ${fmt(a)}, b = ${fmt(b)}, c = ${fmt(c)}\n\n2. Дискриминант: D = b² − 4ac\nD = ${fmt(b)}² − 4 · ${fmt(a)} · ${fmt(c)} = ${fmt(d)}\n"
        return when {
            d < 0 -> start + "\nD < 0, действительных корней нет."
            d == 0.0 -> { val x=-b/(2*a); start + "\n3. Так как D = 0, один корень:\nx = −b / (2a) = ${fmt(x)}\n\nОтвет: x = ${fmt(x)}" }
            else -> { val x1=(-b+sqrt(d))/(2*a); val x2=(-b-sqrt(d))/(2*a)
                start + "\n3. Находим корни:\nx₁ = (−b + √D) / (2a) = ${fmt(x1)}\nx₂ = (−b − √D) / (2a) = ${fmt(x2)}\n\nОтвет: x₁ = ${fmt(x1)}, x₂ = ${fmt(x2)}"
            }
        }
    }

    private fun fmt(v: Double): String = if (v.isFinite() && v == v.toLong().toDouble()) v.toLong().toString() else "%.4f".format(java.util.Locale.US, v)
}
