package io.github.flassuu.talex.core.csv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsCsvTest {

    @Test
    fun encodeMergesDatabaseSettingsAndPreferencesIntoOneTable() {
        val text = AppSettingsCsv.encode(
            settings = listOf("base_currency" to "EUR", "insight_threshold" to "20"),
            preferenceRows = listOf(
                listOf("talex.appearance", "theme", "string", "dark"),
                listOf("talex.language", "language", "string", "uk"),
            ),
        )

        val table = Csv.decode(text)
        assertEquals(AppSettingsCsv.HEADERS, table.headers)
        assertEquals(4, table.rows.size)
        assertTrue(table.rows.contains(listOf("settings", "base_currency", "string", "EUR")))
        assertTrue(table.rows.contains(listOf("talex.appearance", "theme", "string", "dark")))
    }

    @Test
    fun decodeSplitsSettingsFromPreferences() {
        val text = AppSettingsCsv.encode(
            settings = listOf("base_currency" to "EUR"),
            preferenceRows = listOf(listOf("talex.appearance", "theme", "string", "dark")),
        )

        val decoded = AppSettingsCsv.decode(text)

        assertEquals(listOf("base_currency" to "EUR"), decoded.settings)
        assertEquals(listOf(listOf("talex.appearance", "theme", "string", "dark")), decoded.preferenceRows)
    }

    @Test
    fun aPreferencesOnlyFileDecodesWithNoSettings() {
        val text = Csv.encode(
            listOf(
                AppSettingsCsv.HEADERS,
                listOf("talex.navigation", "dock", "string", "overview,transactions,accounts"),
            ),
        )

        val decoded = AppSettingsCsv.decode(text)

        assertTrue(decoded.settings.isEmpty())
        assertEquals(1, decoded.preferenceRows.size)
    }

    @Test(expected = CsvParseException::class)
    fun aPlainSettingsFileWithoutScopesIsRejected() {
        AppSettingsCsv.decode("key,value\nbase_currency,EUR\n")
    }
}
