package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.flassuu.talex.core.navigation.QuickAddType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The sectors of the centre-button quick-add fan (ADR-0046). Like the navigation
 * zones, the choice is UI chrome stored in plaintext `SharedPreferences`, so it
 * is available before the database is unlocked and holds no financial data.
 */
@Singleton
class FanPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _sectors = MutableStateFlow(load())
    val sectors: StateFlow<List<QuickAddType>> = _sectors.asStateFlow()

    private val _scale = MutableStateFlow(loadScale())
    /** The fan radius multiplier, from the shipped size to the largest. */
    val scale: StateFlow<Float> = _scale.asStateFlow()

    /** Replaces the whole sector list, normalized by [QuickAddType.sanitize]. */
    fun set(sectors: List<QuickAddType>) {
        persist(sectors)
    }

    /** Resets to the shipped four-sector fan. */
    fun reset() = persist(QuickAddType.DEFAULT_ORDER)

    fun setScale(value: Float) {
        val clamped = value.coerceIn(MIN_SCALE, MAX_SCALE)
        prefs.edit().putFloat(KEY_SCALE, clamped).apply()
        _scale.value = clamped
    }

    private fun loadScale(): Float =
        prefs.getFloat(KEY_SCALE, DEFAULT_SCALE).coerceIn(MIN_SCALE, MAX_SCALE)

    /** Turns one type on (appended) or off, respecting the 2..5 bounds. */
    fun toggle(type: QuickAddType) {
        val current = _sectors.value
        val next = if (type in current) {
            if (current.size <= QuickAddType.MIN_SECTORS) return
            current - type
        } else {
            if (current.size >= QuickAddType.MAX_SECTORS) return
            current + type
        }
        persist(next)
    }

    /**
     * Moves [from] to the position of [to], matching a reorderable list's
     * `add(toIndex, removeAt(fromIndex))` semantics.
     */
    fun move(from: QuickAddType, to: QuickAddType) {
        if (from == to) return
        val current = _sectors.value.toMutableList()
        val fromIndex = current.indexOf(from)
        val toIndex = current.indexOf(to)
        if (fromIndex < 0 || toIndex < 0) return
        current.add(toIndex, current.removeAt(fromIndex))
        persist(current)
    }

    /** Moves [type] by [delta] inside the list (accessibility actions). */
    fun moveBy(type: QuickAddType, delta: Int) {
        val current = _sectors.value
        val index = current.indexOf(type)
        if (index < 0) return
        val target = (index + delta).coerceIn(0, current.lastIndex)
        if (target == index) return
        val next = current.toMutableList()
        next.add(target, next.removeAt(index))
        persist(next)
    }

    private fun load(): List<QuickAddType> {
        val stored = prefs.getString(KEY_SECTORS, null)?.split(",") ?: return QuickAddType.DEFAULT_ORDER
        return QuickAddType.sanitize(stored)
    }

    private fun persist(sectors: List<QuickAddType>) {
        val sanitized = QuickAddType.sanitize(sectors.map { it.key })
        prefs.edit().putString(KEY_SECTORS, sanitized.joinToString(",") { it.key }).apply()
        _sectors.value = sanitized
    }

    companion object {
        private const val PREFS = "talex.quick_add_fan"
        private const val KEY_SECTORS = "sectors"
        private const val KEY_SCALE = "scale"

        /** 1.0 is the shipped 132 dp ring; the slider grows it to 1.4x. */
        const val MIN_SCALE = 1f
        const val MAX_SCALE = 1.4f
        const val DEFAULT_SCALE = 1.15f
    }
}
