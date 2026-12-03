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
    // The seed tints the whole palette: accents, neutrals, backgrounds and every
    // surface container, not only the accent roles.
    val primary = darken(seed, 0.38f)
    val secondary = blend(seed, Color(0xFF5A625B), 0.62f)
    val tertiary = blend(seed, Color(0xFF6B5778), 0.5f)
    val background = blend(seed, Color.White, 0.88f)
    val onSurface = darken(seed, 0.85f)
    return lightColorScheme(
        primary = primary,
        onPrimary = readableOn(primary),
        primaryContainer = seed,
        onPrimaryContainer = darken(seed, 0.62f),
        inversePrimary = lighten(seed, 0.6f),
        secondary = secondary,
        onSecondary = readableOn(secondary),
        secondaryContainer = lighten(secondary, 0.7f),
        onSecondaryContainer = darken(secondary, 0.55f),
        tertiary = tertiary,
        onTertiary = readableOn(tertiary),
        tertiaryContainer = lighten(tertiary, 0.72f),
        onTertiaryContainer = darken(tertiary, 0.55f),
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = blend(seed, Color.White, 0.80f),
        onSurfaceVariant = darken(seed, 0.65f),
        surfaceTint = primary,
        inverseSurface = darken(seed, 0.75f),
        inverseOnSurface = lighten(seed, 0.85f),
        outline = blend(seed, Color(0xFF74796D), 0.55f),
        outlineVariant = blend(seed, Color(0xFFC4C8BC), 0.75f),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        scrim = Color.Black,
        surfaceBright = blend(seed, Color.White, 0.95f),
        surfaceDim = blend(seed, Color.White, 0.80f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = blend(seed, Color.White, 0.86f),
        surfaceContainer = blend(seed, Color.White, 0.82f),
        surfaceContainerHigh = blend(seed, Color.White, 0.78f),
        surfaceContainerHighest = blend(seed, Color.White, 0.74f),
    )
}

/** A dark tonal scheme derived from one seed color. */
internal fun talexDarkScheme(seed: Color): ColorScheme {
    val primary = seed
    val secondary = blend(lighten(seed, 0.3f), Color(0xFFB4CCBC), 0.5f)
    val tertiary = lighten(blend(seed, Color(0xFF6B5778), 0.5f), 0.45f)
    val background = blend(seed, Color.Black, 0.90f)
    val onSurface = lighten(seed, 0.78f)
    return darkColorScheme(
        primary = primary,
        onPrimary = darken(seed, 0.7f),
        primaryContainer = darken(seed, 0.45f),
        onPrimaryContainer = lighten(seed, 0.55f),
        inversePrimary = seed,
        secondary = secondary,
        onSecondary = darken(seed, 0.6f),
        secondaryContainer = darken(seed, 0.55f),
        onSecondaryContainer = lighten(seed, 0.8f),
        tertiary = tertiary,
        onTertiary = darken(seed, 0.6f),
        tertiaryContainer = darken(blend(seed, Color(0xFF6B5778), 0.5f), 0.5f),
        onTertiaryContainer = lighten(seed, 0.8f),
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = blend(seed, Color.Black, 0.72f),
        onSurfaceVariant = lighten(seed, 0.62f),
        surfaceTint = primary,
        inverseSurface = lighten(seed, 0.85f),
        inverseOnSurface = darken(seed, 0.8f),
        outline = blend(seed, Color(0xFF8E9287), 0.55f),
        outlineVariant = blend(seed, Color.Black, 0.65f),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        scrim = Color.Black,
        surfaceBright = blend(seed, Color.Black, 0.75f),
        surfaceDim = background,
        surfaceContainerLowest = blend(seed, Color.Black, 0.95f),
        surfaceContainerLow = blend(seed, Color.Black, 0.88f),
        surfaceContainer = blend(seed, Color.Black, 0.84f),
        surfaceContainerHigh = blend(seed, Color.Black, 0.78f),
        surfaceContainerHighest = blend(seed, Color.Black, 0.72f),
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
