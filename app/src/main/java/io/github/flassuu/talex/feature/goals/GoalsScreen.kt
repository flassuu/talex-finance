package io.github.flassuu.talex.feature.goals

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.ui.component.TalexMorphSurface
import io.github.flassuu.talex.ui.component.TalexMoreMenuButton
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.TalexPickerField
import io.github.flassuu.talex.ui.component.CurrencySelector
import io.github.flassuu.talex.ui.component.HeroAmountCard
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.GoalInput
import io.github.flassuu.talex.domain.money.pickableCurrencies
import io.github.flassuu.talex.domain.repository.GoalRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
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
import kotlin.math.roundToInt
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
    private val settingsRepository: SettingsRepository,
    private val rateRepository: RateRepository,
    private val undoBus: UndoBus,
) : ViewModel() {

    data class FormState(
        val id: String? = null,
        val name: String = "",
        val target: String = "",
        val currency: CurrencyCode = CurrencyCode.EUR,
        val targetDate: LocalDate? = null,
        val error: AppError? = null,
    )

    data class UiState(
        val goals: List<Goal> = emptyList(),
        val form: FormState? = null,
        val availableCurrencies: List<CurrencyCode> = emptyList(),
        val loading: Boolean = false,
    )

    private val form = MutableStateFlow<FormState?>(null)

    val uiState: StateFlow<UiState> = combine(
        goalRepository.observeGoals(),
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeAll(),
        form,
    ) { goals, base, rates, f ->
        val available = pickableCurrencies(base ?: CurrencyCode.EUR, rates).toMutableList()
        // An existing goal keeps showing its own currency even when the rate
        // was removed after the goal had been created.
        val current = f?.currency
        if (current != null && current !in available) available.add(current)
        UiState(goals, f, available)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(loading = true),
    )

    fun openCreate() {
        viewModelScope.launch {
            val base = settingsRepository.getBaseCurrency() ?: CurrencyCode.EUR
            form.value = FormState(currency = base)
        }
    }

    fun openEdit(goal: Goal) {
        form.value = FormState(
            id = goal.id,
            name = goal.name,
            target = amountText(goal.targetAmount),
            currency = goal.currency,
            targetDate = goal.targetDate,
        )
    }

    fun closeForm() = form.update { null }

    fun onNameChange(value: String) = form.update { it?.copy(name = value, error = null) }

    fun onTargetChange(value: String) = form.update { it?.copy(target = value, error = null) }

    fun onCurrencyChange(value: CurrencyCode) = form.update { it?.copy(currency = value) }

    fun onDateChange(date: LocalDate?) = form.update { it?.copy(targetDate = date) }

    fun save() {
        val state = form.value ?: return
        val name = state.name.trim()
        if (name.isEmpty()) {
            form.update { it?.copy(error = AppError.NAME_REQUIRED) }
            return
        }
        val target = MoneyFormat.parse(state.target, state.currency)
        if (target == null || target.isZero || target.isNegative) {
            form.update { it?.copy(error = AppError.AMOUNT_INVALID) }
            return
        }
        val input = GoalInput(name = name, targetAmount = target, targetDate = state.targetDate)
        viewModelScope.launch {
            val result = if (state.id == null) {
                goalRepository.create(input)
            } else {
                goalRepository.update(state.id, input)
            }
            when (result) {
                is Outcome.Success -> form.value = null
                is Outcome.Failure -> form.update { it?.copy(error = result.error) }
            }
        }
    }

    fun delete(goal: Goal) {
        viewModelScope.launch {
            when (goalRepository.delete(goal.id)) {
                is Outcome.Success -> undoBus.post(R.string.undo_deleted_goal) { goalRepository.undoDelete() }
                is Outcome.Failure -> Unit
            }
        }
    }

    private fun amountText(money: Money): String =
        BigDecimal(money.amountMinor)
            .movePointLeft(money.currency.fractionDigits)
            .setScale(money.currency.fractionDigits, RoundingMode.UNNECESSARY)
            .toPlainString()
}

