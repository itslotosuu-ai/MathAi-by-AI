package com.mathai.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MathTextParserTest {
    @Test fun russianRootPhraseIsNormalized() {
        assertEquals("sqrt(81)", MathTextParser.normalize("Реши корень из 81"))
    }

    @Test fun spokenPowersAndLogarithmsAreNormalized() {
        assertEquals("2^2", MathTextParser.normalize("2 в квадрате"))
        assertEquals("log(2;32)", MathTextParser.normalize("логарифм по основанию 2 от 32"))
    }

    @Test fun percentagePhrasesAreNormalized() {
        assertEquals("200*15/100", MathTextParser.normalize("15 процентов от 200"))
        assertEquals("50*20/100", MathTextParser.normalize("20% от 50"))
    }

    @Test fun spokenTrigAndLogarithmsAreNormalized() {
        assertEquals("sin(30)", MathTextParser.normalize("синус тридцать градусов"))
        assertEquals("log10(100)", MathTextParser.normalize("десятичный логарифм числа 100"))
        assertEquals("abs(-5)", MathTextParser.normalize("модуль от -5"))
    }

    @Test fun linearEquationHasStepByStepAnswer() {
        val answer = EquationSolver.solve(MathTextParser.normalize("реши уравнение 2x + 5 = 15"))
        assertTrue(answer.contains("x = 5"), answer)
    }

    @Test fun quadraticEquationSupportsNonzeroRightSide() {
        val answer = EquationSolver.solve("x^2-5x+6=2")
        assertTrue(answer.contains("x₁ = 4"), answer)
        assertTrue(answer.contains("x₂ = 1"), answer)
    }

    @Test fun quadraticEquationShowsDiscriminant() {
        val answer = EquationSolver.solve("x^2-5x+6=0")
        assertTrue(answer.contains("D ="), answer)
        assertTrue(answer.contains("x₁ = 3"), answer)
        assertTrue(answer.contains("x₂ = 2"), answer)
    }
}
