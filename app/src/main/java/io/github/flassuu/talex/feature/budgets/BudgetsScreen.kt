package io.github.flassuu.talex.feature.budgets

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.ui.component.TalexMorphSurface
import io.github.flassuu.talex.ui.component.TalexMoreMenuButton
import io.github.flassuu.talex.ui.component.TalexPickerField
import io.github.flassuu.talex.ui.component.TalexPickerSheet
import io.github.flassuu.talex.ui.component.HeroAmountCard
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.repository.BudgetRepository
import io.github.flassuu.talex.domain.model.analyticsAccountIds
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.feature.analytics.AnalyticsPeriod
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.ui.component.TalexMonthPickerDialog
import io.github.flassuu.talex.ui.component.TalexMonthStepper
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.ListSortOption
import io.github.flassuu.talex.ui.component.SortMenuButton
import io.github.flassuu.talex.ui.component.rememberListSort
import io.github.flassuu.talex.ui.component.amountSemantics
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.motion.TalexMotion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    entryRepository: EntryRepository,
    accountRepository: AccountRepository,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
) : ViewModel() {

    data class FormState(
        val categoryId: String? = null,
        val amount: String = "",
        val editing: Boolean = false,
        val error: AppError? = null,
    )

    /** The last removed budget, kept only so the snackbar can undo it. */
    data class Undo(val categoryId: String, val amount: Money, val nonce: Long)

    data class UiState(
        val statuses: List<BudgetStatus> = emptyList(),
        val categories: List<Category> = emptyList(),
        val baseCurrency: CurrencyCode = CurrencyCode.EUR,
        val month: YearMonth = YearMonth.now(),
        val form: FormState? = null,
        val undo: Undo? = null,
        val loading: Boolean = false,
    )

    private data class Computed(
        val statuses: List<BudgetStatus>,
        val categories: List<Category>,
        val baseCurrency: CurrencyCode,
        val month: YearMonth,
    )

    private data class Env(
        val baseCurrency: CurrencyCode,
        val rates: List<Rate>,
        val month: YearMonth,
    )

    private val form = MutableStateFlow<FormState?>(null)
    private val undoState = MutableStateFlow<Undo?>(null)
    private val selectedMonth = MutableStateFlow(YearMonth.now())

    private val data = combine(
        budgetRepository.observeBudgets(),
        categoryRepository.observeCategories(),
        entryRepository.observeAllWithLines(),
        accountRepository.observeAccounts(),
    ) { budgets, categories, entries, accounts ->
        val includedIds = accounts.analyticsAccountIds()
        Triple(budgets, categories, entries.filter { it.accountId in includedIds })
    }

    private val env = combine(
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeAll(),
        selectedMonth,
    ) { base, rates, month -> Env(base ?: CurrencyCode.EUR, rates, month) }

    private val computed = combine(data, env) { (budgets, categories, entries), environment ->
        Computed(
            statuses = computeBudgetStatuses(
                budgets = budgets,
                entries = entries,
                categories = categories,
                base = environment.baseCurrency,
                rates = environment.rates,
                month = environment.month,
            ),
            categories = categories,
            baseCurrency = environment.baseCurrency,
            month = environment.month,
        )
    }

    val uiState: StateFlow<UiState> = combine(computed, form, undoState) { c, f, u ->
        UiState(c.statuses, c.categories, c.baseCurrency, c.month, f, u)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(loading = true),
    )

    fun setMonth(month: YearMonth) {
        selectedMonth.update { month }
    }

    fun openCreate() {
        val current = uiState.value
        val used = current.statuses.map { it.budget.categoryId }.toSet()
        val available = current.categories.filter {
            it.kind == CategoryKind.EXPENSE && !it.archived && it.id !in used
        }
        form.value = FormState(categoryId = available.firstOrNull()?.id)
    }

    fun openEdit(status: BudgetStatus) {
        form.value = FormState(
            categoryId = status.budget.categoryId,
            amount = amountText(status.limit),
            editing = true,
        )
    }

    fun closeForm() {
        form.value = null
    }

    fun onCategoryChange(id: String) = form.update { it?.copy(categoryId = id, error = null) }

    fun onAmountChange(value: String) = form.update { it?.copy(amount = value, error = null) }

    fun save() {
        val state = form.value ?: return
        val categoryId = state.categoryId ?: return
        val amount = MoneyFormat.parse(state.amount, uiState.value.baseCurrency)
        if (amount == null || amount.isZero || amount.isNegative) {
            form.update { it?.copy(error = AppError.AMOUNT_INVALID) }
            return
        }
        viewModelScope.launch {
            when (val result = budgetRepository.setLimit(categoryId, amount, LocalDate.now())) {
                is Outcome.Success -> form.value = null
                is Outcome.Failure -> form.update { it?.copy(error = result.error) }
            }
        }
    }

    fun remove(status: BudgetStatus) {
        undoState.value = Undo(
            categoryId = status.budget.categoryId,
            amount = status.budget.amount,
            nonce = System.nanoTime(),
        )
        viewModelScope.launch {
            budgetRepository.removeBudget(status.budget.categoryId, LocalDate.now())
        }
    }

    /** Re-adds the budget the snackbar's Undo refers to. */
    fun undoRemove() {
        val undo = undoState.value ?: return
        undoState.value = null
        viewModelScope.launch {
            budgetRepository.setLimit(undo.categoryId, undo.amount, LocalDate.now())
        }
    }

    fun clearUndo() {
        undoState.value = null
    }

    private fun amountText(money: Money): String =
        BigDecimal(money.amountMinor)
            .movePointLeft(money.currency.fractionDigits)
            .setScale(money.currency.fractionDigits, RoundingMode.UNNECESSARY)
            .toPlainString()
}

