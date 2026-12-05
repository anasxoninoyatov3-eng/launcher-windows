package com.hyperdroid.launcher.calculator

import androidx.compose.runtime.Immutable
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.E
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class CalculatorMode(val title: String) {
    STANDARD("Standard"),
    SCIENTIFIC("Scientific")
}

enum class AngleUnit(val label: String) {
    DEG("DEG"),
    RAD("RAD"),
    GRAD("GRAD")
}

enum class BinaryOp(val symbol: String, val precedence: Int, val rightAssociative: Boolean = false) {
    ADD("+", 1),
    SUB("−", 1),
    MUL("×", 2),
    DIV("÷", 2),
    MOD("mod", 2),
    POW("^", 3, rightAssociative = true),
    YROOT("yroot", 3, rightAssociative = true)
}

@Immutable
data class CalculationHistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val value: Double
)

@Immutable
data class CalculatorState(
    val mode: CalculatorMode = CalculatorMode.STANDARD,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val isSecondFunction: Boolean = false,
    val isScientificNotation: Boolean = false,
    val displayText: String = "0",
    val expressionText: String = "",
    val errorText: String? = null,
    val memoryValue: Double = 0.0,
    val hasMemory: Boolean = false,
    val openParenCount: Int = 0,
    val history: List<CalculationHistoryEntry> = emptyList()
)

class CalculatorEngine {

    private var state = CalculatorState()
    private var currentValue: Double = 0.0
    private var isEnteringNumber: Boolean = false
    private var justEvaluated: Boolean = false
    private var historySeq: Long = 1L

    // Standard mode immediate-execution accumulator
    private var pendingStandardLeft: Double? = null
    private var pendingStandardOp: BinaryOp? = null
    private var lastRepeatOp: BinaryOp? = null
    private var lastRepeatRight: Double? = null

    // Scientific mode shunting-yard / AST token buffer
    private sealed interface SciToken {
        data class Num(val value: Double, val display: String) : SciToken
        data class Op(val op: BinaryOp) : SciToken
        data object LeftParen : SciToken
        data object RightParen : SciToken
    }

    private val sciTokens = mutableListOf<SciToken>()
    private var sciPendingUnaryLabel: String? = null

    fun currentState(): CalculatorState = state

    fun setMode(mode: CalculatorMode): CalculatorState {
        if (state.mode == mode) return state
        clearAll()
        state = state.copy(mode = mode)
        return state
    }

    fun cycleAngleUnit(): CalculatorState {
        val next = when (state.angleUnit) {
            AngleUnit.DEG -> AngleUnit.RAD
            AngleUnit.RAD -> AngleUnit.GRAD
            AngleUnit.GRAD -> AngleUnit.DEG
        }
        state = state.copy(angleUnit = next)
        return state
    }

    fun toggleSecondFunction(): CalculatorState {
        state = state.copy(isSecondFunction = !state.isSecondFunction)
        return state
    }

    fun toggleScientificNotation(): CalculatorState {
        val nextFe = !state.isScientificNotation
        state = state.copy(
            isScientificNotation = nextFe,
            displayText = if (state.errorText == null) formatNumber(currentValue, nextFe) else state.displayText
        )
        return state
    }

    fun inputDigit(digit: Char): CalculatorState {
        if (digit !in '0'..'9') return state
        if (state.errorText != null) {
            clearAll()
        }
        if (justEvaluated) {
            resetExpressionBuffers()
            justEvaluated = false
        }
        sciPendingUnaryLabel = null

        val nextText = if (!isEnteringNumber || state.displayText == "0") {
            isEnteringNumber = true
            digit.toString()
        } else if (state.displayText.replace("-", "").replace(".", "").length >= 16) {
            state.displayText
        } else {
            state.displayText + digit
        }

        currentValue = nextText.toDoubleOrNull() ?: 0.0
        state = state.copy(displayText = nextText)
        return state
    }

