package io.github.flassuu.talex.feature.entries

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.MoneyFormat
import io.github.flassuu.talex.domain.money.AmountCalculator
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryLineInput
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.money.convertAtDate
import io.github.flassuu.talex.domain.money.exchangeRate
import io.github.flassuu.talex.domain.money.formatRate
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.LabelRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.data.preferences.CalculatorPreferences
import io.github.flassuu.talex.data.preferences.CalculatorSettings
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.domain.usecase.SaveEntryInput
import io.github.flassuu.talex.domain.usecase.SaveEntryUseCase
import io.github.flassuu.talex.domain.usecase.SaveTransferInput
import io.github.flassuu.talex.domain.repository.TransferRepository
import io.github.flassuu.talex.domain.usecase.SaveTransferUseCase
import io.github.flassuu.talex.ui.component.AmountField
import io.github.flassuu.talex.ui.component.EntryTypeBar
import io.github.flassuu.talex.ui.component.EntryTypeOption
import io.github.flassuu.talex.ui.component.HeroAmountCard
import io.github.flassuu.talex.ui.component.LocalCalculatorController
import io.github.flassuu.talex.ui.component.LocalEntryExitController
import io.github.flassuu.talex.ui.component.LocalEntrySaveController
import io.github.flassuu.talex.ui.component.TalexActionsCapsule
import io.github.flassuu.talex.ui.component.TalexCapsuleAction
import io.github.flassuu.talex.ui.component.TalexPickerField
import io.github.flassuu.talex.ui.component.TalexPickerSheet
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSheet
import io.github.flassuu.talex.ui.component.TalexTextField
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.component.TonalAmountField
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.entryTypeLabel
import io.github.flassuu.talex.ui.component.errorMessage
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.motion.TalexMotion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import kotlin.math.abs

