package io.github.flassuu.talex.feature.entries

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.LabelRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.data.preferences.SortPreferences
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexDayHeader
import io.github.flassuu.talex.ui.component.TalexSearchBar
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject

private const val SORT_SCREEN = "transactions"
private const val PAGE_SIZE = 40

enum class TransactionPeriod { ALL, THIS_WEEK, THIS_MONTH, THIS_YEAR, CUSTOM, SINGLE_DAY }

@HiltViewModel
class EntriesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val entryRepository: EntryRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    private val labelRepository: LabelRepository,
    colorPreferences: CategoryColorPreferences,
    private val sortPreferences: SortPreferences,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
) : ViewModel() {

    private val categoryFilter = MutableStateFlow(
        savedStateHandle.get<String>("categoryId")?.let { setOf(it) } ?: emptySet(),
    )
    private val sort = MutableStateFlow(
        TransactionSort.fromKey(sortPreferences.get(SORT_SCREEN, TransactionSort.DATE_DESC.key))
            ?: TransactionSort.DATE_DESC,
    )
    private val query = MutableStateFlow("")
    private val period = MutableStateFlow(TransactionPeriod.ALL)
    private val customRange = MutableStateFlow<Pair<LocalDate, LocalDate>?>(null)
    private val selectedDay = MutableStateFlow<LocalDate?>(null)
    private val typeFilter = MutableStateFlow<EntryType?>(null)
    private val accountFilter = MutableStateFlow<Set<String>>(emptySet())
    private val labelFilter = MutableStateFlow(
        savedStateHandle.get<String>("label")
            ?.takeIf { it.isNotBlank() }
            ?.let { setOf(it) }
            ?: emptySet(),
    )

    data class UiState(
        val entries: List<Entry> = emptyList(),
        val accounts: Map<String, Account> = emptyMap(),
        val categories: Map<String, Category> = emptyMap(),
        val labels: Map<String, List<String>> = emptyMap(),
        val allLabels: List<String> = emptyList(),
        val sort: TransactionSort = TransactionSort.DATE_DESC,
        val searchQuery: String = "",
        val colors: Map<String, Long> = emptyMap(),
        val period: TransactionPeriod = TransactionPeriod.ALL,
        val customStart: LocalDate? = null,
        val customEnd: LocalDate? = null,
        val selectedDay: LocalDate? = null,
        val typeFilter: EntryType? = null,
        val selectedCategoryIds: Set<String> = emptySet(),
        val selectedAccountIds: Set<String> = emptySet(),
        val selectedLabelNames: Set<String> = emptySet(),
        val hasMore: Boolean = false,
        val loading: Boolean = true,
    )

    private data class Controls(
        val sort: TransactionSort,
        val query: String,
    )

    private data class SelectionFilters(
        val period: TransactionPeriod,
        val type: EntryType?,
        val categoryIds: Set<String>,
        val accountIds: Set<String>,
        val labelNames: Set<String>,
    )

    private data class Filters(
        val period: TransactionPeriod,
        val type: EntryType?,
        val categoryIds: Set<String>,
        val accountIds: Set<String>,
        val labelNames: Set<String>,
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

    private val controls = combine(sort, query) { currentSort, currentQuery ->
        Controls(currentSort, currentQuery)
    }

    private val selectionFilters = combine(
        period,
        typeFilter,
        categoryFilter,
        accountFilter,
        labelFilter,
    ) { p, t, categories, accounts, labels ->
        SelectionFilters(p, t, categories, accounts, labels)
    }

    private val filters = combine(
        selectionFilters,
        customRange,
        selectedDay,
    ) { selection, range, day ->
        Filters(
            period = selection.period,
            type = selection.type,
            categoryIds = selection.categoryIds,
            accountIds = selection.accountIds,
            labelNames = selection.labelNames,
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

    private data class PagedData(
        val entries: List<Entry> = emptyList(),
        val labelsByEntry: Map<String, List<String>> = emptyMap(),
        val hasMore: Boolean = false,
        val loading: Boolean = true,
    )

    private val paged = MutableStateFlow(PagedData())
    private var pagingJob: Job? = null
    private var pagingGeneration = 0

    init {
        viewModelScope.launch {
            combine(
                sort,
                entryRepository.observeEntryVersion(),
                labelRepository.observeLabels(),
            ) { currentSort, _, _ -> currentSort }
                .collectLatest { currentSort -> resetPaging(currentSort) }
        }
    }

    private fun resetPaging(currentSort: TransactionSort) {
        pagingGeneration += 1
        val generation = pagingGeneration
        pagingJob?.cancel()
        paged.value = PagedData(loading = true)
        pagingJob = viewModelScope.launch {
            loadPage(generation, currentSort, reset = true)
        }
    }

    /** Loads the next scroll page of transactions, or one full pass for global sorts. */
    fun loadMore() {
        val currentSort = sort.value
        if (currentSort != TransactionSort.DATE_DESC && currentSort != TransactionSort.DATE_ASC) return
        val current = paged.value
        if (current.loading || !current.hasMore) return
        val generation = pagingGeneration
        paged.value = current.copy(loading = true)
        pagingJob = viewModelScope.launch {
            loadPage(generation, currentSort, reset = false)
        }
    }

    private suspend fun loadPage(
        generation: Int,
        currentSort: TransactionSort,
        reset: Boolean,
    ) {
        try {
            if (currentSort != TransactionSort.DATE_DESC && currentSort != TransactionSort.DATE_ASC) {
                // Amount/type/account/category/label sorts need a global order, so
                // they load the whole set once instead of date-ordered pages.
                val all = entryRepository.observeAllWithLines().first()
                if (generation != pagingGeneration) return
                val labels = mutableMapOf<String, List<String>>()
                all.map { it.id }.chunked(800).forEach { ids ->
                    labels += entryRepository.labelsForEntries(ids)
                }
                if (generation != pagingGeneration) return
                paged.value = PagedData(
                    entries = all,
                    labelsByEntry = labels,
                    hasMore = false,
                    loading = false,
                )
                return
            }
            val current = paged.value
            val cursor = if (reset) null else current.entries.lastOrNull()
            val page = entryRepository.getTransactionPage(
                cursorDate = cursor?.date?.toString(),
                cursorId = cursor?.id,
                limit = PAGE_SIZE,
                ascending = currentSort == TransactionSort.DATE_ASC,
            )
            if (generation != pagingGeneration) return
            val labels = if (page.isEmpty()) {
                emptyMap()
            } else {
                entryRepository.labelsForEntries(page.map { it.id })
            }
            if (generation != pagingGeneration) return
            val entries = if (reset) page else current.entries + page
            val labelsByEntry = if (reset) labels else current.labelsByEntry + labels
            paged.value = PagedData(
                entries = entries,
                labelsByEntry = labelsByEntry,
                hasMore = page.size == PAGE_SIZE,
                loading = false,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            if (generation == pagingGeneration) {
                paged.update { it.copy(loading = false, hasMore = false) }
            }
        }
    }

    private val allLabelsFlow = labelRepository.observeLabels().map { labels ->
        labels.map { it.name }.sortedWith(localeCollator())
    }

    val uiState: StateFlow<UiState> = combine(
        paged,
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        inputs,
        allLabelsFlow,
    ) { pagedData, accounts, categories, inputs, allLabels ->
        val entries = pagedData.entries
        val labelsByEntry = pagedData.labelsByEntry
        val (currentSort, currentQuery) = inputs.controls
        val currentFilters = inputs.filters
        val overrides = inputs.overrides
        val accountsById = accounts.associateBy { it.id }
        val categoryById = categories.associateBy { it.id }
        val colors = categories.associate {
            it.id to (overrides[it.id] ?: colorPreferences.defaultFor(it.id))
        }
        val filterIds = if (currentFilters.categoryIds.isEmpty()) {
            null
        } else {
            currentFilters.categoryIds.flatMap { id ->
                listOf(id) + categories.filter { it.parentId == id }.map { it.id }
            }.toSet()
        }
        val categoryFiltered = if (filterIds == null) {
            entries
        } else {
            entries.filter { entry ->
                (entry.categoryId != null && entry.categoryId in filterIds) ||
                    entry.lines.any { it.categoryId in filterIds }
            }
        }
        val periodFiltered = when (currentFilters.period) {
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
                val start = currentFilters.customStart
                val end = currentFilters.customEnd
                if (start == null || end == null) {
                    categoryFiltered
                } else {
                    categoryFiltered.filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
                }
            }
            TransactionPeriod.SINGLE_DAY -> {
                val day = currentFilters.day
                if (day == null) categoryFiltered else categoryFiltered.filter { it.date == day }
            }
        }
        val typeFiltered = if (currentFilters.type == null) {
            periodFiltered
        } else {
            periodFiltered.filter { it.type == currentFilters.type }
        }
        val accountFiltered = if (currentFilters.accountIds.isEmpty()) {
            typeFiltered
        } else {
            typeFiltered.filter { it.accountId in currentFilters.accountIds }
        }
        val labelFiltered = if (currentFilters.labelNames.isEmpty()) {
            accountFiltered
        } else {
            accountFiltered.filter { entry ->
                val entryLabels = labelsByEntry[entry.id].orEmpty()
                entryLabels.any { label ->
                    currentFilters.labelNames.any { it.equals(label, ignoreCase = true) }
                }
            }
        }
        // Full-history search by description, payee and notes (case-insensitive).
        val filtered = if (currentQuery.isBlank()) {
            labelFiltered
        } else {
            val needle = currentQuery.trim()
            labelFiltered.filter { entry ->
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
            allLabels = allLabels,
            sort = currentSort,
            searchQuery = currentQuery,
            colors = colors,
            period = currentFilters.period,
            customStart = currentFilters.customStart,
            customEnd = currentFilters.customEnd,
            selectedDay = currentFilters.day,
            typeFilter = currentFilters.type,
            selectedCategoryIds = currentFilters.categoryIds,
            selectedAccountIds = currentFilters.accountIds,
            selectedLabelNames = currentFilters.labelNames,
            hasMore = pagedData.hasMore,
            loading = pagedData.loading,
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

    fun setCategorySelection(value: Set<String>) {
        categoryFilter.value = value
    }

    fun setAccountSelection(value: Set<String>) {
        accountFilter.value = value
    }

    fun setLabelSelection(value: Set<String>) {
        labelFilter.value = value
    }

    fun setSort(value: TransactionSort) {
        sort.value = value
        sortPreferences.set(SORT_SCREEN, value.key)
    }

    fun clearFilter() {
        categoryFilter.value = emptySet()
    }

    fun clearFilters() {
        categoryFilter.value = emptySet()
        accountFilter.value = emptySet()
        labelFilter.value = emptySet()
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
    startSearchInstant: Boolean = false,
    startFilterBarOpen: Boolean = false,
    viewModel: EntriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var sortMenuOpen by rememberSaveable { mutableStateOf(startFilterBarOpen) }
    var searchOpen by rememberSaveable { mutableStateOf(startSearch) }
    val focusRequester = remember { FocusRequester() }

    BackHandler(enabled = searchOpen) {
        if (state.searchQuery.isNotEmpty()) {
            viewModel.clearQuery()
        } else {
            searchOpen = false
        }
    }

    TalexScreen(
        title = stringResource(R.string.transactions_title),
        topBar = {
            TransactionsTopBar(
                title = stringResource(R.string.transactions_title),
                searchOpen = searchOpen,
                searchInstant = startSearchInstant,
                query = state.searchQuery,
                onQuery = viewModel::setQuery,
                focusRequester = focusRequester,
                onSearchClick = { searchOpen = true },
                onCloseSearch = {
                    viewModel.clearQuery()
                    searchOpen = false
                },
                onSortClick = { sortMenuOpen = !sortMenuOpen },
            )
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
                    onCategorySelection = viewModel::setCategorySelection,
                    onAccountSelection = viewModel::setAccountSelection,
                    onLabelSelection = viewModel::setLabelSelection,
                )
            }
            val loadingOrMore = state.loading || state.hasMore
            if (state.entries.isEmpty() && loadingOrMore) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 3.dp,
                    )
                    LaunchedEffect(state.loading, state.hasMore) {
                        if (state.hasMore && !state.loading) viewModel.loadMore()
                    }
                }
            } else if (state.entries.isEmpty()) {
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
                        actionLabel = if (
                            state.selectedCategoryIds.isNotEmpty() ||
                            state.selectedAccountIds.isNotEmpty() ||
                            state.selectedLabelNames.isNotEmpty()
                        ) {
                            stringResource(R.string.clear_filter)
                        } else {
                            null
                        },
                        onAction = if (
                            state.selectedCategoryIds.isNotEmpty() ||
                            state.selectedAccountIds.isNotEmpty() ||
                            state.selectedLabelNames.isNotEmpty()
                        ) {
                            viewModel::clearFilters
                        } else {
                            null
                        },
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
                    if (state.selectedCategoryIds.isNotEmpty()) {
                        item(key = "filter") {
                            val categoryNames = state.selectedCategoryIds
                                .mapNotNull { id -> state.categories[id]?.let { categoryDisplayName(it) } }
                                .sorted()
                                .joinToString(", ")
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.weight(1f, fill = false),
                                ) {
                                    Text(
                                        text = stringResource(R.string.filtered_by) + ": " + categoryNames,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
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
                    if (loadingOrMore) {
                        item(key = "load-more") {
                            LoadMoreFooter(
                                loading = state.loading,
                                hasMore = state.hasMore,
                                onLoadMore = viewModel::loadMore,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadMoreFooter(
    loading: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
) {
    LaunchedEffect(loading, hasMore) {
        if (hasMore && !loading) onLoadMore()
    }
    Box(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
private fun TransactionsTopBar(
    title: String,
    searchOpen: Boolean,
    searchInstant: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    focusRequester: FocusRequester,
    onSearchClick: () -> Unit,
    onCloseSearch: () -> Unit,
    onSortClick: () -> Unit,
) {
    val progress = remember {
        Animatable(if (searchOpen && searchInstant) 1f else 0f)
    }
    var firstLaunch by remember { mutableStateOf(true) }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(searchOpen) {
        val instant = searchInstant && firstLaunch
        firstLaunch = false
        if (searchOpen) {
            if (!instant) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                )
            } else {
                progress.snapTo(1f)
            }
            focusRequester.requestFocus()
        } else {
            focusManager.clearFocus()
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            )
        }
    }
    val p = progress.value.coerceIn(0f, 1f)
    Surface(color = MaterialTheme.colorScheme.surface) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 16.dp),
            ) {
                val total = maxWidth
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer { alpha = (1f - p * 2f).coerceIn(0f, 1f) },
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = lerpDp(total - 100.dp, 0.dp, p))
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = p.coerceIn(0f, 1f)),
                        )
                        .clickable(role = Role.Button, onClick = onSortClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sort,
                        contentDescription = stringResource(R.string.sort_action),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TalexSearchBar(
                    query = query,
                    onQuery = onQuery,
                    focusRequester = focusRequester,
                    expanded = searchOpen,
                    progress = p,
                    onClickCollapsed = onSearchClick,
                    onClose = onCloseSearch,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = lerpDp(total - 48.dp, 52.dp, p))
                        .width(lerpDp(48.dp, total - 52.dp, p)),
                )
            }
        }
    }
}

private fun lerpDp(start: Dp, stop: Dp, fraction: Float): Dp =
    (start.value + (stop.value - start.value) * fraction).dp

@Composable
private fun transactionSortLabel(sort: TransactionSort, menu: Boolean = false): String {
    val label = stringResource(
        when (sort) {
            TransactionSort.DATE_DESC -> R.string.sort_order_newest
            TransactionSort.DATE_ASC -> R.string.sort_order_oldest
            TransactionSort.AMOUNT_DESC -> R.string.sort_order_high_to_low
            TransactionSort.AMOUNT_ASC -> R.string.sort_order_low_to_high
            TransactionSort.TYPE -> R.string.sort_order_type
            TransactionSort.ACCOUNT -> R.string.sort_order_accounts
            TransactionSort.CATEGORY -> R.string.sort_order_categories
            TransactionSort.LABEL -> R.string.sort_order_labels
        },
    )
    return if (menu) afterColonCapitalized(label) else label
}

private fun afterColonCapitalized(text: String): String {
    val index = text.indexOf(": ")
    if (index < 0 || index + 2 >= text.length) return text
    val start = index + 2
    return text[start].titlecase() + text.substring(start + 1)
}

/** The compact filter row above the transaction list (Phase 9.4). */
@Composable
private fun TransactionFilterBar(
    state: EntriesViewModel.UiState,
    onSort: (TransactionSort) -> Unit,
    onPeriod: (TransactionPeriod) -> Unit,
    onCustomPeriod: (LocalDate, LocalDate) -> Unit,
    onDay: (LocalDate) -> Unit,
    onType: (EntryType?) -> Unit,
    onCategorySelection: (Set<String>) -> Unit,
    onAccountSelection: (Set<String>) -> Unit,
    onLabelSelection: (Set<String>) -> Unit,
) {
    var sheet by remember { mutableStateOf<FilterSheet?>(null) }
    var categoryKind by remember { mutableStateOf(CategoryKind.EXPENSE) }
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
    val categoryLabel = when (state.selectedCategoryIds.size) {
        0 -> stringResource(R.string.filter_all_categories)
        1 -> state.categories[state.selectedCategoryIds.first()]?.let { categoryDisplayName(it) }
            ?: stringResource(R.string.filter_all_categories)
        else -> stringResource(R.string.filter_category) + " (${state.selectedCategoryIds.size})"
    }
    val accountLabel = when (state.selectedAccountIds.size) {
        0 -> stringResource(R.string.filter_all_accounts)
        1 -> state.accounts[state.selectedAccountIds.first()]?.name
            ?: stringResource(R.string.filter_all_accounts)
        else -> stringResource(R.string.filter_account) + " (${state.selectedAccountIds.size})"
    }
    val labelLabel = when (state.selectedLabelNames.size) {
        0 -> stringResource(R.string.filter_all_labels)
        1 -> state.selectedLabelNames.first()
        else -> stringResource(R.string.filter_label) + " (${state.selectedLabelNames.size})"
    }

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
                label = accountLabel,
                active = state.selectedAccountIds.isNotEmpty(),
            ) { sheet = FilterSheet.ACCOUNT }
        }
        item {
            FilterPill(
                label = categoryLabel,
                active = state.selectedCategoryIds.isNotEmpty(),
            ) {
                categoryKind = state.selectedCategoryIds
                    .firstNotNullOfOrNull { state.categories[it]?.kind }
                    ?: CategoryKind.EXPENSE
                sheet = FilterSheet.CATEGORY
            }
        }
        item {
            FilterPill(
                label = labelLabel,
                active = state.selectedLabelNames.isNotEmpty(),
            ) { sheet = FilterSheet.LABEL }
        }
        item {
            FilterPill(
                label = transactionSortLabel(state.sort),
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
            FilterSheet.LABEL -> stringResource(R.string.filter_label)
        }
        val headerAction: (@Composable () -> Unit)? = when (current) {
            FilterSheet.CATEGORY -> {
                val ids = state.categories.values
                    .filter { it.kind == categoryKind }
                    .map { it.id }
                    .toSet()
                val allSelected = ids.isNotEmpty() && state.selectedCategoryIds.containsAll(ids)
                val action: @Composable () -> Unit = {
                    SheetSelectAllButton(allSelected) {
                        onCategorySelection(
                            if (allSelected) state.selectedCategoryIds - ids
                            else state.selectedCategoryIds + ids,
                        )
                    }
                }
                action
            }
            FilterSheet.ACCOUNT -> {
                val ids = state.accounts.keys
                val allSelected = ids.isNotEmpty() && state.selectedAccountIds.containsAll(ids)
                val action: @Composable () -> Unit = {
                    SheetSelectAllButton(allSelected) {
                        onAccountSelection(
                            if (allSelected) state.selectedAccountIds - ids
                            else state.selectedAccountIds + ids,
                        )
                    }
                }
                action
            }
            FilterSheet.LABEL -> {
                val ids = state.allLabels.toSet()
                val allSelected = ids.isNotEmpty() && state.selectedLabelNames.containsAll(ids)
                val action: @Composable () -> Unit = {
                    SheetSelectAllButton(allSelected) {
                        onLabelSelection(
                            if (allSelected) state.selectedLabelNames - ids
                            else state.selectedLabelNames + ids,
                        )
                    }
                }
                action
            }
            else -> null
        }
        TalexSheet(
            onDismiss = { sheet = null },
            title = title,
            fullHeight = false,
            headerAction = headerAction,
            headerContent = if (current == FilterSheet.CATEGORY) {
                {
                    TalexSegmentedPicker(
                        options = listOf(CategoryKind.EXPENSE, CategoryKind.INCOME),
                        selected = categoryKind,
                        label = { kind ->
                            stringResource(
                                if (kind == CategoryKind.EXPENSE) R.string.reports_expenses
                                else R.string.reports_income,
                            )
                        },
                        onSelect = { categoryKind = it },
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            } else {
                null
            },
            scrollable = true,
            scrollHeight = if (current == FilterSheet.CATEGORY) 380.dp else null,
        ) {
            TalexSegmentedGroup {
                when (current) {
                    FilterSheet.SORT -> {
                        TransactionSort.entries.forEachIndexed { index, option ->
                            val selected = state.sort == option
                            SegmentedListItem(
                                title = transactionSortLabel(option, menu = true),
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
                        val options = state.categories.values
                            .filter { it.kind == categoryKind }
                            .sortedWith(collatorComparator(collator) { it.name })
                        options.forEachIndexed { index, category ->
                            val selected = category.id in state.selectedCategoryIds
                            SegmentedListItem(
                                title = categoryDisplayName(category),
                                index = index,
                                count = options.size,
                                selected = selected,
                                leadingContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(state.colors[category.id] ?: 0xFFBDBDBD)),
                                    )
                                },
                                trailingContent = {
                                    Checkbox(checked = selected, onCheckedChange = null)
                                },
                                showChevron = false,
                                onClick = {
                                    onCategorySelection(
                                        if (selected) state.selectedCategoryIds - category.id
                                        else state.selectedCategoryIds + category.id,
                                    )
                                },
                            )
                        }
                    }

                    FilterSheet.ACCOUNT -> {
                        val collator = localeCollator()
                        val options = state.accounts.values
                            .sortedWith(collatorComparator(collator) { it.name })
                        options.forEachIndexed { index, account ->
                            val selected = account.id in state.selectedAccountIds
                            SegmentedListItem(
                                title = account.name,
                                index = index,
                                count = options.size,
                                selected = selected,
                                trailingContent = {
                                    Checkbox(checked = selected, onCheckedChange = null)
                                },
                                showChevron = false,
                                onClick = {
                                    onAccountSelection(
                                        if (selected) state.selectedAccountIds - account.id
                                        else state.selectedAccountIds + account.id,
                                    )
                                },
                            )
                        }
                    }

                    FilterSheet.LABEL -> {
                        if (state.allLabels.isEmpty()) {
                            Text(
                                text = stringResource(R.string.labels_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        } else {
                            state.allLabels.forEachIndexed { index, labelName ->
                                val selected = state.selectedLabelNames.any {
                                    it.equals(labelName, ignoreCase = true)
                                }
                                SegmentedListItem(
                                    title = labelName,
                                    index = index,
                                    count = state.allLabels.size,
                                    selected = selected,
                                    trailingContent = {
                                        Checkbox(checked = selected, onCheckedChange = null)
                                    },
                                    showChevron = false,
                                    onClick = {
                                        onLabelSelection(
                                            if (selected) {
                                                state.selectedLabelNames.filterNot {
                                                    it.equals(labelName, ignoreCase = true)
                                                }.toSet()
                                            } else {
                                                state.selectedLabelNames + labelName
                                            },
                                        )
                                    },
                                )
                            }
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

private enum class FilterSheet { SORT, PERIOD, TYPE, CATEGORY, ACCOUNT, LABEL }

@Composable
private fun SheetSelectAllButton(allSelected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(
            stringResource(
                if (allSelected) R.string.deselect_all else R.string.select_all,
            ),
        )
    }
}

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