    fun inputDecimalPoint(): CalculatorState {
        if (state.errorText != null) {
            clearAll()
        }
        if (justEvaluated) {
            resetExpressionBuffers()
            justEvaluated = false
        }
        sciPendingUnaryLabel = null

        val nextText = if (!isEnteringNumber) {
            isEnteringNumber = true
            "0."
        } else if ('.' in state.displayText) {
            state.displayText
        } else {
            "${state.displayText}."
        }
        currentValue = nextText.toDoubleOrNull() ?: 0.0
        state = state.copy(displayText = nextText)
        return state
    }

    fun backspace(): CalculatorState {
        if (state.errorText != null) {
            return clearAll()
        }
        if (justEvaluated || !isEnteringNumber) {
            return state
        }
        val trimmed = state.displayText.dropLast(1)
        val nextText = if (trimmed.isEmpty() || trimmed == "-") "0" else trimmed
        currentValue = nextText.toDoubleOrNull() ?: 0.0
        state = state.copy(displayText = nextText)
        return state
    }

    fun clearEntry(): CalculatorState {
        if (state.errorText != null) {
            return clearAll()
        }
        currentValue = 0.0
        isEnteringNumber = false
        sciPendingUnaryLabel = null
        state = state.copy(displayText = "0")
        return state
    }

    fun clearAll(): CalculatorState {
        currentValue = 0.0
        isEnteringNumber = false
        justEvaluated = false
        resetExpressionBuffers()
        state = state.copy(
            displayText = "0",
            expressionText = "",
            errorText = null,
            openParenCount = 0
        )
        return state
    }

    private fun resetExpressionBuffers() {
        pendingStandardLeft = null
        pendingStandardOp = null
        lastRepeatOp = null
        lastRepeatRight = null
        sciTokens.clear()
        sciPendingUnaryLabel = null
    }

    fun toggleSign(): CalculatorState {
        if (state.errorText != null) return state
        if (currentValue == 0.0 && state.displayText == "0") return state
        currentValue = -currentValue
        val formatted = if (isEnteringNumber) {
            if (state.displayText.startsWith("-")) state.displayText.drop(1) else "-${state.displayText}"
        } else {
            formatNumber(currentValue, state.isScientificNotation)
        }
        state = state.copy(displayText = formatted)
        return state
    }

    fun inputConstant(name: String): CalculatorState {
        if (state.errorText != null) clearAll()
        if (justEvaluated) {
            resetExpressionBuffers()
            justEvaluated = false
        }
        val value = when (name) {
            "π" -> PI
            "e" -> E
            else -> return state
        }
        currentValue = value
        isEnteringNumber = false
        sciPendingUnaryLabel = null
        state = state.copy(displayText = formatNumber(value, state.isScientificNotation))
        return state
    }

    fun inputPercent(): CalculatorState {
        if (state.errorText != null) return state
        val result = if (state.mode == CalculatorMode.STANDARD) {
            val left = pendingStandardLeft
            val op = pendingStandardOp
            if (left != null && op != null) {
                when (op) {
                    BinaryOp.ADD, BinaryOp.SUB -> left * (currentValue / 100.0)
                    else -> currentValue / 100.0
                }
            } else {
                0.0
            }
        } else {
            currentValue / 100.0
        }
        currentValue = result
        isEnteringNumber = false
        val formatted = formatNumber(result, state.isScientificNotation)
        state = state.copy(
            displayText = formatted,
            expressionText = if (pendingStandardLeft != null && pendingStandardOp != null) {
                "${formatNumber(pendingStandardLeft!!, state.isScientificNotation)} ${pendingStandardOp!!.symbol} $formatted"
            } else {
                state.expressionText
            }
        )
        return state
    }

