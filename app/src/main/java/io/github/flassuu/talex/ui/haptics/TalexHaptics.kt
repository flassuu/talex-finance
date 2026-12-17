package io.github.flassuu.talex.ui.haptics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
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
    TickSoft,
    ToggleOn,
    ToggleOff,
    Confirm,
    Reject,
    Rise,
    Fall,
    Detach,
    Warning,
}

/** The platform boundary; a fake implementation makes [TalexHaptics] testable. */
interface HapticSink {
    fun perform(feel: Feel)
    fun cascade(count: Int)
    fun hold(intensity: Float) {}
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

    /** A continuous rising buzz for a press-and-hold control; callers pace it. */
    fun hold(intensity: Float) {
        if (!enabled) return
        sink.hold(intensity.coerceIn(0f, 1f))
    }

    private companion object {
        const val TAG = "TalexHaptics"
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
        val device = vibrator?.takeIf { it.hasVibrator() }
        if (device == null) {
            Log.w(TAG, "perform $feel: no vibrator")
            return
        }
        val played = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsComposition(device, feel)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    device.vibrate(
                        composition(feel),
                        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
                    )
                } else {
                    device.vibrate(composition(feel))
                }
            } else {
                // Some devices report no composition primitives and silently ignore
                // the effect, so use a plain one-shot there instead (moto g84).
                device.vibrate(oneShot(feel))
            }
        }.onFailure { Log.w(TAG, "Haptic $feel failed", it) }.isSuccess
        if (!played) {
            runCatching {
                device.vibrate(oneShot(feel))
            }.onFailure { Log.w(TAG, "Haptic fallback $feel failed", it) }
        }
    }

    override fun hold(intensity: Float) {
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        val level = intensity.coerceIn(0f, 1f)
        val duration = (24 + 44 * level).toLong()
        val amplitude = (70 + 185 * level).toInt().coerceIn(1, 255)
        val effect = VibrationEffect.createOneShot(duration, amplitude)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                device.vibrate(
                    effect,
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
                )
            } else {
                device.vibrate(effect)
            }
        }
    }

    override fun cascade(count: Int) {
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        val played = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && supportsComposition(device, Feel.Tick)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    device.vibrate(
                        cascadeComposition(count),
                        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH),
                    )
                } else {
                    device.vibrate(cascadeComposition(count))
                }
            } else {
                device.vibrate(cascadeWaveform(count))
            }
        }.onFailure { Log.w(TAG, "Haptic cascade failed", it) }.isSuccess
        if (!played) {
            runCatching {
                device.vibrate(cascadeWaveform(count))
            }.onFailure { Log.w(TAG, "Haptic cascade fallback failed", it) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun supportsComposition(device: Vibrator, feel: Feel): Boolean =
        runCatching { device.areAllPrimitivesSupported(*primitivesOf(feel)) }.getOrDefault(false)

    @RequiresApi(Build.VERSION_CODES.R)
    private fun primitivesOf(feel: Feel): IntArray = when (feel) {
        Feel.Tap, Feel.ToggleOn, Feel.Confirm -> intArrayOf(
            VibrationEffect.Composition.PRIMITIVE_CLICK,
        )

        Feel.Press, Feel.Tick, Feel.TickSoft, Feel.ToggleOff -> intArrayOf(
            VibrationEffect.Composition.PRIMITIVE_TICK,
        )

        Feel.Rise -> intArrayOf(
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            VibrationEffect.Composition.PRIMITIVE_CLICK,
        )

        Feel.Fall -> intArrayOf(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)

        Feel.Reject -> intArrayOf(
            VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
            VibrationEffect.Composition.PRIMITIVE_CLICK,
        )

        Feel.Detach -> intArrayOf(
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            VibrationEffect.Composition.PRIMITIVE_THUD,
        )

        Feel.Warning -> intArrayOf(VibrationEffect.Composition.PRIMITIVE_CLICK)
    }

    private fun oneShot(feel: Feel): VibrationEffect = if (feel == Feel.Warning) {
        VibrationEffect.createWaveform(
            longArrayOf(0, 70, 150, 90),
            intArrayOf(0, 255, 0, 255),
            -1,
        )
    } else {
        VibrationEffect.createOneShot(legacyDuration(feel), 200)
    }

    /** A short tick train for devices that cannot play composition primitives. */
    private fun cascadeWaveform(count: Int): VibrationEffect {
        val steps = count.coerceIn(1, 6)
        val timings = LongArray(steps * 2)
        val amplitudes = IntArray(steps * 2)
        repeat(steps) { index ->
            timings[index * 2] = if (index == 0) 0L else 28L
            amplitudes[index * 2] = 0
            timings[index * 2 + 1] = 16L
            amplitudes[index * 2 + 1] = (150 + index * 20).coerceAtMost(255)
        }
        return VibrationEffect.createWaveform(timings, amplitudes, -1)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun composition(feel: Feel): VibrationEffect {
        val composition = VibrationEffect.startComposition()
        when (feel) {
            Feel.Tap -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                1.0f,
            )

            Feel.Press -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.6f,
            )

            Feel.Tick -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.9f,
            )

            Feel.TickSoft -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.45f,
            )

            Feel.ToggleOn -> {
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.7f, 40)
            }

            Feel.ToggleOff -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                0.8f,
            )

            Feel.Rise -> {
                composition.addPrimitive(
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    0.8f,
                )
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f, 10)
            }

            Feel.Fall -> composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                0.7f,
            )

            Feel.Confirm -> {
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 70)
            }

            Feel.Reject -> {
                composition.addPrimitive(
                    VibrationEffect.Composition.PRIMITIVE_QUICK_FALL,
                    0.9f,
                )
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 30)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 60)
            }

            Feel.Detach -> {
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.5f)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.65f, 18)
            }

            Feel.Warning -> {
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                composition.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 150)
            }
        }
        return composition.compose()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun cascadeComposition(count: Int): VibrationEffect {
        val composition = VibrationEffect.startComposition()
        val steps = count.coerceAtMost(6)
        repeat(steps) { index ->
            val scale = 0.5f + 0.5f * index / (steps - 1).coerceAtLeast(1)
            composition.addPrimitive(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                scale,
                index * 28,
            )
        }
        return composition.compose()
    }

    private fun legacyDuration(feel: Feel): Long = when (feel) {
        Feel.Tap -> 34L
        Feel.Press -> 16L
        Feel.Tick -> 18L
        Feel.TickSoft -> 20L
        Feel.ToggleOn -> 25L
        Feel.ToggleOff -> 15L
        Feel.Rise -> 26L
        Feel.Fall -> 24L
        Feel.Confirm -> 40L
        Feel.Reject -> 50L
        Feel.Detach -> 30L
        Feel.Warning -> 70L
    }

    private companion object {
        const val TAG = "TalexHaptics"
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
