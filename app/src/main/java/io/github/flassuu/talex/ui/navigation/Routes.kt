package io.github.flassuu.talex.ui.navigation

import android.net.Uri
import io.github.flassuu.talex.core.navigation.RouteKeys

object Routes {
    const val OVERVIEW = RouteKeys.OVERVIEW
    const val OVERVIEW_LAYOUT = "overview_layout"
    const val TRANSACTIONS = RouteKeys.TRANSACTIONS
    const val TRANSACTIONS_SEARCH = "transactions_search?instant={instant}"
    const val TRANSACTIONS_FILTERED = "transactions_filtered/{categoryId}"
    const val TRANSACTIONS_BY_LABEL = "transactions_label?label={label}"
    const val ACCOUNTS = RouteKeys.ACCOUNTS
    const val ACCOUNT_DETAIL = "accounts/{accountId}"
    const val ENTRY_NEW = "entry_new/{type}"
    const val ENTRY_EDIT = "entry_edit/{entryId}"
    const val CATEGORIES = RouteKeys.CATEGORIES
    const val RECURRING = RouteKeys.RECURRING
    const val BUDGETS = RouteKeys.BUDGETS
    const val GOALS = RouteKeys.GOALS
    const val GOAL_DETAIL = "goals/{goalId}"
    const val ASSETS = RouteKeys.ASSETS
    const val ANALYTICS = RouteKeys.ANALYTICS
    const val INSIGHTS = RouteKeys.INSIGHTS
    const val SETTINGS = RouteKeys.SETTINGS
    const val APPEARANCE = "appearance"
    const val LAYOUTS = "layouts"
    const val CALCULATOR = "calculator_layout"
    const val NAVIGATION = "navigation"
    const val FAN = "quick_add_fan"
    const val CURRENCY = "currency"
    const val SECURITY = "security"
    const val INSIGHTS_SETTINGS = "insights_settings"
    const val BACKUP = "backup"
    const val LANGUAGE = "language"
    const val ABOUT = "about"
    const val RATES = "rates"
    const val CHANGE_BASE_CURRENCY = "change_base_currency"
    const val LABELS = RouteKeys.LABELS
    const val REPORTS = RouteKeys.REPORTS

    fun accountDetail(accountId: String): String = "accounts/$accountId"

    fun transactionsFiltered(categoryId: String): String = "transactions_filtered/$categoryId"

    fun transactionsSearch(instant: Boolean = false): String = "transactions_search?instant=$instant"

    fun transactionsByLabel(label: String): String = "transactions_label?label=${Uri.encode(label)}"

    fun entryNew(type: String): String = "entry_new/$type"

    fun entryEdit(entryId: String): String = "entry_edit/$entryId"

    fun goalDetail(goalId: String): String = "goals/$goalId"
}
