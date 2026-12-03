package io.github.flassuu.talex.feature.settings

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.FontFamilyOption
import io.github.flassuu.talex.core.appearance.SeedColor
import io.github.flassuu.talex.core.appearance.ThemeMode
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedSwitchItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.TalexSettingCard

@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_appearance_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onBack = onBack,
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = DockClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TalexSettingCard {
                Text(
                    text = stringResource(R.string.appearance_theme),
                    style = MaterialTheme.typography.titleMedium,
                )
                TalexSegmentedPicker(
                    options = ThemeMode.entries,
                    selected = state.themeMode,
                    label = { themeModeLabel(it) },
                    onSelect = viewModel::setThemeMode,
                )
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.appearance_dynamic_color),
                    subtitle = stringResource(R.string.appearance_dynamic_color_hint),
                    checked = state.dynamicColor,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            viewModel.setSeedColor(SeedColor.entries.first())
                            viewModel.setDynamicColor(true)
                        } else {
                            viewModel.setDynamicColor(false)
                        }
                    },
                    index = 0,
                    count = 1,
                )
            }

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.appearance_color_scheme),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.appearance_color_scheme_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ColorSchemeRow(
                    dynamicSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    dynamic = state.dynamicColor,
                    selected = state.seedColor,
                    onSelectDynamic = {
                        viewModel.setSeedColor(SeedColor.entries.first())
                        viewModel.setDynamicColor(true)
                    },
                    onSelectSeed = { seed ->
                        viewModel.setDynamicColor(false)
                        viewModel.setSeedColor(seed)
                    },
                )
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.appearance_amoled),
                    subtitle = stringResource(R.string.appearance_amoled_hint),
                    checked = state.amoled,
                    onCheckedChange = viewModel::setAmoled,
                    index = 0,
                    count = 1,
                )
            }

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.appearance_font),
                    style = MaterialTheme.typography.titleMedium,
                )
                TalexSegmentedPicker(
                    options = FontFamilyOption.entries,
                    selected = state.font,
                    label = { fontLabel(it) },
                    onSelect = viewModel::setFont,
                )
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.appearance_blur),
                    subtitle = stringResource(R.string.appearance_blur_hint),
                    checked = state.frostedBlur,
                    onCheckedChange = viewModel::setFrostedBlur,
                    index = 0,
                    count = 1,
                )
            }

            TalexSegmentedGroup {
                SegmentedSwitchItem(
                    title = stringResource(R.string.appearance_haptics),
                    subtitle = stringResource(R.string.appearance_haptics_hint),
                    checked = state.haptics,
                    onCheckedChange = viewModel::setHaptics,
                    index = 0,
                    count = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSchemeRow(
    dynamicSupported: Boolean,
    dynamic: Boolean,
    selected: SeedColor,
    onSelectDynamic: () -> Unit,
    onSelectSeed: (SeedColor) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (dynamicSupported) {
            val active = dynamic
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary,
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.primary,
                            ),
                        ),
                    )
                    .border(
                        width = if (active) 3.dp else 1.dp,
                        color = if (active) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .clickable(onClick = onSelectDynamic),
            )
        }
        SeedColor.entries.forEach { seed ->
            val active = seed == selected && (!dynamic || !dynamicSupported)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(seed.argb))
                    .border(
                        width = if (active) 3.dp else 1.dp,
                        color = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .clickable { onSelectSeed(seed) },
            )
        }
    }
}

@Composable
private fun themeModeLabel(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.appearance_theme_system
        ThemeMode.LIGHT -> R.string.appearance_theme_light
        ThemeMode.DARK -> R.string.appearance_theme_dark
    },
)

@Composable
private fun fontLabel(font: FontFamilyOption): String = stringResource(
    when (font) {
        FontFamilyOption.EXPRESSIVE -> R.string.appearance_font_expressive
        FontFamilyOption.JAKARTA -> R.string.appearance_font_jakarta
        FontFamilyOption.MANROPE -> R.string.appearance_font_manrope
        FontFamilyOption.SYSTEM -> R.string.appearance_font_system
    },
)
