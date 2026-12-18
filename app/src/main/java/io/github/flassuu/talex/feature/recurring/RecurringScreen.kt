package io.github.flassuu.talex.feature.recurring

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.ui.component.EntryTypeBar
import io.github.flassuu.talex.ui.component.EntryTypeOption
import io.github.flassuu.talex.ui.component.HeroAmountCard
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.TalexPickerField
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.SegmentedSwitchItem
import io.github.flassuu.talex.ui.component.TalexPickerSheet
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.model.RecurringInput
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.RecurringRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.entryTypeLabel
import io.github.flassuu.talex.ui.component.errorMessage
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val recurringRepository: RecurringRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    private val colorPreferences: CategoryColorPreferences,
    private val undoBus: UndoBus,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
) : ViewModel() {

    data class FormState(
        val id: String? = null,
        val accountId: String? = null,
        val type: EntryType = EntryType.EXPENSE,
        val amount: String = "",
        val description: String = "",
        val categoryId: String? = null,
        val frequency: Frequency = Frequency.MONTHLY,
        val anchorDate: LocalDate = LocalDate.now(),
        val active: Boolean = true,
        val error: AppError? = null,
    )

    private data class Local(
        val form: FormState? = null,
        val message: AppError? = null,
    )

    data class UiState(
        val rules: List<RecurringRule> = emptyList(),
        val accounts: Map<String, Account> = emptyMap(),
        val categories: Map<String, Category> = emptyMap(),
        val form: FormState? = null,
        val message: AppError? = null,
        val activeCount: Int = 0,
        val activeExpenseTotals: List<Money> = emptyList(),
        val activeIncomeTotals: List<Money> = emptyList(),
        val colors: Map<String, Long> = emptyMap(),
        val baseCurrency: CurrencyCode = CurrencyCode.EUR,
        val rates: List<Rate> = emptyList(),
        val loading: Boolean = false,
    )

    private val local = MutableStateFlow(Local())

    private val baseState = combine(
        recurringRepository.observeRules(),
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        colorPreferences.colors,
        local,
    ) { rules, accounts, categories, overrides, l ->
        UiState(
            rules = rules,
            accounts = accounts.filter { !it.type.isValuationBased }.associateBy { it.id },
            categories = categories.associateBy { it.id },
            form = l.form,
            message = l.message,
            activeCount = rules.count { it.active },
            colors = categories.associate {
                it.id to (overrides[it.id] ?: colorPreferences.defaultFor(it.id))
            },
            activeExpenseTotals = rules
                .filter { it.active && it.type == EntryType.EXPENSE }
                .groupBy { it.amount.currency }
                .map { (currency, list) -> Money(list.sumOf { -monthlyAmount(it) }, currency) }
                .sortedBy { it.currency.value },
            activeIncomeTotals = rules
                .filter { it.active && it.type == EntryType.INCOME }
                .groupBy { it.amount.currency }
                .map { (currency, list) -> Money(list.sumOf { monthlyAmount(it) }, currency) }
                .sortedBy { it.currency.value },
        )
    }

    private val market = combine(
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeAll(),
    ) { base, rates ->
        (base ?: CurrencyCode.EUR) to rates
    }

    val uiState: StateFlow<UiState> = combine(baseState, market) { state, (base, rates) ->
        state.copy(baseCurrency = base, rates = rates)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(loading = true),
    )

    fun openCreate() {
        val firstAccount = uiState.value.accounts.values.firstOrNull { !it.archived }
        local.value = Local(FormState(accountId = firstAccount?.id))
    }

    fun openEdit(rule: RecurringRule) {
        local.value = Local(
            FormState(
                id = rule.id,
                accountId = rule.accountId,
                type = rule.type,
                amount = amountText(rule.amount),
                description = rule.description,
                categoryId = rule.categoryId,
                frequency = rule.frequency,
                anchorDate = rule.anchorDate,
                active = rule.active,
            ),
        )
    }

    fun closeForm() = local.update { it.copy(form = null) }

    fun onAccountChange(id: String) = updateForm { it.copy(accountId = id, error = null) }

    fun onTypeChange(type: EntryType) = updateForm { it.copy(type = type, error = null) }

    fun onAmountChange(value: String) = updateForm { it.copy(amount = value, error = null) }

    fun onDescriptionChange(value: String) = updateForm { it.copy(description = value, error = null) }

    fun onCategoryChange(id: String?) = updateForm { it.copy(categoryId = id) }

    fun onFrequencyChange(frequency: Frequency) = updateForm { it.copy(frequency = frequency) }

    fun onDateChange(date: LocalDate) = updateForm { it.copy(anchorDate = date) }

    fun onActiveChange(active: Boolean) = updateForm { it.copy(active = active) }

    fun save() {
        val form = local.value.form ?: return
        val account = uiState.value.accounts[form.accountId]
        if (account == null) {
            updateForm { it.copy(error = AppError.ACCOUNT_NOT_FOUND) }
            return
        }
        val amount = MoneyFormat.parse(form.amount, account.currency)
        if (amount == null || amount.isZero) {
            updateForm { it.copy(error = AppError.AMOUNT_INVALID) }
            return
        }
        val description = form.description.trim()
        if (description.isEmpty()) {
            updateForm { it.copy(error = AppError.DESCRIPTION_REQUIRED) }
            return
        }
        val signed = if (form.type == EntryType.INCOME) amount.abs() else -amount.abs()
        val input = RecurringInput(
            accountId = account.id,
            type = form.type,
            amount = signed,
            description = description,
            categoryId = form.categoryId,
            frequency = form.frequency,
            anchorDate = form.anchorDate,
            active = form.active,
        )
        viewModelScope.launch {
            val result = if (form.id == null) {
                recurringRepository.create(input)
            } else {
                recurringRepository.update(form.id, input)
            }
            when (result) {
                is Outcome.Success -> local.update { it.copy(form = null, message = null) }
                is Outcome.Failure -> local.update { l ->
                    l.form?.let { l.copy(form = it.copy(error = result.error)) } ?: l
                }
            }
        }
    }

    fun delete(rule: RecurringRule) {
        viewModelScope.launch {
            when (val result = recurringRepository.delete(rule.id)) {
                is Outcome.Success -> {
                    undoBus.post(R.string.undo_deleted_recurring) { recurringRepository.undoDelete() }
                    local.update { it.copy(message = null) }
                }

                is Outcome.Failure -> local.update { it.copy(message = result.error) }
            }
        }
    }

    fun setActive(rule: RecurringRule, active: Boolean) {
        viewModelScope.launch {
            when (val result = recurringRepository.setActive(rule.id, active, LocalDate.now())) {
                is Outcome.Success -> local.update { it.copy(message = null) }
                is Outcome.Failure -> local.update { it.copy(message = result.error) }
            }
        }
    }

    fun clearMessage() = local.update { it.copy(message = null) }

    private fun updateForm(block: (FormState) -> FormState) {
        local.update { l -> l.form?.let { l.copy(form = block(it)) } ?: l }
    }

    private fun amountText(money: Money): String =
        BigDecimal(money.amountMinor).abs()
            .movePointLeft(money.currency.fractionDigits)
            .setScale(money.currency.fractionDigits, RoundingMode.UNNECESSARY)
            .toPlainString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(viewModel: RecurringViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sort = rememberListSort("recurring", RecurringSortOptions, RecurringSort.NEXT_DUE_ASC.key)
    val rules = remember(state.rules, sort.key, state.baseCurrency, state.rates) {
        sortRecurringRules(
            rules = state.rules,
            sortKey = sort.key,
            baseCurrency = state.baseCurrency,
            rates = state.rates,
        )
    }

    TalexScreen(
        title = stringResource(R.string.recurring_title),
        actions = {
            SortMenuButton(sort)
            TalexTopBarActionButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.add_recurring),
                onClick = viewModel::openCreate,
                showBackground = true,
            )
        },
    ) { padding ->
        if (state.loading) {
            TalexLoadingScreen(modifier = Modifier.padding(padding))
        } else if (state.rules.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Autorenew,
                    title = stringResource(R.string.recurring_empty),
                    message = stringResource(R.string.recurring_empty_hint),
                    actionLabel = stringResource(R.string.add_recurring),
                    onAction = viewModel::openCreate,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = dockContentPadding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(R.string.recurring_overview_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = pluralStringResource(
                                    R.plurals.recurring_active_count,
                                    state.activeCount,
                                    state.activeCount,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            state.activeExpenseTotals.forEach { total ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.recurring_monthly_expenses) +
                                        ": " + formatMoney(total),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    modifier = Modifier.amountSemantics(),
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = 14.sp,
                                        maxFontSize = 24.sp,
                                        stepSize = 1.sp,
                                    ),
                                )
                            }
                            state.activeIncomeTotals.forEach { total ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.recurring_monthly_income) +
                                        ": " + formatMoney(total),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    modifier = Modifier.amountSemantics(),
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = 14.sp,
                                        maxFontSize = 24.sp,
                                        stepSize = 1.sp,
                                    ),
                                )
                            }
                        }
                    }
                }
                itemsIndexed(rules, key = { _, rule -> rule.id }) { index, rule ->
                    RecurringRow(
                        rule = rule,
                        accountName = state.accounts[rule.accountId]?.name,
                        category = rule.categoryId?.let { state.categories[it] },
                        index = index,
                        count = rules.size,
                        onEdit = { viewModel.openEdit(rule) },
                        onDelete = { viewModel.delete(rule) },
                        onActiveChange = { viewModel.setActive(rule, it) },
                    )
                }
                state.message?.let { error ->
                    item {
                        Text(
                            text = errorMessage(error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }

    state.form?.let { form ->
        RecurringDialog(
            form = form,
            accounts = state.accounts.values.filter { !it.archived },
            categories = state.categories.values.filter { !it.archived },
            colors = state.colors,
            onDismiss = viewModel::closeForm,
            onAccountChange = viewModel::onAccountChange,
            onTypeChange = viewModel::onTypeChange,
            onAmountChange = viewModel::onAmountChange,
            onDescriptionChange = viewModel::onDescriptionChange,
            onCategoryChange = viewModel::onCategoryChange,
            onFrequencyChange = viewModel::onFrequencyChange,
            onDateChange = viewModel::onDateChange,
            onActiveChange = viewModel::onActiveChange,
            onConfirm = viewModel::save,
        )
    }
}

@Composable
private fun RecurringRow(
    rule: RecurringRule,
    accountName: String?,
    category: Category?,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onActiveChange: (Boolean) -> Unit,
) {
    val categoryLabel = category?.let { categoryDisplayName(it) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (rule.active) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Autorenew,
                    contentDescription = null,
                    tint = if (rule.active) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onEdit),
            ) {
                Text(
                    text = rule.description,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(entryTypeLabel(rule.type))
                        append(" · ")
                        append(formatMoney(rule.amount))
                        accountName?.let { append(" · ").append(it) }
                        categoryLabel?.let { append(" · ").append(it) }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = frequencyLabel(rule.frequency) + " · " + rule.nextDueDate.format(
                        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                            .withLocale(Locale.getDefault()),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = rule.active,
                onCheckedChange = onActiveChange,
                modifier = Modifier.semantics { contentDescription = rule.description },
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.delete_action),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringDialog(
    form: RecurringViewModel.FormState,
    accounts: List<Account>,
    categories: List<Category>,
    colors: Map<String, Long>,
    onDismiss: () -> Unit,
    onAccountChange: (String) -> Unit,
    onTypeChange: (EntryType) -> Unit,
    onAmountChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onCategoryChange: (String?) -> Unit,
    onFrequencyChange: (Frequency) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    val selectedAccount = accounts.firstOrNull { it.id == form.accountId }
    val selectedCategory = categories.firstOrNull { it.id == form.categoryId }
    val kind = if (form.type == EntryType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentBase = if (form.type == EntryType.INCOME) {
        if (isDark) Color(0xFF7BD88F) else Color(0xFF2E7D32)
    } else {
        if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
    }
    val amountAccent = accentBase.copy(alpha = 0.22f) to accentBase

    TalexDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (form.id == null) R.string.add_recurring else R.string.edit_recurring,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EntryTypeBar(
                    options = listOf(
                        EntryTypeOption(R.string.entry_type_expense, form.type == EntryType.EXPENSE) {
                            onTypeChange(EntryType.EXPENSE)
                        },
                        EntryTypeOption(R.string.entry_type_income, form.type == EntryType.INCOME) {
                            onTypeChange(EntryType.INCOME)
                        },
                    ),
                )
                HeroAmountCard(
                    value = form.amount,
                    currency = selectedAccount?.currency ?: CurrencyCode.EUR,
                    label = stringResource(R.string.entry_amount_label),
                    onValueChange = onAmountChange,
                    isError = form.error == AppError.AMOUNT_INVALID,
                    accentContainer = amountAccent.first,
                    accentContent = amountAccent.second,
                )
                TalexPickerField(
                    label = stringResource(R.string.entry_account_label),
                    value = selectedAccount?.let { it.name + " (" + it.currency.value + ")" }
                        ?: stringResource(R.string.entry_account_label),
                    onClick = { showAccountPicker = true },
                )
                TalexPickerField(
                    label = stringResource(R.string.entry_category_label),
                    value = selectedCategory?.let { categoryDisplayName(it) }
                        ?: stringResource(R.string.category_none),
                    onClick = { showCategoryPicker = true },
                )
                TalexSegmentedPicker(
                    options = Frequency.entries,
                    selected = form.frequency,
                    label = { frequencyLabel(it) },
                    onSelect = onFrequencyChange,
                )
                SelectorField(
                    label = stringResource(R.string.recurring_anchor_label),
                    value = form.anchorDate.toString(),
                    options = emptyList(),
                    onClick = { showDatePicker = true },
                )
                TalexTextField(
                    value = form.description,
                    onValueChange = onDescriptionChange,
                    label = stringResource(R.string.entry_description_label),
                    singleLine = true,
                    isError = form.error == AppError.DESCRIPTION_REQUIRED,
                    modifier = Modifier.fillMaxWidth(),
                )
                TalexSegmentedGroup {
                    SegmentedSwitchItem(
                        title = stringResource(R.string.recurring_active_label),
                        subtitle = null,
                        checked = form.active,
                        onCheckedChange = onActiveChange,
                        index = 0,
                        count = 1,
                    )
                }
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
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.save_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.anchorDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(R.string.ok_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showAccountPicker) {
        TalexPickerSheet(
            title = stringResource(R.string.entry_account_label),
            items = accounts,
            isSelected = { it.id == form.accountId },
            label = { it.name + " (" + it.currency.value + ")" },
            trailingContent = { account ->
                Text(
                    text = formatMoney(account.balance),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            onSelect = {
                onAccountChange(it.id)
                showAccountPicker = false
            },
            onDismiss = { showAccountPicker = false },
        )
    }

    if (showCategoryPicker) {
        val items = listOf<Category?>(null) + categories.filter { it.kind == kind }
        TalexPickerSheet(
            title = stringResource(R.string.entry_category_label),
            items = items,
            isSelected = { (it?.id) == form.categoryId },
            label = { category -> category?.let { categoryDisplayName(it) } ?: stringResource(R.string.category_none) },
            leadingContent = { category ->
                category?.let {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(colors[it.id] ?: 0xFFBDBDBD)),
                    )
                }
            },
            onSelect = {
                onCategoryChange(it?.id)
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false },
        )
    }
}

@Composable
private fun SelectorField(
    label: String,
    value: String,
    options: List<Pair<String?, String>>,
    onSelect: (String?) -> Unit = {},
    onClick: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TalexPickerField(
            label = label,
            value = value,
            onClick = {
                if (onClick != null) onClick() else expanded = true
            },
        )
        if (options.isNotEmpty()) {
            TalexMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (id, labelText) ->
                    DropdownMenuItem(
                        text = { Text(labelText) },
                        onClick = {
                            onSelect(id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun frequencyLabel(frequency: Frequency): String = stringResource(
    when (frequency) {
        Frequency.WEEKLY -> R.string.frequency_weekly
        Frequency.MONTHLY -> R.string.frequency_monthly
        Frequency.YEARLY -> R.string.frequency_yearly
    },
)

private val RecurringSortOptions = listOf(
    ListSortOption(RecurringSort.NEXT_DUE_ASC.key, R.string.sort_next_due),
    ListSortOption(RecurringSort.AMOUNT_DESC.key, R.string.sort_amount_desc),
    ListSortOption(RecurringSort.NAME_ASC.key, R.string.sort_name_asc),
)
