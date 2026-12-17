package io.github.flassuu.talex.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.LocalTalexPaddings
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.RiskTier

/** Space reserved at the bottom of scrollable content for the floating dock. */
val DockClearance = 104.dp

/**
 * Standard padding for a scrollable screen inside the dock shell. The extra
 * bottom space lets the last row scroll above the floating dock. The horizontal
 * and vertical values follow the selected density.
 */
@Composable
fun dockContentPadding(
    horizontal: Dp? = null,
    vertical: Dp? = null,
): PaddingValues {
    val paddings = LocalTalexPaddings.current
    val h = horizontal ?: paddings.medium
    val v = vertical ?: paddings.medium
    return PaddingValues(
        start = h,
        top = v,
        end = h,
        bottom = v + DockClearance,
    )
}

@Composable
fun TalexScreen(
    title: String,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null,
    topBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        topBar = {
            if (topBar != null) {
                topBar()
            } else {
                TalexTopBar(
                    title = title,
                    titleContent = titleContent,
                    navigationIcon = navigationIcon,
                    actions = actions,
                )
            }
        },
        snackbarHost = snackbarHost,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { inner ->
        val direction = LocalLayoutDirection.current
        content(
            PaddingValues(
                start = inner.calculateLeftPadding(direction),
                top = inner.calculateTopPadding(),
                end = inner.calculateRightPadding(direction),
                bottom = inner.calculateBottomPadding(),
            ),
        )
    }
}

@Composable
fun PlaceholderScreen(@StringRes titleRes: Int) {
    TalexScreen(title = stringResource(titleRes)) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.placeholder_coming_soon),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun errorMessage(error: AppError): String = stringResource(
    when (error) {
        AppError.NAME_REQUIRED -> R.string.error_name_required
        AppError.NAME_TOO_LONG -> R.string.error_name_too_long
        AppError.AMOUNT_INVALID -> R.string.error_amount_invalid
        AppError.AMOUNT_REQUIRED -> R.string.error_amount_required
        AppError.DESCRIPTION_REQUIRED -> R.string.error_description_required
        AppError.DESCRIPTION_TOO_LONG -> R.string.error_description_too_long
        AppError.ACCOUNT_NOT_FOUND -> R.string.error_account_not_found
        AppError.ACCOUNT_ARCHIVED -> R.string.error_account_archived
        AppError.ACCOUNT_NOT_EMPTY -> R.string.error_account_not_empty
        AppError.CURRENCY_MISMATCH -> R.string.error_currency_mismatch
        AppError.CATEGORY_REQUIRED -> R.string.error_category_required
        AppError.CATEGORY_NOT_FOUND -> R.string.error_category_not_found
        AppError.CATEGORY_ARCHIVED -> R.string.error_category_archived
        AppError.CATEGORY_KIND_MISMATCH -> R.string.error_category_kind_mismatch
        AppError.CATEGORY_PARENT_INVALID -> R.string.error_category_parent_invalid
        AppError.CATEGORY_IN_USE -> R.string.error_category_in_use
        AppError.CATEGORY_HAS_CHILDREN -> R.string.error_category_has_children
        AppError.ENTRY_NOT_FOUND -> R.string.error_entry_not_found
        AppError.SAME_ACCOUNT_TRANSFER -> R.string.error_same_account_transfer
        AppError.TRANSFER_AMOUNT_MISMATCH -> R.string.error_transfer_amount_mismatch
        AppError.SPLIT_INVALID -> R.string.error_split_invalid
        AppError.SPLIT_SUM_MISMATCH -> R.string.error_split_sum_mismatch
        AppError.SPLIT_SAME_PARENT -> R.string.error_split_same_parent
        AppError.ACCOUNT_TYPE_INVALID -> R.string.error_account_type_invalid
        AppError.BUDGET_NOT_FOUND -> R.string.error_budget_not_found
        AppError.GOAL_NOT_FOUND -> R.string.error_goal_not_found
        AppError.VALUATION_NOT_FOUND -> R.string.error_valuation_not_found
        AppError.IMPORT_EMPTY -> R.string.error_import_empty
        AppError.IMPORT_INVALID_ROW -> R.string.error_import_invalid_row
        AppError.IMPORT_UNKNOWN_ACCOUNT -> R.string.error_import_unknown_account
        AppError.IMPORT_UNKNOWN_CATEGORY -> R.string.error_import_unknown_category
        AppError.IMPORT_DUPLICATE -> R.string.error_import_duplicate
        AppError.BACKUP_INVALID -> R.string.error_backup_invalid
        AppError.BACKUP_VERSION_UNSUPPORTED -> R.string.error_backup_version
        AppError.RATE_INVALID -> R.string.error_rate_invalid
        AppError.RATE_REQUIRED -> R.string.error_rate_required
        AppError.RATE_FETCH_FAILED -> R.string.error_rate_fetch_failed
        AppError.REFUND_INVALID -> R.string.error_refund_invalid
        AppError.DATE_INVALID -> R.string.error_date_invalid
        AppError.LABEL_NOT_FOUND -> R.string.error_label_not_found
        AppError.LABEL_EXISTS -> R.string.error_label_exists
        AppError.DATABASE_LOCKED -> R.string.error_database_locked
        AppError.WRONG_PASSPHRASE -> R.string.unlock_error
        AppError.PASSPHRASE_TOO_SHORT -> R.string.passphrase_too_short
        AppError.PASSPHRASE_MISMATCH -> R.string.passphrase_mismatch
        AppError.PASSPHRASE_UNCHANGED -> R.string.passphrase_unchanged
        AppError.BIOMETRIC_FAILED -> R.string.unlock_biometric_error
        else -> R.string.error_unknown
    },
)

