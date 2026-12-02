package io.github.flassuu.talex.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.github.flassuu.talex.R
import io.github.flassuu.talex.data.session.LockState
import io.github.flassuu.talex.domain.usecase.RecurringGeneration
import io.github.flassuu.talex.feature.accounts.AccountDetailScreen
import io.github.flassuu.talex.feature.accounts.AccountsScreen
import io.github.flassuu.talex.feature.analytics.AnalyticsScreen
import io.github.flassuu.talex.feature.app.AppViewModel
import io.github.flassuu.talex.feature.assets.AssetsScreen
import io.github.flassuu.talex.feature.budgets.BudgetsScreen
import io.github.flassuu.talex.feature.categories.CategoriesScreen
import io.github.flassuu.talex.feature.entries.EntryEditScreen
import io.github.flassuu.talex.feature.entries.TransactionsScreen
import io.github.flassuu.talex.feature.goals.GoalDetailScreen
import io.github.flassuu.talex.feature.goals.GoalsScreen
import io.github.flassuu.talex.feature.overview.OverviewScreen
import io.github.flassuu.talex.feature.rates.RatesScreen
import io.github.flassuu.talex.feature.recurring.RecurringScreen
import io.github.flassuu.talex.feature.reports.CategoryReportsScreen
import io.github.flassuu.talex.feature.settings.AboutScreen
import io.github.flassuu.talex.feature.settings.AppearanceSettingsScreen
import io.github.flassuu.talex.feature.settings.BackupSettingsScreen
import io.github.flassuu.talex.feature.settings.ChangeBaseCurrencyScreen
import io.github.flassuu.talex.feature.settings.CurrencySettingsScreen
import io.github.flassuu.talex.feature.settings.InsightsSettingsScreen
import io.github.flassuu.talex.feature.settings.LanguageSettingsScreen
import io.github.flassuu.talex.feature.settings.NavigationSettingsScreen
import io.github.flassuu.talex.feature.settings.PrivacyViewModel
import io.github.flassuu.talex.feature.settings.SecuritySettingsScreen
import io.github.flassuu.talex.feature.settings.SettingsScreen
import io.github.flassuu.talex.feature.setup.SetupScreen
import io.github.flassuu.talex.feature.tags.TagsScreen
import io.github.flassuu.talex.feature.transfers.TransferEditScreen
import io.github.flassuu.talex.feature.unlock.UnlockScreen
import io.github.flassuu.talex.ui.component.CalculatorController
import io.github.flassuu.talex.ui.component.CalculatorOverlay
import io.github.flassuu.talex.ui.component.LocalAmountsHidden
import io.github.flassuu.talex.ui.component.LocalCalculatorController
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics

