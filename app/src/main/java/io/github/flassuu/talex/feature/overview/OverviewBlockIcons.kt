package io.github.flassuu.talex.feature.overview

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.flassuu.talex.data.preferences.OverviewBlock

/** The single icon per Overview block, shared by the tiles and the layout editor. */
internal fun overviewBlockIcon(block: OverviewBlock): ImageVector = when (block) {
    OverviewBlock.NET_WORTH -> Icons.Outlined.AccountBalance
    OverviewBlock.CAPITAL -> Icons.Outlined.AccountBalanceWallet
    OverviewBlock.CAPITAL_PROFILE -> Icons.Outlined.PieChart
    OverviewBlock.CASH_FLOW -> Icons.Outlined.SwapHoriz
    OverviewBlock.CATEGORIES -> Icons.Outlined.Category
    OverviewBlock.INVESTMENTS -> Icons.Outlined.TrendingUp
    OverviewBlock.BUDGETS -> Icons.Outlined.ReceiptLong
    OverviewBlock.GOALS -> Icons.Outlined.Savings
    OverviewBlock.ASSETS -> Icons.Outlined.Home
    OverviewBlock.SUBSCRIPTIONS -> Icons.Outlined.Repeat
    OverviewBlock.INSIGHTS -> Icons.Outlined.Lightbulb
}
