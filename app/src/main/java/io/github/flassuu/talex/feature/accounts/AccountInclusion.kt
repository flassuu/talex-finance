package io.github.flassuu.talex.feature.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R

/**
 * The two account inclusion switches shared by the create and edit account
 * dialogs (ADR-0060): Total balance and Analytics balance.
 */
@Composable
internal fun AccountInclusionSwitches(
    includeInTotalBalance: Boolean,
    includeInAnalytics: Boolean,
    onIncludeInTotalBalanceChange: (Boolean) -> Unit,
    onIncludeInAnalyticsChange: (Boolean) -> Unit,
    archived: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AccountInclusionSwitch(
            title = stringResource(R.string.account_include_total_balance),
            subtitle = stringResource(R.string.account_include_total_balance_hint),
            checked = includeInTotalBalance,
            onCheckedChange = onIncludeInTotalBalanceChange,
        )
        AccountInclusionSwitch(
            title = stringResource(R.string.account_include_analytics),
            subtitle = stringResource(R.string.account_include_analytics_hint),
            checked = includeInAnalytics,
            onCheckedChange = onIncludeInAnalyticsChange,
        )
        if (archived) {
            Text(
                text = stringResource(R.string.account_inclusion_archived_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountInclusionSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}
