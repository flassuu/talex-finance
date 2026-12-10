package io.github.flassuu.talex.feature.entries

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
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
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.data.preferences.SortPreferences
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexDayHeader
import io.github.flassuu.talex.ui.component.TalexScreen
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import javax.inject.Inject

enum class TransactionSort(val key: String) {
    DATE_DESC("date_desc"),
    DATE_ASC("date_asc"),
    AMOUNT_DESC("amount_desc"),
    AMOUNT_ASC("amount_asc"),
    TYPE("type"),
    ACCOUNT("account"),
    CATEGORY("category"),
    ;

    companion object {
        fun fromKey(key: String?): TransactionSort? = entries.firstOrNull { it.key == key }
    }
}

private const val SORT_SCREEN = "transactions"

@HiltViewModel
class EntriesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    entryRepository: EntryRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    colorPreferences: CategoryColorPreferences,
    private val sortPreferences: SortPreferences,
) : ViewModel() {

    private val categoryFilter = MutableStateFlow(savedStateHandle.get<String>("categoryId"))
    private val sort = MutableStateFlow(
        TransactionSort.fromKey(sortPreferences.get(SORT_SCREEN, TransactionSort.DATE_DESC.key))
            ?: TransactionSort.DATE_DESC,
    )
    private val query = MutableStateFlow("")

    data class UiState(
        val entries: List<Entry> = emptyList(),
        val accounts: Map<String, Account> = emptyMap(),
        val categories: Map<String, Category> = emptyMap(),
        val sort: TransactionSort = TransactionSort.DATE_DESC,
        val filterCategory: Category? = null,
        val searchQuery: String = "",
        val colors: Map<String, Long> = emptyMap(),
    )

    private val controls = combine(sort, query, categoryFilter) { currentSort, currentQuery, filterId ->
        Triple(currentSort, currentQuery, filterId)
    }

    val uiState: StateFlow<UiState> = combine(
        entryRepository.observeAllWithLines(),
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        combine(controls, colorPreferences.colors) { c, colors -> c to colors },
    ) { entries, accounts, categories, (controls, overrides) ->
        val (currentSort, currentQuery, filterId) = controls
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
        // Full-history search by description, payee and notes (case-insensitive).
        val filtered = if (currentQuery.isBlank()) {
            categoryFiltered
        } else {
            val needle = currentQuery.trim()
            categoryFiltered.filter { entry ->
                entry.description.contains(needle, ignoreCase = true) ||
                    entry.payee?.contains(needle, ignoreCase = true) == true ||
                    entry.notes?.contains(needle, ignoreCase = true) == true
            }
        }
        val sorted = when (currentSort) {
            TransactionSort.DATE_DESC -> filtered.sortedWith(
                compareByDescending<Entry> { it.date }.thenByDescending { it.id },
            )

            TransactionSort.DATE_ASC -> filtered.sortedWith(
                compareBy<Entry> { it.date }.thenBy { it.id },
            )

            TransactionSort.AMOUNT_DESC -> filtered.sortedByDescending { abs(it.amount.amountMinor) }
            TransactionSort.AMOUNT_ASC -> filtered.sortedBy { abs(it.amount.amountMinor) }
            TransactionSort.TYPE -> filtered.sortedBy { it.type.name }
            TransactionSort.ACCOUNT -> filtered.sortedBy { accountsById[it.accountId]?.name ?: "" }
            TransactionSort.CATEGORY -> filtered.sortedBy { categoryName(it, categoryById) }
        }
        UiState(
            entries = sorted,
            accounts = accountsById,
            categories = categoryById,
            sort = currentSort,
            filterCategory = filterId?.let { categoryById[it] },
            searchQuery = currentQuery,
            colors = colors,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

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

    private fun categoryName(entry: Entry, categoryById: Map<String, Category>): String {
        val id = entry.categoryId ?: entry.lines.firstOrNull()?.categoryId
        return id?.let { categoryById[it]?.name } ?: ""
    }
}

@Composable
fun TransactionsScreen(
    onOpenEntry: (String) -> Unit,
    onOpenTransfer: (String) -> Unit,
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
                IconButton(onClick = { sortMenuOpen = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Sort,
                        contentDescription = stringResource(R.string.sort_action),
                    )
                }
                TalexMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                    TransactionSort.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(sortLabel(option)) },
                            onClick = {
                                viewModel.setSort(option)
                                sortMenuOpen = false
                            },
                        )
                    }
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
                                    categoryColor = entryCategoryColor(entry, state.colors),
                                    onClick = transactionClick(entry, onOpenEntry, onOpenTransfer),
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
                                categoryColor = entryCategoryColor(entry, state.colors),
                                onClick = transactionClick(entry, onOpenEntry, onOpenTransfer),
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
    },
)
