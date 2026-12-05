package com.hyperdroid.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyperdroid.launcher.calculator.BinaryOp
import com.hyperdroid.launcher.calculator.CalculationHistoryEntry
import com.hyperdroid.launcher.calculator.CalculatorMode
import com.hyperdroid.launcher.calculator.CalculatorState
import com.hyperdroid.launcher.ui.theme.Win11Colors

private enum class CalcKeyStyle {
    DIGIT,      // #323743 (primary numeric keys)
    FUNCTION,   // #262B36 (operator & scientific function keys)
    ACCENT,     // #60CDFF (equals key)
    ACTIVE_TOGGLE
}

@Composable
fun Win11CalculatorApp(
    state: CalculatorState,
    isWindowFocused: Boolean,
    onSetMode: (CalculatorMode) -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onClearEntry: () -> Unit,
    onClearAll: () -> Unit,
    onToggleSign: () -> Unit,
    onPercent: () -> Unit,
    onUnary: (String) -> Unit,
    onBinary: (BinaryOp) -> Unit,
    onEvaluate: () -> Unit,
    onConstant: (String) -> Unit,
    onLeftParen: () -> Unit,
    onRightParen: () -> Unit,
    onCycleAngleUnit: () -> Unit,
    onToggleSecond: () -> Unit,
    onToggleScientificNotation: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryStore: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    onRecallHistory: (CalculationHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showModeMenu by remember { mutableStateOf(false) }
    var showHistoryPanel by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isWindowFocused) {
        if (isWindowFocused) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF1C2029))
            .focusRequester(focusRequester)
            .focusTarget()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val shift = event.isShiftPressed
                when (event.key) {
                    Key.Zero, Key.NumPad0 -> { onDigit('0'); true }
                    Key.One, Key.NumPad1 -> { onDigit('1'); true }
                    Key.Two, Key.NumPad2 -> { onDigit('2'); true }
                    Key.Three, Key.NumPad3 -> { onDigit('3'); true }
                    Key.Four, Key.NumPad4 -> { onDigit('4'); true }
                    Key.Five, Key.NumPad5 -> {
                        if (shift) onPercent() else onDigit('5')
                        true
                    }
                    Key.Six, Key.NumPad6 -> {
                        if (shift && state.mode == CalculatorMode.SCIENTIFIC) {
                            onBinary(BinaryOp.POW)
                        } else {
                            onDigit('6')
                        }
                        true
                    }
                    Key.Seven, Key.NumPad7 -> { onDigit('7'); true }
                    Key.Eight, Key.NumPad8 -> {
                        if (shift) onBinary(BinaryOp.MUL) else onDigit('8')
                        true
                    }
                    Key.Nine, Key.NumPad9 -> {
                        if (shift && state.mode == CalculatorMode.SCIENTIFIC) {
                            onLeftParen()
                        } else {
                            onDigit('9')
                        }
                        true
                    }
                    Key.NumPadAdd -> { onBinary(BinaryOp.ADD); true }
                    Key.Equals -> {
                        if (shift) onBinary(BinaryOp.ADD) else onEvaluate()
                        true
                    }
                    Key.Minus, Key.NumPadSubtract -> { onBinary(BinaryOp.SUB); true }
                    Key.NumPadMultiply -> { onBinary(BinaryOp.MUL); true }
                    Key.Slash, Key.NumPadDivide -> { onBinary(BinaryOp.DIV); true }
                    Key.Period, Key.NumPadDot -> { onDecimal(); true }
                    Key.Enter, Key.NumPadEnter -> { onEvaluate(); true }
                    Key.Backspace -> { onBackspace(); true }
                    Key.Escape -> { onClearAll(); true }
                    Key.Delete -> { onClearEntry(); true }
                    else -> false
                }
            }
    ) {
        val wideSideBySideHistory = maxWidth >= 590.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Main Calculator Pane
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                // Calculator Mode Bar (≡ Standard / Scientific + History icon)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { showModeMenu = !showModeMenu },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Calculator mode",
                                tint = Win11Colors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = state.mode.title,
                            color = Win11Colors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (!wideSideBySideHistory) {
                        IconButton(
                            onClick = { showHistoryPanel = !showHistoryPanel },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "History",
                                tint = if (showHistoryPanel) Win11Colors.AccentBlue else Win11Colors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Expression & Main Result Display
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (state.mode == CalculatorMode.STANDARD) 96.dp else 82.dp)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = state.expressionText,
                        color = Win11Colors.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val displayFontSize = when {
                        state.errorText != null -> 22.sp
                        state.displayText.length > 14 -> 26.sp
                        state.displayText.length > 10 -> 34.sp
                        else -> 42.sp
                    }
                    Text(
                        text = state.displayText,
                        color = Win11Colors.TextPrimary,
                        fontSize = displayFontSize,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }

                // Scientific Angle/F-E Bar (Scientific mode only)
                if (state.mode == CalculatorMode.SCIENTIFIC) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        CalcMiniTextButton(
                            label = state.angleUnit.label,
                            active = false,
                            onClick = onCycleAngleUnit
                        )
                        CalcMiniTextButton(
                            label = "F-E",
                            active = state.isScientificNotation,
                            onClick = onToggleScientificNotation
                        )
                    }
                }

                // Memory Register Row (MC, MR, M+, M-, MS)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .padding(horizontal = 2.dp)
                ) {
                    CalcMemoryButton("MC", enabled = state.hasMemory, onClick = onMemoryClear, modifier = Modifier.weight(1f))
                    CalcMemoryButton("MR", enabled = state.hasMemory, onClick = onMemoryRecall, modifier = Modifier.weight(1f))
                    CalcMemoryButton("M+", enabled = state.errorText == null, onClick = onMemoryAdd, modifier = Modifier.weight(1f))
                    CalcMemoryButton("M-", enabled = state.errorText == null, onClick = onMemorySubtract, modifier = Modifier.weight(1f))
                    CalcMemoryButton("MS", enabled = state.errorText == null, onClick = onMemoryStore, modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Keypad Grid
                if (state.mode == CalculatorMode.STANDARD) {
                    StandardKeypad(
                        onDigit = onDigit,
                        onDecimal = onDecimal,
                        onBackspace = onBackspace,
                        onClearEntry = onClearEntry,
                        onClearAll = onClearAll,
                        onToggleSign = onToggleSign,
                        onPercent = onPercent,
                        onUnary = onUnary,
                        onBinary = onBinary,
                        onEvaluate = onEvaluate,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    ScientificKeypad(
                        isSecond = state.isSecondFunction,
                        openParenCount = state.openParenCount,
                        onToggleSecond = onToggleSecond,
                        onDigit = onDigit,
                        onDecimal = onDecimal,
                        onBackspace = onBackspace,
                        onClearAll = onClearAll,
                        onToggleSign = onToggleSign,
                        onUnary = onUnary,
                        onBinary = onBinary,
                        onEvaluate = onEvaluate,
                        onConstant = onConstant,
                        onLeftParen = onLeftParen,
                        onRightParen = onRightParen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Wide side-by-side History Panel (when Calculator window is resized wide)
            if (wideSideBySideHistory) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = Win11Colors.DividerSubtle,
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                )
                CalculatorHistoryPanel(
                    history = state.history,
                    onRecall = onRecallHistory,
                    onClearHistory = onClearHistory,
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight()
                )
            }
        }

        // Slide-over History Drawer (compact window width)
        if (!wideSideBySideHistory) {
            AnimatedVisibility(
                visible = showHistoryPanel,
                enter = fadeIn(tween(150)) + slideInHorizontally(tween(170)) { it },
                exit = fadeOut(tween(120)) + slideOutHorizontally(tween(140)) { it },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxWidth()
                    .fillMaxHeight(0.72f)
            ) {
                CalculatorHistoryPanel(
                    history = state.history,
                    onRecall = {
                        onRecallHistory(it)
                        showHistoryPanel = false
                    },
                    onClearHistory = onClearHistory,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xF5202530))
                        .border(1.dp, Win11Colors.DividerSubtle)
                )
            }
        }

        // Navigation Mode Dropdown (Standard / Scientific)
        AnimatedVisibility(
            visible = showModeMenu,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(100)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 10.dp, top = 42.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(188.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF262B38))
                    .border(1.dp, Win11Colors.FlyoutBorder, RoundedCornerShape(8.dp))
                    .padding(4.dp)
            ) {
                Text(
                    text = "Calculator",
                    color = Win11Colors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                ModeMenuRow(
                    icon = Icons.Rounded.Calculate,
                    label = "Standard",
                    selected = state.mode == CalculatorMode.STANDARD,
                    onClick = {
                        onSetMode(CalculatorMode.STANDARD)
                        showModeMenu = false
                    }
                )
                ModeMenuRow(
                    icon = Icons.Rounded.Science,
                    label = "Scientific",
                    selected = state.mode == CalculatorMode.SCIENTIFIC,
                    onClick = {
                        onSetMode(CalculatorMode.SCIENTIFIC)
                        showModeMenu = false
                    }
                )
            }
        }
    }
}

