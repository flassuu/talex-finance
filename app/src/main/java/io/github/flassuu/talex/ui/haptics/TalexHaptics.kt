package io.github.flassuu.talex.ui.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** The semantic haptic vocabulary from `product/ux.md` 6. */
enum class Feel {
    Tap,
    Press,
    Tick,
    ToggleOn,
    ToggleOff,
    Confirm,
    Reject,
    Rise,
    Fall,
}

/** The platform boundary; a fake implementation makes [TalexHaptics] testable. */
interface HapticSink {
    fun perform(feel: Feel)
    fun cascade(count: Int)
}

/**
 * Semantic haptics with a debounce window so gestures never buzz continuously
 * (ADR-0039). Pure logic; [AndroidHapticSink] drives the device.
 */
class TalexHaptics(
    private val sink: HapticSink,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val debounceMillis: Long = 35L,
) {
    @Volatile
    var enabled: Boolean = true

    private var lastEmittedAt = Long.MIN_VALUE

    fun perform(feel: Feel) {
        if (!enabled) return
        val now = clock()
        if (lastEmittedAt != Long.MIN_VALUE && now - lastEmittedAt < debounceMillis) return
        lastEmittedAt = now
        sink.perform(feel)
    }

    fun cascade(count: Int) {
        if (!enabled || count <= 0) return
        sink.cascade(count)
    }
}

/**
 * `VibrationEffect.Composition` primitives on API 30+ with one-shot fallbacks on
 * API 26–29. No vibration hardware is a silent no-op.
 */
class AndroidHapticSink(context: Context) : HapticSink {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    override fun perform(feel: Feel) {
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                device.vibrate(composition(feel))
            } else {
                device.vibrate(VibrationEffect.createOneShot(legacyDuration(feel), 90))
            }
        }
    }

    override fun cascade(count: Int) {
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                device.vibrate(cascadeComposition(count))
            } else {
                device.vibrate(VibrationEffect.createOneShot(legacyDuration(Feel.Tick), 70))
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun composition(feel: Feel): VibrationEffect {
        val composition = VibrationEffect.startComposition()
        when (feel) {
            Feel.Tap -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                0.55f,
            )

            Feel.Press -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.45f,
            )

            Feel.Tick -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.75f,
            )

            Feel.ToggleOn -> {
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f, 40)
            }

            Feel.ToggleOff -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.65f,
            )

            Feel.Rise -> {
                composition.addPrimitive(
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    0.55f,
                )
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.7f, 10)
            }

            Feel.Fall -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                0.5f,
            )

            Feel.Confirm -> {
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.6f)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 70)
            }

            Feel.Reject -> {
                composition.addPrimitive(
                    VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                    0.7f,
                )
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 30)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 60)
            }
        }
        return composition.compose()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun cascadeComposition(count: Int): VibrationEffect {
        val composition = VibrationEffect.startComposition()
        val steps = count.coerceAtMost(6)
        repeat(steps) { index ->
            val scale = 0.35f + 0.4f * index / (steps - 1).coerceAtLeast(1)
            composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                scale,
                index * 28,
            )
        }
        return composition.compose()
    }

    private fun legacyDuration(feel: Feel): Long = when (feel) {
        Feel.Tap -> 10L
        Feel.Press -> 8L
        Feel.Tick -> 8L
        Feel.ToggleOn -> 22L
        Feel.ToggleOff -> 10L
        Feel.Rise -> 18L
        Feel.Fall -> 14L
        Feel.Confirm -> 34L
        Feel.Reject -> 40L
    }
}

/** The haptics engine for the current composition; null outside the app shell. */
val LocalTalexHaptics = staticCompositionLocalOf<TalexHaptics?> { null }

/** Remembers one engine and keeps its enabled flag in sync with preferences. */
@Composable
fun rememberTalexHaptics(enabled: Boolean): TalexHaptics {
    val context = LocalContext.current
    val haptics = remember(context) {
        TalexHaptics(AndroidHapticSink(context.applicationContext))
    }
    SideEffect { haptics.enabled = enabled }
    return haptics
}
