package io.github.flassuu.talex.core.sort

import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class SortingTest {
    @Test
    fun collatorOrdersUmlautsAndCyrillicByLocale() {
        val german = collatorComparator<String>(localeCollator(Locale.GERMAN)) { it }
        assertEquals(-1, german.compare("Äpfel", "Zebra"))
        val ukrainian = collatorComparator<String>(localeCollator(Locale.forLanguageTag("uk"))) { it }
        assertEquals(-1, ukrainian.compare("Апельсин", "Яблуко"))
    }

    @Test
    fun textComparatorIsCaseInsensitiveAndPutsMissingLastBothDirections() {
        val collator = localeCollator(Locale.ENGLISH)
        val asc = collatorComparator<String?>(collator) { it }
        val desc = collatorComparator<String?>(collator, descending = true) { it }
        assertEquals(0, asc.compare("alpha", "ALPHA"))
        assertEquals(-1, asc.compare("alpha", "beta"))
        assertEquals(1, asc.compare("", "alpha"))
        assertEquals(1, desc.compare("", "alpha"))
        assertEquals(1, desc.compare(" ", "alpha"))
        assertEquals(1, asc.compare(null, "alpha"))
    }

    @Test
    fun nullableComparatorsPutNullLastInBothDirections() {
        val asc = nullableLongComparator<String> { it.toLongOrNull() }
        val desc = nullableLongComparator<String>(descending = true) { it.toLongOrNull() }
        assertEquals(-1, asc.compare("10", "20"))
        assertEquals(1, desc.compare("10", "20"))
        assertEquals(1, asc.compare("missing", "20"))
        assertEquals(1, desc.compare("missing", "20"))

        val datesAsc = nullableDateComparator<String> { if (it == "none") null else LocalDate.parse(it) }
        val datesDesc = nullableDateComparator<String>(descending = true) {
            if (it == "none") null else LocalDate.parse(it)
        }
        assertEquals(-1, datesAsc.compare("2026-01-01", "2026-01-02"))
        assertEquals(1, datesDesc.compare("2026-01-01", "2026-01-02"))
        assertEquals(1, datesAsc.compare("none", "2026-01-02"))
        assertEquals(1, datesDesc.compare("none", "2026-01-02"))
    }

    @Test
    fun thenComparingUsesSecondaryWhenPrimaryIsEqual() {
        val byFirst = Comparator<Pair<String, String>> { a, b -> a.first.compareTo(b.first) }
        val bySecond = Comparator<Pair<String, String>> { a, b -> a.second.compareTo(b.second) }
        val combined = byFirst.thenComparing(bySecond)
        assertEquals(-1, combined.compare("a" to "b", "a" to "c"))
        assertEquals(-1, combined.compare("a" to "z", "b" to "a"))
    }
}
