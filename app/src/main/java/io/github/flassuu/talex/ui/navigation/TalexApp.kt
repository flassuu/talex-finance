package io.github.flassuu.talex.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import io.github.flassuu.talex.core.navigation.QuickAddType
import io.github.flassuu.talex.core.undo.UndoBus
import io.github.flassuu.talex.ui.component.TalexDialog
import io.github.flassuu.talex.data.session.LockState
import io.github.flassuu.talex.data.preferences.CalculatorSettings
import io.github.flassuu.talex.data.preferences.SortPreferences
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
import io.github.flassuu.talex.feature.insights.InsightsScreen
import io.github.flassuu.talex.feature.overview.OverviewLayoutScreen
import io.github.flassuu.talex.feature.overview.OverviewScreen
import io.github.flassuu.talex.feature.rates.RatesScreen
import io.github.flassuu.talex.feature.recurring.RecurringScreen
import io.github.flassuu.talex.feature.reports.CategoryReportsScreen
import io.github.flassuu.talex.feature.settings.AboutScreen
import io.github.flassuu.talex.feature.settings.AppearanceSettingsScreen
import io.github.flassuu.talex.feature.settings.BackupSettingsScreen
import io.github.flassuu.talex.feature.settings.CalculatorSettingsScreen
import io.github.flassuu.talex.feature.settings.ChangeBaseCurrencyScreen
import io.github.flassuu.talex.feature.settings.CurrencySettingsScreen
import io.github.flassuu.talex.feature.settings.FanSettingsScreen
import io.github.flassuu.talex.feature.settings.InsightsSettingsScreen
import io.github.flassuu.talex.feature.settings.LanguageSettingsScreen
import io.github.flassuu.talex.feature.settings.LayoutsSettingsScreen
import io.github.flassuu.talex.feature.settings.NavigationSettingsScreen
import io.github.flassuu.talex.feature.settings.PrivacyViewModel
import io.github.flassuu.talex.feature.settings.SecuritySettingsScreen
import io.github.flassuu.talex.feature.settings.SettingsScreen
import io.github.flassuu.talex.feature.setup.SetupScreen
import io.github.flassuu.talex.feature.labels.LabelsScreen
import io.github.flassuu.talex.feature.unlock.UnlockScreen
import io.github.flassuu.talex.ui.component.CalculatorController
import io.github.flassuu.talex.ui.component.CalculatorOverlay
import io.github.flassuu.talex.ui.component.DialogLayer
import io.github.flassuu.talex.ui.component.EntryExitController
import io.github.flassuu.talex.ui.component.EntrySaveController
import io.github.flassuu.talex.ui.component.LocalAmountsHidden
import io.github.flassuu.talex.ui.component.LocalCalculatorController
import io.github.flassuu.talex.ui.component.LocalSortPreferences
import io.github.flassuu.talex.ui.component.LocalEntryExitController
import io.github.flassuu.talex.ui.component.LocalEntrySaveController
import io.github.flassuu.talex.ui.component.SegmentedListItem
import io.github.flassuu.talex.ui.component.TalexSegmentedGroup
import io.github.flassuu.talex.ui.component.TalexSnackbarHost
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.component.showTalexSnackbar
import io.github.flassuu.talex.ui.haptics.Feel
import io.github.flassuu.talex.ui.haptics.LocalTalexHaptics
import io.github.flassuu.talex.ui.motion.TalexMotion
import io.github.flassuu.talex.ui.motion.rememberReducedMotion
import io.github.flassuu.talex.ui.theme.LocalFrostedBlurEnabled
import kotlinx.coroutines.flow.collectLatest

