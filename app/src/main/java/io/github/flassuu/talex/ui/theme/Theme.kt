package io.github.flassuu.talex.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import io.github.flassuu.talex.core.appearance.AppearanceState
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.core.appearance.ThemeMode
import io.github.flassuu.talex.core.appearance.rememberTalexPaddings

/**
 * The Material 3 Expressive theme. Theme mode, seed color, dynamic color,
 * AMOLED, font family, density and frosted blur come from [appearance].
 *
 * A seed tints the whole tonal palette (accents, neutrals, backgrounds and
 * every surface container), not just the accent roles. Dynamic color still uses
 * the platform palette.
 */
@Composable
fun TalexTheme(
    appearance: AppearanceState = AppearanceState(),
    content: @Composable () -> Unit,
) {
    val darkTheme = when (appearance.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = remember(
        appearance.dynamicColor,
        appearance.seedColor,
        appearance.amoled,
        darkTheme,
        context,
    ) {
        talexColorScheme(
            seed = Color(appearance.seedColor.argb),
            darkTheme = darkTheme,
            dynamicColor = appearance.dynamicColor,
            amoled = appearance.amoled,
            context = context,
        )
    }
    val typography = remember(appearance.font) { talexTypography(appearance.font) }
    val paddings = rememberTalexPaddings(appearance.density)
    val view = LocalView.current
    val windowBackground = colorScheme.background.toArgb()
    SideEffect {
        // Keep the window behind the transparent system bars on the active theme
        // colour, including after an Activity recreation for a language change.
        view.context.findActivity()?.window?.setBackgroundDrawable(
            ColorDrawable(windowBackground),
        )
    }
    CompositionLocalProvider(
        LocalFrostedBlurEnabled provides appearance.frostedBlur,
        LocalFrostedBlurRadius provides appearance.blurRadius,
        LocalFrostedTintAlpha provides appearance.blurOpacity,
        LocalTalexPaddings provides paddings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = TalexShapes,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun talexColorScheme(
    seed: Color,
    darkTheme: Boolean,
    dynamicColor: Boolean,
    amoled: Boolean,
    context: android.content.Context,
): ColorScheme {
    val scheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        if (darkTheme) talexDarkScheme(seed) else talexLightScheme(seed)
    }
    return if (darkTheme && amoled) scheme.pureBlack() else scheme
}
