package io.github.flassuu.talex.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState
import io.github.flassuu.talex.R
import io.github.flassuu.talex.domain.money.AmountCalculator
import io.github.flassuu.talex.domain.money.Calculation
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.motion.TalexMotion
import io.github.flassuu.talex.ui.motion.rememberReducedMotion
import io.github.flassuu.talex.ui.motion.tactilePressable
import io.github.flassuu.talex.ui.theme.frostedGlass
import java.math.BigDecimal
import kotlinx.coroutines.launch

/** A plain number: optionally signed, with a decimal separator. */
private val PLAIN_NUMBER = Regex("-?\\d+([.,]\\d*)?")

private const val ROWS = 5f
private const val FLING_VELOCITY_DP = 250f

/** A read-only amount field that opens the shared calculator on tap. */
@Composable
fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    val controller = LocalCalculatorController.current
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            enabled = enabled,
            label = { Text(label) },
            isError = isError,
            modifier = Modifier.fillMaxWidth(),
        )
        if (enabled && controller != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { controller.open(value, onValueChange) },
            )
        }
    }
}

data class CalculatorRequest(
    val initial: String,
    val onResult: (String) -> Unit,
)

/**
 * Hosts the one calculator for the whole shell. The calculator is an overlay
 * above the navigation shell, so it can share the dock's add button as it opens.
 */
class CalculatorController {
    var request by mutableStateOf<CalculatorRequest?>(null)
        private set
    var visible by mutableStateOf(false)
        private set

    val isOpen: Boolean get() = request != null

    fun open(initial: String, onResult: (String) -> Unit) {
        if (request != null) return
        request = CalculatorRequest(initial, onResult)
        visible = true
    }

    fun close() {
        visible = false
    }

    fun finishClose() {
        request = null
        visible = false
    }

    fun submit(value: String) {
        val current = request
        request = null
        visible = false
        current?.onResult?.invoke(value)
    }
}

val LocalCalculatorController = staticCompositionLocalOf<CalculatorController?> { null }

private val PANEL_TOP_BAR = 64.dp
private val PANEL_HORIZONTAL = 16.dp
private val PANEL_CORNER = 24.dp
private val COMPACT_KEY = 52.dp
private val KEY_GAP = 8.dp
private val HEADER_HEIGHT = 104.dp
private val HANDLE_AREA = 44.dp
private val MAX_EXPANDED_KEY = 88.dp

/**
 * The calculator panel. It hangs from under the form's top bar, keeps the
 * toolbar's width, padding and bottom-corner language, and is driven by one
 * height value so opening, the compact/expanded switch and dismissal never
 * fight over position.
 */
