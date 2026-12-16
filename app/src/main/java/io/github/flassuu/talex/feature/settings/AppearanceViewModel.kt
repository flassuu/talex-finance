package io.github.flassuu.talex.feature.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.core.appearance.AppearanceState
import io.github.flassuu.talex.core.appearance.Density
import io.github.flassuu.talex.core.appearance.FontFamilyOption
import io.github.flassuu.talex.core.appearance.SeedColor
import io.github.flassuu.talex.core.appearance.ThemeMode
import io.github.flassuu.talex.data.preferences.AppearancePreferences
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val preferences: AppearancePreferences,
) : ViewModel() {

    val state: StateFlow<AppearanceState> = preferences.state

    fun setThemeMode(value: ThemeMode) = preferences.setThemeMode(value)

    fun setDynamicColor(value: Boolean) = preferences.setDynamicColor(value)

    fun setSeedColor(value: SeedColor) = preferences.setSeedColor(value)

    fun setAmoled(value: Boolean) = preferences.setAmoled(value)

    fun setFont(value: FontFamilyOption) = preferences.setFont(value)

    fun setFrostedBlur(value: Boolean) = preferences.setFrostedBlur(value)

    fun setBlurRadius(value: Float) = preferences.setBlurRadius(value)

    fun setBlurOpacity(value: Float) = preferences.setBlurOpacity(value)

    fun setHaptics(value: Boolean) = preferences.setHaptics(value)

    fun setDensity(value: Density) = preferences.setDensity(value)

    fun setAnimationSpeed(value: Float) = preferences.setAnimationSpeed(value)
}
