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

/** Curated tonal seed colors (ADR-0039, `product/ux.md` 2.1). */
enum class SeedColor(val argb: Long) {
    EMERALD(0xFF1F6F54),
    OCEAN(0xFF1B6CA8),
    VIOLET(0xFF6750A4),
    ROSE(0xFFB94668),
    AMBER(0xFFB86B11),
    SLATE(0xFF4A6267),
    MINT(0xFF2E7D5B),
    COBALT(0xFF3F51B5),
    PLUM(0xFF8E3A59),
    SAND(0xFF9C6B2F),
    ;

    companion object {
        fun fromName(value: String?): SeedColor =
            entries.firstOrNull { it.name == value } ?: EMERALD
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
    val seedColor: SeedColor = SeedColor.EMERALD,
    val amoled: Boolean = false,
    val font: FontFamilyOption = FontFamilyOption.EXPRESSIVE,
    val frostedBlur: Boolean = true,
    val haptics: Boolean = true,
) {
    fun withThemeMode(value: ThemeMode): AppearanceState = copy(themeMode = value)

    fun withDynamicColor(value: Boolean): AppearanceState = copy(dynamicColor = value)

    fun withSeedColor(value: SeedColor): AppearanceState = copy(seedColor = value)

    fun withAmoled(value: Boolean): AppearanceState = copy(amoled = value)

    fun withFont(value: FontFamilyOption): AppearanceState = copy(font = value)

    fun withFrostedBlur(value: Boolean): AppearanceState = copy(frostedBlur = value)

    fun withHaptics(value: Boolean): AppearanceState = copy(haptics = value)
}