@Composable
fun TalexApp(viewModel: AppViewModel = hiltViewModel()) {
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val summary by viewModel.recurringSummary.collectAsStateWithLifecycle()
    val slots by viewModel.navigationSlots.collectAsStateWithLifecycle()
    val haptics = LocalTalexHaptics.current
    var wasLocked by remember { mutableStateOf(false) }

    LaunchedEffect(lockState) {
        if (lockState == LockState.LOCKED) wasLocked = true
        if (lockState == LockState.UNLOCKED && wasLocked) {
            haptics?.perform(Feel.Confirm)
            wasLocked = false
        }
    }

    when (lockState) {
        LockState.NOT_INITIALIZED -> SetupScreen()
        LockState.LOCKED -> UnlockScreen()
        LockState.UNLOCKED -> {
            val privacy: PrivacyViewModel = hiltViewModel()
            val amountsHidden by privacy.hidden.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalAmountsHidden provides amountsHidden) {
                MainShell(slots = slots)
                summary?.let {
                    RecurringSummaryDialog(
                        summary = it,
                        onDismiss = viewModel::clearRecurringSummary,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecurringSummaryDialog(summary: RecurringGeneration, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recurring_summary_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (summary.created.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.recurring_summary_created),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    summary.created.forEach { entry ->
                        Text(
                            text = entry.date.toString() + " · " + entry.description + " · " +
                                formatMoney(entry.amount),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (summary.skipped.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.recurring_summary_skipped),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    summary.skipped.forEach { rule ->
                        Text(text = rule.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.ok_action))
            }
        },
    )
}

@Composable
private fun MainShell(slots: List<String>) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val hazeState = remember { HazeState() }
    val dockScroll = rememberDockScrollState()
    val calculator = remember { CalculatorController() }

    CompositionLocalProvider(LocalCalculatorController provides calculator) {
        Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .nestedScroll(dockScroll.connection),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.OVERVIEW,
            ) {
                composable(Routes.OVERVIEW) {
                    OverviewScreen(
                        onOpenSearch = { navController.navigate(Routes.TRANSACTIONS) },
                    )
                }
                composable(Routes.TRANSACTIONS) {
                    TransactionsScreen(
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
                        },
                        onOpenTransfer = { transferId ->
                            navController.navigate(Routes.transferEdit(transferId))
                        },
                    )
                }
                composable(
                    route = Routes.ENTRY_NEW,
                    arguments = listOf(navArgument("type") { type = NavType.StringType }),
                ) {
                    EntryEditScreen(onDone = { navController.popBackStack() })
                }
                composable(
                    route = Routes.ENTRY_EDIT,
                    arguments = listOf(navArgument("entryId") { type = NavType.StringType }),
                ) {
                    EntryEditScreen(onDone = { navController.popBackStack() })
                }
                composable(Routes.TRANSFER_NEW) {
                    TransferEditScreen(onDone = { navController.popBackStack() })
                }
                composable(
                    route = Routes.TRANSFER_EDIT,
                    arguments = listOf(navArgument("transferId") { type = NavType.StringType }),
                ) {
                    TransferEditScreen(onDone = { navController.popBackStack() })
                }
                composable(
                    route = Routes.TRANSACTIONS_FILTERED,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                ) {
                    TransactionsScreen(
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
                        },
                        onOpenTransfer = { transferId ->
                            navController.navigate(Routes.transferEdit(transferId))
                        },
                    )
                }
                composable(Routes.CATEGORIES) {
                    CategoriesScreen(
                        onViewTransactions = { categoryId ->
                            navController.navigate(Routes.transactionsFiltered(categoryId))
                        },
                    )
                }
                composable(Routes.RECURRING) { RecurringScreen() }
                composable(Routes.ACCOUNTS) {
                    AccountsScreen(
                        onOpenAccount = { accountId ->
                            navController.navigate(Routes.accountDetail(accountId))
                        },
                    )
                }
                composable(
                    route = Routes.ACCOUNT_DETAIL,
                    arguments = listOf(navArgument("accountId") { type = NavType.StringType }),
                ) {
                    AccountDetailScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.BUDGETS) { BudgetsScreen() }
                composable(Routes.GOALS) {
                    GoalsScreen(
                        onOpenGoal = { goalId ->
                            navController.navigate(Routes.goalDetail(goalId))
                        },
                    )
                }
                composable(
                    route = Routes.GOAL_DETAIL,
                    arguments = listOf(navArgument("goalId") { type = NavType.StringType }),
                ) {
                    GoalDetailScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.ASSETS) {
                    AssetsScreen(
                        onOpenAccount = { accountId ->
                            navController.navigate(Routes.accountDetail(accountId))
                        },
                    )
                }
                composable(Routes.ANALYTICS) { AnalyticsScreen() }
                composable(Routes.REPORTS) { CategoryReportsScreen() }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                        onOpenNavigation = { navController.navigate(Routes.NAVIGATION) },
                        onOpenCurrency = { navController.navigate(Routes.CURRENCY) },
                        onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                        onOpenTags = { navController.navigate(Routes.TAGS) },
                        onOpenSecurity = { navController.navigate(Routes.SECURITY) },
                        onOpenInsights = { navController.navigate(Routes.INSIGHTS) },
                        onOpenBackup = { navController.navigate(Routes.BACKUP) },
                        onOpenLanguage = { navController.navigate(Routes.LANGUAGE) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    )
                }
                composable(Routes.APPEARANCE) {
                    AppearanceSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.NAVIGATION) {
                    NavigationSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.CURRENCY) {
                    CurrencySettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenRates = { navController.navigate(Routes.RATES) },
                        onOpenChangeBase = { navController.navigate(Routes.CHANGE_BASE_CURRENCY) },
                    )
                }
                composable(Routes.SECURITY) {
                    SecuritySettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.INSIGHTS) {
                    InsightsSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.BACKUP) {
                    BackupSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.LANGUAGE) {
                    LanguageSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.RATES) { RatesScreen() }
                composable(Routes.CHANGE_BASE_CURRENCY) {
                    ChangeBaseCurrencyScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.TAGS) { TagsScreen() }
            }
        }
        TalexFloatingDock(
            currentRoute = currentRoute,
            slots = slots,
            hazeState = hazeState,
            dockScroll = dockScroll,
            onNavigate = { route ->
                // Read the live destination: a lambda captured by the dock's
                // pointerInput would otherwise keep the first route forever.
                if (route != navController.currentDestination?.route) {
                    navController.navigateTopLevel(route)
                }
            },
            onQuickAdd = {
                if (currentRoute == Routes.ENTRY_NEW || currentRoute == Routes.ENTRY_EDIT) {
                    calculator.requestQuickOpen()
                } else {
                    navController.navigate(Routes.entryNew("EXPENSE"))
                }
            },
            calculatorOpen = calculator.visible,
            modifier = Modifier.fillMaxSize(),
        )
        CalculatorOverlay(
            controller = calculator,
            hazeState = hazeState,
        )
        }
    }
}

private fun NavHostController.navigateTopLevel(route: String) {
    // Do not save or restore tab state: a pushed entry form must never reappear
    // when the user switches tabs. The stack is kept flat at [start, target].
    navigate(route) {
        launchSingleTop = true
        popUpTo(graph.findStartDestination().id) { inclusive = false }
    }
}