@Composable
private fun StandardKeypad(
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onClearEntry: () -> Unit,
    onClearAll: () -> Unit,
    onToggleSign: () -> Unit,
    onPercent: () -> Unit,
    onUnary: (String) -> Unit,
    onBinary: (BinaryOp) -> Unit,
    onEvaluate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey("%", CalcKeyStyle.FUNCTION, { onPercent() }, Modifier.weight(1f))
            CalcKey("CE", CalcKeyStyle.FUNCTION, { onClearEntry() }, Modifier.weight(1f))
            CalcKey("C", CalcKeyStyle.FUNCTION, { onClearAll() }, Modifier.weight(1f))
            CalcIconKey(Icons.AutoMirrored.Rounded.Backspace, "Backspace", CalcKeyStyle.FUNCTION, onBackspace, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey("1/x", CalcKeyStyle.FUNCTION, { onUnary("1/x") }, Modifier.weight(1f))
            CalcKey("x²", CalcKeyStyle.FUNCTION, { onUnary("x²") }, Modifier.weight(1f))
            CalcKey("²√x", CalcKeyStyle.FUNCTION, { onUnary("√") }, Modifier.weight(1f))
            CalcKey("÷", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.DIV) }, Modifier.weight(1f), fontSize = 19)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey("7", CalcKeyStyle.DIGIT, { onDigit('7') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("8", CalcKeyStyle.DIGIT, { onDigit('8') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("9", CalcKeyStyle.DIGIT, { onDigit('9') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("×", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.MUL) }, Modifier.weight(1f), fontSize = 18)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey("4", CalcKeyStyle.DIGIT, { onDigit('4') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("5", CalcKeyStyle.DIGIT, { onDigit('5') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("6", CalcKeyStyle.DIGIT, { onDigit('6') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("−", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.SUB) }, Modifier.weight(1f), fontSize = 19)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey("1", CalcKeyStyle.DIGIT, { onDigit('1') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("2", CalcKeyStyle.DIGIT, { onDigit('2') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("3", CalcKeyStyle.DIGIT, { onDigit('3') }, Modifier.weight(1f), fontSize = 18)
            CalcKey("+", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.ADD) }, Modifier.weight(1f), fontSize = 19)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey("+/-", CalcKeyStyle.DIGIT, { onToggleSign() }, Modifier.weight(1f), fontSize = 15)
            CalcKey("0", CalcKeyStyle.DIGIT, { onDigit('0') }, Modifier.weight(1f), fontSize = 18)
            CalcKey(".", CalcKeyStyle.DIGIT, { onDecimal() }, Modifier.weight(1f), fontSize = 19)
            CalcKey("=", CalcKeyStyle.ACCENT, { onEvaluate() }, Modifier.weight(1f), fontSize = 20)
        }
    }
}

@Composable
private fun ScientificKeypad(
    isSecond: Boolean,
    openParenCount: Int,
    onToggleSecond: () -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onToggleSign: () -> Unit,
    onUnary: (String) -> Unit,
    onBinary: (BinaryOp) -> Unit,
    onEvaluate: () -> Unit,
    onConstant: (String) -> Unit,
    onLeftParen: () -> Unit,
    onRightParen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Row 1: 2nd, π, e, C, ⌫
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(
                "2ⁿᵈ",
                if (isSecond) CalcKeyStyle.ACTIVE_TOGGLE else CalcKeyStyle.FUNCTION,
                onToggleSecond,
                Modifier.weight(1f),
                fontSize = 12
            )
            CalcKey("π", CalcKeyStyle.FUNCTION, { onConstant("π") }, Modifier.weight(1f), fontSize = 14)
            CalcKey("e", CalcKeyStyle.FUNCTION, { onConstant("e") }, Modifier.weight(1f), fontSize = 14)
            CalcKey("C", CalcKeyStyle.FUNCTION, onClearAll, Modifier.weight(1f), fontSize = 13)
            CalcIconKey(Icons.AutoMirrored.Rounded.Backspace, "Backspace", CalcKeyStyle.FUNCTION, onBackspace, Modifier.weight(1f))
        }
        // Row 2: x²/x³, 1/x, |x|, sin/sin⁻¹, cos/cos⁻¹
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(if (isSecond) "x³" else "x²", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "x³" else "x²") }, Modifier.weight(1f), fontSize = 13)
            CalcKey("1/x", CalcKeyStyle.FUNCTION, { onUnary("1/x") }, Modifier.weight(1f), fontSize = 13)
            CalcKey("|x|", CalcKeyStyle.FUNCTION, { onUnary("|x|") }, Modifier.weight(1f), fontSize = 13)
            CalcKey(if (isSecond) "sin⁻¹" else "sin", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "sin⁻¹" else "sin") }, Modifier.weight(1f), fontSize = 12)
            CalcKey(if (isSecond) "cos⁻¹" else "cos", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "cos⁻¹" else "cos") }, Modifier.weight(1f), fontSize = 12)
        }
        // Row 3: ²√x/³√x, (, ), n!, ÷
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(if (isSecond) "³√x" else "²√x", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "∛" else "√") }, Modifier.weight(1f), fontSize = 13)
            CalcKey(if (openParenCount > 0) "( $openParenCount" else "(", CalcKeyStyle.FUNCTION, onLeftParen, Modifier.weight(1f), fontSize = 14)
            CalcKey(")", CalcKeyStyle.FUNCTION, onRightParen, Modifier.weight(1f), fontSize = 14)
            CalcKey("n!", CalcKeyStyle.FUNCTION, { onUnary("n!") }, Modifier.weight(1f), fontSize = 13)
            CalcKey("÷", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.DIV) }, Modifier.weight(1f), fontSize = 18)
        }
        // Row 4: xʸ/ʸ√x, 7, 8, 9, ×
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(
                if (isSecond) "ʸ√x" else "xʸ",
                CalcKeyStyle.FUNCTION,
                { onBinary(if (isSecond) BinaryOp.YROOT else BinaryOp.POW) },
                Modifier.weight(1f),
                fontSize = 13
            )
            CalcKey("7", CalcKeyStyle.DIGIT, { onDigit('7') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("8", CalcKeyStyle.DIGIT, { onDigit('8') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("9", CalcKeyStyle.DIGIT, { onDigit('9') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("×", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.MUL) }, Modifier.weight(1f), fontSize = 17)
        }
        // Row 5: 10ˣ/2ˣ, 4, 5, 6, −
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(if (isSecond) "2ˣ" else "10ˣ", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "2ˣ" else "10ˣ") }, Modifier.weight(1f), fontSize = 13)
            CalcKey("4", CalcKeyStyle.DIGIT, { onDigit('4') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("5", CalcKeyStyle.DIGIT, { onDigit('5') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("6", CalcKeyStyle.DIGIT, { onDigit('6') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("−", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.SUB) }, Modifier.weight(1f), fontSize = 18)
        }
        // Row 6: log/log₂, 1, 2, 3, +
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(if (isSecond) "log₂" else "log", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "log₂" else "log") }, Modifier.weight(1f), fontSize = 13)
            CalcKey("1", CalcKeyStyle.DIGIT, { onDigit('1') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("2", CalcKeyStyle.DIGIT, { onDigit('2') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("3", CalcKeyStyle.DIGIT, { onDigit('3') }, Modifier.weight(1f), fontSize = 17)
            CalcKey("+", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.ADD) }, Modifier.weight(1f), fontSize = 18)
        }
        // Row 7: ln/eˣ, +/-, 0, ., = (plus mod/tan shortcut in extra row? No, keep tan in row 7? Let's include tan/mod cleanly: swap ln/tan or 7 rows!)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
            CalcKey(if (isSecond) "eˣ" else "ln", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "eˣ" else "ln") }, Modifier.weight(1f), fontSize = 13)
            CalcKey(if (isSecond) "tan⁻¹" else "tan", CalcKeyStyle.FUNCTION, { onUnary(if (isSecond) "tan⁻¹" else "tan") }, Modifier.weight(1f), fontSize = 12)
            CalcKey("0", CalcKeyStyle.DIGIT, { onDigit('0') }, Modifier.weight(1f), fontSize = 17)
            CalcKey(".", CalcKeyStyle.DIGIT, onDecimal, Modifier.weight(1f), fontSize = 18)
            CalcKey("=", CalcKeyStyle.ACCENT, onEvaluate, Modifier.weight(1f), fontSize = 19)
        }
        // Row 8: mod, +/- compact bar
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.height(32.dp)) {
            CalcKey("mod", CalcKeyStyle.FUNCTION, { onBinary(BinaryOp.MOD) }, Modifier.weight(1f), fontSize = 12)
            CalcKey("+/-", CalcKeyStyle.FUNCTION, onToggleSign, Modifier.weight(1f), fontSize = 13)
        }
    }
}

