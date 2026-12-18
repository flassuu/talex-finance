package io.github.flassuu.talex.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.motion.rememberReducedMotion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SlideHeight = 56.dp
private val SlideThumb = 46.dp
private val SlideEdge = 5.dp

/** Drag this far and the step completes; also completes on a fast flick. */
private const val SlideCompleteFraction = 0.9f
private const val SlideFlickFraction = 1.4f

/**
 * A slide-to-confirm row: the label sits in the track, the round handle is
 * dragged 1:1 from the left edge to the right, and the arrow turns into a check
 * as it lands. Releasing before the threshold springs back; a fast flick
 * completes even over a shorter distance. The row is a switch for TalkBack, so
 * the step is also reachable without the gesture.
 */
@Composable
fun SlideToConfirm(
    label: String,
    confirmed: Boolean,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalTalexHaptics.current
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val progress = remember { Animatable(if (confirmed) 1f else 0f) }
    var dragValue by remember { mutableStateOf(if (confirmed) 1f else 0f) }
    val completed by remember { derivedStateOf { confirmed || progress.value >= 0.985f } }
    val confirmLabel = stringResource(R.string.slide_to_confirm_action)

    LaunchedEffect(confirmed) {
        if (confirmed) {
            haptics?.perform(Feel.Confirm)
            if (progress.value < 1f) progress.animateTo(1f, tween(140))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(SlideHeight)
            .clip(CircleShape)
            .background(scheme.surfaceContainerLow)
            .drawBehind {
                val p = progress.value.coerceIn(0f, 1f)
                if (p > 0.001f) {
                    val edgePx = SlideEdge.toPx()
                    val thumbPx = SlideThumb.toPx()
                    val travel = (size.width - thumbPx - edgePx * 2f).coerceAtLeast(1f)
                    val fillWidth = edgePx + thumbPx + travel * p + edgePx * p * p * p
                    drawRoundRect(
                        color = scheme.errorContainer.copy(alpha = 0.55f),
                        size = Size(fillWidth.coerceAtMost(size.width), size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            }
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.5f), CircleShape)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                contentDescription = label
                toggleableState = if (confirmed) ToggleableState.On else ToggleableState.Off
                onClick(label = confirmLabel) {
                    if (!confirmed && enabled) onConfirm()
                    true
                }
            },
    ) {
        val travelPx = with(density) {
            (maxWidth - SlideThumb - SlideEdge * 2).toPx()
        }.coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .matchParentSize()
                .draggable(
                    state = rememberDraggableState { delta ->
                        dragValue = (dragValue + delta / travelPx).coerceIn(0f, 1f)
                        scope.launch { progress.snapTo(dragValue) }
                    },
                    orientation = Orientation.Horizontal,
                    enabled = enabled && !confirmed,
                    onDragStarted = {
                        dragValue = progress.value
                        haptics?.perform(Feel.Press)
                    },
                    onDragStopped = { velocity ->
                        val perSecond = velocity / travelPx
                        val complete = dragValue >= SlideCompleteFraction ||
                            perSecond >= SlideFlickFraction
                        if (complete) {
                            dragValue = 1f
                            // Notify the parent before the settle animation so a
                            // gesture cancellation can never drop the confirmation.
                            onConfirm()
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = if (reduced) {
                                    tween(durationMillis = 120)
                                } else {
                                    spring(dampingRatio = 0.85f, stiffness = 520f)
                                },
                                initialVelocity = perSecond,
                            )
                        } else {
                            dragValue = 0f
                            progress.animateTo(
                                targetValue = 0f,
                                animationSpec = if (reduced) {
                                    tween(durationMillis = 120)
                                } else {
                                    // A snap-back is quick: the UI should not argue.
                                    spring(dampingRatio = 0.8f, stiffness = 460f)
                                },
                                initialVelocity = perSecond,
                            )
                        }
                    },
                ),
        )

        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            color = if (completed) scheme.onErrorContainer else scheme.onSurface,
            maxLines = 2,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 54.dp),
        )

        val thumbProgress = progress.value.coerceIn(0f, 1f)
        val thumbFillWidth = { width: Float -> width * thumbProgress }
        val iconTint = androidx.compose.ui.graphics.lerp(
            scheme.onSurfaceVariant,
            scheme.onError,
            thumbProgress,
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(SlideEdge)
                .offset {
                    IntOffset(
                        (travelPx * thumbProgress).roundToInt(),
                        0,
                    )
                }
                .size(SlideThumb)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh)
                .drawBehind {
                    if (thumbProgress > 0f) {
                        drawRect(
                            color = scheme.error,
                            size = Size(thumbFillWidth(size.width), size.height),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = completed,
                transitionSpec = {
                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.7f)) togetherWith
                        (fadeOut(tween(90)) + scaleOut(targetScale = 0.7f))
                },
                label = "slideIcon",
            ) { done ->
                Icon(
                    imageVector = if (done) Icons.Rounded.Check
                    else Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
