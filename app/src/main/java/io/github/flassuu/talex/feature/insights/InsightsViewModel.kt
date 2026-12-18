package io.github.flassuu.talex.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.domain.insights.InsightSettings
import io.github.flassuu.talex.domain.insights.Insights
import io.github.flassuu.talex.domain.insights.computeInsights
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Budget
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.Goal
import io.github.flassuu.talex.domain.model.GoalContribution
import io.github.flassuu.talex.domain.model.RecurringRule
import io.github.flassuu.talex.domain.model.Valuation
import io.github.flassuu.talex.domain.model.analyticsAccountIds
import io.github.flassuu.talex.domain.model.countsTowardAnalytics
import io.github.flassuu.talex.domain.repository.AccountRepository
import io.github.flassuu.talex.domain.repository.BudgetRepository
import io.github.flassuu.talex.domain.repository.CategoryRepository
import io.github.flassuu.talex.domain.repository.EntryRepository
import io.github.flassuu.talex.domain.repository.GoalRepository
import io.github.flassuu.talex.domain.repository.RateRepository
import io.github.flassuu.talex.domain.repository.RecurringRepository
import io.github.flassuu.talex.domain.repository.SettingsRepository
import io.github.flassuu.talex.domain.repository.ValuationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/**
 * Builds the full insight feed from the ledger, budgets, goals and recurring
 * rules. Everything is computed on read in the domain layer (ADR-0036, 8.10).
 */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    accountRepository: AccountRepository,
    valuationRepository: ValuationRepository,
    entryRepository: EntryRepository,
    categoryRepository: CategoryRepository,
    budgetRepository: BudgetRepository,
    goalRepository: GoalRepository,
    recurringRepository: RecurringRepository,
    settingsRepository: SettingsRepository,
    rateRepository: RateRepository,
) : ViewModel() {

    data class UiState(
        val insights: Insights = Insights(),
        val loading: Boolean = false,
    )

    private data class AccountsValuations(
        val accounts: List<Account>,
        val valuations: List<Valuation>,
    )

    private data class Ledger(
        val entries: List<Entry>,
        val categories: List<Category>,
        val budgets: List<Budget>,
    )

    private data class Plans(
        val goals: List<Goal>,
        val contributions: List<GoalContribution>,
        val recurring: List<RecurringRule>,
    )

    private data class Extras(
        val base: CurrencyCode,
        val rates: Map<Pair<String, String>, String>,
        val settings: InsightSettings,
    )

    private val accountsValuations = combine(
        accountRepository.observeAccounts(),
        valuationRepository.observeAll(),
    ) { accounts, valuations -> AccountsValuations(accounts, valuations) }

    private val ledger = combine(
        entryRepository.observeAllWithLines(),
        categoryRepository.observeCategories(),
        budgetRepository.observeBudgets(),
    ) { entries, categories, budgets -> Ledger(entries, categories, budgets) }

    private val plans = combine(
        goalRepository.observeGoals(),
        goalRepository.observeAllContributions(),
        recurringRepository.observeRules(),
    ) { goals, contributions, recurring -> Plans(goals, contributions, recurring) }

    private val extras = combine(
        settingsRepository.observeBaseCurrency(),
        rateRepository.observeLatest(),
        settingsRepository.observeInsights(),
    ) { base, rates, settings -> Extras(base ?: CurrencyCode.EUR, rates, settings) }

    val uiState: StateFlow<UiState> = combine(
        accountsValuations,
        ledger,
        plans,
        extras,
    ) { accountData, ledgerData, plansData, extra ->
        val goals = plansData.goals.map { goal ->
            goal.copy(contributions = plansData.contributions.filter { it.goalId == goal.id })
        }
        val includedIds = accountData.accounts.analyticsAccountIds()
        val insights = computeInsights(
            accounts = accountData.accounts.filter { it.countsTowardAnalytics },
            entries = ledgerData.entries.filter { it.accountId in includedIds },
            categories = ledgerData.categories,
            budgets = ledgerData.budgets,
            valuations = accountData.valuations.filter { it.accountId in includedIds },
            base = extra.base,
            rates = extra.rates,
            today = LocalDate.now(),
            settings = extra.settings,
            goals = goals,
            recurring = plansData.recurring.filter { it.accountId in includedIds },
        )
        UiState(insights = insights)
    }.flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            UiState(loading = true),
        )
}
