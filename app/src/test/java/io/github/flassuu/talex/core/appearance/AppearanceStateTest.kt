package io.github.flassuu.talex.core.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceStateTest {

    @Test
    fun unknownThemeModeFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("SEPIA"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
    }

    @Test
    fun unknownSeedFallsBackToEmerald() {
        assertEquals(SeedColor.EMERALD, SeedColor.fromName(null))
        assertEquals(SeedColor.EMERALD, SeedColor.fromName("NEON"))
        assertEquals(SeedColor.OCEAN, SeedColor.fromName("OCEAN"))
    }

    @Test
    fun unknownFontFallsBackToExpressive() {
        assertEquals(FontFamilyOption.EXPRESSIVE, FontFamilyOption.fromName(null))
        assertEquals(FontFamilyOption.EXPRESSIVE, FontFamilyOption.fromName("COMIC"))
        assertEquals(FontFamilyOption.MANROPE, FontFamilyOption.fromName("MANROPE"))
    }

    @Test
    fun defaultsMatchTheSpecification() {
        val state = AppearanceState()
        assertEquals(ThemeMode.SYSTEM, state.themeMode)
        assertTrue(state.dynamicColor)
        assertEquals(SeedColor.EMERALD, state.seedColor)
        assertFalse(state.amoled)
        assertEquals(FontFamilyOption.EXPRESSIVE, state.font)
        assertTrue(state.frostedBlur)
        assertTrue(state.haptics)
    }

    @Test
    fun eachWithMethodChangesOnlyOneAxis() {
        val base = AppearanceState()
        assertEquals(ThemeMode.DARK, base.withThemeMode(ThemeMode.DARK).themeMode)
        assertFalse(base.withDynamicColor(false).dynamicColor)
        assertEquals(SeedColor.ROSE, base.withSeedColor(SeedColor.ROSE).seedColor)
        assertTrue(base.withAmoled(true).amoled)
        assertEquals(FontFamilyOption.JAKARTA, base.withFont(FontFamilyOption.JAKARTA).font)
        assertFalse(base.withFrostedBlur(false).frostedBlur)
        assertFalse(base.withHaptics(false).haptics)
        // Untouched axes stay at their defaults.
        val changed = base.withFont(FontFamilyOption.MANROPE).withAmoled(true)
        assertTrue(changed.haptics)
        assertTrue(changed.dynamicColor)
        assertEquals(ThemeMode.SYSTEM, changed.themeMode)
    }
}
