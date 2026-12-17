package io.github.flassuu.talex.feature.accounts

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.HeroAmountCard
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.TonalAmountField
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.RiskTier
import io.github.flassuu.talex.domain.model.Valuation
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.ValuationRepository
import io.github.flassuu.talex.domain.usecase.UpdateAccountInput
import io.github.flassuu.talex.domain.usecase.UpdateAccountUseCase
import io.github.flassuu.talex.ui.component.AccountTypeSelector
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexActionsCapsule
import io.github.flassuu.talex.ui.component.TalexCapsuleAction
import io.github.flassuu.talex.ui.component.TalexDayHeader
import io.github.flassuu.talex.ui.component.TalexLargeTopBar
import io.github.flassuu.talex.ui.component.TalexMorphSurface
import io.github.flassuu.talex.ui.component.TalexTransactionRow
import io.github.flassuu.talex.ui.component.accountTypeLabel
import io.github.flassuu.talex.ui.component.amountSemantics
import io.github.flassuu.talex.ui.component.capitalRoleLabel
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.entryCategoryColor
import io.github.flassuu.talex.ui.component.TalexIconField
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.riskTierLabel
import io.github.flassuu.talex.ui.component.transactionClick
import io.github.flassuu.talex.feature.entries.dayNet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class AccountDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accountRepository: AccountRepository,
    private val entryRepository: EntryRepository,
    private val valuationRepository: ValuationRepository,
    private val categoryRepository: CategoryRepository,
    colorPreferences: CategoryColorPreferences,
    private val updateAccountUseCase: UpdateAccountUseCase,
    private val undoBus: UndoBus,
) : ViewModel() {

    private val accountId: String = checkNotNull(savedStateHandle.get<String>("accountId"))

    data class FormState(
        val name: String = "",
        val type: AccountType = AccountType.CHECKING,
        val role: CapitalRole? = null,
        val risk: RiskTier = RiskTier.LOW,
        val referenceCashFlow: String = "",
        val icon: String? = null,
        val includeInTotalBalance: Boolean = true,
        val includeInAnalytics: Boolean = true,
        val error: AppError? = null,
    )

    private data class LocalState(
        val editing: Boolean = false,
        val form: FormState = FormState(),
        val message: AppError? = null,
        val saving: Boolean = false,
        val deleted: Boolean = false,
        val adjustOpen: Boolean = false,
        val adjustText: String = "",
        val adjustError: AppError? = null,
    )

    data class UiState(
        val account: Account? = null,
        val entries: List<Entry> = emptyList(),
        val valuations: List<Valuation> = emptyList(),
        val categories: Map<String, Category> = emptyMap(),
        val colors: Map<String, Long> = emptyMap(),
        val editing: Boolean = false,
        val form: FormState = FormState(),
        val message: AppError? = null,
        val saving: Boolean = false,
        val deleted: Boolean = false,
        val adjustOpen: Boolean = false,
        val adjustText: String = "",
        val adjustError: AppError? = null,
    )

    private val local = MutableStateFlow(LocalState())

    private val accountData = combine(
        accountRepository.observeAccount(accountId),
        entryRepository.observeForAccount(accountId),
        valuationRepository.observeForAccount(accountId),
    ) { account, entries, valuations -> Triple(account, entries, valuations) }

    private val rowData = combine(
        categoryRepository.observeCategories(),
        colorPreferences.colors,
    ) { categories, overrides ->
        categories.associateBy { it.id } to categories.associate {
            it.id to (overrides[it.id] ?: colorPreferences.defaultFor(it.id))
        }
    }

    val uiState: StateFlow<UiState> = combine(
        accountData,
        rowData,
        local,
    ) { (account, entries, valuations), (categories, colors), l ->
        UiState(
            account = account,
            entries = entries,
            valuations = valuations,
            categories = categories,
            colors = colors,
            editing = l.editing,
            form = l.form,
            message = l.message,
            saving = l.saving,
            deleted = l.deleted,
            adjustOpen = l.adjustOpen,
            adjustText = l.adjustText,
            adjustError = l.adjustError,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun startEdit() {
        val account = uiState.value.account ?: return
        local.update {
            it.copy(
                editing = true,
                form = FormState(
                    name = account.name,
                    type = account.type,
                    role = account.role,
                    risk = account.risk,
                    referenceCashFlow = account.referenceCashFlow?.let(::moneyText) ?: "",
                    icon = account.icon,
                    includeInTotalBalance = account.includeInTotalBalance,
                    includeInAnalytics = account.includeInAnalytics,
                ),
                message = null,
            )
        }
    }

    fun cancelEdit() = local.update { it.copy(editing = false, form = FormState(), message = null) }

    fun onNameChange(value: String) =
        local.update { it.copy(form = it.form.copy(name = value, error = null)) }

    fun onTypeChange(value: AccountType) =
        local.update { it.copy(form = it.form.copy(type = value)) }

    fun onRoleChange(value: CapitalRole) =
        local.update { it.copy(form = it.form.copy(role = value)) }

    fun onRiskChange(value: RiskTier) =
        local.update { it.copy(form = it.form.copy(risk = value)) }

    fun onReferenceCashFlowChange(value: String) =
        local.update { it.copy(form = it.form.copy(referenceCashFlow = value, error = null)) }

    fun onIconChange(icon: String?) =
        local.update { it.copy(form = it.form.copy(icon = icon)) }

    fun onIncludeInTotalBalanceChange(value: Boolean) =
        local.update { it.copy(form = it.form.copy(includeInTotalBalance = value)) }

    fun onIncludeInAnalyticsChange(value: Boolean) =
        local.update { it.copy(form = it.form.copy(includeInAnalytics = value)) }

    fun save() {
        if (local.value.saving) return
        val form = local.value.form
        val account = uiState.value.account ?: return
        val reference = if (form.type.isValuationBased && form.referenceCashFlow.isNotBlank()) {
            MoneyFormat.parse(form.referenceCashFlow, account.currency) ?: run {
                local.update { it.copy(form = it.form.copy(error = AppError.AMOUNT_INVALID)) }
                return
            }
        } else {
            null
        }
        viewModelScope.launch {
            local.update { it.copy(saving = true) }
            val result = updateAccountUseCase(UpdateAccountInput(accountId, form.name, form.type))
            if (result is Outcome.Failure) {
                local.update { it.copy(saving = false, form = it.form.copy(error = result.error)) }
                return@launch
            }
            val inclusions = accountRepository.updateAccountInclusions(
                accountId,
                form.includeInTotalBalance,
                form.includeInAnalytics,
            )
            if (inclusions is Outcome.Failure) {
                local.update { it.copy(saving = false, form = it.form.copy(error = inclusions.error)) }
                return@launch
            }
            if (form.type.isValuationBased) {
                val profile = accountRepository.updateCapitalProfile(
                    accountId,
                    form.role,
                    form.risk,
                    reference,
                )
                if (profile is Outcome.Failure) {
                    local.update { it.copy(saving = false, form = it.form.copy(error = profile.error)) }
                    return@launch
                }
            }
            accountRepository.setIcon(accountId, form.icon)
            local.update {
                it.copy(editing = false, saving = false, form = FormState(), message = null)
            }
        }
    }

    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            when (val result = accountRepository.setArchived(accountId, archived)) {
                is Outcome.Success -> local.update { it.copy(message = null) }
                is Outcome.Failure -> local.update { it.copy(message = result.error) }
            }
        }
    }

    fun delete() {
        viewModelScope.launch {
            when (val result = accountRepository.deleteAccount(accountId)) {
                is Outcome.Success -> {
                    undoBus.post(R.string.undo_deleted_account) { accountRepository.undoDelete() }
                    local.update { it.copy(deleted = true, message = null) }
                }

                is Outcome.Failure -> local.update { it.copy(message = result.error) }
            }
        }
    }

    fun openAdjust() {
        val account = uiState.value.account ?: return
        local.update {
            it.copy(adjustOpen = true, adjustText = amountText(account), adjustError = null)
        }
    }

    fun closeAdjust() = local.update { it.copy(adjustOpen = false, adjustError = null) }

    fun onAdjustChange(value: String) =
        local.update { it.copy(adjustText = value, adjustError = null) }

    fun saveAdjust() {
        val state = uiState.value
        val account = state.account ?: return
        val parsed = MoneyFormat.parse(state.adjustText, account.currency)
        if (parsed == null) {
            local.update { it.copy(adjustError = AppError.AMOUNT_INVALID) }
            return
        }
        viewModelScope.launch {
            when (val result = accountRepository.adjustBalance(account.id, parsed, LocalDate.now())) {
                is Outcome.Success -> local.update { it.copy(adjustOpen = false, adjustError = null) }
                is Outcome.Failure -> local.update { it.copy(adjustError = result.error) }
            }
        }
    }

    private fun amountText(account: Account): String = moneyText(account.balance)

    private fun moneyText(money: io.github.flassuu.talex.core.money.Money): String =
        BigDecimal(money.amountMinor)
            .movePointLeft(money.currency.fractionDigits)
            .toPlainString()

    fun clearMessage() = local.update { it.copy(message = null) }
}

