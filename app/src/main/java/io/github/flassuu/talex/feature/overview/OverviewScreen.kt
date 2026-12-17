package io.github.flassuu.talex.feature.overview
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import io.github.flassuu.talex.data.preferences.CategoryColorPreferences
import io.github.flassuu.talex.core.appearance.SeedColor
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.Orientation
import io.github.flassuu.talex.ui.component.DockClearance
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.convertMinor
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.analyticsAccountIds
import io.github.flassuu.talex.domain.model.countsTowardAnalytics
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Budget
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.RiskTier
import io.github.flassuu.talex.domain.model.Valuation
import io.github.flassuu.talex.domain.insights.InsightSettings
import io.github.flassuu.talex.domain.insights.Insights
import io.github.flassuu.talex.domain.insights.computeInsights
import io.github.flassuu.talex.domain.ledger.refundFactor
import io.github.flassuu.talex.domain.ledger.refundsByOriginal
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.BudgetRepository
import io.github.flassuu.talex.domain.repository.GoalRepository
import io.github.flassuu.talex.domain.repository.RecurringRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.domain.repository.ValuationRepository
import io.github.flassuu.talex.feature.budgets.computeBudgetStatuses
import io.github.flassuu.talex.feature.recurring.monthlyAmount
import io.github.flassuu.talex.feature.settings.PrivacyViewModel
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import io.github.flassuu.talex.ui.component.LocalAmountsHidden
import io.github.flassuu.talex.ui.component.TalexActionsCapsule
import io.github.flassuu.talex.ui.component.TalexCapsuleAction
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.ui.component.TalexSheet
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.TalexTopBarActionButton
import io.github.flassuu.talex.ui.component.amountSemantics
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import io.github.flassuu.talex.ui.component.capitalRoleLabel
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.talexIconVector
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.riskTierLabel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToLong
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import io.github.flassuu.talex.ui.component.MetricTile
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSegmentedPicker
import io.github.flassuu.talex.ui.component.segmentShape
import io.github.flassuu.talex.ui.motion.tactilePressable
import io.github.flassuu.talex.ui.navigation.Routes
import io.github.flassuu.talex.feature.insights.insightAdviceText
import io.github.flassuu.talex.feature.insights.insightAlertText
import io.github.flassuu.talex.feature.insights.insightMotivationText
import io.github.flassuu.talex.feature.insights.insightPredictionText
import io.github.flassuu.talex.feature.insights.formatInsightDate
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.DropdownMenuItem
import io.github.flassuu.talex.ui.component.TalexMenu
import io.github.flassuu.talex.ui.component.HIDDEN_AMOUNT
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import java.math.BigDecimal
import java.math.RoundingMode
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.haptics.TalexHaptics
import kotlin.math.roundToInt
import io.github.flassuu.talex.data.preferences.OverviewBlock
import io.github.flassuu.talex.data.preferences.OverviewLayout
import io.github.flassuu.talex.data.preferences.OverviewPreferences

