package io.github.flassuu.talex.ui.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.preferences.CalculatorKeypad
import io.github.flassuu.talex.data.preferences.CalculatorSettings
import io.github.flassuu.talex.data.preferences.CalculatorSize
import io.github.flassuu.talex.domain.money.AmountCalculator
import io.github.flassuu.talex.domain.money.Calculation
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.motion.RealTimeMotionDurationScale
import io.github.flassuu.talex.ui.motion.TalexMotion
import io.github.flassuu.talex.ui.motion.rememberReducedMotion
import io.github.flassuu.talex.ui.motion.tactilePressable
import io.github.flassuu.talex.ui.theme.frostedGlass
import java.math.BigDecimal
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    var quickOpen by mutableStateOf(0)
        private set

    /** Measured height of the visible calculator panel, used to lift dialogs. */
    var panelHeightPx by mutableStateOf(0)
        private set

    val isOpen: Boolean get() = request != null

    /** Asks the active entry form to open the calculator for its amount field. */
    fun requestQuickOpen() {
        quickOpen++
    }

    /** Marks the quick-open request handled so it does not replay on the next form. */
    fun consumeQuickOpen() {
        quickOpen = 0
    }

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
        panelHeightPx = 0
    }

    fun setPanelHeight(height: Int) {
        panelHeightPx = height
    }

    /** Applies the value at once; the overlay keeps rendering until [finishClose]. */
    fun submit(value: String) {
        val current = request ?: return
        current.onResult(value)
        visible = false
    }
}

val LocalCalculatorController = staticCompositionLocalOf<CalculatorController?> { null }

