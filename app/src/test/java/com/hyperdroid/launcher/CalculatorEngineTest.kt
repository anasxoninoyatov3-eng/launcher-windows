package com.hyperdroid.launcher.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun standardMode_immediateExecutionAndRepeatEquals() {
        val engine = CalculatorEngine()
        engine.inputDigit('5')
        engine.inputBinaryOp(BinaryOp.ADD)
        engine.inputDigit('3')
        engine.inputBinaryOp(BinaryOp.MUL)
        engine.inputDigit('2')
        val res = engine.evaluate()

        // Standard mode executes left-to-right: (5 + 3) * 2 = 16
        assertEquals("16", res.displayText)
        assertEquals(1, res.history.size)

        // Pressing '=' repeats '* 2'
        val repeated = engine.evaluate()
        assertEquals("32", repeated.displayText)
    }

    @Test
    fun scientificMode_precedenceParenthesesAndTrig() {
        val engine = CalculatorEngine()
        engine.setMode(CalculatorMode.SCIENTIFIC)

        // 2 + 3 * (4 + 5) = 29
        engine.inputDigit('2')
        engine.inputBinaryOp(BinaryOp.ADD)
        engine.inputDigit('3')
        engine.inputBinaryOp(BinaryOp.MUL)
        engine.inputLeftParen()
        engine.inputDigit('4')
        engine.inputBinaryOp(BinaryOp.ADD)
        engine.inputDigit('5')
        engine.inputRightParen()
        val res = engine.evaluate()
        assertEquals("29", res.displayText)

        // sin(30 deg) = 0.5
        engine.clearAll()
        engine.inputDigit('3')
        engine.inputDigit('0')
        val sinRes = engine.applyUnary("sin")
        assertEquals("0.5", sinRes.displayText)
    }

    @Test
    fun memoryAndHistoryRecall_workCorrectly() {
        val engine = CalculatorEngine()
        engine.inputDigit('1')
        engine.inputDigit('2')
        engine.memoryStore()
        engine.clearEntry()
        engine.inputDigit('8')
        engine.memoryAdd()
        val recalled = engine.memoryRecall()
        assertEquals("20", recalled.displayText)
        assertTrue(recalled.hasMemory)

        val clearedMem = engine.memoryClear()
        assertFalse(clearedMem.hasMemory)

        engine.clearAll()
        engine.inputDigit('7')
        engine.inputBinaryOp(BinaryOp.MUL)
        engine.inputDigit('6')
        val eval = engine.evaluate()
        assertEquals("42", eval.displayText)
        assertEquals(1, eval.history.size)

        engine.clearAll()
        val restored = engine.recallHistory(eval.history.first())
        assertEquals("42", restored.displayText)
        assertTrue(engine.clearHistory().history.isEmpty())
    }

    @Test
    fun divisionByZero_setsErrorMessageSafely() {
        val engine = CalculatorEngine()
        engine.inputDigit('9')
        engine.inputBinaryOp(BinaryOp.DIV)
        engine.inputDigit('0')
        val err = engine.evaluate()
        assertNotNull(err.errorText)
        assertEquals("Cannot divide by zero", err.displayText)
    }
}