@HiltViewModel
class EntryEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val entryRepository: EntryRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val labelRepository: LabelRepository,
    private val colorPreferences: CategoryColorPreferences,
    private val saveEntry: SaveEntryUseCase,
    private val saveTransfer: SaveTransferUseCase,
    private val transferRepository: TransferRepository,
    private val rateRepository: RateRepository,
    private val calculatorPreferences: CalculatorPreferences,
    private val undoBus: UndoBus,
) : ViewModel() {

    val calculatorSettings: StateFlow<CalculatorSettings> = calculatorPreferences.settings

    private val entryId: String? = savedStateHandle.get<String>("entryId")

    private val initialType: EntryType = savedStateHandle.get<String>("type")
        ?.let { runCatching { EntryType.valueOf(it) }.getOrNull() }
        ?.takeIf {
            it == EntryType.INCOME || it == EntryType.EXPENSE ||
                it == EntryType.REFUND || it == EntryType.TRANSFER
        }
        ?: EntryType.EXPENSE

    /** The quick-add fan can land directly on a split (ADR-0046). */
    private val initialSplit: Boolean = savedStateHandle.get<String>("type") == "SPLIT"

    data class LineState(
        val categoryId: String? = null,
        val amount: String = "",
        val note: String = "",
    )

    data class FormState(
        val type: EntryType = EntryType.EXPENSE,
        val amount: String = "",
        val accountId: String? = null,
        val categoryId: String? = null,
        val date: LocalDate = LocalDate.now(),
        val description: String = "",
        val payee: String = "",
        val notes: String = "",
        val labels: List<String> = emptyList(),
        val labelInput: String = "",
        val split: Boolean = false,
        val lines: List<LineState> = emptyList(),
        val refundedEntryId: String? = null,
        /** The transfer group being edited, when the entry is one side of a pair. */
        val transferGroupId: String? = null,
        val destinationAccountId: String? = null,
        val destinationAmount: String = "",
        val transferLinked: Boolean = true,
        val transferRate: String = "",
        val transferRateManual: Boolean = false,
        val error: AppError? = null,
    )

    data class UiState(
        val accounts: List<Account> = emptyList(),
        val categories: List<Category> = emptyList(),
        val form: FormState = FormState(),
        val editing: Boolean = false,
        /** The type the entry had when it was opened for editing; drives convert-on-save. */
        val originalType: EntryType? = null,
        val loading: Boolean = true,
        val saving: Boolean = false,
        val done: Boolean = false,
        val isDirty: Boolean = false,
        val refundOpen: Boolean = false,
        val refundAmount: String = "",
        val refundError: AppError? = null,
        val refundCandidates: List<Entry> = emptyList(),
        val existingLabels: List<String> = emptyList(),
        val colors: Map<String, Long> = emptyMap(),
        val rates: List<Rate> = emptyList(),
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    private var initialForm: FormState? = null

    init {
        viewModelScope.launch {
            labelRepository.observeLabels().collect { labels ->
                _uiState.update { it.copy(existingLabels = labels.map { label -> label.name }) }
            }
        }
        viewModelScope.launch {
            combine(
                categoryRepository.observeCategories(),
                colorPreferences.colors,
            ) { categories, overrides ->
                categories.associate { category ->
                    category.id to (
                        overrides[category.id]
                            ?: colorPreferences.defaultFor(category.id)
                        )
                }
            }.collect { colors ->
                _uiState.update { it.copy(colors = colors) }
            }
        }
        viewModelScope.launch {
            rateRepository.observeAll().collect { rates ->
                _uiState.update { it.copy(rates = rates) }
            }
        }
        viewModelScope.launch {
            val accounts = accountRepository.observeAccounts().first()
                .filter { !it.type.isValuationBased }
            val categories = categoryRepository.observeCategories().first()
            val entry = entryId?.let { entryRepository.get(it) }
            val labels = entryId?.let { entryRepository.labelsForEntry(it) } ?: emptyList()
            val candidates = entryRepository.observeAllWithLines().first()
                .filter { it.type == EntryType.EXPENSE && it.deletedAt == null }
                .sortedByDescending { it.date }
                .take(60)
            val transfer = entry
                ?.takeIf { it.type == EntryType.TRANSFER }
                ?.transferGroupId
                ?.let { transferRepository.get(it) }
            val form = if (entry != null) {
                val entryLines = entry.lines.map { line ->
                    LineState(
                        categoryId = line.categoryId,
                        amount = amountToText(line.amount.amountMinor, line.amount.currency.fractionDigits),
                        note = line.note.orEmpty(),
                    )
                }
                val base = FormState(
                    type = entry.type,
                    amount = amountToText(entry.amount.amountMinor, entry.amount.currency.fractionDigits),
                    accountId = entry.accountId,
                    categoryId = entry.categoryId,
                    date = entry.date,
                    description = listOf(entry.description, entry.notes.orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString(" "),
                    payee = entry.payee.orEmpty(),
                    notes = "",
                    labels = labels.map { it.name },
                    split = entryLines.isNotEmpty(),
                    lines = entryLines,
                    refundedEntryId = entry.refundedEntryId,
                    transferGroupId = entry.transferGroupId,
                )
                if (transfer != null) {
                    base.copy(
                        type = EntryType.TRANSFER,
                        accountId = transfer.sourceAccountId,
                        amount = amountToText(
                            transfer.sourceAmount.amountMinor,
                            transfer.sourceAmount.currency.fractionDigits,
                        ),
                        destinationAccountId = transfer.destinationAccountId,
                        destinationAmount = amountToText(
                            transfer.destinationAmount.amountMinor,
                            transfer.destinationAmount.currency.fractionDigits,
                        ),
                        transferRate = formatRate(transfer.rate, 4),
                        date = transfer.date,
                        description = transfer.description,
                        transferGroupId = transfer.id,
                    )
                } else {
                    base
                }
            } else {
                FormState(
                    type = initialType,
                    accountId = accounts.firstOrNull { !it.archived }?.id,
                    split = initialSplit,
                    lines = if (initialSplit) listOf(LineState(), LineState()) else emptyList(),
                )
            }
            initialForm = form
            _uiState.update { current ->
                UiState(
                    accounts = accounts,
                    categories = categories,
                    form = form,
                    editing = entry != null,
                    originalType = entry?.type,
                    loading = false,
                    isDirty = false,
                    refundCandidates = candidates,
                    existingLabels = current.existingLabels,
                    colors = current.colors,
                    rates = current.rates,
                )
            }
        }
    }

    fun onTypeChange(type: EntryType) = updateForm { form ->
        val flowType = type == EntryType.REFUND || type == EntryType.TRANSFER
        form.copy(
            type = type,
            error = null,
            split = false,
            lines = emptyList(),
            categoryId = if (flowType) null else form.categoryId,
            refundedEntryId = if (type == EntryType.REFUND) form.refundedEntryId else null,
            destinationAccountId = if (type == EntryType.TRANSFER) form.destinationAccountId else null,
            destinationAmount = if (type == EntryType.TRANSFER) form.destinationAmount else "",
            transferLinked = if (type == EntryType.TRANSFER) true else form.transferLinked,
            transferRate = if (type == EntryType.TRANSFER) form.transferRate else "",
            transferRateManual = if (type == EntryType.TRANSFER) form.transferRateManual else false,
        )
    }

    fun onDestinationAccountChange(id: String) = updateForm { form ->
        val next = refreshTransferRate(
            form.copy(destinationAccountId = id, error = null),
            autoFill = true,
        )
        resyncTransfer(next, preferSource = true)
    }

    fun onDestinationAmountChange(value: String) {
        val evaluated = evaluateInput(value)
        updateForm { form ->
            val next = form.copy(destinationAmount = evaluated, error = null)
            if (next.type == EntryType.TRANSFER) syncFromDestination(next) else next
        }
    }

    fun onTransferLinkedChange(linked: Boolean) = updateForm { form ->
        val next = form.copy(transferLinked = linked, error = null)
        if (next.type == EntryType.TRANSFER && linked) {
            val rated = refreshTransferRate(next, autoFill = next.transferRate.isBlank())
            resyncTransfer(rated, preferSource = rated.amount.isNotBlank())
        } else {
            next
        }
    }

    fun onTransferRateChange(value: String) = updateForm { form ->
        val next = form.copy(transferRate = value, transferRateManual = true, error = null)
        if (next.type == EntryType.TRANSFER && next.transferLinked) {
            resyncTransfer(next, preferSource = next.amount.isNotBlank())
        } else {
            next
        }
    }

    private fun evaluateInput(value: String): String {
        val trimmed = value.trimEnd()
        return if (trimmed.endsWith("=")) {
            AmountCalculator.evaluate(trimmed.dropLast(1))
                ?.stripTrailingZeros()
                ?.toPlainString()
                ?: value
        } else {
            value
        }
    }

    private fun parseMinor(value: String, currency: CurrencyCode): Long? {
        if (value.isBlank()) return null
        return MoneyFormat.parse(value, currency)?.amountMinor
            ?: AmountCalculator.evaluate(value)?.toPlainString()
                ?.let { MoneyFormat.parse(it, currency) }
                ?.amountMinor
    }

    private fun resyncTransfer(form: FormState, preferSource: Boolean): FormState {
        if (form.type != EntryType.TRANSFER || !form.transferLinked) return form
        return when {
            preferSource && form.amount.isNotBlank() -> syncFromSource(form)
            !preferSource && form.destinationAmount.isNotBlank() -> syncFromDestination(form)
            form.amount.isNotBlank() -> syncFromSource(form)
            form.destinationAmount.isNotBlank() -> syncFromDestination(form)
            else -> form
        }
    }

    private fun transferAccounts(form: FormState): Pair<Account, Account>? {
        val accounts = _uiState.value.accounts
        val source = accounts.firstOrNull { it.id == form.accountId } ?: return null
        val destination = accounts.firstOrNull { it.id == form.destinationAccountId } ?: return null
        return source to destination
    }

    private fun refreshTransferRate(form: FormState, autoFill: Boolean): FormState {
        if (form.type != EntryType.TRANSFER) return form
        val (source, destination) = transferAccounts(form) ?: return form
        if (source.currency == destination.currency) {
            return form.copy(transferRate = "", transferRateManual = false)
        }
        if (autoFill || !form.transferRateManual || form.transferRate.isBlank()) {
            val rate = exchangeRate(
                source.currency,
                destination.currency,
                _uiState.value.rates,
                form.date,
            )
            return form.copy(
                transferRate = rate?.let { formatRate(it, 4) }.orEmpty(),
                transferRateManual = false,
            )
        }
        return form
    }

    private fun parsedTransferRate(form: FormState): BigDecimal? =
        form.transferRate.trim().replace(',', '.').toBigDecimalOrNull()
            ?.takeIf { it.signum() > 0 }

    private fun syncFromSource(form: FormState): FormState {
        if (form.type != EntryType.TRANSFER || !form.transferLinked) return form
        val (source, destination) = transferAccounts(form) ?: return form
        if (form.amount.isBlank()) return form.copy(destinationAmount = "")
        val sourceMinor = parseMinor(form.amount, source.currency) ?: return form
        val destinationMinor = if (source.currency == destination.currency) {
            sourceMinor
        } else {
            val rate = parsedTransferRate(form) ?: return form
            BigDecimal(sourceMinor).multiply(rate)
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .toLong()
        }
        return form.copy(
            destinationAmount = amountToText(
                abs(destinationMinor),
                destination.currency.fractionDigits,
            ),
        )
    }

    private fun syncFromDestination(form: FormState): FormState {
        if (form.type != EntryType.TRANSFER || !form.transferLinked) return form
        val (source, destination) = transferAccounts(form) ?: return form
        if (form.destinationAmount.isBlank()) return form.copy(amount = "")
        val destinationMinor = parseMinor(form.destinationAmount, destination.currency) ?: return form
        val sourceMinor = if (source.currency == destination.currency) {
            destinationMinor
        } else {
            val rate = parsedTransferRate(form) ?: return form
            BigDecimal(destinationMinor).divide(rate, 0, java.math.RoundingMode.HALF_UP)
                .toLong()
        }
        return form.copy(
            amount = amountToText(abs(sourceMinor), source.currency.fractionDigits),
        )
    }

    /** Picks the original expense for a general refund and prefills account and amount. */
    fun selectRefundOriginal(original: Entry) {
        updateForm { form ->
            form.copy(
                type = EntryType.REFUND,
                refundedEntryId = original.id,
                accountId = original.accountId,
                amount = BigDecimal(original.amount.amountMinor).abs()
                    .movePointLeft(original.amount.currency.fractionDigits)
                    .setScale(original.amount.currency.fractionDigits, RoundingMode.UNNECESSARY)
                    .toPlainString(),
                description = form.description.ifBlank { "Refund: " + original.description },
                split = false,
                lines = emptyList(),
                categoryId = null,
                error = null,
            )
        }
    }

    fun onAmountChange(value: String) {
        // An expression ending in "=" is reduced in place (roadmap 6.8).
        val evaluated = evaluateInput(value)
        updateForm { form ->
            val next = form.copy(amount = evaluated, error = null)
            if (next.type == EntryType.TRANSFER) syncFromSource(next) else next
        }
    }

    fun onAccountChange(id: String) = updateForm { form ->
        val next = refreshTransferRate(form.copy(accountId = id, error = null), autoFill = true)
        resyncTransfer(next, preferSource = true)
    }

    fun onCategoryChange(id: String?) = updateForm { it.copy(categoryId = id) }

    fun onDateChange(date: LocalDate) = updateForm { form ->
        val next = refreshTransferRate(form.copy(date = date), autoFill = true)
        resyncTransfer(next, preferSource = true)
    }

    fun onDescriptionChange(value: String) = updateForm { it.copy(description = value, error = null) }

    fun onPayeeChange(value: String) = updateForm { it.copy(payee = value) }

    fun onNotesChange(value: String) = updateForm { it.copy(notes = value) }

    fun onLabelInputChange(value: String) = updateForm { it.copy(labelInput = value) }

    fun addLabel() {
        addLabelValue(_uiState.value.form.labelInput)
    }

    fun addLabelValue(value: String) {
        val label = value.trim()
        if (label.isEmpty()) return
        val existing = _uiState.value.existingLabels.firstOrNull {
            it.equals(label, ignoreCase = true)
        }
        val candidate = existing ?: label
        updateForm { form ->
            if (form.labels.any { it.equals(candidate, ignoreCase = true) }) {
                form.copy(labelInput = "")
            } else {
                form.copy(labels = form.labels + candidate, labelInput = "")
            }
        }
        if (existing == null) {
            // A brand-new label joins the label list right away, so it is
            // available on the Labels screen and for autocomplete immediately.
            viewModelScope.launch {
                when (val result = labelRepository.findOrCreate(label)) {
                    is Outcome.Success -> {
                        val storedName = result.value.name
                        _uiState.update { state ->
                            state.copy(
                                existingLabels = (state.existingLabels + storedName)
                                    .distinctBy { it.lowercase() },
                                form = state.form.copy(
                                    labels = state.form.labels.map {
                                        if (it.equals(label, ignoreCase = true)) storedName else it
                                    },
                                ),
                            )
                        }
                    }
                    is Outcome.Failure -> Unit
                }
            }
        }
    }

    fun removeLabel(label: String) = updateForm { form ->
        form.copy(labels = form.labels.filterNot { it == label })
    }

    fun onSplitChange(enabled: Boolean) = updateForm { form ->
        if (enabled) {
            form.copy(
                type = EntryType.EXPENSE,
                split = true,
                categoryId = null,
                lines = if (form.lines.size >= 2) form.lines else listOf(LineState(), LineState()),
            )
        } else {
            form.copy(split = false, lines = emptyList())
        }
    }

    fun onLineCategoryChange(index: Int, categoryId: String) = updateForm { form ->
        form.copy(
            lines = form.lines.mapIndexed { i, line ->
                if (i == index) line.copy(categoryId = categoryId) else line
            },
        )
    }

    fun onLineAmountChange(index: Int, value: String) = updateForm { form ->
        form.copy(
            lines = form.lines.mapIndexed { i, line ->
                if (i == index) line.copy(amount = value) else line
            },
            error = null,
        )
    }

    fun onLineNoteChange(index: Int, value: String) = updateForm { form ->
        form.copy(
            lines = form.lines.mapIndexed { i, line ->
                if (i == index) line.copy(note = value) else line
            },
        )
    }

    fun addLine() = updateForm { it.copy(lines = it.lines + LineState()) }

    fun removeLine(index: Int) = updateForm { form ->
        val next = form.lines.filterIndexed { i, _ -> i != index }
        form.copy(lines = next, split = next.isNotEmpty())
    }

    fun save() {
        val state = _uiState.value
        if (state.saving) return
        val form = state.form
        val account = state.accounts.firstOrNull { it.id == form.accountId }
        if (account == null) {
            updateForm { it.copy(error = AppError.ACCOUNT_NOT_FOUND) }
            return
        }
        if (form.type == EntryType.TRANSFER) {
            val destination = form.destinationAccountId
                ?.let { id -> state.accounts.firstOrNull { it.id == id } }
            if (destination == null) {
                updateForm { it.copy(error = AppError.ACCOUNT_NOT_FOUND) }
                return
            }
            val sourceAmount = MoneyFormat.parse(form.amount, account.currency)
                ?: AmountCalculator.evaluate(form.amount)
                    ?.toPlainString()
                    ?.let { MoneyFormat.parse(it, account.currency) }
            if (sourceAmount == null || sourceAmount.isZero) {
                updateForm { it.copy(error = AppError.AMOUNT_INVALID) }
                return
            }
            val destinationAmount = if (
                form.destinationAmount.isBlank() && account.currency == destination.currency
            ) {
                sourceAmount.abs()
            } else {
                MoneyFormat.parse(form.destinationAmount, destination.currency)
            }
            if (destinationAmount == null || destinationAmount.isZero) {
                updateForm { it.copy(error = AppError.AMOUNT_INVALID) }
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(saving = true) }
                val result = saveTransfer(
                    SaveTransferInput(
                        id = form.transferGroupId,
                        sourceAccountId = account.id,
                        destinationAccountId = destination.id,
                        sourceAmount = sourceAmount.abs(),
                        destinationAmount = destinationAmount.abs(),
                        date = form.date,
                        description = form.description,
                        payee = form.payee.trim().ifEmpty { null },
                        labelNames = form.labels,
                    ),
                )
                when (result) {
                    is Outcome.Success -> {
                        // Converting an existing entry into a transfer removes the
                        // original, otherwise saving would leave a duplicate.
                        val current = _uiState.value
                        if (current.editing &&
                            current.originalType != null &&
                            current.originalType != EntryType.TRANSFER
                        ) {
                            entryId?.let { entryRepository.delete(it) }
                        }
                        _uiState.update { it.copy(saving = false, done = true) }
                    }

                    is Outcome.Failure -> _uiState.update {
                        it.copy(saving = false, form = it.form.copy(error = result.error))
                    }
                }
            }
            return
        }
        if (form.type == EntryType.REFUND && form.refundedEntryId == null) {
            updateForm { it.copy(error = AppError.REFUND_INVALID) }
            return
        }
        val lines = if (form.split) {
            val built = mutableListOf<EntryLineInput>()
            for (line in form.lines) {
                val categoryId = line.categoryId
                if (categoryId == null) {
                    updateForm { it.copy(error = AppError.SPLIT_INVALID) }
                    return
                }
                val lineAmount = MoneyFormat.parse(line.amount, account.currency)
                if (lineAmount == null || lineAmount.isZero) {
                    updateForm { it.copy(error = AppError.AMOUNT_INVALID) }
                    return
                }
                val lineSigned = if (form.type == EntryType.INCOME) lineAmount.abs() else -lineAmount.abs()
                built.add(EntryLineInput(categoryId, lineSigned, line.note.ifBlank { null }))
            }
            if (built.size < 2) {
                updateForm { it.copy(error = AppError.SPLIT_INVALID) }
                return
            }
            built
        } else {
            emptyList()
        }
        // The split total is the sum of its lines; a simple entry uses its amount field.
        val signed = if (form.split) {
            Money(lines.sumOf { it.amount.amountMinor }, account.currency)
        } else {
            val parsed = MoneyFormat.parse(form.amount, account.currency)
                ?: AmountCalculator.evaluate(form.amount)
                    ?.toPlainString()
                    ?.let { MoneyFormat.parse(it, account.currency) }
            if (parsed == null || parsed.isZero) {
                updateForm { it.copy(error = AppError.AMOUNT_INVALID) }
                return
            }
            when (form.type) {
                EntryType.INCOME -> parsed.abs()
                EntryType.EXPENSE -> -parsed.abs()
                else -> parsed
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            val result = saveEntry(
                SaveEntryInput(
                    id = entryId,
                    accountId = account.id,
                    type = form.type,
                    amount = signed,
                    date = form.date,
                    description = form.description,
                    payee = form.payee,
                    notes = form.notes,
                    categoryId = if (form.split || form.type == EntryType.REFUND) null else form.categoryId,
                    labelNames = form.labels,
                    lines = lines,
                    refundedEntryId = if (form.type == EntryType.REFUND) form.refundedEntryId else null,
                ),
            )
            when (result) {
                is Outcome.Success -> _uiState.update { it.copy(saving = false, done = true) }
                is Outcome.Failure -> _uiState.update {
                    it.copy(saving = false, form = it.form.copy(error = result.error))
                }
            }
        }
    }

    fun openRefund() {
        val state = _uiState.value
        val account = state.accounts.firstOrNull { it.id == state.form.accountId } ?: return
        val amountText = MoneyFormat.parse(state.form.amount, account.currency)?.let { money ->
            BigDecimal(money.amountMinor).abs()
                .movePointLeft(account.currency.fractionDigits)
                .setScale(account.currency.fractionDigits, RoundingMode.UNNECESSARY)
                .toPlainString()
        }.orEmpty()
        _uiState.update { it.copy(refundOpen = true, refundAmount = amountText, refundError = null) }
    }

    fun closeRefund() = _uiState.update { it.copy(refundOpen = false, refundError = null) }

    fun onRefundAmountChange(value: String) =
        _uiState.update { it.copy(refundAmount = value, refundError = null) }

    fun confirmRefund() {
        val state = _uiState.value
        val id = entryId ?: return
        val account = state.accounts.firstOrNull { it.id == state.form.accountId } ?: return
        val parsed = MoneyFormat.parse(state.refundAmount, account.currency)
        if (parsed == null || parsed.isZero || parsed.isNegative) {
            _uiState.update { it.copy(refundError = AppError.AMOUNT_INVALID) }
            return
        }
        viewModelScope.launch {
            val original = entryRepository.get(id) ?: return@launch
            _uiState.update { it.copy(saving = true) }
            val result = saveEntry(
                SaveEntryInput(
                    accountId = account.id,
                    type = EntryType.REFUND,
                    amount = parsed.abs(),
                    date = LocalDate.now(),
                    description = "Refund: " + original.description,
                    refundedEntryId = id,
                ),
            )
            when (result) {
                is Outcome.Success -> _uiState.update {
                    it.copy(saving = false, refundOpen = false, done = true)
                }

                is Outcome.Failure -> _uiState.update {
                    it.copy(saving = false, refundError = result.error)
                }
            }
        }
    }

    fun delete() {
        val id = entryId ?: return
        val groupId = _uiState.value.form.transferGroupId
        viewModelScope.launch {
            if (groupId != null) {
                // A transfer is a linked pair: deleting one side alone would leave
                // the other orphaned, so the whole group goes and comes back.
                when (val result = transferRepository.delete(groupId)) {
                    is Outcome.Success -> {
                        undoBus.post(R.string.undo_deleted_transfer) {
                            transferRepository.undoDelete()
                        }
                        _uiState.update { it.copy(done = true) }
                    }

                    is Outcome.Failure -> updateForm { it.copy(error = result.error) }
                }
                return@launch
            }
            when (val result = entryRepository.delete(id)) {
                is Outcome.Success -> {
                    undoBus.post(R.string.undo_deleted_entry) { entryRepository.undoDelete() }
                    _uiState.update { it.copy(done = true) }
                }

                is Outcome.Failure -> updateForm { it.copy(error = result.error) }
            }
        }
    }

    private fun updateForm(block: (FormState) -> FormState) {
        _uiState.update { state ->
            val next = block(state.form)
            state.copy(
                form = next,
                isDirty = initialForm?.let { initial ->
                    hasEnteredChanges(initial, next)
                } ?: false,
            )
        }
    }

    /**
     * The unsaved dialog is reserved for real entered content. Switching the
     * operation type or toggling an empty mode (split with no lines) is not a
     * reason to warn.
     */
    private fun hasEnteredChanges(initial: FormState, current: FormState): Boolean =
        initial.amount.trim() != current.amount.trim() ||
            initial.accountId != current.accountId ||
            initial.categoryId != current.categoryId ||
            initial.date != current.date ||
            initial.description.trim() != current.description.trim() ||
            initial.payee.trim() != current.payee.trim() ||
            initial.notes.trim() != current.notes.trim() ||
            initial.labels != current.labels ||
            initial.labelInput.trim() != current.labelInput.trim() ||
            initial.destinationAccountId != current.destinationAccountId ||
            initial.destinationAmount.trim() != current.destinationAmount.trim() ||
            initial.refundedEntryId != current.refundedEntryId ||
            meaningfulLines(initial) != meaningfulLines(current)

    private fun meaningfulLines(form: FormState): List<LineState> {
        if (!form.split) return emptyList()
        return form.lines.filter { line ->
            line.categoryId != null || line.amount.isNotBlank() || line.note.isNotBlank()
        }
    }

    private fun amountToText(amountMinor: Long, fractionDigits: Int): String =
        BigDecimal(amountMinor)
            .abs()
            .movePointLeft(fractionDigits)
            .setScale(fractionDigits, RoundingMode.UNNECESSARY)
            .toPlainString()
}

/**
 * The form's top-bar actions collapse into a plain three-dot button and expand
 * into a tonal capsule (save, refund, delete) on tap. They fold back on their
 * own after five quiet seconds, so the bar never stays busy.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditScreen(
    onDone: () -> Unit,
    viewModel: EntryEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    var showDestinationPicker by remember { mutableStateOf(false) }
    var showRefundPicker by remember { mutableStateOf(false) }
    var linePickerIndex by remember { mutableStateOf<Int?>(null) }

    val exitController = LocalEntryExitController.current
    var localPendingExit by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(state.loading, state.isDirty) {
        exitController?.updateDirty(!state.loading && state.isDirty)
    }
    DisposableEffect(Unit) {
        onDispose { exitController?.clear() }
    }
    BackHandler(enabled = !state.loading && state.isDirty) {
        if (exitController != null) {
            exitController.requestExit(onDone)
        } else {
            localPendingExit = { onDone() }
        }
    }
    val pendingExit = exitController?.pendingExit ?: localPendingExit
    fun cancelExit() {
        exitController?.cancelExit()
        localPendingExit = null
    }
    fun discardExit() {
        if (exitController != null) {
            exitController.discardAndExit()
        } else {
            val action = localPendingExit
            localPendingExit = null
            action?.invoke()
        }
    }
    fun saveAndExit() {
        cancelExit()
        viewModel.save()
    }

    LaunchedEffect(state.done) {
        if (state.done) onDone()
    }

    if (pendingExit != null) {
        TalexDialog(
            onDismissRequest = ::cancelExit,
            title = { Text(stringResource(R.string.unsaved_changes_title)) },
            text = { Text(stringResource(R.string.unsaved_changes_message)) },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = ::cancelExit) {
                        Text(stringResource(R.string.cancel_action))
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = ::discardExit) {
                        Text(
                            text = stringResource(R.string.discard_action),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    TextButton(onClick = ::saveAndExit) {
                        Text(stringResource(R.string.save_action))
                    }
                }
            },
        )
    }

    val title = when {
        state.editing && state.form.type == EntryType.TRANSFER ->
            stringResource(R.string.edit_transfer_title)
        state.editing -> stringResource(R.string.edit_transaction_title)
        state.form.split -> stringResource(R.string.new_split_title)
        state.form.type == EntryType.INCOME -> stringResource(R.string.new_income_title)
        state.form.type == EntryType.REFUND -> stringResource(R.string.new_refund_title)
        state.form.type == EntryType.TRANSFER -> stringResource(R.string.new_transfer_title)
        else -> stringResource(R.string.new_expense_title)
    }

    val form = state.form
    val calculator = LocalCalculatorController.current
    val calculatorSettings by viewModel.calculatorSettings.collectAsStateWithLifecycle()
    var calculatorAutoOpened by remember { mutableStateOf(false) }
    LaunchedEffect(calculator?.quickOpen) {
        val controller = calculator ?: return@LaunchedEffect
        if (controller.quickOpen > 0 && !form.split) {
            controller.open(form.amount, viewModel::onAmountChange)
            controller.consumeQuickOpen()
        }
    }
    LaunchedEffect(state.loading, state.editing, form.split, calculatorSettings.autoOpen) {
        val controller = calculator ?: return@LaunchedEffect
        if (!state.loading && !state.editing && !form.split &&
            calculatorSettings.autoOpen && !calculatorAutoOpened && controller.request == null
        ) {
            calculatorAutoOpened = true
            controller.open(form.amount, viewModel::onAmountChange)
        }
    }
    val modeIndex = when {
        form.split -> 2
        form.type == EntryType.INCOME -> 1
        form.type == EntryType.TRANSFER -> 3
        form.type == EntryType.REFUND -> 4
        else -> 0
    }
    val contentSlide = remember { Animatable(0f) }
    var lastModeIndex by remember { mutableIntStateOf(modeIndex) }
    LaunchedEffect(modeIndex) {
        if (modeIndex != lastModeIndex) {
            contentSlide.snapTo(if (modeIndex > lastModeIndex) 1f else -1f)
            lastModeIndex = modeIndex
            contentSlide.animateTo(0f, TalexMotion.SpatialFast)
        }
    }
    fun applyMode(index: Int) {
        when (index) {
            0 -> viewModel.onTypeChange(EntryType.EXPENSE)
            1 -> viewModel.onTypeChange(EntryType.INCOME)
            2 -> viewModel.onSplitChange(true)
            3 -> viewModel.onTypeChange(EntryType.TRANSFER)
            4 -> viewModel.onTypeChange(EntryType.REFUND)
        }
    }
    val currentMode by rememberUpdatedState(modeIndex)
    val currentEditing by rememberUpdatedState(state.editing)
    val selectedAccount = state.accounts.firstOrNull { it.id == form.accountId }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val expenseBase = if (isDark) Color(0xFFFF8A80) else Color(0xFFB71C1C)
    val incomeBase = if (isDark) Color(0xFF7BD88F) else Color(0xFF2E7D32)
    val transferBase = if (isDark) Color(0xFFB39DDB) else Color(0xFF5E35B1)
    val refundBase = if (isDark) Color(0xFFE0B45C) else Color(0xFF8A5A00)
    val accentBase = when {
        form.type == EntryType.INCOME -> incomeBase
        form.type == EntryType.TRANSFER -> transferBase
        form.type == EntryType.REFUND -> refundBase
        else -> expenseBase
    }
    // Red for spending, green for income, violet for transfer, amber for a refund.
    val amountAccent = accentBase.copy(alpha = 0.22f) to accentBase
    val expenseAccent = expenseBase.copy(alpha = 0.22f) to expenseBase
    val incomeAccent = incomeBase.copy(alpha = 0.22f) to incomeBase
    val sentAccent = if (form.type == EntryType.TRANSFER && !form.transferLinked) {
        expenseAccent
    } else {
        amountAccent
    }
    val receivedAccent = if (form.type == EntryType.TRANSFER && !form.transferLinked) {
        incomeAccent
    } else {
        amountAccent
    }
    val selectedCategory = state.categories.firstOrNull { it.id == form.categoryId }
    val accountText = selectedAccount?.let { it.name + " (" + it.currency.value + ")" }
        ?: stringResource(R.string.entry_account_label)
    val accountFieldLabel = stringResource(
        when (form.type) {
            EntryType.TRANSFER -> R.string.transfer_source_account_label
            EntryType.REFUND -> R.string.transfer_destination_account_label
            else -> R.string.entry_account_label
        },
    )
    val categoryText = selectedCategory?.let { categoryDisplayName(it) }
        ?: stringResource(R.string.category_none)

    // The dock's centre button turns into a check when the form holds enough to
    // save: a positive amount plus a category, a refund target or a destination.
    val entrySave = LocalEntrySaveController.current
    val quickSaveReady = remember(form, selectedAccount) {
        val currency = selectedAccount?.currency ?: return@remember false
        if (form.split) {
            val total = form.lines.sumOf { line ->
                MoneyFormat.parse(line.amount, currency)?.amountMinor ?: 0L
            }
            form.lines.size >= 2 && form.lines.all { it.categoryId != null } && total > 0L
        } else {
            val amount = MoneyFormat.parse(form.amount, currency)?.amountMinor ?: 0L
            val hasTarget = when (form.type) {
                EntryType.TRANSFER -> form.destinationAccountId != null
                EntryType.REFUND -> form.refundedEntryId != null
                else -> form.categoryId != null
            }
            amount > 0L && hasTarget
        }
    }
    LaunchedEffect(quickSaveReady, viewModel) {
        entrySave?.bind(quickSaveReady, viewModel::save)
    }
    DisposableEffect(Unit) {
        onDispose { entrySave?.clear() }
    }

    TalexScreen(
        title = title,
        actions = {
            TalexActionsCapsule(
                actions = buildList {
                    add(
                        TalexCapsuleAction(
                            icon = Icons.Outlined.Check,
                            contentDescription = stringResource(R.string.save_action),
                            onClick = viewModel::save,
                            enabled = !state.saving,
                        ),
                    )
                    if (state.editing && state.form.type == EntryType.EXPENSE) {
                        add(
                            TalexCapsuleAction(
                                icon = Icons.Outlined.Undo,
                                contentDescription = stringResource(R.string.create_refund),
                                onClick = viewModel::openRefund,
                            ),
                        )
                    }
                    if (state.editing) {
                        add(
                            TalexCapsuleAction(
                                icon = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.delete_entry),
                                onClick = { showDeleteConfirm = true },
                            ),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (state.loading) {
            TalexLoadingScreen(modifier = Modifier.padding(padding))
            return@TalexScreen
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalX = 0f
                        var totalY = 0f
                        var horizontal = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes
                                .firstOrNull { it.id == down.id } ?: break
                            totalX += change.position.x - change.previousPosition.x
                            totalY += change.position.y - change.previousPosition.y
                            if (!horizontal &&
                                abs(totalX) > 56.dp.toPx() &&
                                abs(totalX) > abs(totalY) * 1.5f
                            ) {
                                horizontal = true
                            }
                            if (horizontal) change.consume()
                            if (!change.pressed) {
                                if (horizontal) {
                                    val direction = if (totalX < 0f) 1 else -1
                                    val maxMode = if (currentEditing) 3 else 4
                                    val target = (currentMode + direction)
                                        .coerceIn(0, maxMode)
                                    if (target != currentMode) applyMode(target)
                                }
                                break
                            }
                        }
                    }
                }
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + DockClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EntryTypeBar(
                options = buildList {
                    add(
                        EntryTypeOption(
                            labelRes = R.string.entry_type_expense,
                            selected = form.type == EntryType.EXPENSE && !form.split,
                        ) { viewModel.onTypeChange(EntryType.EXPENSE) },
                    )
                    add(
                        EntryTypeOption(
                            labelRes = R.string.entry_type_income,
                            selected = form.type == EntryType.INCOME && !form.split,
                        ) { viewModel.onTypeChange(EntryType.INCOME) },
                    )
                    add(
                        EntryTypeOption(
                            labelRes = R.string.split_label,
                            selected = form.split,
                        ) { viewModel.onSplitChange(!form.split) },
                    )
                    add(
                        EntryTypeOption(
                            labelRes = R.string.entry_type_transfer,
                            selected = form.type == EntryType.TRANSFER,
                        ) { viewModel.onTypeChange(EntryType.TRANSFER) },
                    )
                    add(
                        EntryTypeOption(
                            labelRes = R.string.entry_type_refund,
                            selected = form.type == EntryType.REFUND,
                        ) { viewModel.onTypeChange(EntryType.REFUND) },
                    )
                },
            )

            Column(
                modifier = Modifier.graphicsLayer {
                    translationX = contentSlide.value * 28.dp.toPx()
                    alpha = 1f - abs(contentSlide.value) * 0.15f
                },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {

            if (form.type == EntryType.TRANSFER) {
                val destination = form.destinationAccountId?.let { id ->
                    state.accounts.firstOrNull { it.id == id }
                }
                val sourceCurrency = selectedAccount?.currency
                val destinationCurrency = destination?.currency
                HeroAmountCard(
                    value = form.amount,
                    currency = sourceCurrency ?: CurrencyCode.EUR,
                    label = stringResource(R.string.transfer_source_amount_label),
                    onValueChange = viewModel::onAmountChange,
                    isError = form.error == AppError.AMOUNT_INVALID,
                    accentContainer = sentAccent.first,
                    accentContent = sentAccent.second,
                )
                SelectorField(
                    label = accountFieldLabel,
                    value = accountText,
                    onClick = { showAccountPicker = true },
                )
                TransferRateRow(
                    linked = form.transferLinked,
                    fromCurrency = sourceCurrency,
                    toCurrency = destinationCurrency,
                    rateText = form.transferRate,
                    onLinkedChange = viewModel::onTransferLinkedChange,
                    onRateChange = viewModel::onTransferRateChange,
                )
                HeroAmountCard(
                    value = form.destinationAmount,
                    currency = destinationCurrency ?: sourceCurrency ?: CurrencyCode.EUR,
                    label = stringResource(R.string.transfer_destination_amount_label),
                    onValueChange = viewModel::onDestinationAmountChange,
                    isError = form.error == AppError.AMOUNT_INVALID,
                    accentContainer = receivedAccent.first,
                    accentContent = receivedAccent.second,
                )
                SelectorField(
                    label = stringResource(R.string.transfer_destination_account_label),
                    value = destination?.let { it.name + " (" + it.currency.value + ")" }
                        ?: stringResource(R.string.transfer_destination_account_label),
                    onClick = { showDestinationPicker = true },
                )
            } else {
                if (form.split) {
                    val currency = selectedAccount?.currency ?: CurrencyCode.EUR
                    val totalMinor = form.lines.sumOf { line ->
                        MoneyFormat.parse(line.amount, currency)?.amountMinor ?: 0L
                    }
                    val totalText = BigDecimal(totalMinor)
                        .movePointLeft(currency.fractionDigits)
                        .setScale(currency.fractionDigits, RoundingMode.UNNECESSARY)
                        .toPlainString()
                    HeroAmountCard(
                        value = totalText,
                        currency = currency,
                        label = stringResource(R.string.split_total),
                        onValueChange = {},
                        enabled = false,
                        accentContainer = amountAccent.first,
                        accentContent = amountAccent.second,
                    )
                } else {
                    HeroAmountCard(
                        value = form.amount,
                        currency = selectedAccount?.currency ?: CurrencyCode.EUR,
                        label = stringResource(R.string.entry_amount_label),
                        onValueChange = viewModel::onAmountChange,
                        isError = form.error == AppError.AMOUNT_INVALID,
                        accentContainer = amountAccent.first,
                        accentContent = amountAccent.second,
                    )
                }

                if (form.type == EntryType.REFUND) {
                    val linked = form.refundedEntryId?.let { id ->
                        state.refundCandidates.firstOrNull { it.id == id }
                    }
                    SelectorField(
                        label = stringResource(R.string.refund_for_label),
                        value = linked?.let {
                            it.description.ifBlank { it.date.toString() } + " · " + formatMoney(it.amount)
                        } ?: stringResource(R.string.refund_for_select),
                        onClick = { showRefundPicker = true },
                    )
                }

                SelectorField(
                    label = accountFieldLabel,
                    value = accountText,
                    onClick = { showAccountPicker = true },
                )
            }

            if (form.split) {
                Text(
                    text = stringResource(R.string.split_lines_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                form.lines.forEachIndexed { index, line ->
                    val lineCategory = state.categories.firstOrNull { it.id == line.categoryId }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TalexPickerField(
                                    label = stringResource(R.string.entry_category_label),
                                    value = lineCategory?.let { categoryDisplayName(it) }
                                        ?: stringResource(R.string.category_none),
                                    onClick = {
                                        linePickerIndex = index
                                        showCategoryPicker = true
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { viewModel.removeLine(index) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.remove_split_line),
                                    )
                                }
                            }
                            TonalAmountField(
                                value = line.amount,
                                onValueChange = { viewModel.onLineAmountChange(index, it) },
                                label = stringResource(R.string.entry_amount_label),
                                currency = selectedAccount?.currency ?: CurrencyCode.EUR,
                                accentContainer = amountAccent.first,
                                accentContent = amountAccent.second,
                            )
                            TalexTextField(
                                value = line.note,
                                onValueChange = { viewModel.onLineNoteChange(index, it) },
                                label = stringResource(R.string.split_note_label),
                            )
                        }
                    }
                }
                TextButton(onClick = viewModel::addLine) {
                    Text(stringResource(R.string.add_split_line))
                }
            } else if (form.type != EntryType.REFUND && form.type != EntryType.TRANSFER) {
                SelectorField(
                    label = stringResource(R.string.entry_category_label),
                    value = categoryText,
                    onClick = { showCategoryPicker = true },
                )
            }

            DateField(
                date = form.date,
                onPrevious = { viewModel.onDateChange(form.date.minusDays(1)) },
                onNext = { viewModel.onDateChange(form.date.plusDays(1)) },
                onClick = { showDatePicker = true },
            )

            TalexTextField(
                value = form.description,
                onValueChange = viewModel::onDescriptionChange,
                label = stringResource(R.string.entry_description_label),
                isError = form.error == AppError.DESCRIPTION_TOO_LONG,
                singleLine = false,
                minLines = 2,
            )

            TalexTextField(
                value = form.payee,
                onValueChange = viewModel::onPayeeChange,
                label = stringResource(R.string.entry_payee_label),
            )

            val suggestions = remember(form.labelInput, form.labels, state.existingLabels) {
                val query = form.labelInput.trim()
                if (query.isEmpty()) {
                    emptyList()
                } else {
                    val collator = localeCollator()
                    state.existingLabels
                        .filter { it.contains(query, ignoreCase = true) }
                        .filter { candidate -> form.labels.none { it.equals(candidate, ignoreCase = true) } }
                        .sortedWith { a, b ->
                            val prefix = compareValues(
                                if (a.startsWith(query, ignoreCase = true)) 0 else 1,
                                if (b.startsWith(query, ignoreCase = true)) 0 else 1,
                            )
                            if (prefix != 0) prefix else collator.compare(a, b)
                        }
                        .take(5)
                }
            }
            var labelMenuDismissed by remember { mutableStateOf(false) }
            LaunchedEffect(form.labelInput) { labelMenuDismissed = false }
            var labelFieldWidth by remember { mutableStateOf(0) }
            val density = LocalDensity.current
            Row(verticalAlignment = Alignment.Bottom) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .onSizeChanged { labelFieldWidth = it.width },
                ) {
                    TalexTextField(
                        value = form.labelInput,
                        onValueChange = viewModel::onLabelInputChange,
                        label = stringResource(R.string.add_label_action),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (suggestions.isNotEmpty() && !labelMenuDismissed && labelFieldWidth > 0) {
                        val imeVisible = WindowInsets.ime.getBottom(density) > 0
                        val fieldWidthDp = with(density) { labelFieldWidth.toDp() }
                        Popup(
                            popupPositionProvider = LabelSuggestionPositionProvider(
                                preferAbove = imeVisible,
                                gapPx = with(density) { 4.dp.roundToPx() },
                            ),
                            onDismissRequest = { labelMenuDismissed = true },
                            properties = PopupProperties(
                                focusable = false,
                                dismissOnBackPress = true,
                                dismissOnClickOutside = true,
                            ),
                        ) {
                            Surface(
                                modifier = Modifier.width(fieldWidthDp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                tonalElevation = 3.dp,
                                shadowElevation = 8.dp,
                            ) {
                                Column {
                                    suggestions.forEach { suggestion ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = suggestion,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                            },
                                            onClick = {
                                                labelMenuDismissed = true
                                                viewModel.addLabelValue(suggestion)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(onClick = viewModel::addLabel),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.add_label_action),
                    )
                }
            }
            if (form.labels.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    form.labels.forEach { label ->
                        InputChip(
                            selected = false,
                            onClick = { viewModel.removeLabel(label) },
                            label = { Text(label) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.remove_label),
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                }
            }

            if (state.accounts.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_accounts_hint),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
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
        }
    }

    if (showAccountPicker) {
        TalexPickerSheet(
            title = accountFieldLabel,
            items = state.accounts,
            isSelected = { it.id == form.accountId },
            label = { it.name + " (" + it.currency.value + ")" },
            isEnabled = { !it.archived },
            trailingContent = { account ->
                Text(
                    text = formatMoney(account.balance),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            onSelect = {
                viewModel.onAccountChange(it.id)
                showAccountPicker = false
            },
            onDismiss = { showAccountPicker = false },
        )
    }

    if (showDestinationPicker) {
        TalexPickerSheet(
            title = stringResource(R.string.transfer_destination_account_label),
            items = state.accounts.filter { it.id != form.accountId },
            isSelected = { it.id == form.destinationAccountId },
            label = { it.name + " (" + it.currency.value + ")" },
            isEnabled = { !it.archived },
            trailingContent = { account ->
                Text(
                    text = formatMoney(account.balance),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
            onSelect = {
                viewModel.onDestinationAccountChange(it.id)
                showDestinationPicker = false
            },
            onDismiss = { showDestinationPicker = false },
        )
    }

    if (showCategoryPicker) {
        val kind = if (form.type == EntryType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
        val pickerIndex = linePickerIndex
        CategoryPickerDialog(
            kind = kind,
            categories = state.categories,
            colors = state.colors,
            selectedId = if (pickerIndex != null) {
                form.lines.getOrNull(pickerIndex)?.categoryId
            } else {
                form.categoryId
            },
            onSelect = { id ->
                if (pickerIndex != null) {
                    if (id != null) viewModel.onLineCategoryChange(pickerIndex, id)
                    linePickerIndex = null
                } else {
                    viewModel.onCategoryChange(id)
                }
                showCategoryPicker = false
            },
            onDismiss = {
                linePickerIndex = null
                showCategoryPicker = false
            },
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            viewModel.onDateChange(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                            )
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

    if (showRefundPicker) {
        RefundPickerSheet(
            items = state.refundCandidates,
            selectedId = form.refundedEntryId,
            onSelect = {
                viewModel.selectRefundOriginal(it)
                showRefundPicker = false
            },
            onDismiss = { showRefundPicker = false },
        )
    }

    if (showDeleteConfirm) {
        TalexDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_entry)) },
            text = { Text(stringResource(R.string.delete_entry_confirm)) },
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

    if (state.refundOpen) {
        TalexDialog(
            onDismissRequest = viewModel::closeRefund,
            title = { Text(stringResource(R.string.create_refund)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.create_refund_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TonalAmountField(
                        value = state.refundAmount,
                        onValueChange = viewModel::onRefundAmountChange,
                        label = stringResource(R.string.entry_amount_label),
                        currency = selectedAccount?.currency ?: CurrencyCode.EUR,
                        isError = state.refundError == AppError.AMOUNT_INVALID,
                    )
                    state.refundError?.let { error ->
                        Text(
                            text = errorMessage(error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmRefund, enabled = !state.saving) {
                    Text(stringResource(R.string.save_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeRefund) {
                    Text(stringResource(R.string.cancel_action))
                }
            },
        )
    }
}

private class LabelSuggestionPositionProvider(
    private val preferAbove: Boolean,
    private val gapPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = anchorBounds.left.coerceIn(0, maxX)
        val below = anchorBounds.bottom + gapPx
        val above = (anchorBounds.top - popupContentSize.height - gapPx).coerceAtLeast(0)
        val y = when {
            preferAbove -> above
            below + popupContentSize.height <= windowSize.height -> below
            else -> above
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun DateField(
    date: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val background = MaterialTheme.colorScheme.surfaceContainer
    Column {
        Text(
            text = stringResource(R.string.entry_date_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(shape)
                    .background(background)
                    .clickable(onClick = onPrevious),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = stringResource(R.string.previous_day_action),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(shape)
                    .background(background)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = date.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(shape)
                    .background(background)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.next_day_action),
                )
            }
        }
    }
}

@Composable
private fun RefundPickerSheet(
    items: List<Entry>,
    selectedId: String?,
    onSelect: (Entry) -> Unit,
    onDismiss: () -> Unit,
) {
    TalexSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.refund_for_label),
        scrollable = true,
    ) {
        if (items.isEmpty()) {
            Text(
                text = stringResource(R.string.refund_for_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            TalexSegmentedGroup {
                items.forEachIndexed { index, candidate ->
                    val selected = candidate.id == selectedId
                    val scheme = MaterialTheme.colorScheme
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = segmentShape(index, items.size),
                        color = if (selected) {
                            scheme.primary.copy(alpha = 0.16f)
                        } else {
                            scheme.surfaceContainer
                        },
                        onClick = { onSelect(candidate) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = candidate.description.ifBlank {
                                    stringResource(R.string.no_description)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) scheme.primary else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1.4f),
                            )
                            Text(
                                text = formatMoney(candidate.amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) scheme.primary else scheme.onSurface,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                            )
                            Text(
                                text = candidate.date.toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferRateRow(
    linked: Boolean,
    fromCurrency: CurrencyCode?,
    toCurrency: CurrencyCode?,
    rateText: String,
    onLinkedChange: (Boolean) -> Unit,
    onRateChange: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val focusManager = LocalFocusManager.current
    var rateFocused by remember { mutableStateOf(false) }
    var imeWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, rateFocused) {
        if (imeVisible) {
            imeWasVisible = true
        } else if (imeWasVisible && rateFocused) {
            imeWasVisible = false
            focusManager.clearFocus()
        } else if (!imeVisible) {
            imeWasVisible = false
        }
    }
    val differentCurrencies =
        fromCurrency != null && toCurrency != null && fromCurrency != toCurrency
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(scheme.surfaceContainerLow)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        RateModeButton(
            active = linked,
            icon = Icons.Outlined.KeyboardArrowDown,
            contentDescription = stringResource(R.string.transfer_rate_linked),
            onClick = { onLinkedChange(true) },
            modifier = Modifier.weight(0.24f).fillMaxHeight(),
        )
        Box(
            modifier = Modifier
                .weight(0.52f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (differentCurrencies) scheme.surfaceContainerHigh else Color.Transparent,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (differentCurrencies && fromCurrency != null && toCurrency != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Text(
                        text = "1 ${fromCurrency.value} =",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    BasicTextField(
                        value = rateText,
                        onValueChange = onRateChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = scheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        ),
                        cursorBrush = if (rateFocused && imeVisible) {
                            SolidColor(scheme.primary)
                        } else {
                            SolidColor(Color.Transparent)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .width(62.dp)
                            .onFocusChanged { rateFocused = it.isFocused },
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(scheme.surfaceContainer)
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (rateText.isEmpty()) {
                                    Text(
                                        text = "0",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    Text(
                        text = toCurrency.value,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
        RateModeButton(
            active = !linked,
            icon = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.transfer_rate_unlinked),
            onClick = { onLinkedChange(false) },
            modifier = Modifier.weight(0.24f).fillMaxHeight(),
        )
    }
}

@Composable
private fun RateModeButton(
    active: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) scheme.surfaceContainerHigh else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun SelectorField(label: String, value: String, onClick: () -> Unit) {
    TalexPickerField(label = label, value = value, onClick = onClick)
}

@Composable
private fun OptionRow(
    text: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (selected) {
            Icon(imageVector = Icons.Outlined.Check, contentDescription = null)
        }
    }
}

@Composable
private fun CategoryPickerDialog(
    kind: CategoryKind,
    categories: List<Category>,
    colors: Map<String, Long>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val flattened = flattenCategories(categories.filter { it.kind == kind })
    val items = listOf<Pair<Category?, Int>>(null to 0) + flattened
    TalexPickerSheet(
        title = stringResource(R.string.entry_category_label),
        items = items,
        isSelected = { (category, _) -> category?.id == selectedId },
        label = { (category, _) ->
            if (category == null) {
                stringResource(R.string.category_none)
            } else {
                categoryDisplayName(category)
            }
        },
        isEnabled = { (category, _) -> category == null || !category.archived },
        leadingContent = { (category, _) ->
            category?.let { cat ->
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(colors[cat.id] ?: 0xFFBDBDBD)),
                )
            }
        },
        onSelect = { (category, _) -> onSelect(category?.id) },
        onDismiss = onDismiss,
    )
}

private fun flattenCategories(categories: List<Category>): List<Pair<Category, Int>> {
    val collator = localeCollator()
    val byName = collatorComparator<Category>(collator) { it.name }.thenBy { it.id }
    val childrenByParent = categories.filter { it.parentId != null }.groupBy { it.parentId }
    val result = mutableListOf<Pair<Category, Int>>()
    categories.filter { it.parentId == null }
        .sortedWith(byName)
        .forEach { parent ->
            result.add(parent to 0)
            childrenByParent[parent.id]
                ?.sortedWith(byName)
                ?.forEach { child -> result.add(child to 1) }
        }
    return result
}