@Composable
fun CalculatorOverlay(
    controller: CalculatorController,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val request = controller.request ?: return
    val initialExpression = remember(request) {
        request.initial.filter { it.isDigit() || it in ".,+-*/()%" }
    }
    var expression by remember(request) { mutableStateOf(initialExpression) }
    var caret by remember(request) { mutableStateOf(initialExpression.length) }
    var failed by remember(request) { mutableStateOf(false) }
    val haptics = LocalTalexHaptics.current
    val shake = remember { Animatable(0f) }
    val reduced = rememberReducedMotion()

    LaunchedEffect(failed) {
        if (failed) {
            shake.snapTo(0f)
            shake.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 240
                    0f at 0
                    -1f at 40
                    1f at 80
                    -0.6f at 120
                    0.6f at 160
                    0f at 240
                },
            )
        }
    }

    val calculation = AmountCalculator.analyze(expression)
    val result = (calculation as? Calculation.Value)?.value
    val isComplete = expression.isBlank() || (result != null && PLAIN_NUMBER.matches(expression))

    fun press(block: () -> Unit) {
        failed = false
        haptics?.perform(Feel.Tap)
        block()
    }

    fun insert(token: String) = press {
        val left = expression.substring(0, caret)
        val right = expression.substring(caret)
        val newLeft = appendToken(left, token)
        expression = newLeft + right
        caret = newLeft.length
    }

    fun backspace() = press {
        if (caret > 0) {
            expression = expression.removeRange(caret - 1, caret)
            caret--
        }
    }

    fun toggleParentheses() = press {
        val open = expression.count { it == '(' }
        val close = expression.count { it == ')' }
        insert(if (open > close) ")" else "(")
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val panelShape = RoundedCornerShape(topStart = PANEL_CORNER, topEnd = PANEL_CORNER)

    BoxWithConstraints(modifier = modifier.fillMaxSize().zIndex(10f)) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val chrome = HANDLE_AREA + HEADER_HEIGHT + navBottom + KEY_GAP * 5
        val chromePx = with(density) { chrome.toPx() }
        val buttonWidth = ((maxWidth - PANEL_HORIZONTAL * 2 - KEY_GAP * 3) / 4)
            .coerceIn(COMPACT_KEY, MAX_EXPANDED_KEY)
        val compactPx = with(density) { (chrome + COMPACT_KEY * 5).toPx() }
        val expandedPx = with(density) {
            minOf(
                (chrome + buttonWidth * 5).toPx(),
                maxHeight.toPx() * 0.8f,
            )
        }.coerceAtLeast(compactPx)
        val maxKeyPx = with(density) { MAX_EXPANDED_KEY.toPx() }

        val height = remember { Animatable(0f) }

        fun animateHeightTo(target: Float, velocity: Float) {
            scope.launch {
                height.animateTo(
                    targetValue = target,
                    animationSpec = if (reduced) {
                        tween(durationMillis = 120)
                    } else {
                        spring(dampingRatio = 0.72f, stiffness = 380f)
                    },
                    initialVelocity = velocity,
                )
            }
        }

        fun dismiss(velocity: Float = 0f) {
            if (!controller.visible) return
            controller.close()
            scope.launch {
                height.animateTo(
                    targetValue = 0f,
                    animationSpec = if (reduced) {
                        tween(durationMillis = 120)
                    } else {
                        spring(dampingRatio = 0.78f, stiffness = 220f)
                    },
                    initialVelocity = velocity,
                )
                controller.finishClose()
            }
        }

        fun commit(value: String) {
            controller.close()
            scope.launch {
                height.animateTo(
                    targetValue = 0f,
                    animationSpec = if (reduced) tween(120) else spring(dampingRatio = 0.72f, stiffness = 380f),
                )
                controller.submit(value)
            }
        }

        fun confirmOrEvaluate() {
            failed = false
            if (isComplete) {
                val value = if (expression.isBlank()) BigDecimal.ZERO else result
                value?.let {
                    haptics?.perform(Feel.Confirm)
                    commit(it.stripTrailingZeros().toPlainString())
                }
            } else {
                val value = when (calculation) {
                    is Calculation.Value -> calculation.value
                    Calculation.Error -> null
                    Calculation.Incomplete -> committableValue(expression)
                }
                if (value != null) {
                    expression = value.stripTrailingZeros().toPlainString()
                    caret = expression.length
                } else {
                    failed = true
                    haptics?.perform(Feel.Reject)
                }
            }
        }

        LaunchedEffect(compactPx) {
            height.snapTo(0f)
            height.animateTo(compactPx, TalexMotion.SpatialDefault)
        }

        BackHandler { dismiss() }

        val progress = (height.value / compactPx).coerceIn(0f, 1f)
        val keyHeightPx = ((height.value - chromePx) / 5f).coerceIn(0f, maxKeyPx)
        val keyHeight = with(density) { keyHeightPx.toDp() }
        val displayFont = MaterialTheme.typography.displaySmall.fontSize * (1f + 0.18f * progress)

        val dragState = rememberDraggableState { delta ->
            scope.launch {
                // Drag up grows the sheet, drag down collapses it.
                val next = height.value - delta
                val bounded = if (next > expandedPx) {
                    expandedPx + (next - expandedPx) * 0.2f
                } else {
                    next
                }
                height.snapTo(bounded.coerceAtLeast(0f))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f * progress))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { dismiss() },
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(with(density) { height.value.toDp() })
                .frostedGlass(
                    hazeState = hazeState,
                    shape = panelShape,
                    tint = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                ),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(bottom = navBottom)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HANDLE_AREA)
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            onDragStarted = { haptics?.perform(Feel.Press) },
                            onDragStopped = { velocity ->
                                val fling = with(density) { FLING_VELOCITY_DP.dp.toPx() }
                                when {
                                    velocity < -fling -> {
                                        haptics?.perform(Feel.Rise)
                                        animateHeightTo(expandedPx, velocity)
                                    }

                                    velocity > fling -> {
                                        if (height.value <= compactPx * 1.1f) {
                                            haptics?.perform(Feel.Fall)
                                            dismiss(velocity)
                                        } else {
                                            haptics?.perform(Feel.Fall)
                                            animateHeightTo(compactPx, velocity)
                                        }
                                    }

                                    height.value < compactPx * 0.45f -> {
                                        haptics?.perform(Feel.Fall)
                                        dismiss(velocity)
                                    }

                                    height.value < (compactPx + expandedPx) / 2f -> {
                                        haptics?.perform(Feel.Fall)
                                        animateHeightTo(compactPx, velocity)
                                    }

                                    else -> {
                                        haptics?.perform(Feel.Rise)
                                        animateHeightTo(expandedPx, velocity)
                                    }
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = progress > 0.6f,
                            transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
                            label = "handleGlyph",
                        ) { settled ->
                            if (settled) {
                                Box(
                                    modifier = Modifier
                                        .width(18.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onPrimary),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HEADER_HEIGHT)
                        .padding(horizontal = PANEL_HORIZONTAL)
                        .offset(x = (shake.value * 12).dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.entry_amount_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(2.dp))
                    AnimatedContent(
                        targetState = expression,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(90)) },
                        label = "expression",
                    ) { text ->
                        ExpressionField(
                            expression = text,
                            caret = caret.coerceIn(0, text.length),
                            fontSize = displayFont,
                            onTap = {
                                caret = it
                                haptics?.perform(Feel.Tick)
                            },
                        )
                    }
                    AnimatedContent(
                        targetState = when {
                            failed -> stringResource(R.string.calculator_error)
                            !isComplete && result != null -> "= " + formatResult(result)
                            else -> " "
                        },
                        transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(80)) },
                        label = "result",
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (failed) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    CalcRow(KEY_GAP) {
                        CalcKey("AC", buttonWidth, keyHeight, accent = true) {
                            press { expression = ""; caret = 0 }
                        }
                        CalcKey("( )", buttonWidth, keyHeight) { toggleParentheses() }
                        CalcKey("%", buttonWidth, keyHeight) { insert("%") }
                        CalcKey("÷", buttonWidth, keyHeight) { insert("/") }
                    }
                    CalcRow(KEY_GAP) {
                        CalcKey("7", buttonWidth, keyHeight) { insert("7") }
                        CalcKey("8", buttonWidth, keyHeight) { insert("8") }
                        CalcKey("9", buttonWidth, keyHeight) { insert("9") }
                        CalcKey("×", buttonWidth, keyHeight) { insert("*") }
                    }
                    CalcRow(KEY_GAP) {
                        CalcKey("4", buttonWidth, keyHeight) { insert("4") }
                        CalcKey("5", buttonWidth, keyHeight) { insert("5") }
                        CalcKey("6", buttonWidth, keyHeight) { insert("6") }
                        CalcKey("−", buttonWidth, keyHeight) { insert("-") }
                    }
                    CalcRow(KEY_GAP) {
                        CalcKey("1", buttonWidth, keyHeight) { insert("1") }
                        CalcKey("2", buttonWidth, keyHeight) { insert("2") }
                        CalcKey("3", buttonWidth, keyHeight) { insert("3") }
                        CalcKey("+", buttonWidth, keyHeight) { insert("+") }
                    }
                    CalcRow(KEY_GAP) {
                        CalcKey(",", buttonWidth, keyHeight) { insert(",") }
                        CalcKey("0", buttonWidth, keyHeight) { insert("0") }
                        CalcKey("⌫", buttonWidth, keyHeight) { backspace() }
                        ConfirmKey(isComplete, buttonWidth, keyHeight) { confirmOrEvaluate() }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressionField(
    expression: String,
    caret: Int,
    fontSize: TextUnit,
    onTap: (Int) -> Unit,
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val transition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cursorAlpha",
    )
    val cursorColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(expression) {
                detectTapGestures { offset ->
                    val result = layoutResult ?: return@detectTapGestures
                    val textLeft = (size.width - result.size.width).coerceAtLeast(0)
                    val position = Offset(offset.x - textLeft, offset.y)
                    onTap(result.getOffsetForPosition(position).coerceIn(0, expression.length))
                }
            }
            .drawBehind {
                val result = layoutResult ?: return@drawBehind
                val rect = result.getCursorRect(caret)
                val textLeft = (size.width - result.size.width).coerceAtLeast(0f)
                val textTop = (size.height - result.size.height) / 2f
                drawLine(
                    color = cursorColor,
                    start = Offset(textLeft + rect.left, textTop + rect.top),
                    end = Offset(textLeft + rect.left, textTop + rect.bottom),
                    strokeWidth = 2.dp.toPx(),
                    alpha = cursorAlpha,
                )
            },
        contentAlignment = Alignment.CenterEnd,
    ) {
        Text(
            text = if (expression.isEmpty()) "0" else displayExpression(expression),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = fontSize),
            color = if (expression.isEmpty()) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            minLines = 1,
            textAlign = TextAlign.End,
            onTextLayout = { layoutResult = it },
        )
    }
}