@Composable
fun BudgetsScreen(viewModel: BudgetsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categoryById = state.categories.associateBy { it.id }
    val sort = rememberListSort("budgets", BudgetSortOptions, BudgetSort.NAME_ASC.key)
    val statuses = remember(state.statuses, sort.key, categoryById) {
        sortBudgetStatuses(
            statuses = state.statuses,
            sortKey = sort.key,
            name = { status -> categoryById[status.budget.categoryId]?.name },
        )
    }
    val form = state.form
    val editable = state.month == YearMonth.now()
    var monthPickerOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val removedMessage = stringResource(R.string.budget_removed)
    val undoLabel = stringResource(R.string.undo_action)

    LaunchedEffect(state.undo?.nonce) {
        if (state.undo == null) return@LaunchedEffect
        val result = snackbarHostState.showTalexSnackbar(
            message = removedMessage,
            actionLabel = undoLabel,
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoRemove()
        } else {
            viewModel.clearUndo()
        }
    }

    TalexScreen(
        title = stringResource(R.string.budgets_title),
        snackbarHost = { TalexSnackbarHost(snackbarHostState) },
        actions = {
            SortMenuButton(sort, showBackground = !editable)
            if (editable) {
                TalexTopBarActionButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.add_budget),
                    onClick = viewModel::openCreate,
                    showBackground = true,
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TalexMonthStepper(
                month = state.month,
                canGoNext = state.month < YearMonth.now(),
                onPrevious = { viewModel.setMonth(state.month.minusMonths(1)) },
                onNext = { viewModel.setMonth(state.month.plusMonths(1)) },
                onMonthClick = { monthPickerOpen = true },
            )
            if (state.loading) {
                TalexLoadingScreen(modifier = Modifier.weight(1f).fillMaxWidth())
            } else if (state.statuses.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Savings,
                        title = stringResource(R.string.budgets_empty),
                        message = stringResource(R.string.budgets_empty_hint),
                        actionLabel = if (editable) stringResource(R.string.add_budget) else null,
                        onAction = if (editable) viewModel::openCreate else null,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = dockContentPadding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(statuses, key = { _, status -> status.budget.id }) { index, status ->
                        BudgetCard(
                            status = status,
                            category = categoryById[status.budget.categoryId],
                            editable = editable,
                            index = index,
                            count = statuses.size,
                            onEdit = { viewModel.openEdit(status) },
                            onRemove = { viewModel.remove(status) },
                        )
                    }
                }
            }
        }
    }

    if (monthPickerOpen) {
        TalexMonthPickerDialog(
            selected = state.month,
            onSelect = viewModel::setMonth,
            onDismiss = { monthPickerOpen = false },
        )
    }

    if (form != null) {
        BudgetDialog(
            form = form,
            categories = state.categories.filter { !it.archived },
            statuses = state.statuses,
            currency = state.baseCurrency,
            onDismiss = viewModel::closeForm,
            onCategoryChange = viewModel::onCategoryChange,
            onAmountChange = viewModel::onAmountChange,
            onConfirm = viewModel::save,
        )
    }
}

