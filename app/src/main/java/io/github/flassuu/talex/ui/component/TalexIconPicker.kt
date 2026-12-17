package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.IconGroup
import io.github.flassuu.talex.core.appearance.TalexIcon

/**
 * The shared grouped icon picker used by categories, accounts and labels. Icons
 * are grouped so a long list stays scannable, and "no icon" is always available.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TalexIconPicker(
    selected: String?,
    accent: Color,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tile = 44.dp
    val border = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TalexIcon.grouped().forEach { (group, icons) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(group.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (group == IconGroup.FOOD) {
                        val noneActive = selected == null
                        Box(
                            modifier = Modifier
                                .size(tile)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (noneActive) {
                                        accent.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                )
                                .border(
                                    width = if (noneActive) 2.dp else 1.dp,
                                    color = if (noneActive) accent else border,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelect(null) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.category_icon_none),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    icons.forEach { icon ->
                        val active = selected == icon.key
                        Box(
                            modifier = Modifier
                                .size(tile)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) {
                                        accent.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                )
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) accent else border,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelect(if (active) null else icon.key) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon.vector,
                                contentDescription = stringResource(icon.labelRes),
                                tint = if (active) accent
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A compact icon field: the current icon preview with a pencil button that opens
 * the grouped icon menu in a bottom sheet, keeping edit dialogs short.
 */
@Composable
fun TalexIconField(
    selected: String?,
    accent: Color,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val icon = TalexIcon.fromKey(selected)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { open = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (icon != null) accent.copy(alpha = 0.20f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon.vector,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = if (icon != null) {
                stringResource(icon.labelRes)
            } else {
                stringResource(R.string.category_icon_none)
            },
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { open = true }) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.icon_picker_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (open) {
        TalexSheet(
            onDismiss = { open = false },
            title = stringResource(R.string.icon_picker_title),
            scrollable = true,
        ) {
            TalexIconPicker(
                selected = selected,
                accent = accent,
                onSelect = { key ->
                    onSelect(key)
                    open = false
                },
            )
        }
    }
}