    fun applyUnary(opKey: String): CalculatorState {
        if (state.errorText != null) return state
        val x = currentValue
        val labelExpr: String
        val result: Double

        when (opKey) {
            "1/x" -> {
                if (x == 0.0) return fail("Cannot divide by zero")
                result = 1.0 / x
                labelExpr = "1/(${formatForExpr(x)})"
            }
            "x²" -> {
                result = x * x
                labelExpr = "sqr(${formatForExpr(x)})"
            }
            "x³" -> {
                result = x * x * x
                labelExpr = "cube(${formatForExpr(x)})"
            }
            "√" -> {
                if (x < 0.0) return fail("Invalid input")
                result = sqrt(x)
                labelExpr = "√(${formatForExpr(x)})"
            }
            "∛" -> {
                result = kotlin.math.cbrt(x)
                labelExpr = "cuberoot(${formatForExpr(x)})"
            }
            "|x|" -> {
                result = abs(x)
                labelExpr = "abs(${formatForExpr(x)})"
            }
            "10ˣ" -> {
                result = 10.0.pow(x)
                labelExpr = "10^(${formatForExpr(x)})"
            }
            "2ˣ" -> {
                result = 2.0.pow(x)
                labelExpr = "2^(${formatForExpr(x)})"
            }
            "eˣ" -> {
                result = exp(x)
                labelExpr = "e^(${formatForExpr(x)})"
            }
            "log" -> {
                if (x <= 0.0) return fail("Invalid input")
                result = log10(x)
                labelExpr = "log(${formatForExpr(x)})"
            }
            "log₂" -> {
                if (x <= 0.0) return fail("Invalid input")
                result = log2(x)
                labelExpr = "log₂(${formatForExpr(x)})"
            }
            "ln" -> {
                if (x <= 0.0) return fail("Invalid input")
                result = ln(x)
                labelExpr = "ln(${formatForExpr(x)})"
            }
            "n!" -> {
                if (x < 0.0 || x > 170.0 || x % 1.0 != 0.0) return fail("Invalid input")
                var acc = 1.0
                for (i in 2..x.toInt()) acc *= i
                result = acc
                labelExpr = "fact(${x.toInt()})"
            }
            "sin" -> {
                result = sin(toRadians(x))
                labelExpr = "sin(${formatForExpr(x)})"
            }
            "cos" -> {
                result = cos(toRadians(x))
                labelExpr = "cos(${formatForExpr(x)})"
            }
            "tan" -> {
                val rad = toRadians(x)
                if (abs(cos(rad)) < 1e-12) return fail("Invalid input")
                result = tan(rad)
                labelExpr = "tan(${formatForExpr(x)})"
            }
            "sin⁻¹" -> {
                if (x < -1.0 || x > 1.0) return fail("Invalid input")
                result = fromRadians(asin(x))
                labelExpr = "sin⁻¹(${formatForExpr(x)})"
            }
            "cos⁻¹" -> {
                if (x < -1.0 || x > 1.0) return fail("Invalid input")
                result = fromRadians(acos(x))
                labelExpr = "cos⁻¹(${formatForExpr(x)})"
            }
            "tan⁻¹" -> {
                result = fromRadians(atan(x))
                labelExpr = "tan⁻¹(${formatForExpr(x)})"
            }
            else -> return state
        }

        if (result.isNaN() || result.isInfinite()) {
            return fail("Overflow")
        }

        val cleanResult = if (abs(result) < 1e-15) 0.0 else result
        currentValue = cleanResult
        isEnteringNumber = false
        val formatted = formatNumber(cleanResult, state.isScientificNotation)

        if (state.mode == CalculatorMode.STANDARD) {
            val expr = if (pendingStandardLeft != null && pendingStandardOp != null) {
                "${formatForExpr(pendingStandardLeft!!)} ${pendingStandardOp!!.symbol} $labelExpr"
            } else {
                labelExpr
            }
            state = state.copy(displayText = formatted, expressionText = expr)
        } else {
            sciPendingUnaryLabel = labelExpr
            state = state.copy(
                displayText = formatted,
                expressionText = buildSciExpressionPreview(includePendingValue = true)
            )
        }
        return state
    }

