package io.github.flassuu.talex.feature.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.locale.AppLanguage
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.FlagIcon
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSheet

@Composable
fun LanguageSettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val paddings = LocalTalexPaddings.current
    var sheetOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_language_title),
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
                .padding(horizontal = paddings.medium)
                .padding(bottom = DockClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsSection(stringResource(R.string.settings_section_language))

            TalexSegmentedGroup {
                SegmentedListItem(
                    title = stringResource(state.language.labelRes()),
                    subtitle = stringResource(R.string.settings_language_hint),
                    index = 0,
                    count = 1,
                    leadingContent = { FlagIcon(state.language) },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    showChevron = false,
                    onClick = { sheetOpen = true },
                )
            }
        }
    }

    if (sheetOpen) {
        TalexSheet(
            onDismiss = { sheetOpen = false },
            title = stringResource(R.string.choose_language),
            fullHeight = true,
        ) {
            TalexSegmentedGroup {
                AppLanguage.entries.forEachIndexed { index, language ->
                    SegmentedListItem(
                        title = stringResource(language.labelRes()),
                        index = index,
                        count = AppLanguage.entries.size,
                        leadingContent = { FlagIcon(language) },
                        trailingContent = if (state.language == language) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            null
                        },
                        showChevron = false,
                        onClick = {
                            sheetOpen = false
                            if (state.language != language) {
                                viewModel.setLanguage(language)
                                activity?.recreate()
                            }
                        },
                    )
                }
            }
        }
    }
}