@Composable
private fun CalculatorHistoryPanel(
    history: List<CalculationHistoryEntry>,
    onRecall: (CalculationHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "History",
                color = Win11Colors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (history.isNotEmpty()) {
                IconButton(onClick = onClearHistory, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear history",
                        tint = Win11Colors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (history.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "There's no history yet",
                    color = Win11Colors.TextMuted,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(history, key = { it.id }) { entry ->
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onRecall(entry) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = entry.expression,
                            color = Win11Colors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = entry.result,
                            color = Win11Colors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    style: CalcKeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: Int = 14
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()

    val baseBg = when (style) {
        CalcKeyStyle.DIGIT -> Color(0xFF333945)
        CalcKeyStyle.FUNCTION -> Color(0xFF272C36)
        CalcKeyStyle.ACCENT -> Win11Colors.AccentBlue
        CalcKeyStyle.ACTIVE_TOGGLE -> Win11Colors.AccentBlueDark
    }
    val bgColor = when {
        pressed -> baseBg.copy(alpha = 0.78f)
        hovered -> when (style) {
            CalcKeyStyle.ACCENT -> Color(0xFF4CC2FF)
            else -> Color(0xFF3D4452)
        }
        else -> baseBg
    }
    val textColor = when (style) {
        CalcKeyStyle.ACCENT -> Color(0xFF0A1424)
        else -> Win11Colors.TextPrimary
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(5.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = fontSize.sp,
            fontWeight = if (style == CalcKeyStyle.DIGIT || style == CalcKeyStyle.ACCENT) {
                FontWeight.SemiBold
            } else {
                FontWeight.Normal
            }
        )
    }
}

@Composable
private fun CalcIconKey(
    icon: ImageVector,
    description: String,
    style: CalcKeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor = if (hovered) Color(0xFF3D4452) else Color(0xFF272C36)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(5.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Win11Colors.TextPrimary,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun CalcMemoryButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (enabled) Win11Colors.TextPrimary else Win11Colors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CalcMiniTextButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) Win11Colors.ItemSelected else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = if (active) Win11Colors.AccentBlue else Win11Colors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ModeMenuRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Win11Colors.ItemHover else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Win11Colors.AccentBlue else Win11Colors.TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = Win11Colors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
