package io.github.flassuu.talex.ui.motion

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.core.appearance.AppMotionSpeed
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Spring tokens from `product/ux.md` 5.1. Spatial springs carry geometry;
 * [EffectsDefault] never overshoots and is used for color and alpha.
 */
object TalexMotion {
    val SpatialDefault: SpringSpec<Float> = spring(dampingRatio = 0.72f, stiffness = 380f)
    val SpatialFast: SpringSpec<Float> = spring(dampingRatio = 0.62f, stiffness = 680f)
    val SpatialSlow: SpringSpec<Float> = spring(dampingRatio = 0.78f, stiffness = 220f)
    val PressIn: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1600f)
    val PressOut: SpringSpec<Float> = spring(dampingRatio = 0.58f, stiffness = 420f)
    val EffectsDefault: SpringSpec<Float> = spring(dampingRatio = 1.0f, stiffness = 1200f)
}

/** True when the system asks to remove animations (`animator_duration_scale == 0`). */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember { mutableStateOf(readReducedMotion(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readReducedMotion(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer,
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return reduced
}

private fun readReducedMotion(context: android.content.Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f

/**
 * The tactile card sink from `product/ux.md` 5.2: finger-down scales to
 * [pressedScale] with [TalexMotion.PressIn] and releases with
 * [TalexMotion.PressOut]. Reduced motion swaps to an instant change.
 */
@Composable
fun Modifier.tactilePressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val spec: AnimationSpec<Float> = when {
        reduced -> tween(durationMillis = 0)
        pressed -> TalexMotion.PressIn
        else -> TalexMotion.PressOut
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spec,
        label = "tactilePress",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick,
        )
}

/**
 * A damped horizontal shake that restarts whenever [trigger] changes. The
 * translation is read inside the graphics layer, so animation frames do not
 * recompose the whole screen. Reduced motion returns no offset.
 */
@Composable
fun Modifier.shakeOnError(trigger: Any?, amplitude: Dp = 14.dp): Modifier {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == null || reduced) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 360, easing = LinearEasing))
    }
    val amplitudePx = with(LocalDensity.current) { amplitude.toPx() }
    return graphicsLayer {
        val wave = sin(progress.value * Math.PI * 6).toFloat()
        translationX = wave * amplitudePx * (1f - progress.value)
    }
}

/**
 * Scales every Compose animation by the user's appearance animation speed while
 * keeping the system animator duration scale (including its zero for "remove
 * animations") intact. Installed into the window recomposer by
 * [io.github.flassuu.talex.TalexApplication].
 */
class TalexMotionDurationScale(context: Context) : MotionDurationScale {
    private val resolver = context.applicationContext.contentResolver

    override val scaleFactor: Float
        get() {
            val system = runCatching {
                Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            }.getOrDefault(1f)
            if (system <= 0f) return 0f
            return system / AppMotionSpeed.value.coerceAtLeast(0.01f)
        }
}

/** A coroutine duration scale that ignores the appearance animation speed. */
object RealTimeMotionDurationScale : MotionDurationScale {
    override val scaleFactor: Float = 1f
}

/**
 * Delays [millis] of animation time through the composition's current
 * [MotionDurationScale], so staggered appearances follow the same speed as
 * their tweens and springs.
 */
suspend fun motionScaledDelay(millis: Long) {
    val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val scaled = (millis * scale).roundToLong().coerceAtLeast(0L)
    if (scaled > 0L) delay(scaled)
}
