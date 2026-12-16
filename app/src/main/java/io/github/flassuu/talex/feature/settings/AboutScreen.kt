package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSheet
import kotlinx.coroutines.launch

private const val REPOSITORY_URL = "https://github.com/flassuu/talex-finance"
private const val DEVELOPER_URL = "https://github.com/flassuu"
private const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val paddings = LocalTalexPaddings.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
    }
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val hostState = remember { SnackbarHostState() }
    var showLicense by remember { mutableStateOf(false) }
    val comingSoon = stringResource(R.string.about_coming_soon)

    fun comingSoonAction() {
        scope.launch { hostState.showTalexSnackbar(comingSoon) }
    }

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onBack = onBack,
            )
        },
        snackbarHost = { TalexSnackbarHost(hostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = paddings.medium)
                .padding(bottom = DockClearance),
            verticalArrangement = Arrangement.spacedBy(paddings.small),
        ) {
            SettingsSection(stringResource(R.string.settings_section_app))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(paddings.medium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .padding(0.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(14.dp).size(36.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(paddings.medium))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_version,
                                versionName.orEmpty(),
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    FilledTonalIconButton(onClick = { uriHandler.openUri(REPOSITORY_URL) }) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = stringResource(R.string.about_source),
                        )
                    }
                }
            }

            SettingsSection(stringResource(R.string.settings_section_developer))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(paddings.medium)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(14.dp).size(36.dp),
                            )
                        }
                        Spacer(Modifier.width(paddings.medium))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "flassuu",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = stringResource(R.string.about_developer_role),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { uriHandler.openUri(DEVELOPER_URL) },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = stringResource(R.string.about_developer),
                            )
                        }
                    }
                }
            }

            SettingsSection(stringResource(R.string.settings_section_support))

            TalexSegmentedGroup {
                SegmentedListItem(
                    title = stringResource(R.string.about_support_title),
                    subtitle = stringResource(R.string.about_support_hint),
                    index = 0,
                    count = 2,
                    leadingIcon = Icons.Outlined.FavoriteBorder,
                    onClick = ::comingSoonAction,
                )
                SegmentedListItem(
                    title = stringResource(R.string.about_translate),
                    subtitle = stringResource(R.string.about_translate_hint),
                    index = 1,
                    count = 2,
                    leadingIcon = Icons.Outlined.Language,
                    onClick = ::comingSoonAction,
                )
            }

            TalexSegmentedGroup {
                SegmentedListItem(
                    title = stringResource(R.string.about_license_title),
                    subtitle = stringResource(R.string.about_license_hint),
                    index = 0,
                    count = 1,
                    leadingIcon = Icons.Outlined.Gavel,
                    showChevron = false,
                    onClick = { showLicense = true },
                )
            }
        }
    }

    if (showLicense) {
        TalexSheet(
            onDismiss = { showLicense = false },
            title = stringResource(R.string.about_license_sheet_title),
            fullHeight = true,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.about_license_sheet_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { uriHandler.openUri(LICENSE_URL) }) {
                    Text(stringResource(R.string.about_view_license))
                }
            }
        }
    }
}