@HiltViewModel
class OverviewViewModel @Inject constructor(
    accountRepository: AccountRepository,
    entryRepository: EntryRepository,
    categoryRepository: CategoryRepository,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
    valuationRepository: ValuationRepository,
    budgetRepository: BudgetRepository,
    goalRepository: GoalRepository,
    recurringRepository: RecurringRepository,
    private val colorPreferences: CategoryColorPreferences,
    private val overviewPreferences: OverviewPreferences,
) : ViewModel() {

    data class CategoryTotal(val category: Category, val amount: Money, val color: Long = 0L)

    data class BudgetSummary(
        val name: String,
        val limit: Money,
        val spent: Money,
        val percent: Double,
        val over: Boolean,
    )

    data class GoalSummary(
        val name: String,
        val current: Money,
        val target: Money,
        val percent: Double,
        val targetDate: LocalDate? = null,
    )

    data class InvestmentPreview(
        val name: String,
        val balance: Money,
    )

    data class SubscriptionPreview(
        val name: String,
        val nextDue: LocalDate,
        val amount: Money,
    )

    data class UiState(
        val baseCurrency: CurrencyCode = CurrencyCode.EUR,
        val netWorth: Money = Money.zero(CurrencyCode.EUR),
        val works: Money = Money.zero(CurrencyCode.EUR),
        val idle: Money = Money.zero(CurrencyCode.EUR),
        val lost: Money = Money.zero(CurrencyCode.EUR),
        val monthIncome: Money = Money.zero(CurrencyCode.EUR),
        val monthExpenses: Money = Money.zero(CurrencyCode.EUR),
        val savingsRate: Double? = null,
        val netWorthTrends: Map<NetWorthRange, List<NetWorthPoint>> = emptyMap(),
        val topCategories: List<CategoryTotal> = emptyList(),
        val incomeCategories: List<CategoryTotal> = emptyList(),
        val roleTotals: List<Pair<CapitalRole, Money>> = emptyList(),
        val riskTotals: List<Pair<RiskTier, Money>> = emptyList(),
        /** Share of medium and high risk in capital; drives the 80/20 alert (ADR-0035). */
        val riskyShare: Double? = null,
        val investments: Money = Money.zero(CurrencyCode.EUR),
        val investmentCount: Int = 0,
        val investmentPreviews: List<InvestmentPreview> = emptyList(),
        val assetsTotal: Money = Money.zero(CurrencyCode.EUR),
        val liabilitiesTotal: Money = Money.zero(CurrencyCode.EUR),
        val netAssets: Money = Money.zero(CurrencyCode.EUR),
        val budgets: List<BudgetSummary> = emptyList(),
        val budgetCount: Int = 0,
        val budgetLimitTotal: Money = Money.zero(CurrencyCode.EUR),
        val budgetSpentTotal: Money = Money.zero(CurrencyCode.EUR),
        val goals: List<GoalSummary> = emptyList(),
        val goalCount: Int = 0,
        val goalSaved: Money = Money.zero(CurrencyCode.EUR),
        val goalTarget: Money = Money.zero(CurrencyCode.EUR),
        val subscriptionsMonthly: Money = Money.zero(CurrencyCode.EUR),
        val subscriptionCount: Int = 0,
        val nextSubscription: LocalDate? = null,
        val subscriptionPreviews: List<SubscriptionPreview> = emptyList(),
        val insightFeed: Insights = Insights(),
        /** (income, expenses) in base minor units for the last six months. */
        val cashFlowMonths: List<Pair<Long, Long>> = emptyList(),
    )

    private val selectedMonth = MutableStateFlow(YearMonth.now())

    /** The month whose flows and expense breakdown the dashboard shows. */
    val month: StateFlow<YearMonth> = selectedMonth.asStateFlow()

    private data class Extras(
        val base: CurrencyCode?,
        val rates: Map<Pair<String, String>, String>,
        val month: YearMonth,
        val colors: Map<String, Long>,
    )

    private val accountData = combine(
        accountRepository.observeAccounts(),
        valuationRepository.observeAll(),
    ) { accounts, valuations -> accounts to valuations }

    private val extras = combine(
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeLatest(),
        colorPreferences.colors,
        selectedMonth,
    ) { base, rates, colors, month ->
        Extras(base, rates, month, colors)
    }

    private data class Planning(
        val budgets: List<Budget>,
        val goals: List<Goal>,
        val recurring: List<RecurringRule>,
        val ratePoints: List<Rate>,
        val settings: InsightSettings,
    )

    private val planning = combine(
        budgetRepository.observeBudgets(),
        goalRepository.observeGoals(),
        recurringRepository.observeRules(),
        rateRepository.observeAll(),
        settingsRepository.observeInsights(),
    ) { budgets, goals, recurring, ratePoints, insightSettings ->
        Planning(budgets, goals, recurring, ratePoints, insightSettings)
    }

    val uiState: StateFlow<UiState> = combine(
        accountData,
        entryRepository.observeAllWithLines(),
        categoryRepository.observeCategories(),
        extras,
        planning,
    ) { (accounts, valuations), entries, categories, extra, plan ->
        computeCapital(
            accounts = accounts,
            entries = entries,
            categories = categories,
            valuations = valuations,
            base = extra.base ?: CurrencyCode.EUR,
            rates = extra.rates,
            today = LocalDate.now(),
            budgets = plan.budgets,
            goals = plan.goals,
            recurring = plan.recurring,
            ratePoints = plan.ratePoints,
            insightSettings = plan.settings,
            month = extra.month,
        ).let { result ->
            val resolved = categories.associate { category ->
                category.id to (extra.colors[category.id] ?: colorPreferences.defaultFor(category.id))
            }
            result.copy(
                topCategories = result.topCategories.map {
                    it.copy(color = resolved[it.category.id] ?: 0L)
                },
                incomeCategories = result.incomeCategories.map {
                    it.copy(color = resolved[it.category.id] ?: 0L)
                },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    /** The persisted block order and visibility (Phase 9.1, ADR-0043). */
    val layout: StateFlow<OverviewLayout> = overviewPreferences.layout

    fun setBlockVisible(block: OverviewBlock, visible: Boolean) =
        overviewPreferences.setVisible(block, visible)

    fun setBlockOrder(order: List<OverviewBlock>) =
        overviewPreferences.setOrder(order)

    fun moveBlockBy(block: OverviewBlock, delta: Int) =
        overviewPreferences.moveBy(block, delta)

    fun resetLayout() = overviewPreferences.reset()

    fun setMonth(value: YearMonth) {
        if (value > YearMonth.now()) return
        selectedMonth.value = value
    }

}internal fun computeCapital(
    accounts: List<Account>,
    entries: List<Entry>,
    categories: List<Category>,
    valuations: List<Valuation>,
    base: CurrencyCode,
    rates: Map<Pair<String, String>, String>,
    today: LocalDate,
    budgets: List<Budget> = emptyList(),
    goals: List<Goal> = emptyList(),
    recurring: List<RecurringRule> = emptyList(),
    ratePoints: List<Rate> = emptyList(),
    insightSettings: InsightSettings = InsightSettings(),
    month: YearMonth = YearMonth.from(today),
): OverviewViewModel.UiState {
    val monthStart = month.atDay(1)
    val monthEnd = minOf(month.atEndOfMonth(), today)

    fun convert(money: Money): Long = convertMinor(money.amountMinor, money.currency, base, rates)

    // Assets are value-bearing, so valuation accounts join investment accounts in
    // "works" (ADR-0025). Liabilities stay out of the three metrics.
    val works = accounts
        .filter { it.type == AccountType.INVESTMENT || it.type.isValuationBased }
        .sumOf { convert(it.balance) }
    val idle = accounts
        .filter { it.type == AccountType.CHECKING || it.type == AccountType.SAVINGS || it.type == AccountType.CASH }
        .sumOf { convert(it.balance) }
    val netWorth = accounts.sumOf { convert(it.balance) }

    // Analytics balance filtering (ADR-0060): flows, reports and budgets use only
    // non-archived accounts included in analytics. Capital metrics keep every account.
    val analyticsAccounts = accounts.filter { it.countsTowardAnalytics }
    val analyticsIds = accounts.analyticsAccountIds()
    val analyticsEntries = entries.filter { it.accountId in analyticsIds }
    val analyticsValuations = valuations.filter { it.accountId in analyticsIds }
    val analyticsRecurring = recurring.filter { it.accountId in analyticsIds }

    val monthEntries = analyticsEntries.filter { !it.date.isBefore(monthStart) && !it.date.isAfter(monthEnd) }
    val categoryById = categories.associateBy { it.id }
    // Refunds reduce the original expense instead of counting as income (Q-042).
    val refunds = refundsByOriginal(analyticsEntries)
    fun isUnnecessary(categoryId: String?): Boolean =
        categoryId != null && categoryById[categoryId]?.unnecessary == true

    // Lost = subscriptions (recurring) plus spending in unnecessary categories. A
    // recurring entry is counted once, not again for its category (ADR-0024).
    val lost = monthEntries
        .filter { it.type == EntryType.EXPENSE }
        .sumOf { entry ->
            val factor = refundFactor(entry, refunds)
            if (factor <= 0.0) {
                0L
            } else if (entry.sourceRuleId != null) {
                (abs(convert(entry.amount)) * factor).roundToLong()
            } else {
                val shares = if (entry.lines.isNotEmpty()) {
                    entry.lines.map { it.categoryId to it.amount }
                } else {
                    listOfNotNull(entry.categoryId?.let { it to entry.amount })
                }
                (shares.filter { (categoryId, _) -> isUnnecessary(categoryId) }
                    .sumOf { (_, amount) -> abs(convert(amount)) } * factor).roundToLong()
            }
        }
    val income = monthEntries.filter { it.type == EntryType.INCOME }.sumOf { convert(it.amount) }
    val expenses = monthEntries.filter { it.type == EntryType.EXPENSE }
        .sumOf { entry -> (abs(convert(entry.amount)) * refundFactor(entry, refunds)).roundToLong() }
    val savingsRate = if (income > 0) (income - expenses).toDouble() / income else null

    // The net-worth trend: entry-based balances plus the latest valuation of each
    // asset on or before each day. The hero chart offers three scopes.
    val entriesByAccount = entries.groupBy { it.accountId }
    val valuationsByAccount = valuations.groupBy { it.accountId }
    fun netWorthOn(day: LocalDate): Long = accounts.sumOf { account ->
        if (account.type.isValuationBased) {
            valuationsByAccount[account.id].orEmpty()
                .filter { !it.date.isAfter(day) }
                .maxByOrNull { it.date }
                ?.let { convert(it.amount) }
                ?: 0L
        } else {
            entriesByAccount[account.id].orEmpty()
                .filter { it.deletedAt == null && !it.date.isAfter(day) }
                .sumOf { convert(it.amount) }
        }
    }
    val dayStart = today.withDayOfMonth(1)
    val dayPoints = generateSequence(dayStart) { it.plusDays(1) }
        .takeWhile { !it.isAfter(today) }
        .map { NetWorthPoint(it, netWorthOn(it)) }
        .toList()
    val sixMonthsAgo = today.minusMonths(6)
    val weekDates = generateSequence(today) { it.minusWeeks(1) }
        .takeWhile { !it.isBefore(sixMonthsAgo) }
        .toList()
        .reversed()
    val weekPoints = weekDates.map { NetWorthPoint(it, netWorthOn(it)) }
    val monthPoints = (1..today.monthValue).map { monthNumber ->
        val month = YearMonth.of(today.year, monthNumber)
        val pointDate = minOf(month.atEndOfMonth(), today)
        NetWorthPoint(pointDate, netWorthOn(pointDate))
    }
    val netWorthTrends = mapOf(
        NetWorthRange.DAYS to dayPoints,
        NetWorthRange.WEEKS to weekPoints,
        NetWorthRange.MONTHS to monthPoints,
    )

    val categoryTotals = mutableMapOf<String, Long>()
    monthEntries.filter { it.type == EntryType.EXPENSE }.forEach { entry ->
        val factor = refundFactor(entry, refunds)
        if (factor <= 0.0) return@forEach
        val shares = if (entry.lines.isNotEmpty()) {
            entry.lines.map { it.categoryId to it.amount }
        } else {
            listOfNotNull(entry.categoryId?.let { it to entry.amount })
        }
        shares.forEach { (categoryId, amount) ->
            val category = categoryById[categoryId] ?: return@forEach
            val topId = category.parentId ?: category.id
            val share = (abs(convert(amount)) * factor).roundToLong()
            categoryTotals[topId] = (categoryTotals[topId] ?: 0L) + share
        }
    }
    val topCategories = categoryTotals
        .mapNotNull { (id, total) ->
            categoryById[id]?.let { OverviewViewModel.CategoryTotal(it, Money(total, base)) }
        }
        .sortedByDescending { it.amount.amountMinor }
        .take(5)

    val incomeTotals = mutableMapOf<String, Long>()
    monthEntries.filter { it.type == EntryType.INCOME }.forEach { entry ->
        val shares = if (entry.lines.isNotEmpty()) {
            entry.lines.map { it.categoryId to it.amount }
        } else {
            listOfNotNull(entry.categoryId?.let { it to entry.amount })
        }
        shares.forEach { (categoryId, amount) ->
            val category = categoryById[categoryId] ?: return@forEach
            val topId = category.parentId ?: category.id
            incomeTotals[topId] = (incomeTotals[topId] ?: 0L) + abs(convert(amount))
        }
    }
    val incomeCategories = incomeTotals
        .mapNotNull { (id, total) ->
            categoryById[id]?.let { OverviewViewModel.CategoryTotal(it, Money(total, base)) }
        }
        .sortedByDescending { it.amount.amountMinor }
        .take(5)

    // Roles and risk are a second axis; the three buckets are always present so
    // the blocks read as a fixed scale (ADR-0035).
    val roleTotals = CapitalRole.entries.map { role ->
        role to Money(
            accounts
                .filter { it.type.isValuationBased && (it.role ?: CapitalRole.NEUTRAL) == role }
                .sumOf { convert(it.balance) },
            base,
        )
    }
    val capitalAccounts = accounts.filter {
        it.type == AccountType.INVESTMENT ||
            it.type.isValuationBased ||
            it.type == AccountType.CHECKING ||
            it.type == AccountType.SAVINGS ||
            it.type == AccountType.CASH
    }
    val riskTotals = RiskTier.entries.map { tier ->
        tier to Money(capitalAccounts.filter { riskOf(it) == tier }.sumOf { convert(it.balance) }, base)
    }
    val riskCapital = riskTotals.sumOf { it.second.amountMinor }
    val riskyShare = if (riskCapital > 0) {
        riskTotals.filter { it.first != RiskTier.LOW }.sumOf { it.second.amountMinor }
            .toDouble() / riskCapital
    } else {
        null
    }

    // Optional planning blocks (Phase 9.1). They read the same ledger and never
    // invent money math; the budget statuses reuse the Budgets screen function.
    val investmentAccounts = accounts.filter { it.type == AccountType.INVESTMENT }
    val investments = Money(investmentAccounts.sumOf { convert(it.balance) }, base)
    val investmentPreviews = investmentAccounts
        .map {
            OverviewViewModel.InvestmentPreview(
                name = it.name,
                balance = Money(convert(it.balance), base),
            )
        }
        .sortedByDescending { it.balance.amountMinor }
        .take(3)
    val assetAccounts = accounts.filter { it.type.isValuationBased }
    val assetsTotal = Money(assetAccounts.sumOf { convert(it.balance) }, base)
    val liabilitiesTotal = Money(
        -accounts
            .filter { !it.type.isValuationBased && it.balance.amountMinor < 0L }
            .sumOf { convert(it.balance) },
        base,
    )
    val netAssets = Money(assetsTotal.amountMinor - liabilitiesTotal.amountMinor, base)
    val allBudgetStatuses = if (budgets.isEmpty()) {
        emptyList()
    } else {
        computeBudgetStatuses(budgets, analyticsEntries, categories, base, ratePoints, month)
    }
    val budgetSummaries = allBudgetStatuses
        .sortedByDescending { it.percent }
        .take(3)
        .map { status ->
            OverviewViewModel.BudgetSummary(
                name = categoryById[status.budget.categoryId]?.name.orEmpty(),
                limit = status.limit,
                spent = status.spent,
                percent = status.percent,
                over = status.overBudget,
            )
        }
    val budgetLimitTotal = Money(allBudgetStatuses.sumOf { it.limit.amountMinor }, base)
    val budgetSpentTotal = Money(allBudgetStatuses.sumOf { it.spent.amountMinor }, base)
    val goalSummaries = goals
        .map { goal ->
            val target = goal.targetAmount.amountMinor
            OverviewViewModel.GoalSummary(
                name = goal.name,
                current = Money(convert(goal.currentAmount), base),
                target = Money(convert(goal.targetAmount), base),
                percent = if (target > 0L) {
                    goal.currentAmount.amountMinor.toDouble() / target
                } else {
                    0.0
                },
                targetDate = goal.targetDate,
            )
        }
        .sortedByDescending { it.percent }
    val goalSaved = Money(goalSummaries.sumOf { it.current.amountMinor }, base)
    val goalTarget = Money(goalSummaries.sumOf { it.target.amountMinor }, base)
    val activeExpenses = recurring.filter { it.active && it.type == EntryType.EXPENSE }
    val subscriptionsMonthly = Money(
        activeExpenses.sumOf { rule ->
            convert(Money(monthlyAmount(rule), rule.amount.currency))
        },
        base,
    )
    val subscriptionPreviews = activeExpenses
        .sortedBy { it.nextDueDate }
        .take(3)
        .map { rule ->
            OverviewViewModel.SubscriptionPreview(
                name = rule.description,
                nextDue = rule.nextDueDate,
                amount = Money(convert(rule.amount), base),
            )
        }
    val feed = computeInsights(
        accounts = analyticsAccounts,
        entries = analyticsEntries,
        categories = categories,
        budgets = budgets,
        valuations = analyticsValuations,
        base = base,
        rates = rates,
        today = today,
        settings = insightSettings,
        goals = goals,
        recurring = analyticsRecurring,
    )
    val monthlyFlow = (5 downTo 0).map { monthsAgo ->
        val flowMonth = month.minusMonths(monthsAgo.toLong())
        val start = flowMonth.atDay(1)
        val end = flowMonth.atEndOfMonth()
        var inc = 0L
        var exp = 0L
        analyticsEntries.forEach { entry ->
            if (entry.deletedAt != null) return@forEach
            if (entry.date.isBefore(start) || entry.date.isAfter(end) || entry.date.isAfter(today)) {
                return@forEach
            }
            when (entry.type) {
                EntryType.INCOME -> inc += convert(entry.amount)
                EntryType.EXPENSE -> exp +=
                    (abs(convert(entry.amount)) * refundFactor(entry, refunds)).roundToLong()
                else -> Unit
            }
        }
        inc to exp
    }
    return OverviewViewModel.UiState(
        baseCurrency = base,
        netWorth = Money(netWorth, base),
        works = Money(works, base),
        idle = Money(idle, base),
        lost = Money(lost, base),
        monthIncome = Money(income, base),
        monthExpenses = Money(expenses, base),
        savingsRate = savingsRate,
        netWorthTrends = netWorthTrends,
        topCategories = topCategories,
        incomeCategories = incomeCategories,
        roleTotals = roleTotals,
        riskTotals = riskTotals,
        riskyShare = riskyShare,
        investments = investments,
        investmentCount = investmentAccounts.size,
        investmentPreviews = investmentPreviews,
        assetsTotal = assetsTotal,
        liabilitiesTotal = liabilitiesTotal,
        netAssets = netAssets,
        budgets = budgetSummaries,
        budgetCount = allBudgetStatuses.size,
        budgetLimitTotal = budgetLimitTotal,
        budgetSpentTotal = budgetSpentTotal,
        goals = goalSummaries.take(3),
        goalCount = goals.size,
        goalSaved = goalSaved,
        goalTarget = goalTarget,
        subscriptionsMonthly = subscriptionsMonthly,
        subscriptionCount = activeExpenses.size,
        nextSubscription = activeExpenses.minOfOrNull { it.nextDueDate },
        subscriptionPreviews = subscriptionPreviews,
        insightFeed = feed,
        cashFlowMonths = monthlyFlow,
    )
}

/** Cash is always low risk; invested ledger accounts default to medium (ADR-0035). */
private fun riskOf(account: Account): RiskTier = when {
    account.type.isValuationBased -> account.risk
    account.type == AccountType.INVESTMENT -> RiskTier.MEDIUM
    else -> RiskTier.LOW
}

@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel = hiltViewModel(),
    privacy: PrivacyViewModel = hiltViewModel(),
    onOpenSearch: () -> Unit = {},
    onOpenLayout: () -> Unit = {},
    onOpenRoute: (String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.month.collectAsStateWithLifecycle()
    val amountsHidden by privacy.hidden.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    var monthSwitcherOpen by remember { mutableStateOf(false) }
    var monthPickerOpen by remember { mutableStateOf(false) }
    var spendingAsDonut by rememberSaveable { mutableStateOf(false) }
    val locale = Locale.getDefault()
    val monthShort = remember(selectedMonth, locale) {
        selectedMonth.format(DateTimeFormatter.ofPattern("LLL yyyy", locale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    TalexScreen(
        title = stringResource(R.string.overview_title),
        actions = {
            TalexTopBarActionButton(
                icon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_search_history),
                onClick = onOpenSearch,
            )
            TalexActionsCapsule(
                actions = listOf(
                    TalexCapsuleAction(
                        icon = if (amountsHidden) Icons.Outlined.VisibilityOff
                        else Icons.Outlined.Visibility,
                        contentDescription = stringResource(
                            if (amountsHidden) R.string.overview_show_amounts
                            else R.string.overview_hide_amounts,
                        ),
                        onClick = privacy::toggle,
                    ),
                    TalexCapsuleAction(
                        icon = Icons.Outlined.CalendarMonth,
                        contentDescription = stringResource(R.string.overview_month_picker_title),
                        onClick = { monthSwitcherOpen = !monthSwitcherOpen },
                    ),
                    TalexCapsuleAction(
                        icon = Icons.Outlined.Home,
                        contentDescription = stringResource(R.string.overview_open_layout),
                        onClick = onOpenLayout,
                    ),
                ),
            )
        },
    ) { padding ->
        val visible = layout.visible
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
        AnimatedVisibility(
            visible = monthSwitcherOpen,
            enter = expandVertically(animationSpec = tween(180)) +
                fadeIn(animationSpec = tween(140)),
            exit = shrinkVertically(animationSpec = tween(140)) +
                fadeOut(animationSpec = tween(100)),
        ) {
            OverviewMonthStepper(
                month = selectedMonth,
                canGoNext = selectedMonth < YearMonth.now(),
                onPrevious = { viewModel.setMonth(selectedMonth.minusMonths(1)) },
                onNext = { viewModel.setMonth(selectedMonth.plusMonths(1)) },
                onMonthClick = { monthPickerOpen = true },
            )
        }
        if (visible.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.overview_layout_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = dockContentPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(visible, key = { it.key }) { block ->
                    OverviewBlockContent(
                        block = block,
                        state = state,
                        haptics = haptics,
                        selectedMonth = selectedMonth,
                        monthShort = monthShort,
                        spendingAsDonut = spendingAsDonut,
                        onSpendingModeChange = { spendingAsDonut = it },
                        onOpenRoute = onOpenRoute,
                    )
                }
            }
        }
        }
    }

    if (monthPickerOpen) {
        OverviewMonthPickerDialog(
            selected = selectedMonth,
            onSelect = viewModel::setMonth,
            onDismiss = { monthPickerOpen = false },
        )
    }
}

@Composable
private fun OverviewMonthStepper(
    month: YearMonth,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onMonthClick: () -> Unit,
) {
    val formatter = remember { DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault()) }
    val label = month.format(formatter)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
    val shape = RoundedCornerShape(16.dp)
    val background = MaterialTheme.colorScheme.surfaceContainer
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(shape)
                .background(background)
                .clickable(onClick = onPrevious),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.period_previous),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(shape)
                .background(background)
                .clickable(onClick = onMonthClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(shape)
                .background(background)
                .clickable(enabled = canGoNext, onClick = onNext),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.period_next),
            )
        }
    }
}

