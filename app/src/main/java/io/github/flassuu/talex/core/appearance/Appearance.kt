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
    val haptics: Boolean = true,
    val density: Density = Density.COMFY,
) {
    fun withThemeMode(value: ThemeMode): AppearanceState = copy(themeMode = value)

    fun withDynamicColor(value: Boolean): AppearanceState = copy(dynamicColor = value)

    fun withSeedColor(value: SeedColor): AppearanceState = copy(seedColor = value)

    fun withAmoled(value: Boolean): AppearanceState = copy(amoled = value)

    fun withFont(value: FontFamilyOption): AppearanceState = copy(font = value)

    fun withFrostedBlur(value: Boolean): AppearanceState = copy(frostedBlur = value)

    fun withHaptics(value: Boolean): AppearanceState = copy(haptics = value)

    fun withDensity(value: Density): AppearanceState = copy(density = value)
}
