package io.github.flassuu.talex.core.appearance

/**
 * Theme mode choice (ADR-0039). Persisted in plaintext preferences so it applies
 * before the database is unlocked.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    companion object {
        fun fromName(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

/** Curated tonal seed colors, adapted from Tomato's palette (ADR-0039). */
enum class SeedColor(val argb: Long) {
    RED(0xFFFFA79B),
    ROSE(0xFFFFB2BD),
    PURPLE(0xFFD7BBFC),
    INDIGO(0xFFC5C0FF),
    BLUE(0xFFB0C6FF),
    CYAN(0xFF86D1EA),
    TEAL(0xFF82D5C7),
    GREEN(0xFF9CD59F),
    CHARTREUSE(0xFFC3CD7C),
    YELLOW(0xFFE8C16C),
    ORANGE(0xFFFFB68D),
    ;

    companion object {
        fun fromName(value: String?): SeedColor =
            entries.firstOrNull { it.name == value } ?: PURPLE
    }
}

/** Selectable interface font families (ADR-0040). */
enum class FontFamilyOption {
    EXPRESSIVE,
    JAKARTA,
    MANROPE,
    SYSTEM,
    ;

    companion object {
        fun fromName(value: String?): FontFamilyOption =
            entries.firstOrNull { it.name == value } ?: EXPRESSIVE
    }
}

/**
 * The complete appearance state. Pure so it can be unit-tested without Android;
 * [io.github.flassuu.talex.data.preferences.AppearancePreferences] persists it.
 */
data class AppearanceState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val seedColor: SeedColor = SeedColor.PURPLE,
    val amoled: Boolean = false,
    val font: FontFamilyOption = FontFamilyOption.EXPRESSIVE,
    val frostedBlur: Boolean = true,
    /** Blur strength for the frosted chrome, in dp (ADR-0039 follow-up). */
    val blurRadius: Float = 20f,
    /** Tint opacity of the frosted chrome, 0.2 (clear) to 1 (opaque). */
    val blurOpacity: Float = 0.72f,
    val haptics: Boolean = true,
    val density: Density = Density.COMFY,
    /** Global animation speed multiplier; 1 is normal. */
    val animationSpeed: Float = 1f,
) {
    fun withThemeMode(value: ThemeMode): AppearanceState = copy(themeMode = value)

    fun withDynamicColor(value: Boolean): AppearanceState = copy(dynamicColor = value)

    fun withSeedColor(value: SeedColor): AppearanceState = copy(seedColor = value)

    fun withAmoled(value: Boolean): AppearanceState = copy(amoled = value)

    fun withFont(value: FontFamilyOption): AppearanceState = copy(font = value)

    fun withFrostedBlur(value: Boolean): AppearanceState = copy(frostedBlur = value)

    fun withBlurRadius(value: Float): AppearanceState = copy(blurRadius = value.coerceIn(0f, 48f))

    fun withBlurOpacity(value: Float): AppearanceState = copy(blurOpacity = value.coerceIn(0.2f, 1f))

    fun withHaptics(value: Boolean): AppearanceState = copy(haptics = value)

    fun withDensity(value: Density): AppearanceState = copy(density = value)

    fun withAnimationSpeed(value: Float): AppearanceState =
        copy(animationSpeed = value.coerceIn(0.5f, 3f))
}

/**
 * The live animation speed multiplier read by the window recomposer's
 * [androidx.compose.ui.MotionDurationScale]. Kept as a plain volatile so the
 * scale can read it from any coroutine context without a composition.
 */
object AppMotionSpeed {
    @Volatile
    var value: Float = 1f
}