@Composable
fun TalexApp(viewModel: AppViewModel = hiltViewModel()) {
    val lockState by viewModel.lockState.collectAsStateWithLifecycle()
    val autoUnlocking by viewModel.autoUnlocking.collectAsStateWithLifecycle()
    val summary by viewModel.recurringSummary.collectAsStateWithLifecycle()
    val setup by viewModel.navigationSetup.collectAsStateWithLifecycle()
    val fanSectors by viewModel.fanSectors.collectAsStateWithLifecycle()
    val calculatorSettings by viewModel.calculatorSettings.collectAsStateWithLifecycle()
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
        LockState.LOCKED -> if (autoUnlocking) {
            // Demo and skip-passphrase profiles open straight into the app; the
            // brief load screen avoids flashing the passphrase prompt.
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            UnlockScreen()
        }
        LockState.UNLOCKED -> {
            val privacy: PrivacyViewModel = hiltViewModel()
            val amountsHidden by privacy.hidden.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalAmountsHidden provides amountsHidden) {
                MainShell(
                    dock = setup.dock,
                    fab = setup.fab,
                    fanSectors = fanSectors,
                    sortPreferences = viewModel.sortPreferences,
                    calculatorSettings = calculatorSettings,
                    undoBus = viewModel.undoBus,
                )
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
    TalexDialog(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(
    dock: List<String>,
    fab: List<String>,
    fanSectors: List<QuickAddType>,
    sortPreferences: SortPreferences,
    calculatorSettings: CalculatorSettings,
    undoBus: UndoBus,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    // The dock highlights the section the user is in, including its child
    // screens: opening the account editor from Accounts keeps Accounts active.
    var activeSection by remember { mutableStateOf(Routes.OVERVIEW) }
    LaunchedEffect(currentRoute) {
        when {
            currentRoute == Routes.TRANSACTIONS_FILTERED ||
                currentRoute == Routes.TRANSACTIONS_BY_LABEL ||
                currentRoute == Routes.TRANSACTIONS_SEARCH -> activeSection = Routes.TRANSACTIONS
            currentRoute != null && isTopLevelRoute(currentRoute) -> activeSection = currentRoute
        }
    }

    val hazeState = remember { HazeState() }
    val dockScroll = rememberDockScrollState()
    val calculator = remember { CalculatorController() }
    val entrySave = remember { EntrySaveController() }
    val entryExit = remember { EntryExitController() }
    // Screen transitions honour the system "Remove animations" setting (7.4).
    val reducedMotion = rememberReducedMotion()

    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val undoLabel = stringResource(R.string.undo_action)
    val dialogCount by DialogLayer.count.collectAsStateWithLifecycle()

    // Deleted items are restored from the shell so the message survives the
    // screen that started the deletion closing (an entry form, for example).
    LaunchedEffect(undoBus) {
        undoBus.events.collectLatest { event ->
            val result = snackbarHostState.showTalexSnackbar(
                message = resources.getString(event.messageRes),
                actionLabel = undoLabel,
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.undo()
            }
        }
    }

    // A route change (tab, FAB item or a gesture) brings the dock back if a
    // scroll had hidden it, and closes a calculator left open on the previous
    // screen so it never reappears over a freshly opened form.
    LaunchedEffect(currentRoute) {
        dockScroll.show()
        calculator.finishClose()
    }

    CompositionLocalProvider(
        LocalCalculatorController provides calculator,
        LocalEntrySaveController provides entrySave,
        LocalEntryExitController provides entryExit,
        LocalDockScrollState provides dockScroll,
        LocalSortPreferences provides sortPreferences,
    ) {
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
                enterTransition = {
                    when {
                        initialState.destination.route == Routes.OVERVIEW &&
                            targetState.destination.route == Routes.TRANSACTIONS_SEARCH -> EnterTransition.None
                        reducedMotion -> fadeIn(tween(durationMillis = 140))
                        isTopLevelRoute(initialState.destination.route) &&
                            isTopLevelRoute(targetState.destination.route) -> fadeThroughEnter()
                        else -> sharedAxisEnter()
                    }
                },
                exitTransition = {
                    when {
                        initialState.destination.route == Routes.OVERVIEW &&
                            targetState.destination.route == Routes.TRANSACTIONS_SEARCH -> ExitTransition.None
                        reducedMotion -> fadeOut(tween(durationMillis = 120))
                        else -> fadeOut(tween(durationMillis = 120, easing = StandardAccelerate))
                    }
                },
                popEnterTransition = {
                    when {
                        reducedMotion -> fadeIn(tween(durationMillis = 140))
                        isTopLevelRoute(initialState.destination.route) &&
                            isTopLevelRoute(targetState.destination.route) -> fadeThroughEnter()
                        else -> sharedAxisPopEnter()
                    }
                },
                popExitTransition = {
                    if (reducedMotion) {
                        fadeOut(tween(durationMillis = 120))
                    } else {
                        fadeOut(tween(durationMillis = 160, easing = StandardAccelerate)) +
                            slideOutHorizontally(
                                animationSpec = tween(
                                    durationMillis = 160,
                                    easing = StandardAccelerate,
                                ),
                            ) { width -> width / 5 }
                    }
                },
            ) {
                composable(Routes.OVERVIEW) {
                    OverviewScreen(
                        onOpenSearch = { navController.navigate(Routes.transactionsSearch(instant = true)) },
                        onOpenLayout = { navController.navigate(Routes.OVERVIEW_LAYOUT) },
                        onOpenRoute = { route ->
                            if (route != navController.currentDestination?.route) {
                                navController.navigateTopLevel(route)
                            }
                        },
                    )
                }
                composable(Routes.OVERVIEW_LAYOUT) {
                    OverviewLayoutScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.TRANSACTIONS) {
                    TransactionsScreen(
                        startSearch = false,
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
                        },
                    )
                }
                composable(
                    route = Routes.TRANSACTIONS_SEARCH,
                    arguments = listOf(
                        navArgument("instant") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                    ),
                ) { backStackEntry ->
                    val instant = backStackEntry.arguments?.getBoolean("instant") ?: false
                    TransactionsScreen(
                        startSearch = true,
                        startSearchInstant = instant,
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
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
                composable(
                    route = Routes.TRANSACTIONS_FILTERED,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                ) {
                    TransactionsScreen(
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
                        },
                    )
                }
                composable(
                    route = Routes.TRANSACTIONS_BY_LABEL,
                    arguments = listOf(
                        navArgument("label") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) {
                    TransactionsScreen(
                        startFilterBarOpen = true,
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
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
                    AccountDetailScreen(
                        onBack = { navController.popBackStack() },
                        onOpenEntry = { entryId ->
                            navController.navigate(Routes.entryEdit(entryId))
                        },
                    )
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
                composable(Routes.INSIGHTS) { InsightsScreen() }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                        onOpenLayouts = { navController.navigate(Routes.LAYOUTS) },
                        onOpenCurrency = { navController.navigate(Routes.CURRENCY) },
                        onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                        onOpenLabels = { navController.navigate(Routes.LABELS) },
                        onOpenSecurity = { navController.navigate(Routes.SECURITY) },
                        onOpenInsights = { navController.navigate(Routes.INSIGHTS_SETTINGS) },
                        onOpenBackup = { navController.navigate(Routes.BACKUP) },
                        onOpenLanguage = { navController.navigate(Routes.LANGUAGE) },
                        onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    )
                }
                composable(Routes.APPEARANCE) {
                    AppearanceSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.LAYOUTS) {
                    LayoutsSettingsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenOverviewLayout = { navController.navigate(Routes.OVERVIEW_LAYOUT) },
                        onOpenNavigation = { navController.navigate(Routes.NAVIGATION) },
                        onOpenFan = { navController.navigate(Routes.FAN) },
                        onOpenCalculator = { navController.navigate(Routes.CALCULATOR) },
                    )
                }
                composable(Routes.CALCULATOR) {
                    CalculatorSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.NAVIGATION) {
                    NavigationSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.FAN) {
                    FanSettingsScreen(onBack = { navController.popBackStack() })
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
                composable(Routes.INSIGHTS_SETTINGS) {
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
                composable(Routes.LABELS) {
                    LabelsScreen(
                        onOpenTransactions = { label ->
                            navController.navigate(Routes.transactionsByLabel(label))
                        },
                    )
                }
            }
        }
        TalexFloatingDock(
            currentRoute = currentRoute,
            selectedRoute = activeSection,
            slots = dock,
            fabRoutes = fab,
            hazeState = hazeState,
            dockScroll = dockScroll,
            onNavigate = { route ->
                // Read the live destination: a lambda captured by the dock's
                // pointerInput would otherwise keep the first route forever.
                if (route != navController.currentDestination?.route) {
                    entryExit.runOrPrompt { navController.navigateTopLevel(route) }
                }
            },
            onQuickAdd = {
                if (entrySave.ready) {
                    entrySave.save()
                } else if (currentRoute == Routes.ENTRY_NEW || currentRoute == Routes.ENTRY_EDIT) {
                    calculator.requestQuickOpen()
                } else {
                    navController.navigate(Routes.entryNew("EXPENSE"))
                }
            },
            fanSectors = fanSectors,
            onFanSelect = { type ->
                val route = when (type) {
                    QuickAddType.TRANSFER -> Routes.entryNew("TRANSFER")
                    else -> Routes.entryNew(type.key)
                }
                if (route != navController.currentDestination?.route) {
                    entryExit.runOrPrompt { navController.navigate(route) }
                }
            },
            calculatorOpen = calculator.visible,
            saveReady = entrySave.ready,
            modifier = Modifier.fillMaxSize(),
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            // Every host uses the same adaptive bottom padding, so this one lines
            // up with the per-screen snackbars above the dock.
            TalexSnackbarHost(snackbarHostState)
        }
        CalculatorHost(
            controller = calculator,
            hazeState = hazeState,
            settings = calculatorSettings,
            dialogOpen = dialogCount > 0,
        )
        }
    }
}

/**
 * The one calculator surface for every entry point (entry form, dialogs and
 * inline amount fields). It renders above the shell normally, or in its own
 * transparent window while an amount dialog is open.
 */
@Composable
private fun CalculatorHost(
    controller: CalculatorController,
    hazeState: HazeState,
    settings: CalculatorSettings,
    dialogOpen: Boolean,
) {
    if (controller.request == null) return
    if (dialogOpen) {
        // The amount dialogs stay open. A dialog window sits above the
        // activity, so the calculator uses its own transparent window above it,
        // with no dim. The panel keeps the same opaque container the in-window
        // overlay falls back to; Haze cannot sample across windows.
        Dialog(
            onDismissRequest = { controller.close() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnClickOutside = false,
                dismissOnBackPress = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            CompositionLocalProvider(LocalFrostedBlurEnabled provides false) {
                CalculatorWindow()
                CalculatorOverlay(
                    controller = controller,
                    hazeState = hazeState,
                    settings = settings,
                )
            }
        }
    } else {
        // Ordinary screens: in-window overlay that samples the haze source, so
        // it gets the same frosted blur as the dock.
        CalculatorOverlay(
            controller = controller,
            hazeState = hazeState,
            settings = settings,
        )
    }
}

/**
 * Prepares the calculator's own window: no dim behind it, a transparent
 * background and no window enter animation, so only the panel's own reveal
 * animates and the surface never flickers on open.
 */
@Composable
private fun CalculatorWindow() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.let { w ->
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0f)
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val params = w.attributes
            params.windowAnimations = 0
            w.attributes = params
        }
        onDispose { }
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

/*
 * Screen-level motion (product/ux.md 7.4, M3 transitions): a top-level switch
 * is a clean fade-through with no shared elements; a hierarchy push is the
 * platform forward/backward pattern — a short fade while the screens slide.
 * Duration-based easing is used here on purpose: full-screen transitions are
 * not receptive to bouncy springs, and overshoot reads as jank.
 */

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val StandardAccelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)
private val StandardDecelerate = CubicBezierEasing(0f, 0f, 0f, 1f)

/** The destinations that live in the dock or the FAB menu. */
private val TopLevelRoutes = setOf(
    Routes.OVERVIEW,
    Routes.TRANSACTIONS,
    Routes.ACCOUNTS,
    Routes.BUDGETS,
    Routes.GOALS,
    Routes.ASSETS,
    Routes.ANALYTICS,
    Routes.RECURRING,
    Routes.INSIGHTS,
    Routes.CATEGORIES,
    Routes.REPORTS,
    Routes.LABELS,
    Routes.SETTINGS,
)

private fun isTopLevelRoute(route: String?): Boolean = route in TopLevelRoutes

/** Top-level: the old screen fades out first, then the new one settles in. */
private fun fadeThroughEnter(): EnterTransition =
    fadeIn(
        animationSpec = tween(
            durationMillis = 150,
            delayMillis = 40,
            easing = StandardDecelerate,
        ),
    )

/** Hierarchy push: a short fade while sliding a fifth of the width. */
private fun sharedAxisEnter(): EnterTransition =
    fadeIn(tween(durationMillis = 220, easing = EmphasizedDecelerate)) +
        slideInHorizontally(
            animationSpec = tween(durationMillis = 220, easing = EmphasizedDecelerate),
        ) { width -> width / 8 }

/** Hierarchy pop: the revealed parent settles back from the left. */
private fun sharedAxisPopEnter(): EnterTransition =
    fadeIn(tween(durationMillis = 220, easing = EmphasizedDecelerate)) +
        slideInHorizontally(
            animationSpec = tween(durationMillis = 220, easing = EmphasizedDecelerate),
        ) { width -> -width / 8 }