@Composable
private fun CalcRow(gap: Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = gap / 2),
        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
        content = content,
    )
}

@Composable
private fun RowScope.ConfirmKey(
    isComplete: Boolean,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val fontSize = with(density) { (height * 0.38f).toSp() }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(primary)
            .tactilePressable(pressedScale = 0.92f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = isComplete,
            transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(80)) },
            label = "confirm",
        ) { complete ->
            if (complete) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = onPrimary,
                )
            } else {
                Text(text = "=", fontSize = fontSize, color = onPrimary)
            }
        }
    }
}

@Composable
private fun RowScope.CalcKey(
    label: String,
    width: Dp,
    height: Dp,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val fontSize = with(density) { (height * 0.38f).toSp() }
    val background = if (accent) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val foreground = if (accent) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(CircleShape)
            .background(background)
            .tactilePressable(pressedScale = 0.92f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, fontSize = fontSize, color = foreground)
    }
}

private fun formatResult(value: BigDecimal): String =
    value.stripTrailingZeros().toPlainString().replace('.', ',')

/** What "=" collapses to for an incomplete expression: 0 when empty, else the last valid prefix. */
private fun committableValue(expression: String): BigDecimal? {
    if (expression.isBlank()) return BigDecimal.ZERO
    var candidate = expression
    while (candidate.isNotEmpty()) {
        candidate = candidate.dropLast(1)
        val balanced = candidate + ")".repeat(
            (candidate.count { it == '(' } - candidate.count { it == ')' }).coerceAtLeast(0),
        )
        AmountCalculator.evaluate(balanced)?.let { return it }
    }
    return null
}

