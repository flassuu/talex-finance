package io.github.flassuu.talex.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Blends [base] toward [target] by [amount] in the range 0..1. */
private fun blend(base: Color, target: Color, amount: Float): Color = Color(
    red = base.red + (target.red - base.red) * amount,
    green = base.green + (target.green - base.green) * amount,
    blue = base.blue + (target.blue - base.blue) * amount,
    alpha = 1f,
)

private fun lighten(color: Color, amount: Float): Color = blend(color, Color.White, amount)

private fun darken(color: Color, amount: Float): Color = blend(color, Color.Black, amount)

/** Picks a readable foreground for a filled container. */
private fun readableOn(color: Color): Color =
    if (color.luminance() > 0.5f) Color(0xFF1A1C19) else Color.White

/**
 * A light tonal scheme derived from one seed color. This is a pragmatic
 * approximation of a Material tonal palette; dynamic color still uses the
 * platform HCT implementation where available.
 */
internal fun talexLightScheme(seed: Color): ColorScheme {
    val primary = seed
    val secondary = blend(seed, Color(0xFF5A625B), 0.62f)
    val tertiary = blend(seed, Color(0xFF6B5778), 0.5f)
    val background = blend(seed, Color.White, 0.96f)
    return lightColorScheme(
        primary = primary,
        onPrimary = readableOn(primary),
        primaryContainer = lighten(seed, 0.82f),
        onPrimaryContainer = darken(seed, 0.6f),
        inversePrimary = lighten(seed, 0.6f),
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = lighten(secondary, 0.78f),
        onSecondaryContainer = darken(secondary, 0.55f),
        tertiary = tertiary,
        onTertiary = readableOn(tertiary),
        tertiaryContainer = lighten(tertiary, 0.8f),
        onTertiaryContainer = darken(tertiary, 0.55f),
        background = background,
        onBackground = Color(0xFF1A1C19),
        surface = background,
        onSurface = Color(0xFF1A1C19),
        surfaceVariant = blend(seed, Color.White, 0.88f),
        onSurfaceVariant = Color(0xFF44483F),
        surfaceTint = primary,
        inverseSurface = Color(0xFF2F312D),
        inverseOnSurface = Color(0xFFF0F1EB),
        outline = Color(0xFF74796D),
        outlineVariant = Color(0xFFC4C8BC),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = blend(seed, Color.White, 0.86f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = blend(seed, Color.White, 0.94f),
        surfaceContainer = blend(seed, Color.White, 0.91f),
        surfaceContainerHigh = blend(seed, Color.White, 0.87f),
        surfaceContainerHighest = blend(seed, Color.White, 0.83f),
    )
}

/** A dark tonal scheme derived from one seed color. */
internal fun talexDarkScheme(seed: Color): ColorScheme {
    val primary = lighten(seed, 0.55f)
    val secondary = blend(lighten(seed, 0.3f), Color(0xFFB4CCBC), 0.5f)
    val tertiary = lighten(blend(seed, Color(0xFF6B5778), 0.5f), 0.45f)
    val background = Color(0xFF111411)
    return darkColorScheme(
        primary = primary,
        onPrimary = darken(seed, 0.7f),
        primaryContainer = darken(seed, 0.35f),
        onPrimaryContainer = lighten(seed, 0.8f),
        inversePrimary = seed,
        secondary = secondary,
        onSecondary = darken(seed, 0.6f),
        secondaryContainer = darken(seed, 0.45f),
        onSecondaryContainer = lighten(seed, 0.75f),
        tertiary = tertiary,
        onTertiary = darken(seed, 0.6f),
        tertiaryContainer = darken(blend(seed, Color(0xFF6B5778), 0.5f), 0.4f),
        onTertiaryContainer = lighten(seed, 0.75f),
        background = background,
        onBackground = Color(0xFFE2E3DD),
        surface = background,
        onSurface = Color(0xFFE2E3DD),
        surfaceVariant = Color(0xFF44483F),
        onSurfaceVariant = Color(0xFFC2C7BC),
        surfaceTint = primary,
        inverseSurface = Color(0xFFE2E3DD),
        inverseOnSurface = Color(0xFF2F312D),
        outline = Color(0xFF8E9287),
        outlineVariant = Color(0xFF44483F),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        scrim = Color.Black,
        surfaceBright = Color(0xFF373A35),
        surfaceDim = background,
        surfaceContainerLowest = Color(0xFF0C0F0C),
        surfaceContainerLow = Color(0xFF191C19),
        surfaceContainer = Color(0xFF1D201D),
        surfaceContainerHigh = Color(0xFF272A26),
        surfaceContainerHighest = Color(0xFF323530),
    )
}

/**
 * Pins the dark background and surfaces to pure black and the stepped containers
 * defined in `product/ux.md` 2.1 (AMOLED mode).
 */
internal fun ColorScheme.pureBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color(0xFF050505),
    surfaceContainerLow = Color(0xFF0E110F),
    surfaceContainer = Color(0xFF151816),
    surfaceContainerHigh = Color(0xFF1E2220),
    surfaceContainerHighest = Color(0xFF272B28),
    onBackground = Color(0xFFE2E3DD),
    onSurface = Color(0xFFE2E3DD),
    onSurfaceVariant = Color(0xFFC2C7BC),
)
