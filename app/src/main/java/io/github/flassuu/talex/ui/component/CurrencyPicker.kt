package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.money.CurrencyCode
import java.util.Locale

/**
 * A currency field that opens a searchable ISO 4217 picker. The six common
 * currencies come first; every other code the platform knows follows.
 */
@Composable
fun CurrencySelector(
    selected: CurrencyCode,
    onSelect: (CurrencyCode) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.account_currency_label),
    enabled: Boolean = true,
    currencies: List<CurrencyCode>? = null,
    hint: String? = null,
) {
    var showDialog by remember { mutableStateOf(false) }
    TalexPickerField(
        label = label,
        value = "${selected.value} – ${selected.displayName()}",
        onClick = { showDialog = true },
        modifier = modifier,
        enabled = enabled,
    )
    if (showDialog) {
        CurrencyPickerDialog(
            selected = selected,
            onSelect = {
                onSelect(it)
                showDialog = false
            },
            onDismiss = { showDialog = false },
            currencies = currencies,
            hint = hint,
        )
    }
}

@Composable
fun CurrencyPickerDialog(
    selected: CurrencyCode,
    onSelect: (CurrencyCode) -> Unit,
    onDismiss: () -> Unit,
    currencies: List<CurrencyCode>? = null,
    hint: String? = null,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, currencies) {
        val all = currencies ?: CurrencyCode.all
        val ordered = when {
            currencies != null -> currencies
            query.isBlank() -> CurrencyCode.common + all.filter { it !in CurrencyCode.common }
            else -> all
        }
        if (query.isBlank()) {
            ordered
        } else {
            ordered.filter { code ->
                code.value.contains(query, ignoreCase = true) ||
                    code.displayName().contains(query, ignoreCase = true)
            }
        }
    }
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.currency_picker_title)) },
        text = {
            Column {
                TalexTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(R.string.currency_search_label),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                TalexSegmentedGroup(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    filtered.forEachIndexed { index, code ->
                        SegmentedListItem(
                            title = code.value,
                            subtitle = code.displayName(Locale.getDefault()) + " · " + code.symbol,
                            index = index,
                            count = filtered.size,
                            trailingContent = if (code == selected) {
                                { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(20.dp)) }
                            } else {
                                null
                            },
                            showChevron = false,
                            onClick = { onSelect(code) },
                        )
                    }
                }
                if (hint != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel_action)) }
        },
    )
}
