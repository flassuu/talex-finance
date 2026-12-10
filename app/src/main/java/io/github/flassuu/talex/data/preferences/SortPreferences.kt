package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The chosen sort key per list screen (Phase 9.4). Sorting is presentation
 * chrome, so it lives in plaintext preferences next to the navigation and
 * appearance choices and holds no financial data.
 */
@Singleton
class SortPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** The persisted map, exposed so a screen can read it without blocking. */
    private val _keys = MutableStateFlow(load())
    val keys: StateFlow<Map<String, String>> = _keys.asStateFlow()

    fun get(screen: String, default: String): String = _keys.value[screen] ?: default

    fun set(screen: String, key: String) {
        prefs.edit().putString(screen, key).apply()
        _keys.value = _keys.value + (screen to key)
    }

    private fun load(): Map<String, String> = prefs.all.mapNotNull { (key, value) ->
        (value as? String)?.let { key to it }
    }.toMap()

    companion object {
        private const val PREFS = "talex.sort"
    }
}
