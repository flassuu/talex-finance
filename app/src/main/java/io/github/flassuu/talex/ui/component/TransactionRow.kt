package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * One transaction row shared by the transaction list and the account history,
 * so both screens read the same (segmented card, category-coloured icon tile,
 * signed amount, chevron when the row opens an editor).
 */
@Composable
fun TalexTransactionRow(
    entry: Entry,
    accountName: String?,
    category: Category?,
    categoryColor: Color?,
    onClick: (() -> Unit)?,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    labels: List<String> = emptyList(),
) {
    val typeLabel = entryTypeLabel(entry.type)
    val categoryLabel = category?.let { categoryDisplayName(it) }
    val description = when (entry.type) {
        EntryType.OPENING -> stringResource(R.string.entry_opening_description)
        EntryType.ADJUSTMENT -> stringResource(R.string.entry_adjustment_description)
        else -> entry.description.ifBlank { stringResource(R.string.no_description) }
    }
    val scheme = MaterialTheme.colorScheme
    val categoryGlyph = talexIconVector(category?.icon)
    val icon = categoryGlyph ?: when (entry.type) {
        EntryType.INCOME -> Icons.Rounded.SouthWest
        EntryType.EXPENSE -> Icons.Rounded.NorthEast
        EntryType.TRANSFER -> Icons.Rounded.SwapHoriz
        EntryType.REFUND -> Icons.Rounded.Undo
        EntryType.OPENING -> Icons.Rounded.Flag
        EntryType.ADJUSTMENT -> Icons.Rounded.Tune
    }
    val iconContainer = when {
        categoryColor != null -> categoryColor.copy(alpha = 0.22f)
        entry.type == EntryType.INCOME -> scheme.primaryContainer
        entry.type == EntryType.EXPENSE -> scheme.secondaryContainer
        entry.type == EntryType.TRANSFER -> scheme.tertiaryContainer
        else -> scheme.surfaceContainerHighest
    }
    val iconColor = when {
        categoryColor != null -> categoryColor
        entry.type == EntryType.INCOME -> scheme.onPrimaryContainer
        entry.type == EntryType.EXPENSE -> scheme.onSecondaryContainer
        entry.type == EntryType.TRANSFER -> scheme.onTertiaryContainer
        else -> scheme.onSurfaceVariant
    }
    val amountColor = when (entry.type) {
        EntryType.INCOME -> scheme.primary
        EntryType.TRANSFER, EntryType.REFUND -> scheme.onSurfaceVariant
        else -> scheme.onSurface
    }

    TalexMorphSurface(
        index = index,
        count = count,
        modifier = modifier,
        color = scheme.surfaceContainer,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = buildString {
                    if (typeLabel != description) append(typeLabel)
                    accountName?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                    categoryLabel?.let {
                        if (isNotEmpty()) append(" · ")
                        append(it)
                    }
                    if (labels.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append(labels.joinToString(", "))
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = formatMoney(entry.amount),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = amountColor,
                maxLines = 1,
                modifier = Modifier.amountSemantics(),
            )
            if (onClick != null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** The date row above a group of transactions, with the day's signed net. */
@Composable
fun TalexDayHeader(day: LocalDate, net: Money?) {
    val locale = Locale.getDefault()
    val dayLabel = remember(day, locale) {
        day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayLabel,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (net != null) {
            Text(
                text = formatMoney(net),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = when {
                    net.isNegative -> MaterialTheme.colorScheme.error
                    net.isZero -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.amountSemantics(),
            )
        }
    }
}

/** Opens the shared entry editor, or nothing for system entries. */
fun transactionClick(
    entry: Entry,
    onOpenEntry: (String) -> Unit,
): (() -> Unit)? = when (entry.type) {
    EntryType.OPENING, EntryType.ADJUSTMENT -> null
    else -> ({ onOpenEntry(entry.id) })
}

/** The category colour for a row, or null for types without a category. */
fun entryCategoryColor(entry: Entry, colors: Map<String, Long>): Color? {
    if (entry.type == EntryType.TRANSFER ||
        entry.type == EntryType.OPENING ||
        entry.type == EntryType.ADJUSTMENT
    ) {
        return null
    }
    val id = entry.categoryId ?: entry.lines.firstOrNull()?.categoryId ?: return null
    return colors[id]?.let { Color(it) }
}
