package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.flassuu.talex.core.appearance.SeedColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-category colours. They are presentation data, so they live in plaintext
 * preferences next to the appearance choices rather than in the encrypted
 * ledger. A category without an override gets a stable colour from the Material
 * palette; subcategories reuse their parent's colour at a lighter opacity.
 */
@Singleton
class CategoryColorPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _colors = MutableStateFlow(load())
    val colors: StateFlow<Map<String, Long>> = _colors.asStateFlow()

    fun set(categoryId: String, argb: Long) {
        prefs.edit().putLong(categoryId, argb).apply()
        _colors.value = _colors.value + (categoryId to argb)
    }

    fun defaultFor(categoryId: String): Long =
        PALETTE[(categoryId.hashCode() and Int.MAX_VALUE) % PALETTE.size]

    private fun load(): Map<String, Long> = prefs.all.mapNotNull { (key, value) ->
        (value as? Long)?.let { key to it }
    }.toMap()

    companion object {
        private const val PREFS = "talex.category_colors"

        val PALETTE: List<Long> = SeedColor.entries.map { it.argb }

        fun random(): Long = PALETTE.random()
    }
}
