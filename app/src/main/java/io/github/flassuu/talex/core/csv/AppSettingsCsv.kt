package io.github.flassuu.talex.core.csv

/**
 * The single "settings and preferences" export (ADR-0052): the encrypted
 * database settings and the plaintext UI preferences in one
 * `scope,key,type,value` table.
 *
 * Database settings use the reserved [DATABASE_SCOPE] scope so they travel with
 * the plaintext preferences without the user saving two files. Every other
 * scope is a SharedPreferences file name handled by `PreferenceTransfer`.
 */
object AppSettingsCsv {

    /** Reserved scope for the settings stored in the encrypted database. */
    const val DATABASE_SCOPE = "settings"

    val HEADERS = listOf("scope", "key", "type", "value")

    data class Decoded(
        val settings: List<Pair<String, String>>,
        val preferenceRows: List<List<String>>,
    )

    fun encode(
        settings: List<Pair<String, String>>,
        preferenceRows: List<List<String>>,
    ): String = Csv.encode(
        buildList {
            add(HEADERS)
            settings.sortedBy { it.first }.forEach { (key, value) ->
                add(listOf(DATABASE_SCOPE, key, "string", value))
            }
            addAll(preferenceRows)
        },
    )

    /**
     * Splits a merged file back into the database settings and the preference
     * rows. Rows without a `scope` are rejected, so a plain `key,value` settings
     * file is not silently half-imported.
     */
    fun decode(text: String): Decoded {
        val table = Csv.decode(text)
        if (table.headers.isEmpty()) throw CsvParseException("empty file")
        val index = table.headers.map { it.trim().lowercase() }
        val scopeAt = index.indexOf("scope")
        val keyAt = index.indexOf("key")
        val valueAt = index.indexOf("value")
        if (scopeAt < 0 || keyAt < 0 || valueAt < 0) {
            throw CsvParseException("missing scope, key or value")
        }
        val settings = mutableListOf<Pair<String, String>>()
        val preferences = mutableListOf<List<String>>()
        table.rows.forEach { row ->
            fun at(i: Int) = row.getOrNull(i)?.trim().orEmpty()
            val scope = at(scopeAt)
            if (scope.isEmpty()) return@forEach
            if (scope == DATABASE_SCOPE) {
                val key = at(keyAt)
                if (key.isNotEmpty()) settings += key to row.getOrNull(valueAt).orEmpty()
            } else {
                preferences += row
            }
        }
        return Decoded(settings, preferences)
    }
}
