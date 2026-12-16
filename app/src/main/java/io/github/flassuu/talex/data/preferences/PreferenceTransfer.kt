package io.github.flassuu.talex.data.preferences

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.flassuu.talex.core.csv.Csv
import io.github.flassuu.talex.core.csv.CsvParseException
import io.github.flassuu.talex.core.result.AppError
import io.github.flassuu.talex.core.result.Outcome
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports and imports the plaintext UI preferences (appearance, navigation,
 * quick-add fan, calculator, sorting and language) as a CSV with
 * `scope,key,type,value`
 * rows. Security and session preferences are deliberately excluded.
 */
@Singleton
class PreferenceTransfer @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun exportCsv(): String = Csv.encode(buildList { add(HEADERS); addAll(exportRows()) })

    /** The preference rows without the header, for the merged export (ADR-0052). */
    fun exportRows(): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        ALLOWED.forEach { scope ->
            context.getSharedPreferences(scope, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                when (value) {
                    is String -> rows += listOf(scope, key, "string", value)
                    is Boolean -> rows += listOf(scope, key, "boolean", value.toString())
                    is Int -> rows += listOf(scope, key, "int", value.toString())
                    is Long -> rows += listOf(scope, key, "long", value.toString())
                    is Float -> rows += listOf(scope, key, "float", value.toString())
                    is Set<*> -> rows += listOf(
                        scope,
                        key,
                        "stringset",
                        value.joinToString(";") { it.toString() },
                    )
                }
            }
        }
        return rows
    }

    fun importCsv(text: String): Outcome<Unit> {
        val table = try {
            Csv.decode(text)
        } catch (e: CsvParseException) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        if (table.headers.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        val index = table.headers.map { it.trim().lowercase() }
        val scopeAt = index.indexOf("scope")
        val keyAt = index.indexOf("key")
        val typeAt = index.indexOf("type")
        val valueAt = index.indexOf("value")
        if (scopeAt < 0 || keyAt < 0 || typeAt < 0 || valueAt < 0) {
            return Outcome.Failure(AppError.IMPORT_INVALID_ROW)
        }
        val byScope = mutableMapOf<String, MutableList<List<String>>>()
        table.rows.forEach { row ->
            fun at(i: Int) = row.getOrNull(i)?.trim().orEmpty()
            val scope = at(scopeAt)
            if (scope !in ALLOWED) return@forEach
            byScope.getOrPut(scope) { mutableListOf() }.add(row)
        }
        if (byScope.isEmpty()) return Outcome.Failure(AppError.IMPORT_EMPTY)
        try {
            byScope.forEach { (scope, rows) ->
                val editor = context.getSharedPreferences(scope, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                rows.forEach { row ->
                    fun at(i: Int) = row.getOrNull(i)?.trim().orEmpty()
                    val key = at(keyAt)
                    if (key.isEmpty()) return@forEach
                    when (at(typeAt)) {
                        "string" -> editor.putString(key, row.getOrNull(valueAt).orEmpty())
                        "boolean" -> editor.putBoolean(key, at(valueAt).toBoolean())
                        "int" -> at(valueAt).toIntOrNull()?.let { editor.putInt(key, it) }
                        "long" -> at(valueAt).toLongOrNull()?.let { editor.putLong(key, it) }
                        "float" -> at(valueAt).toFloatOrNull()?.let { editor.putFloat(key, it) }
                        "stringset" -> editor.putStringSet(
                            key,
                            at(valueAt).split(';').filter { it.isNotEmpty() }.toSet(),
                        )
                    }
                }
                editor.apply()
            }
            return Outcome.Success(Unit)
        } catch (t: Throwable) {
            return Outcome.Failure(AppError.UNKNOWN)
        }
    }

    companion object {
        val HEADERS = listOf("scope", "key", "type", "value")

        /** Only UI chrome; security, session and demo state are never exported. */
        val ALLOWED = listOf(
            "talex.appearance",
            "talex.navigation",
            "talex.quick_add_fan",
            "talex.calculator",
            "talex.sort",
            "talex.language",
        )
    }
}