    fun inputBinaryOp(op: BinaryOp): CalculatorState {
        if (state.errorText != null) return state

        if (state.mode == CalculatorMode.STANDARD) {
            if (justEvaluated) {
                pendingStandardLeft = currentValue
                pendingStandardOp = op
                justEvaluated = false
                isEnteringNumber = false
                state = state.copy(
                    expressionText = "${formatForExpr(currentValue)} ${op.symbol}"
                )
                return state
            }

            if (pendingStandardLeft != null && pendingStandardOp != null && isEnteringNumber) {
                val computed = computeBinary(pendingStandardLeft!!, currentValue, pendingStandardOp!!)
                    ?: return fail(if (pendingStandardOp == BinaryOp.DIV && currentValue == 0.0) "Cannot divide by zero" else "Invalid input")
                currentValue = computed
                pendingStandardLeft = computed
                pendingStandardOp = op
                isEnteringNumber = false
                state = state.copy(
                    displayText = formatNumber(computed, state.isScientificNotation),
                    expressionText = "${formatForExpr(computed)} ${op.symbol}"
                )
            } else {
                pendingStandardLeft = currentValue
                pendingStandardOp = op
                isEnteringNumber = false
                state = state.copy(
                    expressionText = "${formatForExpr(currentValue)} ${op.symbol}"
                )
            }
            return state
        } else {
            // Scientific mode: commit current value or replace trailing operator
            if (justEvaluated) {
                sciTokens.clear()
                justEvaluated = false
            }

            val last = sciTokens.lastOrNull()
            if (last is SciToken.Op && !isEnteringNumber && sciPendingUnaryLabel == null) {
                sciTokens[sciTokens.lastIndex] = SciToken.Op(op)
            } else {
                if (last !is SciToken.RightParen) {
                    val label = sciPendingUnaryLabel ?: formatForExpr(currentValue)
                    sciTokens += SciToken.Num(currentValue, label)
                    sciPendingUnaryLabel = null
                }
                sciTokens += SciToken.Op(op)
            }

            isEnteringNumber = false
            state = state.copy(
                expressionText = buildSciExpressionPreview(includePendingValue = false),
                openParenCount = countOpenParens()
            )
            return state
        }
    }

    fun inputLeftParen(): CalculatorState {
        if (state.mode != CalculatorMode.SCIENTIFIC) return state
        if (state.errorText != null) clearAll()
        if (justEvaluated) {
            sciTokens.clear()
            justEvaluated = false
        }
        val last = sciTokens.lastOrNull()
        if (last is SciToken.RightParen || last is SciToken.Num) {
            sciTokens += SciToken.Op(BinaryOp.MUL)
        }
        sciTokens += SciToken.LeftParen
        isEnteringNumber = false
        sciPendingUnaryLabel = null
        state = state.copy(
            expressionText = buildSciExpressionPreview(includePendingValue = false),
            openParenCount = countOpenParens()
        )
        return state
    }

    fun inputRightParen(): CalculatorState {
        if (state.mode != CalculatorMode.SCIENTIFIC) return state
        if (state.errorText != null || countOpenParens() <= 0) return state

        if (sciTokens.lastOrNull() !is SciToken.RightParen) {
            val label = sciPendingUnaryLabel ?: formatForExpr(currentValue)
            sciTokens += SciToken.Num(currentValue, label)
            sciPendingUnaryLabel = null
        }
        sciTokens += SciToken.RightParen
        isEnteringNumber = false
        state = state.copy(
            expressionText = buildSciExpressionPreview(includePendingValue = false),
            openParenCount = countOpenParens()
        )
        return state
    }

