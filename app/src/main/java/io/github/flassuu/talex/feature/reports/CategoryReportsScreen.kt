package io.github.flassuu.talex.feature.reports

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp

import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.ledger.refundFactor
import io.github.flassuu.talex.domain.ledger.refundsByOriginal
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.analyticsAccountIds
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.feature.analytics.AnalyticsPeriod
import io.github.flassuu.talex.feature.analytics.convertAtDate
import io.github.flassuu.talex.ui.component.CategoryShareBar
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.ui.component.TalexMonthPickerDialog
import io.github.flassuu.talex.ui.component.TalexMonthStepper
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.amountSemantics
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.component.talexIconVector
import io.github.flassuu.talex.ui.motion.TalexMotion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToLong

data class CategoryRankItem(val category: Category, val amount: Money, val count: Int)

data class CategoryMonthPoint(val month: YearMonth, val amount: Money)

data class CategoryDetail(
    val category: Category,
    val total: Money,
    val count: Int,
    val series: List<CategoryMonthPoint>,
)

@HiltViewModel
class CategoryReportsViewModel @Inject constructor(
    entryRepository: EntryRepository,
    categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
    colorPreferences: CategoryColorPreferences,
) : ViewModel() {

    data class UiState(
        val period: AnalyticsPeriod = AnalyticsPeriod.current(),
        val kind: CategoryKind = CategoryKind.EXPENSE,
        val ranking: List<CategoryRankItem> = emptyList(),
        val detail: CategoryDetail? = null,
        val base: CurrencyCode = CurrencyCode.EUR,
        val colors: Map<String, Long> = emptyMap(),
        val loading: Boolean = false,
    )

    private data class Local(
        val period: AnalyticsPeriod = AnalyticsPeriod.current(),
        val kind: CategoryKind = CategoryKind.EXPENSE,
        val selectedId: String? = null,
    )

    private val local = MutableStateFlow(Local())

    private val ledgerData = combine(
        entryRepository.observeAllWithLines(),
        categoryRepository.observeCategories(),
        accountRepository.observeAccounts(),
    ) { entries, categories, accounts ->
        val includedIds = accounts.analyticsAccountIds()
        entries.filter { it.accountId in includedIds } to categories
    }

    private val baseData = combine(
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeAll(),
    ) { base, rates -> (base ?: CurrencyCode.EUR) to rates }

    val uiState: StateFlow<UiState> = combine(
        local,
        ledgerData,
        baseData,
        colorPreferences.colors,
    ) { state, (entries, categories), (base, rates), overrides ->
        val refunds = refundsByOriginal(entries)
        val ranking = computeRanking(entries, categories, rates, base, state.period, state.kind, refunds)
        val selected = state.selectedId?.let { id -> categories.firstOrNull { it.id == id } }
        val colors = categories.associate { category ->
            category.id to (overrides[category.id] ?: colorPreferences.defaultFor(category.id))
        }
        UiState(
            period = state.period,
            kind = state.kind,
            ranking = ranking,
            detail = selected?.let {
                computeDetail(it, entries, categories, rates, base, state.period, state.kind, refunds)
            },
            base = base,
            colors = colors,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UiState(loading = true),
    )

    fun setPeriod(period: AnalyticsPeriod) = local.update { it.copy(period = period) }

    fun setKind(kind: CategoryKind) = local.update {
        it.copy(kind = kind, selectedId = null)
    }

    fun select(categoryId: String) = local.update { it.copy(selectedId = categoryId) }

    fun clearSelection() = local.update { it.copy(selectedId = null) }
}

private fun entryTypeOf(kind: CategoryKind): EntryType =
    if (kind == CategoryKind.INCOME) EntryType.INCOME else EntryType.EXPENSE

private fun sharesOf(entry: Entry): List<Pair<String, Money>> =
    if (entry.lines.isNotEmpty()) {
        entry.lines.map { it.categoryId to it.amount }
    } else {
        listOfNotNull(entry.categoryId?.let { it to entry.amount })
    }

private fun computeRanking(
    entries: List<Entry>,
    categories: List<Category>,
    rates: List<Rate>,
    base: CurrencyCode,
    period: AnalyticsPeriod,
    kind: CategoryKind,
    refunds: Map<String, Long>,
): List<CategoryRankItem> {
    val categoryById = categories.associateBy { it.id }
    val type = entryTypeOf(kind)
    val totals = mutableMapOf<String, Long>()
    val counts = mutableMapOf<String, MutableSet<String>>()
    entries.forEach { entry ->
        if (entry.deletedAt != null || entry.type != type) return@forEach
        if (entry.date.isBefore(period.startDate) || entry.date.isAfter(period.endDate)) return@forEach
        val factor = if (kind == CategoryKind.EXPENSE) refundFactor(entry, refunds) else 1.0
        if (factor <= 0.0) return@forEach
        sharesOf(entry).forEach { (categoryId, amount) ->
            val category = categoryById[categoryId] ?: return@forEach
            val topId = category.parentId ?: category.id
            val converted = convertAtDate(
                amount.amountMinor,
                amount.currency,
                base,
                rates,
                entry.date,
            ) ?: return@forEach
            val signed = abs(converted)
            totals[topId] = (totals[topId] ?: 0L) + (signed * factor).roundToLong()
            counts.getOrPut(topId) { mutableSetOf() }.add(entry.id)
        }
    }
    return totals.mapNotNull { (id, amount) ->
        categoryById[id]?.let { CategoryRankItem(it, Money(amount, base), counts[id]?.size ?: 0) }
    }.sortedByDescending { abs(it.amount.amountMinor) }
}

private fun computeDetail(
    category: Category,
    entries: List<Entry>,
    categories: List<Category>,
    rates: List<Rate>,
    base: CurrencyCode,
    period: AnalyticsPeriod,
    kind: CategoryKind,
    refunds: Map<String, Long>,
): CategoryDetail {
    val ids = (categories.filter { it.parentId == category.id }.map { it.id } + category.id).toSet()
    val type = entryTypeOf(kind)
    val byMonth = mutableMapOf<YearMonth, Long>()
    val entryCount = mutableSetOf<String>()
    entries.forEach { entry ->
        if (entry.deletedAt != null || entry.type != type) return@forEach
        if (entry.date.isBefore(period.startDate) || entry.date.isAfter(period.endDate)) return@forEach
        val factor = if (kind == CategoryKind.EXPENSE) refundFactor(entry, refunds) else 1.0
        if (factor <= 0.0) return@forEach
        sharesOf(entry).forEach { (categoryId, amount) ->
            if (categoryId !in ids) return@forEach
            val converted = convertAtDate(
                amount.amountMinor,
                amount.currency,
                base,
                rates,
                entry.date,
            ) ?: return@forEach
            val signed = abs(converted)
            val month = YearMonth.from(entry.date)
            byMonth[month] = (byMonth[month] ?: 0L) + (signed * factor).roundToLong()
            entryCount.add(entry.id)
        }
    }
    val months = runCatching {
        generateSequence(YearMonth.from(period.startDate)) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(YearMonth.from(period.endDate)) }
            .toList()
    }.getOrDefault(emptyList())
    val series = months.map { month ->
        CategoryMonthPoint(month, Money(byMonth[month] ?: 0L, base))
    }
    val total = series.fold(0L) { acc, point -> acc + point.amount.amountMinor }
    return CategoryDetail(
        category = category,
        total = Money(total, base),
        count = entryCount.size,
        series = series,
    )
}

