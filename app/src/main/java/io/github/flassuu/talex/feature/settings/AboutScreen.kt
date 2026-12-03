package io.github.flassuu.talex.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSettingCard
import kotlinx.coroutines.launch

private const val REPOSITORY_URL = "https://github.com/flassuu/talex-finance"
private const val LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"
private const val DEVELOPER_URL = "https://github.com/flassuu"

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()
    }
    val uriHandler = LocalUriHandler.current
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val comingSoon = stringResource(R.string.about_coming_soon)

    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(hostState) },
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
                    text = stringResource(R.string.settings_version, versionName.orEmpty()),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.about_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TalexSettingCard {
                Text(
                    text = stringResource(R.string.about_license_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.about_license_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { uriHandler.openUri(LICENSE_URL) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.about_view_license))
                }
            }

            TalexSegmentedGroup {
                SegmentedListItem(
                    title = stringResource(R.string.about_source),
                    index = 0,
                    count = 3,
                    leadingIcon = Icons.Outlined.Code,
                    onClick = { uriHandler.openUri(REPOSITORY_URL) },
                )
                SegmentedListItem(
                    title = stringResource(R.string.about_developer),
                    index = 1,
                    count = 3,
                    leadingIcon = Icons.Outlined.Person,
                    onClick = { uriHandler.openUri(DEVELOPER_URL) },
                )
                SegmentedListItem(
                    title = stringResource(R.string.about_translate),
                    index = 2,
                    count = 3,
                    leadingIcon = Icons.Outlined.Language,
                    onClick = { scope.launch { hostState.showSnackbar(comingSoon) } },
                )
            }

            OutlinedButton(
                onClick = { scope.launch { hostState.showSnackbar(comingSoon) } },
                modifier = Modifier.fillMaxWidth(),
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                )
                Text(
                    text = stringResource(R.string.about_donate),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}
