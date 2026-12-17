package io.github.flassuu.talex.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.motion.tactilePressable

/** The corner geometry of one item inside a segmented stack (`product/ux.md` 4.2). */
fun segmentShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 4.dp,
        bottomEnd = 4.dp,
    )

    index == count - 1 -> RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomStart = 20.dp,
        bottomEnd = 20.dp,
    )

    else -> RoundedCornerShape(4.dp)
}

/** A stack of related rows separated by the `2.dp` segmented gap. */
@Composable
fun TalexSegmentedGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/**
 * A row surface whose corners round out on press or hover, matching the
 * settings list. Used by the transaction, account, budget and goal rows so the
 * whole app reacts to touch the same way.
 */
@Composable
fun TalexMorphSurface(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val active = pressed || hovered
    val restTop = if (count <= 1 || index == 0) 20.dp else 4.dp
    val restBottom = if (count <= 1 || index == count - 1) 20.dp else 4.dp
    val topStart by animateDpAsState(if (active) 24.dp else restTop, label = "morphTopStart")
    val topEnd by animateDpAsState(if (active) 24.dp else restTop, label = "morphTopEnd")
    val bottomStart by animateDpAsState(if (active) 24.dp else restBottom, label = "morphBottomStart")
    val bottomEnd by animateDpAsState(if (active) 24.dp else restBottom, label = "morphBottomEnd")
    val shape = RoundedCornerShape(topStart, topEnd, bottomStart, bottomEnd)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            interactionSource = interaction,
            content = { content() },
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth().hoverable(interaction),
            shape = shape,
            color = color,
            content = { content() },
        )
    }
}

/** A settings-style row inside a [TalexSegmentedGroup]. */
@Composable
fun SegmentedListItem(
    title: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
) {
    val paddings = LocalTalexPaddings.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val active = pressed || hovered
    val restTop = if (count <= 1 || index == 0) 20.dp else 4.dp
    val restBottom = if (count <= 1 || index == count - 1) 20.dp else 4.dp
    val topStart by animateDpAsState(if (active) 24.dp else restTop, label = "itemTopStart")
    val topEnd by animateDpAsState(if (active) 24.dp else restTop, label = "itemTopEnd")
    val bottomStart by animateDpAsState(if (active) 24.dp else restBottom, label = "itemBottomStart")
    val bottomEnd by animateDpAsState(if (active) 24.dp else restBottom, label = "itemBottomEnd")
    val shape = RoundedCornerShape(topStart, topEnd, bottomStart, bottomEnd)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
            )
            .then(if (onClick != null) Modifier.hoverable(interaction) else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .heightIn(min = 56.dp)
            .padding(
                horizontal = paddings.medium,
                vertical = paddings.small + paddings.tiny,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(Modifier.width(14.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingContent != null) {
            Spacer(Modifier.width(8.dp))
            trailingContent()
        } else if (trailingText != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        if (showChevron && onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** A connected pill picker used for theme modes, fonts and other short lists. */
@Composable
fun <T> TalexSegmentedPicker(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .selectableGroup()
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Text(
                text = label(option),
                style = MaterialTheme.typography.labelLarge,
                color = if (active) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    )
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(option) },
                    )
                    .padding(vertical = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

/** A high-contrast metric tile with an optional share bar. */
@Composable
fun MetricTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    share: Float? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    valueStyle: TextStyle = MaterialTheme.typography.headlineSmall,
    onClick: (() -> Unit)? = null,
) {
    val paddings = LocalTalexPaddings.current
    val haptics = LocalTalexHaptics.current
    val clickModifier = if (onClick != null) {
        Modifier.tactilePressable(role = Role.Button) {
            haptics?.perform(Feel.Tap)
            onClick()
        }
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(containerColor)
            .then(clickModifier)
            .padding(paddings.medium),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = contentColor,
        )
        Text(
            text = value,
            style = valueStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.amountSemantics(),
            autoSize = TextAutoSize.StepBased(
                minFontSize = 14.sp,
                maxFontSize = 24.sp,
                stepSize = 1.sp,
            ),
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.8f),
                maxLines = 2,
            )
        }
        if (share != null) {
            Spacer(Modifier.size(6.dp))
            val clamped = share.coerceIn(0f, 1f)
            // A tiny non-zero share stays visible instead of collapsing to a dot.
            val visibleShare = if (clamped > 0f) clamped.coerceAtLeast(0.04f) else 0f
            LinearProgressIndicator(
                progress = { visibleShare },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = contentColor,
                trackColor = contentColor.copy(alpha = 0.2f),
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
        }
    }
}

/** An empty state with an optional recovery action. */
@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val paddings = LocalTalexPaddings.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(paddings.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
        )
        Text(text = title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction, shape = CircleShape) {
                Text(actionLabel)
            }
        }
    }
}

/** A switch row inside a [TalexSegmentedGroup]. */
@Composable
fun SegmentedSwitchItem(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val paddings = LocalTalexPaddings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(segmentShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = paddings.medium, vertical = paddings.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A standalone tonal container for a labelled control block. */
@Composable
fun TalexSettingCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val paddings = LocalTalexPaddings.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(paddings.medium),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}