@Composable
fun CategoryReportsScreen(viewModel: CategoryReportsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val detail = state.detail
    val month = when (val period = state.period) {
        is AnalyticsPeriod.Month -> period.yearMonth
        else -> YearMonth.from(period.startDate)
    }
    var monthPickerOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = detail != null) { viewModel.clearSelection() }

    TalexScreen(
        title = stringResource(R.string.reports_title),
    ) { padding ->
        if (state.loading) {
            TalexLoadingScreen(modifier = Modifier.padding(padding))
            return@TalexScreen
        }
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TalexMonthStepper(
                month = month,
                canGoNext = month < YearMonth.now(),
                onPrevious = {
                    viewModel.setPeriod(AnalyticsPeriod.Month(month.minusMonths(1)))
                },
                onNext = {
                    viewModel.setPeriod(AnalyticsPeriod.Month(month.plusMonths(1)))
                },
                onMonthClick = { monthPickerOpen = true },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                TalexSegmentedPicker(
                    options = listOf(CategoryKind.EXPENSE, CategoryKind.INCOME),
                    selected = state.kind,
                    label = {
                        stringResource(
                            if (it == CategoryKind.EXPENSE) R.string.reports_expenses
                            else R.string.reports_income,
                        )
                    },
                    onSelect = viewModel::setKind,
                )
            }

            if (detail != null) {
                val categoryColor = categoryColor(state.colors[detail.category.id])
                val detailTotal = abs(detail.total.amountMinor).coerceAtLeast(1L)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CategoryColorTile(
                                        category = detail.category,
                                        color = categoryColor,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = categoryDisplayName(detail.category),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.reports_transactions_count,
                                                detail.count,
                                                detail.count,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = formatMoney(detail.total.abs()),
                                    style = MaterialTheme.typography.displaySmall,
                                    maxLines = 1,
                                    modifier = Modifier.amountSemantics(),
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = 22.sp,
                                        maxFontSize = 36.sp,
                                        stepSize = 1.sp,
                                    ),
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = stringResource(R.string.reports_month_series),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                    }
                    val maxMonth = detail.series.maxOfOrNull { abs(it.amount.amountMinor) }
                        ?.coerceAtLeast(1L) ?: 1L
                    itemsIndexed(detail.series, key = { _, point -> point.month }) { index, point ->
                        val absAmount = abs(point.amount.amountMinor)
                        val fraction by animateFloatAsState(
                            targetValue = absAmount.toFloat() / maxMonth,
                            animationSpec = TalexMotion.SpatialDefault,
                            label = "reportMonth",
                        )
                        val share = absAmount.toFloat() / detailTotal.toFloat()
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = segmentShape(index, detail.series.size),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = reportMonthLabel(point.month),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = reportSharePercent(share.toDouble()),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text(
                                        text = formatMoney(point.amount.abs()),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        modifier = Modifier.amountSemantics(),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                CategoryShareBar(
                                    fraction = fraction,
                                    color = categoryColor,
                                    modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                                )
                            }
                        }
                    }
                }
            } else {
                val total = state.ranking.sumOf { abs(it.amount.amountMinor) }.coerceAtLeast(1L)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = dockContentPadding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (state.ranking.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Category,
                                    title = stringResource(R.string.reports_title),
                                    message = stringResource(R.string.reports_empty),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(state.ranking, key = { _, item -> item.category.id }) { index, item ->
                            val categoryColor = categoryColor(state.colors[item.category.id])
                            val share = abs(item.amount.amountMinor).toFloat() / total.toFloat()
                            val fraction by animateFloatAsState(
                                targetValue = share,
                                animationSpec = TalexMotion.SpatialDefault,
                                label = "reportShare",
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { viewModel.select(item.category.id) },
                                shape = segmentShape(index, state.ranking.size),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CategoryColorTile(
                                        category = item.category,
                                        color = categoryColor,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = categoryDisplayName(item.category),
                                                style = MaterialTheme.typography.bodyLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = formatMoney(item.amount.abs()),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                maxLines = 1,
                                                modifier = Modifier
                                                    .padding(start = 8.dp)
                                                    .amountSemantics(),
                                            )
                                        }
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.reports_transactions_count,
                                                item.count,
                                                item.count,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            LinearProgressIndicator(
                                                progress = { fraction.coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(8.dp)
                                                    .clip(CircleShape),
                                                color = categoryColor,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                                drawStopIndicator = {},
                                                gapSize = 0.dp,
                                            )
                                            Text(
                                                text = reportSharePercent(share.toDouble()),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                modifier = Modifier.padding(start = 8.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (monthPickerOpen) {
        TalexMonthPickerDialog(
            selected = month,
            onSelect = { viewModel.setPeriod(AnalyticsPeriod.Month(it)) },
            onDismiss = { monthPickerOpen = false },
        )
    }
}

@Composable
private fun categoryColor(argb: Long?): Color =
    if (argb != null && argb != 0L) Color(argb) else MaterialTheme.colorScheme.primary

@Composable
private fun CategoryColorTile(
    category: Category,
    color: Color,
) {
    val icon = talexIconVector(category.icon)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

private fun reportMonthLabel(month: YearMonth): String {
    val locale = Locale.getDefault()
    val label = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
    return label.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}

private fun reportSharePercent(share: Double): String =
    if (share > 0.0 && share < 0.1) {
        String.format(Locale.getDefault(), "%.1f%%", share * 100)
    } else {
        String.format(Locale.getDefault(), "%.0f%%", share * 100)
    }
