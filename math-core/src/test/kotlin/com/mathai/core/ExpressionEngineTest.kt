package com.mathai.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExpressionEngineTest {
    private fun close(expected: Double, expression: String) {
        assertEquals(expected, ExpressionEngine.evaluate(expression), 1e-8, expression)
    }

    @Test fun arithmeticAndPrecedence() {
        close(14.0, "2+3*4")
        close(20.0, "(2+3)*4")
        close(-4.0, "-2^2")
        close(512.0, "2^3^2")
    }

    @Test fun rootsAndImplicitMultiplication() {
        close(9.0, "√81")
        close(9.0, "sqrt(81)")
        close(14.0, "2(3+4)")
        close(6.0, "2sqrt(9)")
    }

    @Test fun logarithmsAndFunctions() {
        close(5.0, "log(2;32)")
        close(2.0, "log(10;100)")
        close(0.5, "sin(30)")
        close(1.0, "cos(0)")
        close(2.0, "abs(-2)")
        close(0.5, "50%")
        close(kotlin.math.PI, "pi")
    }

    @Test fun invalidExpressionsFailClearly() {
        assertFailsWith<IllegalArgumentException> { ExpressionEngine.evaluate("1/0") }
        assertFailsWith<IllegalArgumentException> { ExpressionEngine.evaluate("sqrt(-1)") }
        assertFailsWith<IllegalArgumentException> { ExpressionEngine.evaluate("log(1;10)") }
    }
}
