package io.github.flassuu.talex.core.appearance

import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A density-driven padding scale, modelled on Animite's `Paddings`. The values
 * animate between the three [Density] levels so the whole shell breathes
 * smoothly instead of snapping.
 */
@Immutable
data class TalexPaddings(
    val ultraTiny: Dp = 1.dp,
    val tiny: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 16.dp,
    val large: Dp = 24.dp,
) {
    companion object {
        val Default = TalexPaddings()
    }
}

/** Comfy, Cozy or Compact spacing, chosen in Appearance. */
enum class Density {
    COMFY,
    COZY,
    COMPACT,
    ;

    companion object {
        fun fromName(value: String?): Density =
            entries.firstOrNull { it.name == value } ?: COMFY
    }
}

/** The live padding scale; provided once in [io.github.flassuu.talex.ui.theme.TalexTheme]. */
val LocalTalexPaddings = staticCompositionLocalOf { TalexPaddings.Default }

private data class PaddingFloats(
    val tiny: Float,
    val small: Float,
    val medium: Float,
    val large: Float,
)

@Composable
fun rememberTalexPaddings(density: Density): TalexPaddings {
    val target = when (density) {
        Density.COMFY -> PaddingFloats(tiny = 4f, small = 8f, medium = 16f, large = 24f)
        Density.COZY -> PaddingFloats(tiny = 3f, small = 6f, medium = 12f, large = 18f)
        Density.COMPACT -> PaddingFloats(tiny = 2f, small = 4f, medium = 8f, large = 12f)
    }
    val animated by animateValueAsState(
        targetValue = target,
        typeConverter = TwoWayConverter(
            convertToVector = {
                AnimationVector4D(it.tiny, it.small, it.medium, it.large)
            },
            convertFromVector = {
                PaddingFloats(tiny = it.v1, small = it.v2, medium = it.v3, large = it.v4)
            },
        ),
        animationSpec = tween(750),
        label = "densityPaddings",
    )
    return TalexPaddings(
        ultraTiny = 1.dp,
        tiny = animated.tiny.dp,
        small = animated.small.dp,
        medium = animated.medium.dp,
        large = animated.large.dp,
    )
}
