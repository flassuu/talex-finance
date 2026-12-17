package io.github.flassuu.talex.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.preferences.SortPreferences

/** The app-wide sort preferences, provided by the shell (Phase 9.4). */
val LocalSortPreferences = staticCompositionLocalOf<SortPreferences?> { null }

/** One choice in a list's sort menu. */
data class ListSortOption(val key: String, @StringRes val labelRes: Int)

/** The selected key of one list, persisted per screen and remembered in state. */
@Stable
class ListSortState internal constructor(
    initialKey: String,
    val options: List<ListSortOption>,
    private val onSelect: (String) -> Unit,
) {
    var key by mutableStateOf(initialKey)
        private set

    fun select(value: String) {
        if (value == key) return
        key = value
        onSelect(value)
    }
}

/**
 * Remembers the sort of [screen], restoring the persisted key or falling back to
 * [default] when nothing valid is stored.
 */
@Composable
fun rememberListSort(
    screen: String,
    options: List<ListSortOption>,
    default: String,
): ListSortState {
    val preferences = LocalSortPreferences.current
    return remember(screen, default, preferences) {
        val stored = preferences?.get(screen, default)
        val initial = if (options.any { it.key == stored }) stored ?: default else default
        ListSortState(initial, options) { preferences?.set(screen, it) }
    }
}

/** The shared sort action: a top-bar icon that opens a checkable menu. */
@Composable
fun SortMenuButton(
    state: ListSortState,
    modifier: Modifier = Modifier,
    showBackground: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        TalexTopBarActionButton(
            icon = Icons.Outlined.Sort,
            contentDescription = stringResource(R.string.sort_action),
            onClick = { open = true },
            showBackground = showBackground,
        )
        if (open) {
            TalexSheet(
                onDismiss = { open = false },
                title = stringResource(R.string.sort_action),
            ) {
                TalexSegmentedGroup {
                    state.options.forEachIndexed { index, option ->
                        val selected = state.key == option.key
                        SegmentedListItem(
                            title = stringResource(option.labelRes),
                            index = index,
                            count = state.options.size,
                            selected = selected,
                            showChevron = false,
                            trailingContent = if (selected) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = {
                                state.select(option.key)
                                open = false
                            },
                        )
                    }
                }
            }
        }
    }
}