/** Keeps the expression valid enough to stay readable while typing. */
private fun appendToken(expression: String, token: String): String {
    if (token.isEmpty()) return expression
    val last = expression.lastOrNull()
    return when {
        token == "." || token == "," -> {
            val currentNumber = expression.takeLastWhile { it.isDigit() || it == '.' || it == ',' }
            when {
                currentNumber.contains('.') || currentNumber.contains(',') -> expression
                last == null || last in "+-*/(" -> expression + "0" + token
                else -> expression + token
            }
        }

        token[0].isDigit() -> expression + token

        token in setOf("+", "-", "*", "/") -> when {
            expression.isEmpty() -> if (token == "-") "-" else expression
            last in setOf('+', '-', '*', '/', '(') ->
                if (token == "-" && (last == '*' || last == '/')) expression + token
                else expression.dropLast(1) + token
            else -> expression + token
        }

        token == "%" -> if (last != null && (last.isDigit() || last == ')')) {
            expression + token
        } else {
            expression
        }

        token == "(" -> expression + token

        token == ")" -> if (expression.count { it == '(' } > expression.count { it == ')' }) {
            expression + token
        } else {
            expression
        }

        else -> expression + token
    }
}

private fun displayExpression(expression: String): String =
    expression.replace('*', '×').replace('/', '÷')
