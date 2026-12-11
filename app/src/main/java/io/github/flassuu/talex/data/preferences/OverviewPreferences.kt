package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** A self-contained block on the Overview dashboard (Phase 9.1). */
enum class OverviewBlock(val key: String) {
    NET_WORTH("net_worth"),
    CAPITAL("capital"),
    CAPITAL_PROFILE("capital_profile"),
    CASH_FLOW("cash_flow"),
    CATEGORIES("categories"),
    DONUT("donut"),
    INVESTMENTS("investments"),
    BUDGETS("budgets"),
    GOALS("goals"),
    ASSETS("assets"),
    SUBSCRIPTIONS("subscriptions"),
    INSIGHTS("insights"),
    ;

    companion object {
        fun fromKey(key: String?): OverviewBlock? = entries.firstOrNull { it.key == key }
    }
}

/** The persisted Overview layout: block order plus the hidden set. */
data class OverviewLayout(
    val order: List<OverviewBlock> = OverviewPreferences.DEFAULT_ORDER,
    val hidden: Set<OverviewBlock> = OverviewPreferences.DEFAULT_HIDDEN,
) {
    val visible: List<OverviewBlock> get() = order.filter { it !in hidden }
}

/**
 * The Overview block order and visibility (ADR-0043). The layout is UI chrome,
 * not financial data, so it lives in plaintext `SharedPreferences` next to the
 * navigation and appearance choices.
 */
@Singleton
class OverviewPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _layout = MutableStateFlow(load())
    val layout: StateFlow<OverviewLayout> = _layout.asStateFlow()

    fun setVisible(block: OverviewBlock, visible: Boolean) {
        val current = _layout.value
        val hidden = if (visible) current.hidden - block else current.hidden + block
        persist(current.copy(hidden = hidden))
    }

    /** Moves [from] to the position of [to] (reorderable-list semantics). */
    fun move(from: OverviewBlock, to: OverviewBlock) {
        if (from == to) return
        val current = _layout.value.order.toMutableList()
        val fromIndex = current.indexOf(from)
        val toIndex = current.indexOf(to)
        if (fromIndex < 0 || toIndex < 0) return
        current.add(toIndex, current.removeAt(fromIndex))
        persist(_layout.value.copy(order = current))
    }

    /** Replaces the whole order, used by the reorderable editor. */
    fun setOrder(order: List<OverviewBlock>) {
        persist(_layout.value.copy(order = sanitizeOrder(order)))
    }

    /** Moves [block] by [delta] (accessibility actions). */
    fun moveBy(block: OverviewBlock, delta: Int) {
        val current = _layout.value.order
        val index = current.indexOf(block)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, current.lastIndex)
        if (target == index) return
        val next = current.toMutableList()
        next.add(target, next.removeAt(index))
        persist(_layout.value.copy(order = next))
    }

    fun reset() = persist(OverviewLayout())

    /** Replaces both the order and the hidden set at once (the editor commit). */
    fun setLayout(order: List<OverviewBlock>, hidden: Set<OverviewBlock>) {
        persist(OverviewLayout(order = sanitizeOrder(order), hidden = hidden))
    }

    private fun load(): OverviewLayout {
        val order = prefs.getString(KEY_ORDER, null)?.split(",") ?: return OverviewLayout()
        val hidden = prefs.getString(KEY_HIDDEN, null)?.split(",") ?: emptyList()
        return OverviewLayout(
            order = sanitizeOrder(order.mapNotNull { OverviewBlock.fromKey(it) }),
            hidden = hidden.mapNotNull { OverviewBlock.fromKey(it) }.toSet(),
        )
    }

    private fun persist(layout: OverviewLayout) {
        val sanitized = OverviewLayout(
            order = sanitizeOrder(layout.order),
            hidden = layout.hidden,
        )
        prefs.edit()
            .putString(KEY_ORDER, sanitized.order.joinToString(",") { it.key })
            .putString(KEY_HIDDEN, sanitized.hidden.joinToString(",") { it.key })
            .apply()
        _layout.value = sanitized
    }

    companion object {
        private const val PREFS = "talex.overview"
        private const val KEY_ORDER = "order"
        private const val KEY_HIDDEN = "hidden"

        /** The shipped hierarchy from `product/ux.md` 8.1. */
        val DEFAULT_ORDER: List<OverviewBlock> = listOf(
            OverviewBlock.NET_WORTH,
            OverviewBlock.CAPITAL,
            OverviewBlock.CAPITAL_PROFILE,
            OverviewBlock.CASH_FLOW,
            OverviewBlock.CATEGORIES,
            OverviewBlock.DONUT,
            OverviewBlock.INVESTMENTS,
            OverviewBlock.BUDGETS,
            OverviewBlock.GOALS,
            OverviewBlock.ASSETS,
            OverviewBlock.SUBSCRIPTIONS,
            OverviewBlock.INSIGHTS,
        )

        /**
         * The extra blocks ship hidden, so an untouched install still shows the
         * five-block hierarchy from `product/ux.md` 8.1 and the user opts in.
         */
        val DEFAULT_HIDDEN: Set<OverviewBlock> = setOf(
            OverviewBlock.INVESTMENTS,
            OverviewBlock.BUDGETS,
            OverviewBlock.GOALS,
            OverviewBlock.ASSETS,
            OverviewBlock.SUBSCRIPTIONS,
            OverviewBlock.INSIGHTS,
        )

        /** Keeps every known block exactly once, preserving the requested order. */
        fun sanitizeOrder(order: List<OverviewBlock>): List<OverviewBlock> {
            val resolved = mutableListOf<OverviewBlock>()
            order.forEach { block ->
                if (block !in resolved) resolved.add(block)
            }
            DEFAULT_ORDER.forEach { block ->
                if (block !in resolved) resolved.add(block)
            }
            return resolved
        }
    }
}
