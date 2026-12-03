package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.flassuu.talex.core.navigation.RouteKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** The three navigation zones (8.2). */
enum class NavZone {
    DOCK,
    FAB,
    HIDDEN,
}

/**
 * One ordered destination setup. The dock holds exactly three routes, the FAB
 * menu holds the overflow entries and Hidden routes keep their screen but leave
 * the chrome. Settings can never be hidden.
 */
data class NavigationSetup(
    val dock: List<String> = NavigationPreferences.DEFAULT,
    val fab: List<String> = NavigationPreferences.DEFAULT_FAB,
    val hidden: List<String> = emptyList(),
)

/**
 * The configurable navigation model (ADR-0034, amended in 8.2). The choice lives
 * in plaintext SharedPreferences so the shell is available before unlock; it
 * holds no financial data.
 */
@Singleton
class NavigationPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _setup = MutableStateFlow(load())
    val setup: StateFlow<NavigationSetup> = _setup.asStateFlow()

    /** The dock zone, kept as a separate flow for the dock composable. */
    val slots: StateFlow<List<String>>
        get() = _slots
    private val _slots = MutableStateFlow(_setup.value.dock)

    fun setSetup(dock: List<String>, fab: List<String>, hidden: List<String>) {
        persist(sanitize(dock, fab, hidden))
    }

    /** Moves [route] by [delta] positions inside [zone] (drag reordering). */
    fun moveInZone(zone: NavZone, route: String, delta: Int) {
        val current = _setup.value
        when (zone) {
            NavZone.DOCK -> {
                val list = current.dock.toMutableList()
                val index = list.indexOf(route)
                val target = index + delta
                if (index >= 0 && target in list.indices) {
                    list[index] = list[target]
                    list[target] = route
                    persist(sanitize(list, current.fab, current.hidden))
                }
            }

            NavZone.FAB -> {
                val list = current.fab.toMutableList()
                val index = list.indexOf(route)
                val target = index + delta
                if (index >= 0 && target in list.indices) {
                    list[index] = list[target]
                    list[target] = route
                    persist(sanitize(current.dock, list, current.hidden))
                }
            }

            NavZone.HIDDEN -> {
                val list = current.hidden.toMutableList()
                val index = list.indexOf(route)
                val target = index + delta
                if (index >= 0 && target in list.indices) {
                    list[index] = list[target]
                    list[target] = route
                    persist(sanitize(current.dock, current.fab, list))
                }
            }
        }
    }

    /** Moves [route] to the end of [target]; the dock swaps out its last entry. */
    fun moveToZone(route: String, target: NavZone) {
        if (route !in ALLOWED) return
        if (route == RouteKeys.SETTINGS && target == NavZone.HIDDEN) return
        val current = _setup.value
        val dock = current.dock.toMutableList()
        val fab = current.fab.toMutableList()
        val hidden = current.hidden.toMutableList()
        dock.remove(route)
        fab.remove(route)
        hidden.remove(route)
        when (target) {
            NavZone.DOCK -> {
                if (dock.size >= SLOT_COUNT) {
                    val displaced = dock.removeAt(dock.lastIndex)
                    fab.add(0, displaced)
                }
                dock.add(route)
            }

            NavZone.FAB -> fab.add(route)
            NavZone.HIDDEN -> hidden.add(route)
        }
        persist(sanitize(dock, fab, hidden))
    }

    private fun load(): NavigationSetup {
        val legacySlots = prefs.getString(KEY_LEGACY_SLOTS, null)?.split(",") ?: emptyList()
        val dock = prefs.getString(KEY_DOCK, null)?.split(",") ?: legacySlots
        val fab = prefs.getString(KEY_FAB, null)?.split(",") ?: emptyList()
        val hidden = prefs.getString(KEY_HIDDEN, null)?.split(",") ?: emptyList()
        return sanitize(dock, fab, hidden)
    }

    private fun persist(setup: NavigationSetup) {
        val sanitized = sanitize(setup.dock, setup.fab, setup.hidden)
        prefs.edit()
            .putString(KEY_DOCK, sanitized.dock.joinToString(","))
            .putString(KEY_FAB, sanitized.fab.joinToString(","))
            .putString(KEY_HIDDEN, sanitized.hidden.joinToString(","))
            .apply()
        _setup.value = sanitized
        _slots.value = sanitized.dock
    }

    companion object {
        private const val PREFS = "talex.navigation"
        private const val KEY_DOCK = "dock"
        private const val KEY_FAB = "fab"
        private const val KEY_HIDDEN = "hidden"
        private const val KEY_LEGACY_SLOTS = "slots"
        const val SLOT_COUNT = 3

        val DEFAULT: List<String> = listOf(
            RouteKeys.OVERVIEW,
            RouteKeys.TRANSACTIONS,
            RouteKeys.ACCOUNTS,
        )

        /** Every destination that can live in one of the three zones. */
        val ALLOWED: List<String> = listOf(
            RouteKeys.OVERVIEW,
            RouteKeys.TRANSACTIONS,
            RouteKeys.ACCOUNTS,
            RouteKeys.BUDGETS,
            RouteKeys.GOALS,
            RouteKeys.ASSETS,
            RouteKeys.ANALYTICS,
            RouteKeys.RECURRING,
            RouteKeys.INSIGHTS,
            RouteKeys.CATEGORIES,
            RouteKeys.SETTINGS,
        )

        val DEFAULT_FAB: List<String> = ALLOWED.filter { it !in DEFAULT }

        /**
         * Keeps the dock at exactly three distinct allowed routes, removes
         * duplicates across zones, fills every missing route into the FAB menu
         * and keeps Settings out of Hidden.
         */
        fun sanitize(
            dock: List<String>,
            fab: List<String>,
            hidden: List<String>,
        ): NavigationSetup {
            val seen = mutableSetOf<String>()
            val requestedHidden = hidden.toSet()
            // The dock must always hold exactly three routes. Build it from the
            // requested entries, then the defaults, then the FAB order, then any
            // remaining destination. Hidden routes are never pulled back into the
            // dock, so hiding a default route sticks.
            val resolvedDock = mutableListOf<String>()
            dock.forEach { route ->
                if (route in ALLOWED && route !in seen && resolvedDock.size < SLOT_COUNT) {
                    resolvedDock.add(route)
                    seen.add(route)
                }
            }
            DEFAULT.forEach { route ->
                if (resolvedDock.size < SLOT_COUNT && route !in seen && route !in requestedHidden) {
                    resolvedDock.add(route)
                    seen.add(route)
                }
            }
            fab.forEach { route ->
                if (resolvedDock.size < SLOT_COUNT && route in ALLOWED &&
                    route !in seen && route !in requestedHidden
                ) {
                    resolvedDock.add(route)
                    seen.add(route)
                }
            }
            ALLOWED.forEach { route ->
                if (resolvedDock.size < SLOT_COUNT && route !in seen && route !in requestedHidden) {
                    resolvedDock.add(route)
                    seen.add(route)
                }
            }
            // If every non-hidden route is somehow exhausted, fill from Hidden as
            // a last resort so the dock still has three slots.
            ALLOWED.forEach { route ->
                if (resolvedDock.size < SLOT_COUNT && route !in seen) {
                    resolvedDock.add(route)
                    seen.add(route)
                }
            }

            val resolvedFab = mutableListOf<String>()
            fab.forEach { route ->
                if (route in ALLOWED && route !in seen) {
                    resolvedFab.add(route)
                    seen.add(route)
                }
            }
            val resolvedHidden = mutableListOf<String>()
            hidden.forEach { route ->
                if (route in ALLOWED && route !in seen && route != RouteKeys.SETTINGS) {
                    resolvedHidden.add(route)
                    seen.add(route)
                }
            }
            ALLOWED.forEach { route ->
                if (route !in seen) {
                    resolvedFab.add(route)
                    seen.add(route)
                }
            }
            return NavigationSetup(
                dock = resolvedDock.take(SLOT_COUNT),
                fab = resolvedFab,
                hidden = resolvedHidden,
            )
        }
    }
}
