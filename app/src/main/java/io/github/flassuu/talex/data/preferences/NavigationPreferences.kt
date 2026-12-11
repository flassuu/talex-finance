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

    /** Restores the shipped dock and FAB order and clears Hidden. */
    fun reset() {
        persist(DEFAULT, DEFAULT_FAB, emptyList())
    }

    /**
     * Replaces the persisted setup with the given zone lists. The values are
     * normalized by [sanitize], which keeps the dock at exactly three routes,
     * every route in exactly one zone and Settings out of Hidden.
     */
    fun set(dock: List<String>, fab: List<String>, hidden: List<String>) {
        persist(dock, fab, hidden)
    }

    /**
     * Applies a drag reported by a reorderable list: [fromRoute] is inserted at
     * the position of [toRoute], matching the library's
     * `add(toIndex, removeAt(fromIndex))` semantics.
     */
    fun moveDrag(fromRoute: String, toRoute: String) {
        if (fromRoute == toRoute) return
        val current = _setup.value
        val fromZone = zoneOf(current, fromRoute) ?: return
        val toZone = zoneOf(current, toRoute) ?: return
        if (toZone == NavZone.HIDDEN && fromRoute == RouteKeys.SETTINGS) return
        val fromIndex = routesFor(current, fromZone).indexOf(fromRoute)
        val toIndex = routesFor(current, toZone).indexOf(toRoute)
        if (fromIndex < 0 || toIndex < 0) return
        val dock = current.dock.toMutableList()
        val fab = current.fab.toMutableList()
        val hidden = current.hidden.toMutableList()
        when (fromZone) {
            NavZone.DOCK -> dock.removeAt(fromIndex)
            NavZone.FAB -> fab.removeAt(fromIndex)
            NavZone.HIDDEN -> hidden.removeAt(fromIndex)
        }
        when (toZone) {
            NavZone.DOCK -> {
                if (dock.size >= SLOT_COUNT) {
                    val displaced = dock.removeAt(toIndex.coerceIn(0, dock.lastIndex))
                    fab.add(0, displaced)
                }
                dock.add(toIndex.coerceIn(0, dock.size), fromRoute)
            }

            NavZone.FAB -> {
                refillDock(dock, fab, hidden, fromRoute)
                fab.add(toIndex.coerceIn(0, fab.size), fromRoute)
            }

            NavZone.HIDDEN -> {
                refillDock(dock, fab, hidden, fromRoute)
                hidden.add(toIndex.coerceIn(0, hidden.size), fromRoute)
            }
        }
        persist(dock, fab, hidden)
    }

    private fun zoneOf(setup: NavigationSetup, route: String): NavZone? = when {
        route in setup.dock -> NavZone.DOCK
        route in setup.fab -> NavZone.FAB
        route in setup.hidden -> NavZone.HIDDEN
        else -> null
    }

    private fun routesFor(setup: NavigationSetup, zone: NavZone): List<String> = when (zone) {
        NavZone.DOCK -> setup.dock
        NavZone.FAB -> setup.fab
        NavZone.HIDDEN -> setup.hidden
    }

    /**
     * Moves [route] to [targetZone] at [targetIndex]. Dragging out of the dock
     * refills the freed slot from the FAB (or Hidden) order, so the dock always
     * keeps exactly three slots and the moved route is never pulled back.
     */
    fun move(route: String, targetZone: NavZone, targetIndex: Int) {
        if (route !in ALLOWED) return
        if (route == RouteKeys.SETTINGS && targetZone == NavZone.HIDDEN) return
        val current = _setup.value
        val dock = current.dock.toMutableList()
        val fab = current.fab.toMutableList()
        val hidden = current.hidden.toMutableList()
        val sourceZone = when {
            route in dock -> NavZone.DOCK
            route in fab -> NavZone.FAB
            route in hidden -> NavZone.HIDDEN
            else -> null
        }
        val sourceIndex = when (sourceZone) {
            NavZone.DOCK -> dock.indexOf(route)
            NavZone.FAB -> fab.indexOf(route)
            NavZone.HIDDEN -> hidden.indexOf(route)
            null -> -1
        }
        dock.remove(route)
        fab.remove(route)
        hidden.remove(route)
        var index = targetIndex
        if (sourceZone == targetZone && sourceIndex in 0 until index) index -= 1

        when (targetZone) {
            NavZone.DOCK -> {
                if (dock.size >= SLOT_COUNT) {
                    val displaced = dock.removeAt(index.coerceIn(0, dock.lastIndex))
                    fab.add(0, displaced)
                }
                dock.add(index.coerceIn(0, dock.size), route)
            }

            NavZone.FAB -> {
                refillDock(dock, fab, hidden, route)
                fab.add(index.coerceIn(0, fab.size), route)
            }

            NavZone.HIDDEN -> {
                refillDock(dock, fab, hidden, route)
                hidden.add(index.coerceIn(0, hidden.size), route)
            }
        }
        persist(dock, fab, hidden)
    }

    /** Appends [route] to [target]; kept for the accessibility actions. */
    fun moveToZone(route: String, target: NavZone) {
        val list = when (target) {
            NavZone.DOCK -> _setup.value.dock
            NavZone.FAB -> _setup.value.fab
            NavZone.HIDDEN -> _setup.value.hidden
        }
        move(route, target, list.size)
    }

    /** Moves [route] by [delta] inside [zone] (accessibility actions). */
    fun moveInZone(zone: NavZone, route: String, delta: Int) {
        val list = when (zone) {
            NavZone.DOCK -> _setup.value.dock
            NavZone.FAB -> _setup.value.fab
            NavZone.HIDDEN -> _setup.value.hidden
        }
        val index = list.indexOf(route)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, list.lastIndex)
        if (target == index) return
        move(route, zone, target)
    }

    private fun refillDock(
        dock: MutableList<String>,
        fab: MutableList<String>,
        hidden: MutableList<String>,
        movingRoute: String,
    ) {
        while (dock.size < SLOT_COUNT) {
            val candidate = fab.firstOrNull { it != movingRoute }
                ?: hidden.firstOrNull { it != movingRoute && it != RouteKeys.SETTINGS }
                ?: ALLOWED.firstOrNull {
                    it != movingRoute && it !in dock && it !in fab && it !in hidden
                }
                ?: break
            fab.remove(candidate)
            hidden.remove(candidate)
            dock.add(candidate)
        }
    }

    private fun load(): NavigationSetup {
        val legacySlots = prefs.getString(KEY_LEGACY_SLOTS, null)?.split(",") ?: emptyList()
        // "tags" was renamed to "labels" in 0.9.1; keep an existing choice.
        fun migrate(list: List<String>) = list.map { if (it == "tags") "labels" else it }
        val dock = migrate(prefs.getString(KEY_DOCK, null)?.split(",") ?: legacySlots)
        val fab = migrate(prefs.getString(KEY_FAB, null)?.split(",") ?: emptyList())
        val hidden = migrate(prefs.getString(KEY_HIDDEN, null)?.split(",") ?: emptyList())
        return sanitize(dock, fab, hidden)
    }

    private fun persist(dock: List<String>, fab: List<String>, hidden: List<String>) {
        val sanitized = sanitize(dock, fab, hidden)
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
            RouteKeys.REPORTS,
            RouteKeys.LABELS,
            RouteKeys.SETTINGS,
        )

        val DEFAULT_FAB: List<String> = ALLOWED.filter { it !in DEFAULT }

        /**
         * Keeps every route in exactly one zone, the dock at exactly three and
         * Settings out of Hidden. The requested order is preserved: the dock is
         * filled from its own list, then the FAB order, then anything left.
         * Hidden routes are never pulled back into the dock.
         */
        fun sanitize(
            dock: List<String>,
            fab: List<String>,
            hidden: List<String>,
        ): NavigationSetup {
            val seen = mutableSetOf<String>()
            val requestedHidden = hidden.toSet()
            val resolvedDock = mutableListOf<String>()
            dock.forEach { route ->
                if (route in ALLOWED && route !in seen && resolvedDock.size < SLOT_COUNT) {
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