    fun evaluate(): CalculatorState {
        if (state.errorText != null) return state

        if (state.mode == CalculatorMode.STANDARD) {
            val left: Double
            val right: Double
            val op: BinaryOp

            if (pendingStandardLeft != null && pendingStandardOp != null) {
                left = pendingStandardLeft!!
                right = currentValue
                op = pendingStandardOp!!
                lastRepeatOp = op
                lastRepeatRight = right
                pendingStandardLeft = null
                pendingStandardOp = null
            } else if (justEvaluated && lastRepeatOp != null && lastRepeatRight != null) {
                left = currentValue
                right = lastRepeatRight!!
                op = lastRepeatOp!!
            } else {
                val expr = state.expressionText.ifEmpty { formatForExpr(currentValue) } + " ="
                val formatted = formatNumber(currentValue, state.isScientificNotation)
                justEvaluated = true
                isEnteringNumber = false
                recordHistory(expr, formatted, currentValue)
                state = state.copy(displayText = formatted, expressionText = expr)
                return state
            }

            val result = computeBinary(left, right, op)
                ?: return fail(if (op == BinaryOp.DIV && right == 0.0) "Cannot divide by zero" else "Invalid input")

            val expr = "${formatForExpr(left)} ${op.symbol} ${formatForExpr(right)} ="
            val formatted = formatNumber(result, state.isScientificNotation)
            currentValue = result
            isEnteringNumber = false
            justEvaluated = true
            recordHistory(expr, formatted, result)
            state = state.copy(displayText = formatted, expressionText = expr)
            return state
        } else {
            val evalTokens = sciTokens.toMutableList()
            val last = evalTokens.lastOrNull()
            if (last == null || last is SciToken.Op || last is SciToken.LeftParen) {
                val label = sciPendingUnaryLabel ?: formatForExpr(currentValue)
                evalTokens += SciToken.Num(currentValue, label)
            }
            var unclosed = countOpenParensIn(evalTokens)
            while (unclosed > 0) {
                evalTokens += SciToken.RightParen
                unclosed--
            }

            val exprText = evalTokens.joinToString(" ") { tokenLabel(it) } + " ="
            val result = evaluateSciTokens(evalTokens)
                ?: return fail("Invalid input")

            val formatted = formatNumber(result, state.isScientificNotation)
            currentValue = result
            isEnteringNumber = false
            justEvaluated = true
            sciTokens.clear()
            sciPendingUnaryLabel = null
            recordHistory(exprText, formatted, result)
            state = state.copy(
                displayText = formatted,
                expressionText = exprText,
                openParenCount = 0
            )
            return state
        }
    }

    // Memory register operations
    fun memoryClear(): CalculatorState {
        state = state.copy(memoryValue = 0.0, hasMemory = false)
        return state
    }

    fun memoryRecall(): CalculatorState {
        if (!state.hasMemory) return state
        currentValue = state.memoryValue
        isEnteringNumber = false
        justEvaluated = false
        state = state.copy(displayText = formatNumber(currentValue, state.isScientificNotation))
        return state
    }

    fun memoryStore(): CalculatorState {
        if (state.errorText != null) return state
        isEnteringNumber = false
        state = state.copy(memoryValue = currentValue, hasMemory = true)
        return state
    }

    fun memoryAdd(): CalculatorState {
        if (state.errorText != null) return state
        isEnteringNumber = false
        state = state.copy(memoryValue = state.memoryValue + currentValue, hasMemory = true)
        return state
    }

    fun memorySubtract(): CalculatorState {
        if (state.errorText != null) return state
        isEnteringNumber = false
        state = state.copy(memoryValue = state.memoryValue - currentValue, hasMemory = true)
        return state
    }

    fun recallHistory(entry: CalculationHistoryEntry): CalculatorState {
        currentValue = entry.value
        isEnteringNumber = false
        justEvaluated = true
        resetExpressionBuffers()
        state = state.copy(
            displayText = entry.result,
            expressionText = entry.expression,
            errorText = null,
            openParenCount = 0
        )
        return state
    }

    fun clearHistory(): CalculatorState {
        state = state.copy(history = emptyList())
        return state
    }

    private fun recordHistory(expr: String, resultText: String, value: Double) {
        val entry = CalculationHistoryEntry(
            id = historySeq++,
            expression = expr,
            result = resultText,
            value = value
        )
        state = state.copy(history = (listOf(entry) + state.history).take(50))
    }

    private fun fail(message: String): CalculatorState {
        isEnteringNumber = false
        justEvaluated = false
        resetExpressionBuffers()
        state = state.copy(
            displayText = message,
            errorText = message,
            openParenCount = 0
        )
        return state
    }

    private fun toRadians(value: Double): Double = when (state.angleUnit) {
        AngleUnit.DEG -> Math.toRadians(value)
        AngleUnit.RAD -> value
        AngleUnit.GRAD -> value * PI / 200.0
    }

    private fun fromRadians(rad: Double): Double = when (state.angleUnit) {
        AngleUnit.DEG -> Math.toDegrees(rad)
        AngleUnit.RAD -> rad
        AngleUnit.GRAD -> rad * 200.0 / PI
    }

