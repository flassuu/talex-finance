package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.flassuu.talex.core.appearance.AppMotionSpeed
import io.github.flassuu.talex.core.appearance.AppearanceState
import io.github.flassuu.talex.core.appearance.Density
import io.github.flassuu.talex.core.appearance.FontFamilyOption
import io.github.flassuu.talex.core.appearance.SeedColor
import io.github.flassuu.talex.core.appearance.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Appearance preferences that must be available before the database is open
 * (ADR-0039). Plaintext `SharedPreferences` hold no financial data, next to the
 * navigation and lock choices.
 */
@Singleton
class AppearancePreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppearanceState> = _state.asStateFlow()

    init {
        AppMotionSpeed.value = _state.value.animationSpeed
    }

    fun setThemeMode(value: ThemeMode) = persist(_state.value.withThemeMode(value))

    fun setDynamicColor(value: Boolean) = persist(_state.value.withDynamicColor(value))

    fun setSeedColor(value: SeedColor) = persist(_state.value.withSeedColor(value))

    fun setAmoled(value: Boolean) = persist(_state.value.withAmoled(value))

    fun setFont(value: FontFamilyOption) = persist(_state.value.withFont(value))

    fun setFrostedBlur(value: Boolean) = persist(_state.value.withFrostedBlur(value))

    fun setBlurRadius(value: Float) = persist(_state.value.withBlurRadius(value))

    fun setBlurOpacity(value: Float) = persist(_state.value.withBlurOpacity(value))

    fun setHaptics(value: Boolean) = persist(_state.value.withHaptics(value))

    fun setDensity(value: Density) = persist(_state.value.withDensity(value))

    fun setAnimationSpeed(value: Float) = persist(_state.value.withAnimationSpeed(value))

    private fun load(): AppearanceState = AppearanceState(
        themeMode = ThemeMode.fromName(prefs.getString(KEY_THEME_MODE, null)),
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
        seedColor = SeedColor.fromName(prefs.getString(KEY_SEED_COLOR, null)),
        amoled = prefs.getBoolean(KEY_AMOLED, false),
        font = FontFamilyOption.fromName(prefs.getString(KEY_FONT, null)),
        frostedBlur = prefs.getBoolean(KEY_FROSTED_BLUR, true),
        blurRadius = prefs.getFloat(KEY_BLUR_RADIUS, 20f),
        blurOpacity = prefs.getFloat(KEY_BLUR_OPACITY, 0.72f),
        haptics = prefs.getBoolean(KEY_HAPTICS, true),
        density = Density.fromName(prefs.getString(KEY_DENSITY, null)),
        animationSpeed = prefs.getFloat(KEY_ANIMATION_SPEED, 1f),
    )

    private fun persist(value: AppearanceState) {
        prefs.edit()
            .putString(KEY_THEME_MODE, value.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, value.dynamicColor)
            .putString(KEY_SEED_COLOR, value.seedColor.name)
            .putBoolean(KEY_AMOLED, value.amoled)
            .putString(KEY_FONT, value.font.name)
            .putBoolean(KEY_FROSTED_BLUR, value.frostedBlur)
            .putFloat(KEY_BLUR_RADIUS, value.blurRadius)
            .putFloat(KEY_BLUR_OPACITY, value.blurOpacity)
            .putBoolean(KEY_HAPTICS, value.haptics)
            .putString(KEY_DENSITY, value.density.name)
            .putFloat(KEY_ANIMATION_SPEED, value.animationSpeed)
            .apply()
        _state.value = value
        AppMotionSpeed.value = value.animationSpeed
    }

    companion object {
        private const val PREFS = "talex.appearance"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_SEED_COLOR = "seed_color"
        private const val KEY_AMOLED = "amoled"
        private const val KEY_FONT = "font"
        private const val KEY_FROSTED_BLUR = "frosted_blur"
        private const val KEY_BLUR_RADIUS = "blur_radius"
        private const val KEY_BLUR_OPACITY = "blur_opacity"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_DENSITY = "density"
        private const val KEY_ANIMATION_SPEED = "animation_speed"
    }
}