@Composable
private fun BudgetCard(
    status: BudgetStatus,
    category: Category?,
    editable: Boolean,
    index: Int,
    count: Int,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val title = category?.let { categoryDisplayName(it) } ?: status.budget.categoryId
    val targetFraction = (status.percent.toFloat()).coerceIn(0f, 1f)
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = TalexMotion.SpatialDefault,
        label = "budgetProgress",
    )
    val barColor = if (status.overBudget) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    TalexMorphSurface(index = index, count = count) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (editable) {
                    Box {
                    TalexMoreMenuButton(onClick = { menuOpen = true }, bleedRight = 18.dp)
                    TalexMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_budget)) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove_budget)) },
                            onClick = {
                                menuOpen = false
                                onRemove()
                            },
                        )
                    }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.budget_spent_of,
                        formatMoney(status.spent),
                        formatMoney(status.limit),
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.weight(1f).amountSemantics(),
                )
                if (status.overBudget) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.budget_over, formatMoney(status.remaining.abs())),
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.budget_remaining, formatMoney(status.remaining)),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.amountSemantics(),
                    )
                }
            }
            if (status.incomplete) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.budget_incomplete),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun BudgetDialog(
    form: BudgetsViewModel.FormState,
    categories: List<Category>,
    statuses: List<BudgetStatus>,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onCategoryChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onConfirm: () -> Unit,
) {
    val used = statuses.map { it.budget.categoryId }.toSet()
    val options = categories.filter {
        it.kind == CategoryKind.EXPENSE && (form.editing || it.id !in used)
    }
    val selected = options.firstOrNull { it.id == form.categoryId }
    var showPicker by remember { mutableStateOf(false) }

    TalexDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (form.editing) R.string.edit_budget else R.string.add_budget))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroAmountCard(
                    value = form.amount,
                    currency = currency,
                    label = stringResource(R.string.budget_limit_label),
                    onValueChange = onAmountChange,
                    isError = form.error == AppError.AMOUNT_INVALID,
                )
                TalexPickerField(
                    label = stringResource(R.string.entry_category_label),
                    value = selected?.let { categoryDisplayName(it) }
                        ?: stringResource(R.string.category_none),
                    enabled = !form.editing,
                    onClick = { showPicker = true },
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

    if (showPicker) {
        TalexPickerSheet(
            title = stringResource(R.string.entry_category_label),
            items = options,
            isSelected = { it.id == form.categoryId },
            label = { categoryDisplayName(it) },
            onSelect = {
                onCategoryChange(it.id)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

private val BudgetSortOptions = listOf(
    ListSortOption(BudgetSort.NAME_ASC.key, R.string.sort_name_asc),
    ListSortOption(BudgetSort.SPENT_DESC.key, R.string.sort_spent_desc),
    ListSortOption(BudgetSort.PERCENT_DESC.key, R.string.sort_progress_desc),
    ListSortOption(BudgetSort.REMAINING_ASC.key, R.string.sort_remaining_asc),
)