@Composable
fun accountTypeLabel(type: AccountType): String = stringResource(
    when (type) {
        AccountType.CHECKING -> R.string.account_type_checking
        AccountType.SAVINGS -> R.string.account_type_savings
        AccountType.CASH -> R.string.account_type_cash
        AccountType.CREDIT_CARD -> R.string.account_type_credit_card
        AccountType.INVESTMENT -> R.string.account_type_investment
        AccountType.LOAN -> R.string.account_type_loan
        AccountType.OTHER -> R.string.account_type_other
        AccountType.PROPERTY -> R.string.account_type_property
        AccountType.VEHICLE -> R.string.account_type_vehicle
        AccountType.ASSET -> R.string.account_type_asset
    },
)

@Composable
fun capitalRoleLabel(role: CapitalRole): String = stringResource(
    when (role) {
        CapitalRole.INCOME -> R.string.capital_role_income
        CapitalRole.NEUTRAL -> R.string.capital_role_neutral
        CapitalRole.DRAIN -> R.string.capital_role_drain
    },
)

@Composable
fun riskTierLabel(risk: RiskTier): String = stringResource(
    when (risk) {
        RiskTier.LOW -> R.string.risk_low
        RiskTier.MEDIUM -> R.string.risk_medium
        RiskTier.HIGH -> R.string.risk_high
    },
)

@Composable
fun entryTypeLabel(type: EntryType): String = stringResource(
    when (type) {
        EntryType.INCOME -> R.string.entry_type_income
        EntryType.EXPENSE -> R.string.entry_type_expense
        EntryType.TRANSFER -> R.string.entry_type_transfer
        EntryType.OPENING -> R.string.entry_type_opening
        EntryType.ADJUSTMENT -> R.string.entry_type_adjustment
        EntryType.REFUND -> R.string.entry_type_refund
    },
)

/**
 * Categories store their name explicitly, so a renamed or seeded category is
 * shown exactly as stored. Seeded names are written in the language active when
 * the profile was created instead of being translated on every render.
 */
@Composable
fun categoryDisplayName(category: Category): String = category.name

private fun defaultCategoryRes(key: String): Int? = when (key) {
    "food" -> R.string.category_food
    "food_groceries" -> R.string.category_food_groceries
    "food_restaurants" -> R.string.category_food_restaurants
    "transport" -> R.string.category_transport
    "housing" -> R.string.category_housing
    "health" -> R.string.category_health
    "shopping" -> R.string.category_shopping
    "entertainment" -> R.string.category_entertainment
    "other_expense" -> R.string.category_other_expense
    "salary" -> R.string.category_salary
    "bonus" -> R.string.category_bonus
    "gift" -> R.string.category_gift
    "other_income" -> R.string.category_other_income
    else -> null
}

@Composable
fun AccountTypeSelector(
    selected: AccountType,
    onSelect: (AccountType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sheetOpen by remember { mutableStateOf(false) }
    TalexPickerField(
        label = stringResource(R.string.account_type_label),
        value = accountTypeLabel(selected),
        onClick = { sheetOpen = true },
        modifier = modifier,
    )
    if (sheetOpen) {
        TalexPickerSheet(
            title = stringResource(R.string.account_type_label),
            items = AccountType.entries,
            isSelected = { it == selected },
            label = { accountTypeLabel(it) },
            onSelect = {
                onSelect(it)
                sheetOpen = false
            },
            onDismiss = { sheetOpen = false },
        )
    }
}