    private fun computeBinary(left: Double, right: Double, op: BinaryOp): Double? {
        val res = when (op) {
            BinaryOp.ADD -> left + right
            BinaryOp.SUB -> left - right
            BinaryOp.MUL -> left * right
            BinaryOp.DIV -> if (right == 0.0) return null else left / right
            BinaryOp.MOD -> if (right == 0.0) return null else left % right
            BinaryOp.POW -> left.pow(right)
            BinaryOp.YROOT -> {
                if (right == 0.0) return null
                if (left < 0.0 && right % 2.0 == 0.0) return null
                if (left < 0.0) -((-left).pow(1.0 / right)) else left.pow(1.0 / right)
            }
        }
        return if (res.isNaN() || res.isInfinite()) null else res
    }

    private fun evaluateSciTokens(tokens: List<SciToken>): Double? {
        val output = mutableListOf<SciToken>()
        val ops = ArrayDeque<SciToken>()

        for (token in tokens) {
            when (token) {
                is SciToken.Num -> output += token
                is SciToken.LeftParen -> ops.addLast(token)
                is SciToken.RightParen -> {
                    while (ops.isNotEmpty() && ops.last() !is SciToken.LeftParen) {
                        output += ops.removeLast()
                    }
                    if (ops.isEmpty()) return null
                    ops.removeLast()
                }
                is SciToken.Op -> {
                    while (ops.isNotEmpty()) {
                        val top = ops.last() as? SciToken.Op ?: break
                        val shouldPop = if (token.op.rightAssociative) {
                            top.op.precedence > token.op.precedence
                        } else {
                            top.op.precedence >= token.op.precedence
                        }
                        if (!shouldPop) break
                        output += ops.removeLast()
                    }
                    ops.addLast(token)
                }
            }
        }
        while (ops.isNotEmpty()) {
            val top = ops.removeLast()
            if (top is SciToken.LeftParen) return null
            output += top
        }

        val evalStack = ArrayDeque<Double>()
        for (token in output) {
            when (token) {
                is SciToken.Num -> evalStack.addLast(token.value)
                is SciToken.Op -> {
                    if (evalStack.size < 2) return null
                    val right = evalStack.removeLast()
                    val left = evalStack.removeLast()
                    val res = computeBinary(left, right, token.op) ?: return null
                    evalStack.addLast(res)
                }
                else -> return null
            }
        }
        return if (evalStack.size == 1) evalStack.last() else null
    }

    private fun countOpenParens(): Int = countOpenParensIn(sciTokens)

    private fun countOpenParensIn(tokens: List<SciToken>): Int {
        var count = 0
        tokens.forEach {
            when (it) {
                SciToken.LeftParen -> count++
                SciToken.RightParen -> if (count > 0) count--
                else -> Unit
            }
        }
        return count
    }

    private fun tokenLabel(token: SciToken): String = when (token) {
        is SciToken.Num -> token.display
        is SciToken.Op -> token.op.symbol
        SciToken.LeftParen -> "("
        SciToken.RightParen -> ")"
    }

    private fun buildSciExpressionPreview(includePendingValue: Boolean): String {
        val base = sciTokens.joinToString(" ") { tokenLabel(it) }
        if (!includePendingValue) return base
        val extra = sciPendingUnaryLabel ?: return base
        return if (base.isEmpty()) extra else "$base $extra"
    }

    private fun formatForExpr(value: Double): String = formatNumber(value, forceScientific = false)

    private fun formatNumber(value: Double, forceScientific: Boolean): String {
        if (value.isNaN() || value.isInfinite()) return "Overflow"
        val normalized = if (value == -0.0) 0.0 else value
        val absVal = abs(normalized)

        if (forceScientific || (absVal != 0.0 && (absVal >= 1e12 || absVal < 1e-8))) {
            val sciSymbols = DecimalFormatSymbols(Locale.US)
            val sciFmt = DecimalFormat("0.########E0", sciSymbols)
            return sciFmt.format(normalized).replace("E", "e+")
                .replace("e+-", "e-")
        }

        val bd = BigDecimal.valueOf(normalized)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val plain = bd.toPlainString()
        return if (plain == "-0") "0" else plain
    }
}