@Composable
fun GoalsScreen(
    onOpenGoal: (String) -> Unit,
    viewModel: GoalsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sort = rememberListSort("goals", GoalSortOptions, GoalSort.NAME_ASC.key)
    val goals = remember(state.goals, sort.key) {
        state.goals.sortedWith(goalComparator(sort.key))
    }

    TalexScreen(
        title = stringResource(R.string.goals_title),
        actions = {
            SortMenuButton(sort)
            TalexTopBarActionButton(
                icon = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.add_goal),
                onClick = viewModel::openCreate,
                showBackground = true,
            )
        },
    ) { padding ->
        if (state.loading) {
            TalexLoadingScreen(modifier = Modifier.padding(padding))
        } else if (state.goals.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = Icons.Rounded.Flag,
                    title = stringResource(R.string.goals_empty),
                    message = stringResource(R.string.goals_empty_hint),
                    actionLabel = stringResource(R.string.add_goal),
                    onAction = viewModel::openCreate,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = dockContentPadding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(goals, key = { _, goal -> goal.id }) { index, goal ->
                    GoalCard(
                        goal = goal,
                        index = index,
                        count = goals.size,
                        onOpen = { onOpenGoal(goal.id) },
                        onEdit = { viewModel.openEdit(goal) },
                        onDelete = { viewModel.delete(goal) },
                    )
                }
            }
        }
    }

    state.form?.let { form ->
        GoalDialog(
            form = form,
            availableCurrencies = state.availableCurrencies,
            onDismiss = viewModel::closeForm,
            onNameChange = viewModel::onNameChange,
            onTargetChange = viewModel::onTargetChange,
            onCurrencyChange = viewModel::onCurrencyChange,
            onDateChange = viewModel::onDateChange,
            onConfirm = viewModel::save,
        )
    }
}

@Composable
private fun GoalCard(
    goal: Goal,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val target = goal.targetAmount.amountMinor
    val fraction = if (target > 0) {
        (goal.currentAmount.amountMinor.toFloat() / target).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = TalexMotion.SpatialDefault,
        label = "goalProgress",
    )

    TalexMorphSurface(index = index, count = count, onClick = onOpen) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Box {
                TalexMoreMenuButton(onClick = { menuOpen = true }, bleedRight = 18.dp)
                TalexMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.edit_action)) },
                        onClick = {
                            menuOpen = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete_action)) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.goal_progress,
                        formatMoney(goal.currentAmount),
                        formatMoney(goal.targetAmount),
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.weight(1f).amountSemantics(),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${(fraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            goal.targetDate?.let { date ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.goal_target_date, date.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDialog(
    form: GoalsViewModel.FormState,
    availableCurrencies: List<CurrencyCode>,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onCurrencyChange: (CurrencyCode) -> Unit,
    onDateChange: (LocalDate?) -> Unit,
    onConfirm: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    TalexDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (form.id == null) R.string.add_goal else R.string.edit_goal))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroAmountCard(
                    value = form.target,
                    currency = form.currency,
                    label = stringResource(R.string.goal_target_label),
                    onValueChange = onTargetChange,
                    isError = form.error == AppError.AMOUNT_INVALID,
                )
                TalexTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.goal_name_label),
                    singleLine = true,
                    isError = form.error == AppError.NAME_REQUIRED || form.error == AppError.NAME_TOO_LONG,
                    modifier = Modifier.fillMaxWidth(),
                )
                CurrencySelector(
                    selected = form.currency,
                    onSelect = onCurrencyChange,
                    label = stringResource(R.string.goal_currency_label),
                    enabled = form.id == null,
                    currencies = availableCurrencies,
                    hint = stringResource(R.string.currency_picker_rates_hint),
                )
                TalexPickerField(
                    label = stringResource(R.string.goal_target_date_label),
                    value = form.targetDate?.let {
                        stringResource(R.string.goal_target_date, it.toString())
                    } ?: stringResource(R.string.goal_no_target_date),
                    onClick = { showDatePicker = true },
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

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (form.targetDate ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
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
}

private val GoalSortOptions = listOf(
    ListSortOption(GoalSort.NAME_ASC.key, R.string.sort_name_asc),
    ListSortOption(GoalSort.NAME_DESC.key, R.string.sort_name_desc),
    ListSortOption(GoalSort.PROGRESS_DESC.key, R.string.sort_progress_desc),
    ListSortOption(GoalSort.TARGET_DATE_ASC.key, R.string.sort_target_date_asc),
)