private val PANEL_TOP_BAR = 64.dp
private val PANEL_HORIZONTAL = 16.dp
private val PANEL_CORNER = 28.dp
private val COMPACT_KEY = 52.dp
private val KEY_GAP = 8.dp
private val KEY_ROW_GAP = 6.dp
// 8 dp shorter than the first sheet (plus tighter key rows) so both sizes sit
// cleanly below the transaction card.
private val HEADER_HEIGHT = 96.dp
private val HANDLE_AREA = 44.dp
private val MAX_EXPANDED_KEY = 88.dp
private val PANEL_BOTTOM = 12.dp
private val DOCK_HEIGHT = 64.dp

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
    settings: CalculatorSettings = CalculatorSettings(),
    translucentPanel: Boolean = false,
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
    val panelShape = RoundedCornerShape(PANEL_CORNER)

    BoxWithConstraints(modifier = modifier.fillMaxSize().zIndex(10f)) {
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val buttonWidth = ((maxWidth - PANEL_HORIZONTAL * 2 - KEY_GAP * 3) / 4)
            .coerceIn(COMPACT_KEY, MAX_EXPANDED_KEY)
        val compactKeyPx = with(density) { COMPACT_KEY.toPx() }
        val expandedKeyPx = with(density) { buttonWidth.toPx() }
        val dockPx = with(density) { DOCK_HEIGHT.toPx() }

        val keySize = remember(request) {
            Animatable(
                if (settings.defaultSize == CalculatorSize.EXPANDED) expandedKeyPx else compactKeyPx,
            )
        }
        val reveal = remember { Animatable(0f) }
        var dragging by remember { mutableStateOf(false) }
        var rawKey by remember { mutableFloatStateOf(compactKeyPx) }
        var handleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val keyJob = remember { arrayOfNulls<Job>(1) }

        val keyPx = if (dragging) {
            rawKey.coerceIn(compactKeyPx, expandedKeyPx)
        } else {
            // Springs can overshoot the target; clamp so a fast fling never
            // grows the keys past the expanded size or below compact.
            keySize.value.coerceIn(compactKeyPx, expandedKeyPx)
        }
        val keyHeight = with(density) { keyPx.toDp() }
        // Pulling below compact peels the sheet away like the tap-close, but at
        // the finger's pace, instead of sliding the whole window down.
        val closeDistancePx = with(density) { 200.dp.toPx() }
        val pullPx = if (dragging) {
            (compactKeyPx - rawKey).coerceAtLeast(0f) * 5f
        } else {
            0f
        }
        val shownReveal = (if (dragging && pullPx > 0f) {
            (1f - pullPx / closeDistancePx)
        } else {
            reveal.value
        }).coerceIn(0f, 1f)

        fun runClosingAnimation(velocity: Float = 0f) {
            scope.launch {
                reveal.animateTo(
                    targetValue = 0f,
                    animationSpec = if (reduced) {
                        tween(durationMillis = 140)
                    } else {
                        spring(dampingRatio = 0.9f, stiffness = 320f)
                    },
                    initialVelocity = velocity / 8000f,
                )
                controller.finishClose()
            }
        }

        fun startClosing(velocity: Float = 0f) {
            if (!controller.visible) return
            controller.close()
            runClosingAnimation(velocity)
        }

        fun commit(value: String) {
            // Apply the value at once; the slide-down only hides the sheet.
            controller.submit(value)
            runClosingAnimation()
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

        LaunchedEffect(Unit) {
            // A tween keeps the reveal monotonic; the old spring overshot the
            // scale and read as a jitter on the first frame.
            reveal.animateTo(1f, tween(durationMillis = 220))
        }

        BackHandler { startClosing() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { startClosing() },
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = PANEL_HORIZONTAL,
                    end = PANEL_HORIZONTAL,
                    bottom = navBottom + PANEL_BOTTOM,
                )
                .onSizeChanged { controller.setPanelHeight(it.height) }
                .graphicsLayer {
                    val minScaleY = (dockPx / size.height).coerceIn(0.05f, 1f)
                    val s = minScaleY + (1f - minScaleY) * shownReveal
                    scaleX = 1f
                    scaleY = s
                    alpha = shownReveal.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .frostedGlass(
                    hazeState = hazeState,
                    shape = panelShape,
                    fallbackColor = if (translucentPanel) {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { },
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(HANDLE_AREA)
                        .onGloballyPositioned { handleCoordinates = it }
                        .pointerInput(expandedKeyPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val tracker = VelocityTracker()
                                fun rootY(position: Offset): Float {
                                    val coords = handleCoordinates
                                    return if (coords != null && coords.isAttached) {
                                        coords.localToRoot(position).y
                                    } else {
                                        position.y
                                    }
                                }
                                // Catching the handle mid-spring stops the old
                                // animation so the drag starts where it is.
                                keyJob[0]?.cancel()
                                keyJob[0] = null
                                val startRootY = rootY(down.position)
                                val startKey = keySize.value
                                dragging = true
                                rawKey = startKey
                                haptics?.perform(Feel.Press)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes
                                        .firstOrNull { it.id == down.id } ?: break
                                    val y = rootY(change.position)
                                    tracker.addPosition(
                                        change.uptimeMillis,
                                        Offset(0f, y),
                                    )
                                    // Absolute root coordinates keep the sheet
                                    // tracking the finger 1:1 even while the
                                    // handle itself moves with the resize.
                                    rawKey = startKey + (startRootY - y) / 5f
                                    change.consume()
                                    if (!change.pressed) {
                                        val velocityY = tracker.calculateVelocity().y
                                        val fling = with(density) {
                                            FLING_VELOCITY_DP.dp.toPx()
                                        }
                                        val dismissThreshold = with(density) {
                                            56.dp.toPx()
                                        }
                                        val from = rawKey
                                        val pull = (compactKeyPx - from)
                                            .coerceAtLeast(0f) * 5f
                                        val currentReveal = if (pull > 0f) {
                                            (1f - pull / closeDistancePx).coerceIn(0f, 1f)
                                        } else {
                                            reveal.value
                                        }
                                        val dismiss = pull > dismissThreshold ||
                                            (velocityY > fling &&
                                                from <= compactKeyPx * 1.05f)
                                        // Velocity decides the snap point first, so a
                                        // flick down collapses the panel from expanded;
                                        // position is the fallback when the finger
                                        // rested. Reduced motion keeps tracking but
                                        // skips the fling and bounce.
                                        val expand = when {
                                            reduced -> from > (compactKeyPx + expandedKeyPx) / 2f
                                            velocityY < -fling -> true
                                            velocityY > fling -> false
                                            else -> from > (compactKeyPx + expandedKeyPx) / 2f
                                        }
                                        val visual = from.coerceIn(
                                            compactKeyPx,
                                            expandedKeyPx,
                                        )
                                        keyJob[0] = scope.launch {
                                            keySize.snapTo(visual)
                                            reveal.snapTo(currentReveal)
                                            dragging = false
                                            if (dismiss) {
                                                haptics?.perform(Feel.Fall)
                                                startClosing()
                                            } else {
                                                haptics?.perform(
                                                    if (expand) Feel.Rise else Feel.Fall,
                                                )
                                                launch {
                                                    reveal.animateTo(
                                                        1f,
                                                        TalexMotion.SpatialDefault,
                                                    )
                                                }
                                                keySize.animateTo(
                                                    targetValue = if (expand) {
                                                        expandedKeyPx
                                                    } else {
                                                        compactKeyPx
                                                    },
                                                    animationSpec = if (reduced) {
                                                        tween(durationMillis = 120)
                                                    } else {
                                                        spring(
                                                            dampingRatio = 0.9f,
                                                            stiffness = 300f,
                                                        )
                                                    },
                                                    initialVelocity = if (reduced) {
                                                        0f
                                                    } else {
                                                        -velocityY / 5f
                                                    },
                                                )
                                            }
                                        }
                                        break
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp + (40.dp - 44.dp) * shownReveal)
                            .height(44.dp + (6.dp - 44.dp) * shownReveal)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    alpha = 1f - shownReveal
                                    scaleX = 1f - shownReveal * 0.35f
                                    scaleY = 1f - shownReveal * 0.35f
                                },
                        )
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
                    ExpressionField(
                        expression = expression,
                        caret = caret.coerceIn(0, expression.length),
                        fontSize = MaterialTheme.typography.displaySmall.fontSize,
                        onTap = {
                            caret = it
                            haptics?.perform(Feel.Tick)
                        },
                    )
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

                Column(modifier = Modifier.fillMaxWidth()) {
                    CalcRow(KEY_GAP) {
                        CalcKey("AC", buttonWidth, keyHeight, accent = true) {
                            press { expression = ""; caret = 0 }
                        }
                        CalcKey("( )", buttonWidth, keyHeight) { toggleParentheses() }
                        CalcKey("%", buttonWidth, keyHeight) { insert("%") }
                        CalcKey("÷", buttonWidth, keyHeight) { insert("/") }
                    }
                    if (settings.keypad == CalculatorKeypad.NORMAL) {
                        CalcRow(KEY_GAP) {
                            CalcKey("1", buttonWidth, keyHeight) { insert("1") }
                            CalcKey("2", buttonWidth, keyHeight) { insert("2") }
                            CalcKey("3", buttonWidth, keyHeight) { insert("3") }
                            CalcKey("+", buttonWidth, keyHeight) { insert("+") }
                        }
                        CalcRow(KEY_GAP) {
                            CalcKey("4", buttonWidth, keyHeight) { insert("4") }
                            CalcKey("5", buttonWidth, keyHeight) { insert("5") }
                            CalcKey("6", buttonWidth, keyHeight) { insert("6") }
                            CalcKey("−", buttonWidth, keyHeight) { insert("-") }
                        }
                        CalcRow(KEY_GAP) {
                            CalcKey("7", buttonWidth, keyHeight) { insert("7") }
                            CalcKey("8", buttonWidth, keyHeight) { insert("8") }
                            CalcKey("9", buttonWidth, keyHeight) { insert("9") }
                            CalcKey("×", buttonWidth, keyHeight) { insert("*") }
                        }
                    } else {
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
                    }
                    CalcRow(KEY_GAP) {
                        CalcKey(",", buttonWidth, keyHeight) { insert(",") }
                        CalcKey("0", buttonWidth, keyHeight) { insert("0") }
                        CalcKey(
                            label = "",
                            width = buttonWidth,
                            height = keyHeight,
                            icon = Icons.AutoMirrored.Filled.Backspace,
                        ) { backspace() }
                        ConfirmKey(isComplete, buttonWidth, keyHeight) { confirmOrEvaluate() }
                    }
                }
                Spacer(Modifier.height(PANEL_BOTTOM))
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
    // The caret blinks at real time regardless of the app's animation speed.
    val cursorAlpha = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        withContext(RealTimeMotionDurationScale) {
            while (true) {
                cursorAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 500, easing = LinearEasing),
                )
                cursorAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 500, easing = LinearEasing),
                )
            }
        }
    }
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
                val cursorIndex = if (expression.isEmpty()) {
                    1
                } else {
                    caret.coerceIn(0, expression.length)
                }
                val rect = result.getCursorRect(cursorIndex)
                val textLeft = (size.width - result.size.width).coerceAtLeast(0f)
                val textTop = (size.height - result.size.height) / 2f
                drawLine(
                    color = cursorColor,
                    start = Offset(textLeft + rect.left, textTop + rect.top),
                    end = Offset(textLeft + rect.left, textTop + rect.bottom),
                    strokeWidth = 2.dp.toPx(),
                    alpha = cursorAlpha.value,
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
        modifier = Modifier.fillMaxWidth().padding(vertical = KEY_ROW_GAP / 2),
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
                Text(
                    text = "=",
                    fontSize = fontSize,
                    color = onPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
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
    icon: ImageVector? = null,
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
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label.ifBlank { null },
                tint = foreground,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Text(
                text = label,
                fontSize = fontSize,
                color = foreground,
                fontWeight = FontWeight.SemiBold,
            )
        }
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
