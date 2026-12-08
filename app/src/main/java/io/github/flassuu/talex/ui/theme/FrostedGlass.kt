package io.github.flassuu.talex.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** Whether frosted blur is enabled; Settings ▸ Appearance toggles it (ADR-0039). */
val LocalFrostedBlurEnabled = staticCompositionLocalOf { true }

/** Blur strength used by every frosted surface; tunable in Appearance. */
val LocalFrostedBlurRadius = staticCompositionLocalOf { 20f }

/** Tint opacity used by every frosted surface; tunable in Appearance. */
val LocalFrostedTintAlpha = staticCompositionLocalOf { 0.72f }

/**
 * The frosted matte surface used by floating chrome (`product/ux.md` 2.2).
 * Falls back to an opaque tonal fill when blur is disabled or unsupported.
 *
 * The caller must register the scrolling content with `Modifier.hazeSource(state)`
 * above the node that uses this modifier.
 */
@Composable
fun Modifier.frostedGlass(
    hazeState: HazeState,
    shape: Shape,
    enabled: Boolean = LocalFrostedBlurEnabled.current,
    blurRadius: Dp = LocalFrostedBlurRadius.current.dp,
    tint: Color = MaterialTheme.colorScheme.surfaceContainerHigh
        .copy(alpha = LocalFrostedTintAlpha.current),
    rimColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
): Modifier {
    val rim = rimColor
    val clipped = clip(shape)
    return if (enabled) {
        clipped
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    tint = HazeTint(tint),
                    blurRadius = blurRadius,
                ),
            )
            .border(1.dp, rim, shape)
    } else {
        clipped
            .background(fallbackColor, shape)
            .border(1.dp, rim, shape)
    }
}
