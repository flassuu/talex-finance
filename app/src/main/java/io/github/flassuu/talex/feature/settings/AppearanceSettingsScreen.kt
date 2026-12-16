package io.github.flassuu.talex.feature.settings

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.Density
import io.github.flassuu.talex.core.appearance.FontFamilyOption
import io.github.flassuu.talex.core.appearance.SeedColor
import io.github.flassuu.talex.core.appearance.ThemeMode
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedSwitchItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.TalexSettingCard
import io.github.flassuu.talex.ui.navigation.LocalDockScrollState
import kotlin.math.roundToInt

@Composable
fun AppearanceSettingsScreen(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dockScroll = LocalDockScrollState.current
    // Changing a setting brings the dock back if a scroll had hidden it.
    LaunchedEffect(state) { dockScroll?.show() }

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
            AppearanceSection(stringResource(R.string.appearance_section_colors))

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

            AppearanceSection(stringResource(R.string.appearance_section_effects))

            BlurSettings(
                enabled = state.frostedBlur,
                radius = state.blurRadius,
                opacity = state.blurOpacity,
                onEnabledChange = viewModel::setFrostedBlur,
                onRadiusChange = viewModel::setBlurRadius,
                onOpacityChange = viewModel::setBlurOpacity,
            )

            AppearanceSection(stringResource(R.string.appearance_section_interface))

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

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.appearance_density),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.appearance_density_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexSegmentedPicker(
                    options = Density.entries,
                    selected = state.density,
                    label = { densityLabel(it) },
                    onSelect = viewModel::setDensity,
                )
            }

            AppearanceSection(stringResource(R.string.appearance_section_motion))

            TalexSettingCard {
                AnimationSpeedRow(
                    value = state.animationSpeed,
                    onValueChange = viewModel::setAnimationSpeed,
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

@Composable
private fun AppearanceSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
    )
}

private val AnimationSpeeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f, 2.5f)

/**
 * The global animation speed: a six-stop slider (0.75x, 1x, 1.25x, 1.5x, 2x,
 * 2.5x) that scales every animation in the app through the composition's
 * MotionDurationScale.
 */
@Composable
private fun AnimationSpeedRow(
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val index = AnimationSpeeds.indices
        .minByOrNull { kotlin.math.abs(AnimationSpeeds[it] - value) } ?: 1
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.appearance_animation_speed),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.appearance_animation_speed_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(
                    R.string.appearance_animation_speed_value,
                    formatAnimationSpeed(AnimationSpeeds[index]),
                ),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = index.toFloat(),
            onValueChange = { raw ->
                val next = raw.roundToInt().coerceIn(AnimationSpeeds.indices)
                if (AnimationSpeeds[next] != value) onValueChange(AnimationSpeeds[next])
            },
            valueRange = 0f..AnimationSpeeds.lastIndex.toFloat(),
            steps = AnimationSpeeds.size - 2,
        )
    }
}

private fun formatAnimationSpeed(value: Float): String =
    if (value == value.toInt().toFloat()) {
        value.toInt().toString()
    } else {
        value.toString().trimEnd('0').trimEnd('.')
    }

/**
 * The frosted-blur row: the switch is the main control and, while it is on, the
 * strength and opacity sliders appear automatically below it.
 */
@Composable
private fun BlurSettings(
    enabled: Boolean,
    radius: Float,
    opacity: Float,
    onEnabledChange: (Boolean) -> Unit,
    onRadiusChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
) {
    TalexSettingCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.appearance_blur),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.appearance_blur_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = enabled, onCheckedChange = onEnabledChange)
        }
        AnimatedVisibility(
            visible = enabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BlurSliderRow(
                    label = stringResource(R.string.appearance_blur_strength),
                    valueLabel = "${radius.roundToInt()} dp",
                    value = radius,
                    range = 0f..48f,
                    onValueChange = onRadiusChange,
                )
                BlurSliderRow(
                    label = stringResource(R.string.appearance_blur_opacity),
                    valueLabel = "${(opacity * 100).roundToInt()}%",
                    value = opacity,
                    range = 0.2f..1f,
                    onValueChange = onOpacityChange,
                )
            }
        }
    }
}

@Composable
private fun BlurSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}

@Composable
private fun ColorSchemeRow(
    dynamicSupported: Boolean,
    dynamic: Boolean,
    selected: SeedColor,
    onSelectDynamic: () -> Unit,
    onSelectSeed: (SeedColor) -> Unit,
) {
    androidx.compose.foundation.lazy.LazyRow(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp),
    ) {
        if (dynamicSupported) {
            item {
                ColorChip(
                    selected = dynamic,
                    container = if (dynamic) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    content = if (dynamic) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    label = stringResource(R.string.appearance_color_dynamic),
                    icon = if (dynamic) {
                        androidx.compose.material.icons.Icons.Outlined.Check
                    } else {
                        androidx.compose.material.icons.Icons.Outlined.Palette
                    },
                    alwaysShowLabel = true,
                    onClick = onSelectDynamic,
                )
            }
        }
        itemsIndexed(SeedColor.entries) { _, seed ->
            val checked = !dynamic && seed == selected
            ColorChip(
                selected = checked,
                container = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color(seed.argb)
                },
                content = if (checked) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                label = stringResource(seedLabel(seed)),
                icon = androidx.compose.material.icons.Icons.Outlined.Check,
                alwaysShowLabel = false,
                onClick = { if (!checked) onSelectSeed(seed) },
            )
        }
    }
}

@Composable
private fun ColorChip(
    selected: Boolean,
    container: Color,
    content: Color,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    alwaysShowLabel: Boolean,
    onClick: () -> Unit,
) {
    val corner by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 50f else 22f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.72f,
            stiffness = 520f,
        ),
        label = "colorChipCorner",
    )
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(percent = corner.toInt()),
        color = container,
        contentColor = content,
        modifier = Modifier
            .height(40.dp)
            .widthIn(min = 40.dp)
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (selected || alwaysShowLabel) 14.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selected || alwaysShowLabel) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(text = label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun seedLabel(seed: SeedColor): Int = when (seed) {
    SeedColor.RED -> R.string.appearance_color_red
    SeedColor.ROSE -> R.string.appearance_color_rose
    SeedColor.PURPLE -> R.string.appearance_color_purple
    SeedColor.INDIGO -> R.string.appearance_color_indigo
    SeedColor.BLUE -> R.string.appearance_color_blue
    SeedColor.CYAN -> R.string.appearance_color_cyan
    SeedColor.TEAL -> R.string.appearance_color_teal
    SeedColor.GREEN -> R.string.appearance_color_green
    SeedColor.CHARTREUSE -> R.string.appearance_color_chartreuse
    SeedColor.YELLOW -> R.string.appearance_color_yellow
    SeedColor.ORANGE -> R.string.appearance_color_orange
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

@Composable
private fun densityLabel(density: Density): String = stringResource(
    when (density) {
        Density.COMFY -> R.string.appearance_density_comfy
        Density.COZY -> R.string.appearance_density_cozy
        Density.COMPACT -> R.string.appearance_density_compact
    },
)