@Composable
fun AccountDetailScreen(
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    viewModel: AccountDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    val account = state.account
    Scaffold(
        topBar = {
            TalexLargeTopBar(
                title = account?.name ?: stringResource(R.string.account_title),
                subtitle = account?.let { current ->
                    buildString {
                        append(accountTypeLabel(current.type))
                        append(" · ").append(current.currency.value)
                        if (current.archived) {
                            append(" · ").append(stringResource(R.string.account_archived_label))
                        }
                    }
                },
                actions = {
                    if (account != null) {
                        TalexActionsCapsule(
                            actions = buildList {
                                add(
                                    TalexCapsuleAction(
                                        icon = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.edit_action),
                                        onClick = viewModel::startEdit,
                                    ),
                                )
                                if (!account.type.isValuationBased) {
                                    add(
                                        TalexCapsuleAction(
                                            icon = Icons.Outlined.Tune,
                                            contentDescription = stringResource(R.string.adjust_balance),
                                            onClick = viewModel::openAdjust,
                                        ),
                                    )
                                }
                                add(
                                    TalexCapsuleAction(
                                        icon = if (account.archived) {
                                            Icons.Outlined.Unarchive
                                        } else {
                                            Icons.Outlined.Archive
                                        },
                                        contentDescription = stringResource(
                                            if (account.archived) {
                                                R.string.unarchive_account
                                            } else {
                                                R.string.archive_account
                                            },
                                        ),
                                        onClick = { viewModel.setArchived(!account.archived) },
                                    ),
                                )
                                add(
                                    TalexCapsuleAction(
                                        icon = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.delete_account),
                                        onClick = { showDeleteConfirm = true },
                                    ),
                                )
                            },
                        )
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        if (account == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = dockContentPadding(vertical = 8.dp),
        ) {
            item { AccountBalanceHero(account) }
            item { Spacer(Modifier.height(12.dp)) }

            state.message?.let { error ->
                item {
                    Text(
                        text = errorMessage(error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (account.type.isValuationBased) {
                item { SectionTitle(stringResource(R.string.valuations_title)) }
                item { Spacer(Modifier.height(8.dp)) }
                if (state.valuations.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.TrendingUp,
                            title = stringResource(R.string.valuations_title),
                            message = stringResource(R.string.valuations_empty),
                        )
                    }
                } else {
                    itemsIndexed(state.valuations, key = { _, valuation -> valuation.id }) { index, valuation ->
                        ValuationRow(
                            valuation = valuation,
                            index = index,
                            count = state.valuations.size,
                            modifier = Modifier.padding(top = if (index == 0) 0.dp else 2.dp),
                        )
                    }
                }
            } else {
                item { SectionTitle(stringResource(R.string.transactions_title)) }
                if (state.entries.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.ReceiptLong,
                            title = stringResource(R.string.transactions_title),
                            message = stringResource(R.string.account_no_entries),
                        )
                    }
                } else {
                    val groups = state.entries.groupBy { it.date }
                    groups.keys.sortedDescending().forEach { day ->
                        val dayEntries = groups.getValue(day)
                        item(key = "day-$day") {
                            TalexDayHeader(day = day, net = dayNet(dayEntries))
                        }
                        itemsIndexed(dayEntries, key = { _, entry -> entry.id }) { index, entry ->
                            TalexTransactionRow(
                                entry = entry,
                                accountName = null,
                                category = entry.categoryId?.let { state.categories[it] },
                                categoryColor = entryCategoryColor(entry, state.colors),
                                onClick = transactionClick(entry, onOpenEntry),
                                index = index,
                                count = dayEntries.size,
                                modifier = Modifier.padding(top = if (index == 0) 0.dp else 2.dp),
                            )
                        }
                        item(key = "gap-$day") { Spacer(Modifier.height(10.dp)) }
                    }
                }
            }
        }
    }

    if (state.editing) {
        EditAccountDialog(
            form = state.form,
            saving = state.saving,
            currency = account?.currency ?: CurrencyCode.EUR,
            onDismiss = viewModel::cancelEdit,
            onNameChange = viewModel::onNameChange,
            onTypeChange = viewModel::onTypeChange,
            onRoleChange = viewModel::onRoleChange,
            onRiskChange = viewModel::onRiskChange,
            onReferenceCashFlowChange = viewModel::onReferenceCashFlowChange,
            onIconChange = viewModel::onIconChange,
            onIncludeInTotalBalanceChange = viewModel::onIncludeInTotalBalanceChange,
            onIncludeInAnalyticsChange = viewModel::onIncludeInAnalyticsChange,
            archived = account?.archived == true,
            onConfirm = viewModel::save,
        )
    }

    if (state.adjustOpen) {
        TalexDialog(
            onDismissRequest = viewModel::closeAdjust,
            title = { Text(stringResource(R.string.adjust_balance)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroAmountCard(
                        value = state.adjustText,
                        currency = account?.currency ?: CurrencyCode.EUR,
                        label = stringResource(R.string.new_balance_label),
                        onValueChange = viewModel::onAdjustChange,
                        isError = state.adjustError == AppError.AMOUNT_INVALID,
                    )
                    state.adjustError?.let { error ->
                        Text(
                            text = errorMessage(error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveAdjust) {
                    Text(stringResource(R.string.save_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeAdjust) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        )
    }

    if (showDeleteConfirm) {
        TalexDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_account)) },
            text = { Text(stringResource(R.string.delete_account_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.delete()
                    },
                ) {
                    Text(stringResource(R.string.delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        )
    }
}

@Composable
private fun AccountBalanceHero(account: Account) {
    val scheme = MaterialTheme.colorScheme
    val valuation = account.type.isValuationBased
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
        Text(
            text = stringResource(
                if (valuation) R.string.account_current_value_label else R.string.balance_label,
            ),
            style = MaterialTheme.typography.titleMedium,
            color = scheme.onSurfaceVariant,
        )
        Text(
            text = formatMoney(account.balance),
            style = MaterialTheme.typography.displayMedium,
            color = if (account.balance.isNegative) scheme.error else scheme.onSurface,
            maxLines = 1,
            modifier = Modifier.amountSemantics(),
            autoSize = TextAutoSize.StepBased(
                minFontSize = 24.sp,
                maxFontSize = 44.sp,
                stepSize = 1.sp,
            ),
        )
        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeroChip(
                text = accountTypeLabel(account.type),
                container = scheme.secondaryContainer,
                content = scheme.onSecondaryContainer,
            )
            HeroChip(
                text = account.currency.value,
                container = scheme.surfaceContainerHigh,
                content = scheme.onSurface,
            )
            if (account.archived) {
                HeroChip(
                    text = stringResource(R.string.account_archived_label),
                    container = scheme.errorContainer,
                    content = scheme.onErrorContainer,
                )
            }
        }
        if (valuation) {
            account.role?.let { role ->
                Text(
                    text = capitalRoleLabel(role) + " · " + riskTierLabel(account.risk),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
            } ?: Text(
                text = riskTierLabel(account.risk),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun HeroChip(text: String, container: Color, content: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun ValuationRow(
    valuation: Valuation,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    TalexMorphSurface(
        index = index,
        count = count,
        modifier = modifier,
        color = scheme.surfaceContainer,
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
                    .background(scheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.TrendingUp,
                    contentDescription = null,
                    tint = scheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatMoney(valuation.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.amountSemantics(),
                )
                Text(
                    text = valuation.date.toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EditAccountDialog(
    form: AccountDetailViewModel.FormState,
    saving: Boolean,
    currency: CurrencyCode,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onTypeChange: (AccountType) -> Unit,
    onRoleChange: (CapitalRole) -> Unit,
    onRiskChange: (RiskTier) -> Unit,
    onReferenceCashFlowChange: (String) -> Unit,
    onIconChange: (String?) -> Unit,
    onIncludeInTotalBalanceChange: (Boolean) -> Unit,
    onIncludeInAnalyticsChange: (Boolean) -> Unit,
    archived: Boolean,
    onConfirm: () -> Unit,
) {
    TalexDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_account)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TalexTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.account_name_label),
                    singleLine = true,
                    isError = form.error == AppError.NAME_REQUIRED || form.error == AppError.NAME_TOO_LONG,
                    modifier = Modifier.fillMaxWidth(),
                )
                AccountTypeSelector(selected = form.type, onSelect = onTypeChange)
                AccountInclusionSwitches(
                    includeInTotalBalance = form.includeInTotalBalance,
                    includeInAnalytics = form.includeInAnalytics,
                    onIncludeInTotalBalanceChange = onIncludeInTotalBalanceChange,
                    onIncludeInAnalyticsChange = onIncludeInAnalyticsChange,
                    archived = archived,
                )
                Text(
                    text = stringResource(R.string.category_icon_label),
                    style = MaterialTheme.typography.labelMedium,
                )
                TalexIconField(
                    selected = form.icon,
                    accent = MaterialTheme.colorScheme.primary,
                    onSelect = onIconChange,
                )
                if (form.type.isValuationBased) {
                    Text(
                        text = stringResource(R.string.capital_profile_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(R.string.account_role_label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    TalexSegmentedPicker(
                        options = CapitalRole.entries.map { it as CapitalRole? },
                        selected = form.role,
                        label = { role -> role?.let { capitalRoleLabel(it) } ?: "" },
                        onSelect = { role -> role?.let(onRoleChange) },
                    )
                    Text(
                        text = stringResource(R.string.account_risk_label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    TalexSegmentedPicker(
                        options = RiskTier.entries,
                        selected = form.risk,
                        label = { riskTierLabel(it) },
                        onSelect = onRiskChange,
                    )
                    TonalAmountField(
                        value = form.referenceCashFlow,
                        onValueChange = onReferenceCashFlowChange,
                        label = stringResource(R.string.reference_cash_flow_label),
                        currency = currency,
                        isError = form.error == AppError.AMOUNT_INVALID,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    text = stringResource(R.string.account_currency_locked),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                Text(stringResource(R.string.save_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
    )
}
