package io.github.flassuu.talex.feature.entries

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.data.preferences.SortPreferences
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexDayHeader
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSheet
import io.github.flassuu.talex.ui.component.TalexTransactionRow
import io.github.flassuu.talex.ui.component.entryCategoryColor
import io.github.flassuu.talex.ui.component.transactionClick
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.entryTypeLabel
import io.github.flassuu.talex.ui.component.amountSemantics
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.segmentShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

private const val SORT_SCREEN = "transactions"

enum class TransactionPeriod { ALL, THIS_WEEK, THIS_MONTH, THIS_YEAR, CUSTOM, SINGLE_DAY }

@HiltViewModel
class EntriesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    entryRepository: EntryRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    colorPreferences: CategoryColorPreferences,
    private val sortPreferences: SortPreferences,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
) : ViewModel() {

    private val categoryFilter = MutableStateFlow(savedStateHandle.get<String>("categoryId"))
    private val sort = MutableStateFlow(
        TransactionSort.fromKey(sortPreferences.get(SORT_SCREEN, TransactionSort.DATE_DESC.key))
            ?: TransactionSort.DATE_DESC,
    )
    private val query = MutableStateFlow("")
    private val period = MutableStateFlow(TransactionPeriod.ALL)
    private val customRange = MutableStateFlow<Pair<LocalDate, LocalDate>?>(null)
    private val selectedDay = MutableStateFlow<LocalDate?>(null)
    private val typeFilter = MutableStateFlow<EntryType?>(null)
    private val accountFilter = MutableStateFlow<String?>(null)

    data class UiState(
        val entries: List<Entry> = emptyList(),
        val accounts: Map<String, Account> = emptyMap(),
        val categories: Map<String, Category> = emptyMap(),
        val labels: Map<String, List<String>> = emptyMap(),
        val sort: TransactionSort = TransactionSort.DATE_DESC,
        val filterCategory: Category? = null,
        val searchQuery: String = "",
        val colors: Map<String, Long> = emptyMap(),
        val period: TransactionPeriod = TransactionPeriod.ALL,
        val customStart: LocalDate? = null,
        val customEnd: LocalDate? = null,
        val selectedDay: LocalDate? = null,
        val typeFilter: EntryType? = null,
        val filterAccount: Account? = null,
    )

    private data class Controls(
        val sort: TransactionSort,
        val query: String,
        val categoryId: String?,
    )

    private data class Filters(
        val period: TransactionPeriod,
        val type: EntryType?,
        val accountId: String?,
        val customStart: LocalDate?,
        val customEnd: LocalDate?,
        val day: LocalDate?,
    )

    private data class SortEnv(
        val baseCurrency: CurrencyCode,
        val rates: List<Rate>,
    )

    private data class Inputs(
        val controls: Controls,
        val filters: Filters,
        val overrides: Map<String, Long>,
        val env: SortEnv,
    )

    private val controls = combine(sort, query, categoryFilter) { currentSort, currentQuery, filterId ->
        Controls(currentSort, currentQuery, filterId)
    }

    private val filters = combine(
        period,
        typeFilter,
        accountFilter,
        customRange,
        selectedDay,
    ) { p, t, a, range, day ->
        Filters(
            period = p,
            type = t,
            accountId = a,
            customStart = range?.first,
            customEnd = range?.second,
            day = day,
        )
    }

    private val sortEnv = combine(
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeAll(),
    ) { base, rates ->
        SortEnv(baseCurrency = base ?: CurrencyCode.EUR, rates = rates)
    }

    private val inputs = combine(
        controls,
        filters,
        colorPreferences.colors,
        sortEnv,
    ) { controls, filters, overrides, env ->
        Inputs(controls, filters, overrides, env)
    }

    private val entriesWithLabels = combine(
        entryRepository.observeAllWithLines(),
        entryRepository.observeLabelsByEntry(),
    ) { entries, labels -> entries to labels }

    val uiState: StateFlow<UiState> = combine(
        entriesWithLabels,
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        inputs,
    ) { entryData, accounts, categories, inputs ->
        val entries = entryData.first
        val labelsByEntry = entryData.second
        val (currentSort, currentQuery, filterId) = inputs.controls
        val (currentPeriod, currentType, currentAccount) = inputs.filters
        val overrides = inputs.overrides
        val accountsById = accounts.associateBy { it.id }
        val categoryById = categories.associateBy { it.id }
        val colors = categories.associate {
            it.id to (overrides[it.id] ?: colorPreferences.defaultFor(it.id))
        }
        val filterIds = filterId?.let { id ->
            setOf(id) + categories.filter { it.parentId == id }.map { it.id }
        }
        val categoryFiltered = if (filterIds == null) {
            entries
        } else {
            entries.filter { entry ->
                (entry.categoryId != null && entry.categoryId in filterIds) ||
                    entry.lines.any { it.categoryId in filterIds }
            }
        }
        val periodFiltered = when (currentPeriod) {
            TransactionPeriod.ALL -> categoryFiltered
            TransactionPeriod.THIS_WEEK -> {
                val start = LocalDate.now().with(
                    java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY),
                )
                categoryFiltered.filter { !it.date.isBefore(start) }
            }
            TransactionPeriod.THIS_MONTH -> {
                val start = LocalDate.now().withDayOfMonth(1)
                categoryFiltered.filter { !it.date.isBefore(start) }
            }
            TransactionPeriod.THIS_YEAR -> {
                val start = LocalDate.now().withDayOfYear(1)
                categoryFiltered.filter { !it.date.isBefore(start) }
            }
            TransactionPeriod.CUSTOM -> {
                val start = inputs.filters.customStart
                val end = inputs.filters.customEnd
                if (start == null || end == null) {
                    categoryFiltered
                } else {
                    categoryFiltered.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
                }
            }
            TransactionPeriod.SINGLE_DAY -> {
                val day = inputs.filters.day
                if (day == null) categoryFiltered else categoryFiltered.filter { it.date == day }
            }
        }
        val typeFiltered = if (currentType == null) {
            periodFiltered
        } else {
            periodFiltered.filter { it.type == currentType }
        }
        val accountFiltered = if (currentAccount == null) {
            typeFiltered
        } else {
            typeFiltered.filter { it.accountId == currentAccount }
        }
        // Full-history search by description, payee and notes (case-insensitive).
        val filtered = if (currentQuery.isBlank()) {
            accountFiltered
        } else {
            val needle = currentQuery.trim()
            accountFiltered.filter { entry ->
                entry.description.contains(needle, ignoreCase = true) ||
                    entry.payee?.contains(needle, ignoreCase = true) == true ||
                    entry.notes?.contains(needle, ignoreCase = true) == true
            }
        }
        val sorted = sortTransactions(
            entries = filtered,
            sort = currentSort,
            accounts = accountsById,
            categories = categoryById,
            labelsByEntry = labelsByEntry,
            baseCurrency = inputs.env.baseCurrency,
            rates = inputs.env.rates,
        )
        UiState(
            entries = sorted,
            accounts = accountsById,
            categories = categoryById,
            labels = labelsByEntry,
            sort = currentSort,
            filterCategory = filterId?.let { categoryById[it] },
            searchQuery = currentQuery,
            colors = colors,
            period = currentPeriod,
            customStart = inputs.filters.customStart,
            customEnd = inputs.filters.customEnd,
            selectedDay = inputs.filters.day,
            typeFilter = currentType,
            filterAccount = currentAccount?.let { accountsById[it] },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun setPeriod(value: TransactionPeriod) {
        period.value = value
    }

    fun setCustomPeriod(start: LocalDate, end: LocalDate) {
        customRange.value = if (start.isAfter(end)) end to start else start to end
        period.value = TransactionPeriod.CUSTOM
    }

    fun setDay(day: LocalDate) {
        selectedDay.value = day
        period.value = TransactionPeriod.SINGLE_DAY
    }

    fun setTypeFilter(value: EntryType?) {
        typeFilter.value = value
    }

    fun setAccountFilter(value: String?) {
        accountFilter.value = value
    }

    fun setCategoryFilter(value: String?) {
        categoryFilter.value = value
    }

    fun setSort(value: TransactionSort) {
        sort.value = value
        sortPreferences.set(SORT_SCREEN, value.key)
    }

    fun clearFilter() {
        categoryFilter.value = null
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun clearQuery() {
        query.value = ""
    }

}

@Composable
fun TransactionsScreen(
    onOpenEntry: (String) -> Unit,
    startSearch: Boolean = false,
    viewModel: EntriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var sortMenuOpen by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(startSearch) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(searchOpen) {
        if (searchOpen) focusRequester.requestFocus()
    }

    TalexScreen(
        title = stringResource(R.string.transactions_title),
        titleContent = if (searchOpen) {
            {
                SearchTopBar(
                    query = state.searchQuery,
                    onQuery = viewModel::setQuery,
                    focusRequester = focusRequester,
                )
            }
        } else {
            null
        },
        navigationIcon = if (searchOpen) {
            {
                IconButton(
                    onClick = {
                        if (state.searchQuery.isNotEmpty()) {
                            viewModel.clearQuery()
                        } else {
                            searchOpen = false
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.back_action),
                    )
                }
            }
        } else {
            null
        },
        actions = {
            if (!searchOpen) {
                IconButton(onClick = { sortMenuOpen = !sortMenuOpen }) {
                    Icon(
                        imageVector = Icons.Outlined.Sort,
                        contentDescription = stringResource(R.string.sort_action),
                    )
                }
                IconButton(onClick = { searchOpen = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.search_hint),
                    )
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            AnimatedVisibility(
                visible = sortMenuOpen,
                enter = expandVertically(animationSpec = tween(180)) +
                    fadeIn(animationSpec = tween(140)),
                exit = shrinkVertically(animationSpec = tween(140)) +
                    fadeOut(animationSpec = tween(100)),
            ) {
                TransactionFilterBar(
                    state = state,
                    onSort = viewModel::setSort,
                    onPeriod = viewModel::setPeriod,
                    onCustomPeriod = viewModel::setCustomPeriod,
                    onDay = viewModel::setDay,
                    onType = viewModel::setTypeFilter,
                    onCategory = viewModel::setCategoryFilter,
                    onAccount = viewModel::setAccountFilter,
                )
            }
            if (state.entries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = stringResource(
                            if (state.searchQuery.isBlank()) R.string.transactions_empty
                            else R.string.search_empty,
                        ),
                        message = stringResource(
                            if (state.searchQuery.isBlank()) R.string.transactions_empty_hint
                            else R.string.search_empty_hint,
                        ),
                        actionLabel = if (state.filterCategory != null) {
                            stringResource(R.string.clear_filter)
                        } else {
                            null
                        },
                        onAction = if (state.filterCategory != null) viewModel::clearFilter else null,
                    )
                }
            } else {
                val dateSorted = state.sort == TransactionSort.DATE_DESC || state.sort == TransactionSort.DATE_ASC
                val groups = if (dateSorted) state.entries.groupBy { it.date } else emptyMap()
                val days = groups.keys.let {
                    if (state.sort == TransactionSort.DATE_ASC) it.sorted() else it.sortedDescending()
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = dockContentPadding(vertical = 8.dp),
                ) {
                    state.filterCategory?.let { category ->
                        item(key = "filter") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(R.string.filtered_by) + ": " +
                                            categoryDisplayName(category),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                                TextButton(onClick = viewModel::clearFilter) {
                                    Text(stringResource(R.string.clear_filter))
                                }
                            }
                        }
                    }
                    if (dateSorted) {
                        days.forEach { day ->
                            val dayEntries = groups.getValue(day)
                            item(key = "day-$day") {
                                TalexDayHeader(day = day, net = dayNet(dayEntries))
                            }
                            itemsIndexed(dayEntries, key = { _, entry -> entry.id }) { index, entry ->
                                TalexTransactionRow(
                                    entry = entry,
                                    accountName = state.accounts[entry.accountId]?.name,
                                    category = entry.categoryId?.let { state.categories[it] },
                                    labels = state.labels[entry.id].orEmpty(),
                                    categoryColor = entryCategoryColor(entry, state.colors),
                                    onClick = transactionClick(entry, onOpenEntry),
                                    index = index,
                                    count = dayEntries.size,
                                    modifier = Modifier.padding(top = if (index == 0) 0.dp else 2.dp),
                                )
                            }
                            item(key = "gap-$day") { Spacer(Modifier.height(10.dp)) }
                        }
                    } else {
                        itemsIndexed(state.entries, key = { _, entry -> entry.id }) { index, entry ->
                            TalexTransactionRow(
                                entry = entry,
                                accountName = state.accounts[entry.accountId]?.name,
                                category = entry.categoryId?.let { state.categories[it] },
                                labels = state.labels[entry.id].orEmpty(),
                                categoryColor = entryCategoryColor(entry, state.colors),
                                onClick = transactionClick(entry, onOpenEntry),
                                index = index,
                                count = state.entries.size,
                                modifier = Modifier.padding(top = if (index == 0) 0.dp else 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQuery: (String) -> Unit,
    focusRequester: FocusRequester,
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
        label = "searchScale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(160),
        label = "searchAlpha",
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                this.alpha = alpha
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun sortLabel(sort: TransactionSort): String = stringResource(
    when (sort) {
        TransactionSort.DATE_DESC -> R.string.sort_date_desc
        TransactionSort.DATE_ASC -> R.string.sort_date_asc
        TransactionSort.AMOUNT_DESC -> R.string.sort_amount_desc
        TransactionSort.AMOUNT_ASC -> R.string.sort_amount_asc
        TransactionSort.TYPE -> R.string.sort_type
        TransactionSort.ACCOUNT -> R.string.sort_account
        TransactionSort.CATEGORY -> R.string.sort_category
        TransactionSort.LABEL -> R.string.sort_label
    },
)

/** The compact filter row above the transaction list (Phase 9.4). */
@Composable
private fun TransactionFilterBar(
    state: EntriesViewModel.UiState,
    onSort: (TransactionSort) -> Unit,
    onPeriod: (TransactionPeriod) -> Unit,
    onCustomPeriod: (LocalDate, LocalDate) -> Unit,
    onDay: (LocalDate) -> Unit,
    onType: (EntryType?) -> Unit,
    onCategory: (String?) -> Unit,
    onAccount: (String?) -> Unit,
) {
    var sheet by remember { mutableStateOf<FilterSheet?>(null) }
    var customStartPicker by remember { mutableStateOf(false) }
    var customEndPicker by remember { mutableStateOf(false) }
    var dayPicker by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf<LocalDate?>(null) }
    val dateFormatter = remember {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    }
    val periodLabel = when (state.period) {
        TransactionPeriod.ALL -> stringResource(R.string.filter_all_time)
        TransactionPeriod.THIS_WEEK -> stringResource(R.string.filter_this_week)
        TransactionPeriod.THIS_MONTH -> stringResource(R.string.filter_this_month)
        TransactionPeriod.THIS_YEAR -> stringResource(R.string.filter_this_year)
        TransactionPeriod.CUSTOM -> {
            val start = state.customStart
            val end = state.customEnd
            if (start != null && end != null) {
                if (start == end) {
                    start.format(dateFormatter)
                } else {
                    start.format(dateFormatter) + " – " + end.format(dateFormatter)
                }
            } else {
                stringResource(R.string.filter_custom_period)
            }
        }
        TransactionPeriod.SINGLE_DAY -> state.selectedDay?.format(dateFormatter)
            ?: stringResource(R.string.filter_single_day)
    }
    val typeLabel = state.typeFilter?.let { entryTypeLabel(it) }
        ?: stringResource(R.string.filter_all_types)
    val categoryLabel = state.filterCategory?.let { categoryDisplayName(it) }
        ?: stringResource(R.string.filter_all_categories)
    val accountLabel = state.filterAccount?.name
        ?: stringResource(R.string.filter_all_accounts)

    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterPill(
                label = periodLabel,
                active = state.period != TransactionPeriod.ALL,
            ) { sheet = FilterSheet.PERIOD }
        }
        item {
            FilterPill(
                label = typeLabel,
                active = state.typeFilter != null,
            ) { sheet = FilterSheet.TYPE }
        }
        item {
            FilterPill(
                label = categoryLabel,
                active = state.filterCategory != null,
            ) { sheet = FilterSheet.CATEGORY }
        }
        item {
            FilterPill(
                label = accountLabel,
                active = state.filterAccount != null,
            ) { sheet = FilterSheet.ACCOUNT }
        }
        item {
            FilterPill(
                label = sortLabel(state.sort),
                active = state.sort != TransactionSort.DATE_DESC,
            ) { sheet = FilterSheet.SORT }
        }
    }

    sheet?.let { current ->
        val title = when (current) {
            FilterSheet.SORT -> stringResource(R.string.sort_action)
            FilterSheet.PERIOD -> stringResource(R.string.filter_time)
            FilterSheet.TYPE -> stringResource(R.string.filter_type)
            FilterSheet.CATEGORY -> stringResource(R.string.filter_category)
            FilterSheet.ACCOUNT -> stringResource(R.string.filter_account)
        }
        TalexSheet(onDismiss = { sheet = null }, title = title, fullHeight = false) {
            TalexSegmentedGroup {
                when (current) {
                    FilterSheet.SORT -> {
                        TransactionSort.entries.forEachIndexed { index, option ->
                            val selected = state.sort == option
                            SegmentedListItem(
                                title = sortLabel(option),
                                index = index,
                                count = TransactionSort.entries.size,
                                selected = selected,
                                showChevron = false,
                                trailingContent = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    onSort(option)
                                    sheet = null
                                },
                            )
                        }
                    }

                    FilterSheet.PERIOD -> {
                        data class PeriodOption(val period: TransactionPeriod, val label: String)
                        val options = listOf(
                            PeriodOption(TransactionPeriod.ALL, stringResource(R.string.filter_all_time)),
                            PeriodOption(TransactionPeriod.THIS_WEEK, stringResource(R.string.filter_this_week)),
                            PeriodOption(TransactionPeriod.THIS_MONTH, stringResource(R.string.filter_this_month)),
                            PeriodOption(TransactionPeriod.THIS_YEAR, stringResource(R.string.filter_this_year)),
                            PeriodOption(TransactionPeriod.CUSTOM, stringResource(R.string.filter_custom_period)),
                            PeriodOption(TransactionPeriod.SINGLE_DAY, stringResource(R.string.filter_single_day)),
                        )
                        options.forEachIndexed { index, option ->
                            val selected = state.period == option.period
                            SegmentedListItem(
                                title = option.label,
                                index = index,
                                count = options.size,
                                selected = selected,
                                trailingContent = if (selected) {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                } else null,
                                showChevron = false,
                                onClick = {
                                    sheet = null
                                    when (option.period) {
                                        TransactionPeriod.CUSTOM -> {
                                            pendingStart = null
                                            customStartPicker = true
                                        }
                                        TransactionPeriod.SINGLE_DAY -> dayPicker = true
                                        else -> onPeriod(option.period)
                                    }
                                },
                            )
                        }
                    }

                    FilterSheet.TYPE -> {
                        val options = listOf(
                            null to stringResource(R.string.filter_all_types),
                            EntryType.INCOME to stringResource(R.string.entry_type_income),
                            EntryType.EXPENSE to stringResource(R.string.entry_type_expense),
                            EntryType.TRANSFER to stringResource(R.string.entry_type_transfer),
                            EntryType.REFUND to stringResource(R.string.entry_type_refund),
                        )
                        options.forEachIndexed { index, (type, label) ->
                            val selected = state.typeFilter == type
                            SegmentedListItem(
                                title = label,
                                index = index,
                                count = options.size,
                                selected = selected,
                                trailingContent = if (selected) {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                } else null,
                                showChevron = false,
                                onClick = {
                                    onType(type)
                                    sheet = null
                                },
                            )
                        }
                    }

                    FilterSheet.CATEGORY -> {
                        val collator = localeCollator()
                        val options = listOf(null to stringResource(R.string.filter_all_categories)) +
                            state.categories.values
                                .sortedWith(collatorComparator(collator) { it.name })
                                .map { it.id to categoryDisplayName(it) }
                        options.forEachIndexed { index, (id, label) ->
                            val selected = state.filterCategory?.id == id
                            SegmentedListItem(
                                title = label,
                                index = index,
                                count = options.size,
                                selected = selected,
                                trailingContent = if (selected) {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                } else null,
                                showChevron = false,
                                onClick = {
                                    onCategory(id)
                                    sheet = null
                                },
                            )
                        }
                    }

                    FilterSheet.ACCOUNT -> {
                        val collator = localeCollator()
                        val options = listOf(null to stringResource(R.string.filter_all_accounts)) +
                            state.accounts.values
                                .sortedWith(collatorComparator(collator) { it.name })
                                .map { it.id to it.name }
                        options.forEachIndexed { index, (id, label) ->
                            val selected = state.filterAccount?.id == id
                            SegmentedListItem(
                                title = label,
                                index = index,
                                count = options.size,
                                selected = selected,
                                trailingContent = if (selected) {
                                    {
                                        Icon(
                                            Icons.Outlined.Check,
                                            null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                } else null,
                                showChevron = false,
                                onClick = {
                                    onAccount(id)
                                    sheet = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (customStartPicker) {
        TransactionDatePickerDialog(
            title = stringResource(R.string.filter_custom_start_title),
            initial = state.customStart ?: state.customEnd ?: LocalDate.now(),
            onDismiss = { customStartPicker = false },
            onConfirm = { date ->
                pendingStart = date
                customStartPicker = false
                customEndPicker = true
            },
        )
    }
    if (customEndPicker) {
        TransactionDatePickerDialog(
            title = stringResource(R.string.filter_custom_end_title),
            initial = state.customEnd ?: pendingStart ?: LocalDate.now(),
            onDismiss = {
                customEndPicker = false
                pendingStart = null
            },
            onConfirm = { date ->
                val start = pendingStart ?: date
                onCustomPeriod(start, date)
                customEndPicker = false
                pendingStart = null
            },
        )
    }
    if (dayPicker) {
        TransactionDatePickerDialog(
            title = stringResource(R.string.filter_day_title),
            initial = state.selectedDay ?: LocalDate.now(),
            onDismiss = { dayPicker = false },
            onConfirm = { date ->
                onDay(date)
                dayPicker = false
            },
        )
    }
}

@Composable
private fun TransactionDatePickerDialog(
    title: String,
    initial: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
            ) {
                Text(stringResource(R.string.ok_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    text = title,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            },
        )
    }
}

private enum class FilterSheet { SORT, PERIOD, TYPE, CATEGORY, ACCOUNT }

@Composable
private fun FilterPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val container = if (active) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun FilterSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 10.dp),
    )
}