@Composable
private fun OverviewMonthPickerDialog(
    selected: YearMonth,
    onSelect: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = YearMonth.now()
    var year by remember(selected) { mutableStateOf(selected.year) }
    val locale = Locale.getDefault()
    TalexDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action))
            }
        },
        title = { Text(stringResource(R.string.overview_month_picker_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { year -= 1 }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.period_previous),
                        )
                    }
                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { year += 1 },
                        enabled = year < today.year,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.period_next),
                        )
                    }
                }
                Month.entries.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { month ->
                            val candidate = YearMonth.of(year, month)
                            val enabled = candidate <= today
                            val active = candidate == selected
                            Surface(
                                onClick = {
                                    onSelect(candidate)
                                    onDismiss()
                                },
                                enabled = enabled,
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = month.getDisplayName(
                                            java.time.format.TextStyle.SHORT,
                                            locale,
                                        ).replaceFirstChar {
                                            if (it.isLowerCase()) it.titlecase(locale) else it.toString()
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when {
                                            active -> MaterialTheme.colorScheme.primary
                                            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

/** One Overview block, kept independent so the order and visibility are pure UI. */
@Composable
private fun OverviewBlockContent(
    block: OverviewBlock,
    state: OverviewViewModel.UiState,
    haptics: TalexHaptics?,
    selectedMonth: YearMonth,
    monthShort: String,
    spendingAsDonut: Boolean,
    onSpendingModeChange: (Boolean) -> Unit,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (block) {
        OverviewBlock.NET_WORTH -> NetWorthHero(
            netWorth = state.netWorth,
            trends = state.netWorthTrends,
            haptics = haptics,
            onClick = { onOpenRoute(Routes.ACCOUNTS) },
            modifier = modifier,
        )

        OverviewBlock.CAPITAL -> CapitalTrio(
            state = state,
            onOpenRoute = onOpenRoute,
            modifier = modifier,
        )

        OverviewBlock.CAPITAL_PROFILE -> CapitalProfile(
            roles = state.roleTotals,
            risks = state.riskTotals,
            riskyShare = state.riskyShare,
            modifier = modifier,
        )

        OverviewBlock.CASH_FLOW -> MonthlyCashFlow(
            income = state.monthIncome,
            expenses = state.monthExpenses,
            months = state.cashFlowMonths,
            savingsRate = state.savingsRate,
            month = selectedMonth,
            monthShort = monthShort,
            onOpen = { onOpenRoute(Routes.TRANSACTIONS) },
            modifier = modifier,
        )

        OverviewBlock.CATEGORIES -> SpendingTile(
            categories = state.topCategories,
            incomeCategories = state.incomeCategories,
            monthExpenses = state.monthExpenses,
            monthIncome = state.monthIncome,
            monthShort = monthShort,
            showDonut = spendingAsDonut,
            onModeChange = { donut ->
                haptics?.perform(Feel.ToggleOn)
                onSpendingModeChange(donut)
            },
            onOpen = { onOpenRoute(Routes.REPORTS) },
            modifier = modifier,
        )

        OverviewBlock.INVESTMENTS -> InvestmentsTile(
            state = state,
            onOpen = { onOpenRoute(Routes.ACCOUNTS) },
            modifier = modifier,
        )

        OverviewBlock.BUDGETS -> BudgetsTile(
            state = state,
            monthShort = monthShort,
            onOpen = { onOpenRoute(Routes.BUDGETS) },
            modifier = modifier,
        )

        OverviewBlock.GOALS -> GoalsTile(
            state = state,
            onOpen = { onOpenRoute(Routes.GOALS) },
            modifier = modifier,
        )

        OverviewBlock.ASSETS -> AssetsTile(
            state = state,
            onOpen = { onOpenRoute(Routes.ASSETS) },
            modifier = modifier,
        )

        OverviewBlock.SUBSCRIPTIONS -> SubscriptionsTile(
            state = state,
            onOpen = { onOpenRoute(Routes.RECURRING) },
            modifier = modifier,
        )

        OverviewBlock.INSIGHTS -> InsightsTile(
            state = state,
            onOpen = { onOpenRoute(Routes.INSIGHTS) },
            modifier = modifier,
        )
    }
}

/** One Overview card: a 24 dp tonal container with a hairline rim and an optional door. */
@Composable
private fun OverviewTile(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: String? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptics = LocalTalexHaptics.current
    val clickModifier = if (onClick != null) {
        Modifier.tactilePressable(role = Role.Button) {
            haptics?.perform(Feel.Tap)
            onClick()
        }
    } else {
        Modifier
    }
    Surface(
        modifier = modifier.fillMaxWidth().then(clickModifier),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (trailing != null) {
                    Text(
                        text = trailing,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (onClick != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun OverviewEmptyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** A name/value row shared by the Investments and Subscriptions previews. */
@Composable
private fun OverviewCompactRow(
    title: String,
    trailing: String,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = trailing,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            modifier = Modifier.amountSemantics(),
        )
    }
}

/** A titled card with up to three progress rows, or a quiet empty hint. */
@Composable
private fun OverviewProgressRow(
    title: String,
    value: String,
    percent: Double,
    over: Boolean,
    caption: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (caption != null) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = if (over) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                modifier = Modifier.amountSemantics(),
            )
        }
        LinearProgressIndicator(
            progress = { percent.toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            drawStopIndicator = {},
            gapSize = 0.dp,
        )
    }
}

@Composable
private fun InvestmentsTile(
    state: OverviewViewModel.UiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverviewTile(
        title = stringResource(R.string.overview_block_investments),
        icon = overviewBlockIcon(OverviewBlock.INVESTMENTS),
        trailing = if (state.investmentCount > 0) {
            pluralStringResource(
                R.plurals.overview_investment_accounts,
                state.investmentCount,
                state.investmentCount,
            )
        } else {
            null
        },
        onClick = onOpen,
        modifier = modifier,
    ) {
        if (state.investmentCount == 0) {
            OverviewEmptyText(stringResource(R.string.overview_no_investments))
        } else {
            Text(
                text = formatMoney(state.investments),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                modifier = Modifier.amountSemantics(),
            )
            state.investmentPreviews.forEach { account ->
                OverviewCompactRow(
                    title = account.name,
                    trailing = formatMoney(account.balance),
                )
            }
        }
    }
}

@Composable
private fun BudgetsTile(
    state: OverviewViewModel.UiState,
    monthShort: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverviewTile(
        title = stringResource(R.string.overview_block_budgets),
        icon = overviewBlockIcon(OverviewBlock.BUDGETS),
        trailing = monthShort,
        onClick = onOpen,
        modifier = modifier,
    ) {
        if (state.budgets.isEmpty()) {
            OverviewEmptyText(stringResource(R.string.overview_no_budgets))
        } else {
            if (state.budgetCount > 1) {
                val totalRatio = if (state.budgetLimitTotal.amountMinor > 0L) {
                    state.budgetSpentTotal.amountMinor.toDouble() / state.budgetLimitTotal.amountMinor
                } else {
                    0.0
                }
                OverviewProgressRow(
                    title = stringResource(R.string.overview_total),
                    value = formatMoney(state.budgetSpentTotal) + " / " +
                        formatMoney(state.budgetLimitTotal),
                    percent = totalRatio,
                    over = state.budgetSpentTotal.amountMinor > state.budgetLimitTotal.amountMinor,
                )
            }
            state.budgets.forEach { budget ->
                OverviewProgressRow(
                    title = budget.name,
                    value = formatMoney(budget.spent) + " / " + formatMoney(budget.limit),
                    percent = budget.percent,
                    over = budget.over,
                )
            }
        }
    }
}

@Composable
private fun GoalsTile(
    state: OverviewViewModel.UiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverviewTile(
        title = stringResource(R.string.overview_block_goals),
        icon = overviewBlockIcon(OverviewBlock.GOALS),
        onClick = onOpen,
        modifier = modifier,
    ) {
        if (state.goals.isEmpty()) {
            OverviewEmptyText(stringResource(R.string.overview_no_goals))
        } else {
            if (state.goalCount > 1) {
                val savedRatio = if (state.goalTarget.amountMinor > 0L) {
                    state.goalSaved.amountMinor.toDouble() / state.goalTarget.amountMinor
                } else {
                    0.0
                }
                OverviewProgressRow(
                    title = stringResource(R.string.overview_saved),
                    value = formatMoney(state.goalSaved) + " / " + formatMoney(state.goalTarget),
                    percent = savedRatio,
                    over = false,
                )
            }
            state.goals.take(if (state.goalCount > 1) 2 else 3).forEach { goal ->
                OverviewProgressRow(
                    title = goal.name,
                    value = formatMoney(goal.current) + " / " + formatMoney(goal.target),
                    percent = goal.percent,
                    over = false,
                    caption = goal.targetDate?.let {
                        stringResource(R.string.overview_goal_due, formatInsightDate(it))
                    },
                )
            }
        }
    }
}

@Composable
private fun AssetsTile(
    state: OverviewViewModel.UiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverviewTile(
        title = stringResource(R.string.overview_block_assets),
        icon = overviewBlockIcon(OverviewBlock.ASSETS),
        onClick = onOpen,
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(
                title = stringResource(R.string.overview_assets),
                value = formatMoney(state.assetsTotal),
                hint = stringResource(R.string.overview_assets_hint),
                share = null,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                valueStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                title = stringResource(R.string.overview_liabilities),
                value = formatMoney(state.liabilitiesTotal),
                hint = stringResource(R.string.overview_liabilities_hint),
                share = null,
                containerColor = if (state.liabilitiesTotal.amountMinor > 0L) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                contentColor = if (state.liabilitiesTotal.amountMinor > 0L) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
                valueStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.overview_net_assets),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatMoney(state.netAssets),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.amountSemantics(),
            )
        }
    }
}

@Composable
private fun SubscriptionsTile(
    state: OverviewViewModel.UiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OverviewTile(
        title = stringResource(R.string.overview_block_subscriptions),
        icon = overviewBlockIcon(OverviewBlock.SUBSCRIPTIONS),
        trailing = if (state.subscriptionCount > 0) {
            pluralStringResource(
                R.plurals.overview_subscription_count,
                state.subscriptionCount,
                state.subscriptionCount,
            )
        } else {
            null
        },
        onClick = onOpen,
        modifier = modifier,
    ) {
        if (state.subscriptionCount == 0 || state.subscriptionPreviews.isEmpty()) {
            OverviewEmptyText(stringResource(R.string.overview_no_subscriptions))
        } else {
            Text(
                text = formatMoney(state.subscriptionsMonthly),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                modifier = Modifier.amountSemantics(),
            )
            state.subscriptionPreviews.forEach { subscription ->
                OverviewCompactRow(
                    title = subscription.name,
                    subtitle = formatInsightDate(subscription.nextDue),
                    trailing = formatMoney(subscription.amount),
                )
            }
        }
    }
}

@Composable
private fun InsightsTile(
    state: OverviewViewModel.UiState,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feed = state.insightFeed
    val alert = feed.alerts.firstOrNull()
    val advice = feed.advice.firstOrNull()
    val motivation = feed.motivation.firstOrNull()
    val prediction = feed.predictions.firstOrNull()
    val alertText = if (alert != null) insightAlertText(alert) else null
    val adviceText = if (advice != null) insightAdviceText(advice) else null
    val motivationText = if (motivation != null) insightMotivationText(motivation) else null
    val predictionText = if (prediction != null) insightPredictionText(prediction) else null

    OverviewTile(
        title = stringResource(R.string.overview_block_insights),
        icon = overviewBlockIcon(OverviewBlock.INSIGHTS),
        onClick = onOpen,
        modifier = modifier,
    ) {
        if (feed.isEmpty) {
            OverviewEmptyText(stringResource(R.string.overview_no_insights))
        } else {
            if (alertText != null) {
                InsightPreviewRow(
                    icon = Icons.Outlined.NotificationsActive,
                    container = MaterialTheme.colorScheme.errorContainer,
                    content = MaterialTheme.colorScheme.onErrorContainer,
                    text = alertText,
                )
            }
            if (adviceText != null && alertText != null) {
                InsightPreviewRow(
                    icon = Icons.Outlined.Lightbulb,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    text = adviceText,
                )
            } else if (adviceText != null) {
                InsightPreviewRow(
                    icon = Icons.Outlined.Lightbulb,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                    text = adviceText,
                )
            }
            if (alertText == null && adviceText == null) {
                if (motivationText != null) {
                    InsightPreviewRow(
                        icon = Icons.Outlined.EmojiEvents,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                        text = motivationText,
                    )
                } else if (predictionText != null) {
                    InsightPreviewRow(
                        icon = Icons.Outlined.TrendingUp,
                        container = MaterialTheme.colorScheme.tertiaryContainer,
                        content = MaterialTheme.colorScheme.onTertiaryContainer,
                        text = predictionText,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InsightCount(
                    label = stringResource(R.string.overview_insights_alerts),
                    count = feed.alerts.size,
                    modifier = Modifier.weight(1f),
                )
                InsightCount(
                    label = stringResource(R.string.overview_insights_advice),
                    count = feed.advice.size,
                    modifier = Modifier.weight(1f),
                )
                InsightCount(
                    label = stringResource(R.string.overview_insights_motivation),
                    count = feed.motivation.size,
                    modifier = Modifier.weight(1f),
                )
                InsightCount(
                    label = stringResource(R.string.overview_insights_forecasts),
                    count = feed.predictions.size,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun InsightPreviewRow(
    icon: ImageVector,
    container: Color,
    content: Color,
    text: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = content,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun InsightCount(label: String, count: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NetWorthHero(
    netWorth: Money,
    trends: Map<NetWorthRange, List<NetWorthPoint>>,
    haptics: TalexHaptics?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fallbackToday = remember { LocalDate.now() }
    var range by rememberSaveable { mutableStateOf(NetWorthRange.DAYS) }
    var rangeMenuOpen by remember { mutableStateOf(false) }
    val points = trends[range].orEmpty()
    var selected by remember(points) { mutableStateOf<Int?>(null) }
    val shownIndex = (selected ?: points.lastIndex).coerceIn(0, points.lastIndex.coerceAtLeast(0))
    val shownPoint = points.getOrNull(shownIndex)
    val shownValue = shownPoint?.amountMinor ?: netWorth.amountMinor
    val shownDate = shownPoint?.date ?: fallbackToday
    val previousValue = if (shownIndex > 0) points.getOrNull(shownIndex - 1)?.amountMinor else null
    val delta = previousValue?.let { shownValue - it }
    val deltaPercent = if (previousValue != null && previousValue != 0L && delta != null) {
        delta.toDouble() / abs(previousValue)
    } else {
        null
    }
    val changeText = when {
        deltaPercent != null -> String.format(Locale.getDefault(), "%+.1f%%", deltaPercent * 100)
        delta != null && previousValue != 0L -> {
            val signed = if (delta >= 0) "+" else ""
            signed + formatMoney(Money(delta, netWorth.currency))
        }
        delta == null -> "–"
        else -> "0.0%"
    }
    val deltaColor = when {
        deltaPercent == null && (delta == null || delta == 0L) -> {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
        (deltaPercent ?: delta?.toDouble()?.div(1.0) ?: 0.0) > 0.0 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.error
    }
    val hidden = LocalAmountsHidden.current
    val chartHidden = stringResource(R.string.cd_chart_hidden)
    val previousLabel = stringResource(
        when (range) {
            NetWorthRange.DAYS -> R.string.overview_from_previous_day
            NetWorthRange.WEEKS -> R.string.overview_from_previous_week
            NetWorthRange.MONTHS -> R.string.overview_from_previous_month
        },
    )

    val clickModifier = Modifier.tactilePressable(role = Role.Button) {
        haptics?.perform(Feel.Tap)
        onClick()
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(clickModifier)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = overviewBlockIcon(OverviewBlock.NET_WORTH),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.net_worth),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp).size(18.dp),
            )
            Spacer(Modifier.weight(1f))
            Box {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            haptics?.perform(Feel.Tap)
                            rangeMenuOpen = true
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = netWorthRangeLabel(range),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
                TalexMenu(
                    expanded = rangeMenuOpen,
                    onDismissRequest = { rangeMenuOpen = false },
                ) {
                    NetWorthRange.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(netWorthRangeLabel(option)) },
                            trailingIcon = if (option == range) {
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
                                haptics?.perform(Feel.Tap)
                                range = option
                                rangeMenuOpen = false
                            },
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.overview_balance_date,
                    formatBalanceDate(shownDate),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = previousLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatMoney(Money(shownValue, netWorth.currency)),
                style = MaterialTheme.typography.displaySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).amountSemantics(),
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 22.sp,
                    maxFontSize = 36.sp,
                    stepSize = 1.sp,
                ),
            )
            Text(
                text = changeText,
                style = MaterialTheme.typography.titleLarge,
                color = deltaColor,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (points.isNotEmpty()) {
            NetWorthChart(
                points = points,
                selected = selected,
                range = range,
                currency = netWorth.currency,
                contentDescription = if (hidden) {
                    chartHidden
                } else {
                    stringResource(
                        R.string.cd_chart_net_worth,
                        formatMoney(Money(shownValue, netWorth.currency)),
                    )
                },
                onPress = { haptics?.perform(Feel.Press) },
                onSelect = { index ->
                    if (index != selected) {
                        haptics?.perform(Feel.Tick)
                        selected = index
                    }
                },
                onRelease = { selected = null },
                modifier = Modifier.fillMaxWidth().height(190.dp).padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun netWorthRangeLabel(range: NetWorthRange): String = stringResource(
    when (range) {
        NetWorthRange.DAYS -> R.string.overview_range_days
        NetWorthRange.WEEKS -> R.string.overview_range_weeks
        NetWorthRange.MONTHS -> R.string.overview_range_months
    },
)

private fun formatBalanceDate(date: LocalDate): String =
    date.format(
        DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.getDefault()),
    )

/** A compact axis label such as "3K €" or "1.2M €". */
private fun compactMoney(minor: Long, currency: CurrencyCode): String {
    val major = BigDecimal(minor).movePointLeft(currency.fractionDigits)
    val absMajor = major.abs()
    val divisor: BigDecimal
    val suffix: String
    when {
        absMajor >= BigDecimal(1_000_000) -> {
            divisor = BigDecimal(1_000_000)
            suffix = "M"
        }
        absMajor >= BigDecimal(1_000) -> {
            divisor = BigDecimal(1_000)
            suffix = "K"
        }
        else -> {
            divisor = BigDecimal.ONE
            suffix = ""
        }
    }
    val scaled = if (suffix.isEmpty()) {
        absMajor.setScale(0, RoundingMode.HALF_UP)
    } else {
        absMajor.divide(divisor, 1, RoundingMode.HALF_UP).stripTrailingZeros()
    }
    val sign = if (major.signum() < 0) "-" else ""
    return sign + scaled.toPlainString() + suffix + "\u00A0" + currency.symbol
}

@Composable
private fun NetWorthChart(
    points: List<NetWorthPoint>,
    selected: Int?,
    range: NetWorthRange,
    currency: CurrencyCode,
    contentDescription: String?,
    onPress: () -> Unit,
    onSelect: (Int) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val values = points.map { it.amountMinor }
    val min = values.minOrNull() ?: 0L
    val max = values.maxOrNull() ?: 0L
    val rawRange = max - min
    val pad = if (rawRange > 0L) maxOf(rawRange / 8, 1L) else maxOf(abs(max) / 20, 1L)
    val chartMin = min - pad
    val chartMax = max + pad
    val midValue = chartMin + (chartMax - chartMin) / 2
    val hidden = LocalAmountsHidden.current
    fun axisLabel(value: Long): String =
        if (hidden) HIDDEN_AMOUNT else compactMoney(value, currency)
    val yLabels = listOf(axisLabel(chartMax), axisLabel(midValue), axisLabel(chartMin))
    val xFormatter = remember(range) {
        DateTimeFormatter.ofPattern(
            if (range == NetWorthRange.MONTHS) "LLL" else "d MMM",
            Locale.getDefault(),
        )
    }
    val xLabelIndices = remember(points.size) {
        if (points.size <= 5) {
            points.indices.toList()
        } else {
            listOf(0, points.size / 4, points.size / 2, points.size * 3 / 4, points.lastIndex)
                .distinct()
        }
    }
    val xLabels = xLabelIndices.map { index ->
        points[index].date.format(xFormatter).removeSuffix(".")
    }
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = lineColor.copy(alpha = 0.22f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column(
                modifier = Modifier.width(52.dp).fillMaxHeight().padding(vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                yLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics {
                        if (contentDescription != null) this.contentDescription = contentDescription
                    }
                    .pointerInput(points) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            onPress()
                            onSelect(indexAt(down.position.x, size.width, points.size))
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    onRelease()
                                    break
                                }
                                onSelect(indexAt(change.position.x, size.width, points.size))
                                change.consume()
                            }
                        }
                    },
            ) {
                if (points.isEmpty()) return@Canvas
                val topPad = 5.dp.toPx()
                val bottomPad = 5.dp.toPx()
                val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val span = (chartMax - chartMin).coerceAtLeast(1L)
                fun x(index: Int): Float =
                    if (points.size == 1) size.width - 6.dp.toPx()
                    else size.width * index / (points.size - 1).toFloat()
                fun y(value: Long): Float =
                    topPad + (1f - (value - chartMin).toFloat() / span.toFloat()) * usableHeight
                val gridDash = PathEffect.dashPathEffect(
                    floatArrayOf(6.dp.toPx(), 6.dp.toPx()),
                    0f,
                )
                for (line in 0..2) {
                    val gy = topPad + usableHeight * line / 2f
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = gridDash,
                    )
                }
                if (points.size == 1) {
                    val point = Offset(x(0), y(points[0].amountMinor))
                    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = point)
                    return@Canvas
                }
                val plotted = points.mapIndexed { index, point ->
                    Offset(x(index), y(point.amountMinor))
                }
                val line = Path().apply {
                    moveTo(plotted.first().x, plotted.first().y)
                    for (i in 1 until plotted.size) {
                        val previous = plotted[i - 1]
                        val current = plotted[i]
                        val midX = (previous.x + current.x) / 2f
                        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
                    }
                }
                val fill = Path().apply {
                    moveTo(plotted.first().x, size.height)
                    lineTo(plotted.first().x, plotted.first().y)
                    for (i in 1 until plotted.size) {
                        val previous = plotted[i - 1]
                        val current = plotted[i]
                        val midX = (previous.x + current.x) / 2f
                        cubicTo(midX, previous.y, midX, current.y, current.x, current.y)
                    }
                    lineTo(plotted.last().x, size.height)
                    close()
                }
                drawPath(fill, brush = Brush.verticalGradient(listOf(fillColor, Color.Transparent)))
                drawPath(
                    path = line,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                val markerIndex = (selected ?: points.lastIndex).coerceIn(0, points.lastIndex)
                val marker = plotted[markerIndex]
                drawLine(
                    color = lineColor.copy(alpha = 0.5f),
                    start = marker,
                    end = Offset(marker.x, size.height),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 4.dp.toPx()),
                        0f,
                    ),
                )
                drawCircle(color = lineColor, radius = 5.dp.toPx(), center = marker)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 60.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            xLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun indexAt(x: Float, width: Int, count: Int): Int {
    if (width <= 0 || count <= 1) return 0
    return ((x / width) * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

@Composable
private fun SavingsRatePill(rate: Double) {
    Text(
        text = stringResource(R.string.savings_rate) + " " + formatPercent(rate),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun CapitalTrio(
    state: OverviewViewModel.UiState,
    onOpenRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = (state.works.amountMinor + state.idle.amountMinor + state.lost.amountMinor)
        .coerceAtLeast(1L)
    val worksShare = state.works.amountMinor.coerceAtLeast(0L).toFloat() / total.toFloat()
    val idleShare = state.idle.amountMinor.coerceAtLeast(0L).toFloat() / total.toFloat()
    val lostShare = state.lost.amountMinor.coerceAtLeast(0L).toFloat() / total.toFloat()
    val lostAccent = state.lost.amountMinor > 0L

    OverviewTile(
        title = stringResource(R.string.overview_block_capital),
        icon = overviewBlockIcon(OverviewBlock.CAPITAL),
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(
                title = stringResource(R.string.capital_works),
                value = formatMoney(state.works),
                share = worksShare,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                valueStyle = MaterialTheme.typography.titleLarge,
                onClick = { onOpenRoute(Routes.ASSETS) },
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                title = stringResource(R.string.capital_lost),
                value = formatMoney(state.lost),
                share = lostShare,
                containerColor = if (lostAccent) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (lostAccent) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                valueStyle = MaterialTheme.typography.titleLarge,
                onClick = { onOpenRoute(Routes.RECURRING) },
                modifier = Modifier.weight(1f),
            )
        }
        MetricTile(
            title = stringResource(R.string.capital_idle),
            value = formatMoney(state.idle),
            share = idleShare,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = { onOpenRoute(Routes.ACCOUNTS) },
        )
    }
}

private data class ProfileSegment(
    val label: String,
    val amount: Long,
    val money: Money,
    val color: Color,
)

@Composable
private fun CapitalProfile(
    roles: List<Pair<CapitalRole, Money>>,
    risks: List<Pair<RiskTier, Money>>,
    riskyShare: Double?,
    modifier: Modifier = Modifier,
) {
    val roleSegments = roles.map { (role, money) ->
        ProfileSegment(capitalRoleLabel(role), money.amountMinor, money, roleColor(role))
    }
    val riskSegments = risks.map { (risk, money) ->
        ProfileSegment(riskTierLabel(risk), money.amountMinor, money, riskColor(risk))
    }
    OverviewTile(
        title = stringResource(R.string.overview_block_profile),
        icon = overviewBlockIcon(OverviewBlock.CAPITAL_PROFILE),
        modifier = modifier,
    ) {
        ProfileCard(
            title = stringResource(R.string.capital_by_role),
            segments = roleSegments,
            shape = segmentShape(0, 2),
        )
        ProfileCard(
            title = stringResource(R.string.capital_by_risk),
            segments = riskSegments,
            shape = segmentShape(1, 2),
            marker = 0.8f,
            badge = riskyShare?.let { stringResource(R.string.risky_share, formatPercent(it)) },
        )
    }
}

@Composable
private fun roleColor(role: CapitalRole): Color = when (role) {
    CapitalRole.INCOME -> MaterialTheme.colorScheme.primary
    CapitalRole.NEUTRAL -> MaterialTheme.colorScheme.secondary
    CapitalRole.DRAIN -> MaterialTheme.colorScheme.error
}

@Composable
private fun riskColor(risk: RiskTier): Color = when (risk) {
    RiskTier.LOW -> MaterialTheme.colorScheme.primary
    RiskTier.MEDIUM -> MaterialTheme.colorScheme.tertiary
    RiskTier.HIGH -> MaterialTheme.colorScheme.error
}

@Composable
private fun ProfileCard(
    title: String,
    segments: List<ProfileSegment>,
    shape: androidx.compose.ui.graphics.Shape,
    marker: Float? = null,
    badge: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (badge != null) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        StackedBar(segments = segments, marker = marker)
        segments.forEach { segment ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = segment.label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatMoney(segment.money),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.amountSemantics(),
                )
            }
        }
    }
}

@Composable
private fun StackedBar(segments: List<ProfileSegment>, marker: Float?) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val markerColor = MaterialTheme.colorScheme.onSurface
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(CircleShape),
    ) {
        drawRect(color = trackColor)
        val total = segments.sumOf { it.amount.coerceAtLeast(0L) }.coerceAtLeast(1L)
        var start = 0f
        segments.forEach { segment ->
            val width = size.width * (segment.amount.coerceAtLeast(0L).toFloat() / total.toFloat())
            if (width > 0f) {
                drawRect(
                    color = segment.color,
                    topLeft = Offset(start, 0f),
                    size = androidx.compose.ui.geometry.Size(width, size.height),
                )
            }
            start += width
        }
        if (marker != null) {
            val x = size.width * marker
            drawLine(
                color = markerColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 2.dp.toPx(),
            )
        }
    }
}

@Composable
private fun MonthlyCashFlow(
    income: Money,
    expenses: Money,
    months: List<Pair<Long, Long>>,
    savingsRate: Double?,
    month: YearMonth,
    monthShort: String,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previous = months.getOrNull(months.size - 2)
    val incomeDelta = deltaPercent(income.amountMinor, previous?.first)
    val expenseDelta = deltaPercent(expenses.amountMinor, previous?.second)
    val incomeHint = incomeDelta?.let {
        stringResource(R.string.overview_delta_vs_last_month, signedPercent(it))
    } ?: monthShort
    val expenseHint = expenseDelta?.let {
        stringResource(R.string.overview_delta_vs_last_month, signedPercent(it))
    } ?: monthShort
    OverviewTile(
        title = stringResource(R.string.overview_block_cash_flow),
        icon = overviewBlockIcon(OverviewBlock.CASH_FLOW),
        trailing = monthShort,
        onClick = onOpen,
        modifier = modifier,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile(
                title = stringResource(R.string.month_income),
                value = formatMoney(income),
                hint = incomeHint,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                valueStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                title = stringResource(R.string.month_expenses),
                value = formatMoney(expenses),
                hint = expenseHint,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                valueStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
        }
        if (savingsRate != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SavingsRatePill(savingsRate)
            }
        }
        if (months.any { it.first > 0L || it.second > 0L }) {
            CashFlowBars(months, month)
        }
    }
}

private fun deltaPercent(current: Long, previous: Long?): Double? {
    if (previous == null || previous <= 0L) return null
    return (current - previous).toDouble() / previous
}

private fun signedPercent(value: Double): String =
    String.format(Locale.getDefault(), "%+.0f%%", value * 100)

/** Six paired bars: income above the baseline, expenses beside it. */
@Composable
private fun CashFlowBars(months: List<Pair<Long, Long>>, month: YearMonth) {
    val max = months.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1L) ?: 1L
    val formatter = remember { DateTimeFormatter.ofPattern("LLL", Locale.getDefault()) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        months.forEachIndexed { index, (inc, exp) ->
            val barMonth = month.minusMonths((months.size - 1 - index).toLong())
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.height(40.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((36f * inc / max).coerceAtLeast(2f).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height((36f * exp / max).coerceAtLeast(2f).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.error),
                    )
                }
                Text(
                    text = barMonth.format(formatter).removeSuffix("."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Spending tile: ranked categories and the donut share one card and one toggle. */
@Composable
private fun SpendingTile(
    categories: List<OverviewViewModel.CategoryTotal>,
    incomeCategories: List<OverviewViewModel.CategoryTotal>,
    monthExpenses: Money,
    monthIncome: Money,
    monthShort: String,
    showDonut: Boolean,
    onModeChange: (Boolean) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var donutIncome by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalTalexHaptics.current
    OverviewTile(
        title = stringResource(R.string.overview_block_categories),
        icon = overviewBlockIcon(OverviewBlock.CATEGORIES),
        trailing = monthShort,
        onClick = onOpen,
        modifier = modifier,
    ) {
        TalexSegmentedPicker(
            options = listOf(false, true),
            selected = showDonut,
            label = { donut ->
                stringResource(
                    if (donut) R.string.overview_spending_donut else R.string.overview_spending_list,
                )
            },
            onSelect = onModeChange,
        )
        if (showDonut) {
            TalexSegmentedPicker(
                options = listOf(false, true),
                selected = donutIncome,
                label = { income ->
                    stringResource(
                        if (income) R.string.reports_income else R.string.reports_expenses,
                    )
                },
                onSelect = { income ->
                    haptics?.perform(Feel.ToggleOn)
                    donutIncome = income
                },
            )
            SpendingDonutContent(
                categories = if (donutIncome) incomeCategories else categories,
                total = if (donutIncome) monthIncome else monthExpenses,
                monthShort = monthShort,
                emptyText = stringResource(
                    if (donutIncome) R.string.overview_income_empty else R.string.top_categories_empty,
                ),
            )
        } else {
            SpendingList(
                categories = categories,
                monthExpenses = monthExpenses,
            )
        }
    }
}

@Composable
private fun SpendingList(
    categories: List<OverviewViewModel.CategoryTotal>,
    monthExpenses: Money,
) {
    if (categories.isEmpty()) {
        OverviewEmptyText(stringResource(R.string.top_categories_empty))
    } else {
        val totalMinor = monthExpenses.amountMinor.takeIf { it > 0L }
            ?: categories.sumOf { it.amount.amountMinor.coerceAtLeast(0L) }.coerceAtLeast(1L)
        TalexSegmentedGroup {
            categories.forEachIndexed { index, total ->
                val share = total.amount.amountMinor.coerceAtLeast(0L).toFloat() / totalMinor.toFloat()
                CategoryRow(
                    total = total,
                    share = share,
                    index = index,
                    count = categories.size,
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    total: OverviewViewModel.CategoryTotal,
    share: Float,
    index: Int,
    count: Int,
) {
    val barColor = if (total.color != 0L) {
        Color(total.color)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val icon = talexIconVector(total.category.icon)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(barColor.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = categoryDisplayName(total.category),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatMoney(total.amount),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp).amountSemantics(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { share.coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                Text(
                    text = formatSharePercent(share.toDouble()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

private data class DonutSlice(
    val name: String,
    val amountMinor: Long,
    val color: Color,
)

/** A donut of the selected month's expenses or income with a compact legend. */
@Composable
private fun SpendingDonutContent(
    categories: List<OverviewViewModel.CategoryTotal>,
    total: Money,
    monthShort: String,
    emptyText: String,
) {
    val fallback = remember { SeedColor.entries.map { Color(it.argb) } }
    val totalMinor = total.amountMinor.coerceAtLeast(0L)
    val other = stringResource(R.string.overview_donut_other)
    // The category's own colour, the same one the list and analytics use.
    val slices = categories.mapIndexed { index, item ->
        DonutSlice(
            name = item.category.name,
            amountMinor = item.amount.amountMinor.coerceAtLeast(0L),
            color = if (item.color != 0L) Color(item.color) else fallback[index % fallback.size],
        )
    }.filter { it.amountMinor > 0L }.toMutableList()
    val shown = slices.sumOf { it.amountMinor }
    val rest = totalMinor - shown
    if (rest > 0L) slices += DonutSlice(other, rest, MaterialTheme.colorScheme.outline)
    if (totalMinor <= 0L || slices.isEmpty()) {
        OverviewEmptyText(emptyText)
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.weight(1.15f).aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val stroke = 20.dp.toPx()
                    val inset = stroke / 2 + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    var start = -90f
                    val gap = if (slices.size > 1) 1.5f else 0f
                    slices.forEach { slice ->
                        val share = slice.amountMinor.toFloat() / totalMinor.toFloat()
                        val sweep = (share * 360f - gap).coerceAtLeast(0.5f)
                        drawArc(
                            color = slice.color,
                            startAngle = start + gap / 2f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke),
                        )
                        start += share * 360f
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = monthShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Text(
                        text = formatMoney(total),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.amountSemantics(),
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 10.sp,
                            maxFontSize = 20.sp,
                            stepSize = 1.sp,
                        ),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(0.85f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                slices.take(5).forEach { slice ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(slice.color),
                        )
                        Text(
                            text = slice.name,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 6.dp),
                        )
                        Text(
                            text = formatSharePercent(slice.amountMinor.toDouble() / totalMinor),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun formatSharePercent(share: Double): String =
    if (share > 0.0 && share < 0.1) {
        String.format(Locale.getDefault(), "%.1f%%", share * 100)
    } else {
        formatPercent(share)
    }

private fun formatPercent(value: Double): String =
    String.format(Locale.getDefault(), "%.0f%%", value * 100)

internal fun overviewBlockLabel(block: OverviewBlock): Int = when (block) {
    OverviewBlock.NET_WORTH -> R.string.overview_block_net_worth
    OverviewBlock.CAPITAL -> R.string.overview_block_capital
    OverviewBlock.CAPITAL_PROFILE -> R.string.overview_block_profile
    OverviewBlock.CASH_FLOW -> R.string.overview_block_cash_flow
    OverviewBlock.CATEGORIES -> R.string.overview_block_categories
    OverviewBlock.INVESTMENTS -> R.string.overview_block_investments
    OverviewBlock.BUDGETS -> R.string.overview_block_budgets
    OverviewBlock.GOALS -> R.string.overview_block_goals
    OverviewBlock.ASSETS -> R.string.overview_block_assets
    OverviewBlock.SUBSCRIPTIONS -> R.string.overview_block_subscriptions
    OverviewBlock.INSIGHTS -> R.string.overview_block_insights
}
