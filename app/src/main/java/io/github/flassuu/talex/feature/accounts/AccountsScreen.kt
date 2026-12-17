package io.github.flassuu.talex.feature.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.TalexPickerField
import io.github.flassuu.talex.ui.component.TalexSheet
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexMorphSurface
import io.github.flassuu.talex.ui.component.HeroAmountCard
import io.github.flassuu.talex.ui.component.CurrencySelector
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.countsTowardAnalytics
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.money.pickableCurrencies
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.domain.usecase.CreateAccountInput
import io.github.flassuu.talex.domain.usecase.CreateAccountUseCase
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.accountTypeLabel
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.TalexIconField
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.talexIconVector
import io.github.flassuu.talex.ui.component.ListSortOption
import io.github.flassuu.talex.ui.component.SortMenuButton
import io.github.flassuu.talex.ui.component.rememberListSort
import io.github.flassuu.talex.ui.component.amountSemantics
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.segmentShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val settingsRepository: SettingsRepository,
    private val rateRepository: RateRepository,
    private val createAccountUseCase: CreateAccountUseCase,
) : ViewModel() {

    data class FormState(
        val name: String = "",
        val type: AccountType = AccountType.CHECKING,
        val currency: CurrencyCode = CurrencyCode.EUR,
        val startingBalance: String = "",
        val icon: String? = null,
        val includeInTotalBalance: Boolean = true,
        val includeInAnalytics: Boolean = true,
        val error: AppError? = null,
    )

    data class UiState(
        val accounts: List<Account> = emptyList(),
        val createOpen: Boolean = false,
        val showArchived: Boolean = false,
        val form: FormState = FormState(),
        val saving: Boolean = false,
        val baseCurrency: CurrencyCode = CurrencyCode.EUR,
        val rates: List<Rate> = emptyList(),
        val totalBalance: Money = Money.zero(CurrencyCode.EUR),
        val eligibleAccountCount: Int = 0,
        val includedAccountCount: Int = 0,
        val availableCurrencies: List<CurrencyCode> = emptyList(),
    )

    private val createOpen = MutableStateFlow(false)
    private val showArchived = MutableStateFlow(false)
    private val form = MutableStateFlow(FormState())
    private val saving = MutableStateFlow(false)

    private val accountData = combine(
        accountRepository.observeAccounts(),
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeAll(),
    ) { accounts, base, rates ->
        Triple(accounts, base ?: CurrencyCode.EUR, rates)
    }

    val uiState: StateFlow<UiState> = combine(
        accountData,
        createOpen,
        showArchived,
        form,
        saving,
    ) { data, open, archivedVisible, formState, isSaving ->
        val accounts = data.first
        val base = data.second
        val rates = data.third
        val latestRates = rates
            .groupBy { it.base.value to it.quote.value }
            .mapValues { (_, points) -> points.maxByOrNull { it.date }!!.rate.toPlainString() }
        val eligible = accounts.filter { !it.archived }
        UiState(
            accounts = accounts,
            createOpen = open,
            showArchived = archivedVisible,
            form = formState,
            saving = isSaving,
            baseCurrency = base,
            rates = rates,
            totalBalance = computeTotalBalance(accounts, base, latestRates),
            eligibleAccountCount = eligible.size,
            includedAccountCount = eligible.count { it.includeInTotalBalance },
            availableCurrencies = pickableCurrencies(base, rates),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun openCreate() {
        viewModelScope.launch {
            val base = settingsRepository.getBaseCurrency() ?: CurrencyCode.EUR
            form.value = FormState(currency = base)
            createOpen.value = true
        }
    }

    fun closeCreate() {
        createOpen.value = false
    }

    fun toggleShowArchived() {
        showArchived.value = !showArchived.value
    }

    fun onNameChange(value: String) = form.update { it.copy(name = value, error = null) }

    fun onTypeChange(value: AccountType) = form.update { it.copy(type = value) }

    fun onCurrencyChange(value: CurrencyCode) = form.update { it.copy(currency = value) }

    fun onStartingBalanceChange(value: String) = form.update { it.copy(startingBalance = value, error = null) }

    fun onIconChange(icon: String?) = form.update { it.copy(icon = icon) }

    fun onIncludeInTotalBalanceChange(value: Boolean) =
        form.update { it.copy(includeInTotalBalance = value) }

    fun onIncludeInAnalyticsChange(value: Boolean) =
        form.update { it.copy(includeInAnalytics = value) }

    fun setIncludedInTotalBalance(accountId: String, included: Boolean) {
        val account = uiState.value.accounts.firstOrNull { it.id == accountId } ?: return
        viewModelScope.launch {
            accountRepository.updateAccountInclusions(
                id = accountId,
                includeInTotalBalance = included,
                includeInAnalytics = account.includeInAnalytics,
            )
        }
    }

    fun setAllIncludedInTotalBalance(included: Boolean) {
        val targets = uiState.value.accounts.filter { !it.archived }
        viewModelScope.launch {
            targets.forEach { account ->
                accountRepository.updateAccountInclusions(
                    id = account.id,
                    includeInTotalBalance = included,
                    includeInAnalytics = account.includeInAnalytics,
                )
            }
        }
    }

    fun createAccount() {
        val state = form.value
        if (saving.value) return

        val money = if (state.startingBalance.isBlank()) {
            null
        } else {
            val parsed = MoneyFormat.parse(state.startingBalance, state.currency)
            if (parsed == null) {
                form.update { it.copy(error = AppError.AMOUNT_INVALID) }
                return
            }
            parsed
        }

        viewModelScope.launch {
            saving.value = true
            val result = createAccountUseCase(
                CreateAccountInput(
                    name = state.name,
                    type = state.type,
                    currency = state.currency,
                    startingBalance = money,
                    date = LocalDate.now(),
                ),
            )
            saving.value = false
            when (result) {
                is Outcome.Success -> {
                    if (state.icon != null) {
                        accountRepository.setIcon(result.value.id, state.icon)
                    }
                    if (!state.includeInTotalBalance || !state.includeInAnalytics) {
                        accountRepository.updateAccountInclusions(
                            id = result.value.id,
                            includeInTotalBalance = state.includeInTotalBalance,
                            includeInAnalytics = state.includeInAnalytics,
                        )
                    }
                    createOpen.value = false
                    form.value = FormState()
                }

                is Outcome.Failure -> form.update { it.copy(error = result.error) }
            }
        }
    }
}

@Composable
fun AccountsScreen(
    onOpenAccount: (String) -> Unit,
    viewModel: AccountsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sort = rememberListSort("accounts", AccountSortOptions, AccountSort.NAME_ASC.key)
    val visibleAccounts = if (state.showArchived) state.accounts else state.accounts.filter { !it.archived }
    val hasArchived = state.accounts.any { it.archived }
    var balancePickerOpen by remember { mutableStateOf(false) }

    TalexScreen(
        title = stringResource(R.string.accounts_title),
        actions = {
            SortMenuButton(sort)
            // The toggle is only shown when there is something to reveal, so it is
            // never a no-op button.
            if (hasArchived || state.showArchived) {
                TalexTopBarActionButton(
                    icon = if (state.showArchived) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = stringResource(
                        if (state.showArchived) R.string.hide_archived else R.string.show_archived,
                    ),
                    onClick = viewModel::toggleShowArchived,
                )
            }
            TalexTopBarActionButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.add_account),
                onClick = viewModel::openCreate,
                showBackground = true,
            )
        },
    ) { padding ->
        if (visibleAccounts.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = stringResource(R.string.accounts_empty),
                    message = stringResource(R.string.accounts_empty_hint),
                    actionLabel = stringResource(R.string.add_account),
                    onAction = viewModel::openCreate,
                )
            }
        } else {
            val comparator = remember(sort.key, state.baseCurrency, state.rates) {
                accountComparator(sort.key, state.baseCurrency, state.rates)
            }
            val grouped = visibleAccounts
                .groupBy { it.type }
                .toList()
                .sortedBy { accountTypeOrder.indexOf(it.first) }
                .map { (type, accounts) -> type to accounts.sortedWith(comparator) }
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = dockContentPadding(vertical = 8.dp),
            ) {
                item(key = "total-balance") {
                    TotalBalanceHero(
                        total = state.totalBalance,
                        includedCount = state.includedAccountCount,
                        eligibleCount = state.eligibleAccountCount,
                        onChooseAccounts = { balancePickerOpen = true },
                    )
                }
                grouped.forEach { (type, accounts) ->
                    item(key = "header-$type") {
                        AccountGroupHeader(type = type, accounts = accounts)
                    }
                    item(key = "group-$type") {
                        TalexSegmentedGroup {
                            accounts.forEachIndexed { index, account ->
                                AccountRow(
                                    account = account,
                                    index = index,
                                    count = accounts.size,
                                    onClick = { onOpenAccount(account.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.createOpen) {
        CreateAccountDialog(
            form = state.form,
            saving = state.saving,
            availableCurrencies = state.availableCurrencies,
            onDismiss = viewModel::closeCreate,
            onNameChange = viewModel::onNameChange,
            onTypeChange = viewModel::onTypeChange,
            onCurrencyChange = viewModel::onCurrencyChange,
            onStartingBalanceChange = viewModel::onStartingBalanceChange,
            onIconChange = viewModel::onIconChange,
            onIncludeInTotalBalanceChange = viewModel::onIncludeInTotalBalanceChange,
            onIncludeInAnalyticsChange = viewModel::onIncludeInAnalyticsChange,
            onConfirm = viewModel::createAccount,
        )
    }

    if (balancePickerOpen) {
        TotalBalancePickerSheet(
            accounts = state.accounts,
            allIncluded = state.eligibleAccountCount > 0 &&
                state.includedAccountCount == state.eligibleAccountCount,
            onDismiss = { balancePickerOpen = false },
            onToggle = viewModel::setIncludedInTotalBalance,
            onSetAll = viewModel::setAllIncludedInTotalBalance,
        )
    }
}

private val accountTypeOrder = listOf(
    AccountType.CHECKING,
    AccountType.SAVINGS,
    AccountType.CASH,
    AccountType.INVESTMENT,
    AccountType.CREDIT_CARD,
    AccountType.LOAN,
    AccountType.PROPERTY,
    AccountType.VEHICLE,
    AccountType.ASSET,
    AccountType.OTHER,
)

@Composable
private fun AccountGroupHeader(type: AccountType, accounts: List<Account>) {
    val included = accounts.filter { it.countsTowardAnalytics }
    val currencies = included.map { it.balance.currency }.distinct()
    val subtotal = if (currencies.size == 1 && included.isNotEmpty()) {
        included.fold(Money.zero(currencies.first())) { total, account -> total + account.balance }
    } else {
        null
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = accountTypeLabel(type),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (subtotal != null) {
            Text(
                text = formatMoney(subtotal),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (subtotal.isNegative) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.amountSemantics(),
            )
        }
    }
}

@Composable
private fun AccountRow(
    account: Account,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val assigned = talexIconVector(account.icon)
    val icon = assigned ?: when (account.type) {
        AccountType.CHECKING -> Icons.Rounded.AccountBalance
        AccountType.SAVINGS -> Icons.Rounded.Savings
        AccountType.CASH -> Icons.Rounded.Payments
        AccountType.CREDIT_CARD -> Icons.Rounded.CreditCard
        AccountType.INVESTMENT -> Icons.Rounded.TrendingUp
        AccountType.LOAN -> Icons.Rounded.RequestQuote
        AccountType.PROPERTY -> Icons.Rounded.Home
        AccountType.VEHICLE -> Icons.Rounded.DirectionsCar
        AccountType.ASSET -> Icons.Rounded.Category
        AccountType.OTHER -> Icons.Rounded.MoreHoriz
    }
    TalexMorphSurface(
        index = index,
        count = count,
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
                    .background(if (account.archived) scheme.surfaceContainerHighest else scheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (account.archived) scheme.onSurfaceVariant else scheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = accountTypeLabel(account.type) +
                        if (account.archived) " · " + stringResource(R.string.account_archived_label) else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatMoney(account.balance),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = if (account.balance.isNegative) scheme.error else scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.amountSemantics(),
            )
        }
    }
}

@Composable
private fun CreateAccountDialog(
    form: AccountsViewModel.FormState,
    saving: Boolean,
    availableCurrencies: List<CurrencyCode>,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onTypeChange: (AccountType) -> Unit,
    onCurrencyChange: (CurrencyCode) -> Unit,
    onStartingBalanceChange: (String) -> Unit,
    onIconChange: (String?) -> Unit,
    onIncludeInTotalBalanceChange: (Boolean) -> Unit,
    onIncludeInAnalyticsChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_account)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroAmountCard(
                    value = form.startingBalance,
                    currency = form.currency,
                    label = stringResource(
                        if (form.type.isValuationBased) {
                            R.string.account_current_value_label
                        } else {
                            R.string.account_starting_balance_label
                        },
                    ),
                    onValueChange = onStartingBalanceChange,
                    isError = form.error == AppError.AMOUNT_INVALID,
                )
                TalexTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.account_name_label),
                    singleLine = true,
                    isError = form.error == AppError.NAME_REQUIRED || form.error == AppError.NAME_TOO_LONG,
                    modifier = Modifier.fillMaxWidth(),
                )
                AccountTypeSelector(selected = form.type, onSelect = onTypeChange)
                CurrencySelector(
                    selected = form.currency,
                    onSelect = onCurrencyChange,
                    label = stringResource(R.string.account_currency_label),
                    currencies = availableCurrencies,
                    hint = stringResource(R.string.currency_picker_rates_hint),
                )
                AccountInclusionSwitches(
                    includeInTotalBalance = form.includeInTotalBalance,
                    includeInAnalytics = form.includeInAnalytics,
                    onIncludeInTotalBalanceChange = onIncludeInTotalBalanceChange,
                    onIncludeInAnalyticsChange = onIncludeInAnalyticsChange,
                )
                Text(
                    text = stringResource(R.string.category_icon_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TalexIconField(
                    selected = form.icon,
                    accent = MaterialTheme.colorScheme.primary,
                    onSelect = onIconChange,
                )
                form.error?.let { error ->
                    Text(
                        text = errorMessage(error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !saving) {
                Text(stringResource(R.string.create_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
    )
}

@Composable
private fun AccountTypeSelector(selected: AccountType, onSelect: (AccountType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TalexPickerField(
            label = stringResource(R.string.account_type_label),
            value = accountTypeLabel(selected),
            onClick = { expanded = true },
        )
        TalexMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AccountType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(accountTypeLabel(type)) },
                    onClick = {
                        onSelect(type)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TotalBalanceHero(
    total: Money,
    includedCount: Int,
    eligibleCount: Int,
    onChooseAccounts: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        scheme.primaryContainer.copy(alpha = 0.42f),
                        scheme.surfaceContainerLow,
                    ),
                ),
            )
            .border(1.dp, scheme.outlineVariant, RoundedCornerShape(28.dp))
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.accounts_total_balance),
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = onChooseAccounts,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.accounts_total_balance_choose),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(
            text = formatMoney(total),
            style = MaterialTheme.typography.displayMedium,
            color = if (total.isNegative) scheme.error else scheme.onSurface,
            maxLines = 1,
            modifier = Modifier.amountSemantics(),
            autoSize = TextAutoSize.StepBased(
                minFontSize = 24.sp,
                maxFontSize = 45.sp,
                stepSize = 1.sp,
            ),
        )
        if (eligibleCount > 0) {
            Text(
                text = pluralStringResource(
                    R.plurals.accounts_total_balance_included,
                    includedCount,
                    includedCount,
                    eligibleCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun TotalBalancePickerSheet(
    accounts: List<Account>,
    allIncluded: Boolean,
    onDismiss: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onSetAll: (Boolean) -> Unit,
) {
    val pickable = accounts.filter { !it.archived }
    TalexSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.accounts_total_balance_picker_title),
        headerAction = if (pickable.isNotEmpty()) {
            {
                TextButton(onClick = { onSetAll(!allIncluded) }) {
                    Text(
                        stringResource(
                            if (allIncluded) R.string.deselect_all else R.string.select_all,
                        ),
                    )
                }
            }
        } else {
            null
        },
        scrollable = true,
    ) {
        if (pickable.isEmpty()) {
            Text(
                text = stringResource(R.string.accounts_total_balance_picker_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            TalexSegmentedGroup {
                pickable.forEachIndexed { index, account ->
                    SegmentedListItem(
                        title = account.name,
                        subtitle = accountTypeLabel(account.type) + " · " + formatMoney(account.balance),
                        index = index,
                        count = pickable.size,
                        selected = account.includeInTotalBalance,
                        showChevron = false,
                        trailingContent = {
                            Checkbox(
                                checked = account.includeInTotalBalance,
                                onCheckedChange = null,
                            )
                        },
                        onClick = {
                            onToggle(account.id, !account.includeInTotalBalance)
                        },
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.account_inclusion_archived_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

private val AccountSortOptions = listOf(
    ListSortOption(AccountSort.NAME_ASC.key, R.string.sort_name_asc),
    ListSortOption(AccountSort.NAME_DESC.key, R.string.sort_name_desc),
    ListSortOption(AccountSort.BALANCE_DESC.key, R.string.sort_balance_desc),
    ListSortOption(AccountSort.BALANCE_ASC.key, R.string.sort_balance_asc),
)
