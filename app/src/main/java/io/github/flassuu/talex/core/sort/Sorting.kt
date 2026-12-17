package io.github.flassuu.talex.core.sort

import java.text.Collator
import java.time.LocalDate
import java.util.Locale

/**
 * Shared sort primitives for list screens. Text comparisons use a locale-aware
 * [Collator] at secondary strength (case-insensitive, accent-aware); missing or
 * blank values always sort last, in both directions. Numeric and date
 * comparators place null (unconvertible or absent) values last as well.
 */
fun localeCollator(locale: Locale = Locale.getDefault()): Collator =
    Collator.getInstance(locale).apply { strength = Collator.SECONDARY }

fun <T> collatorComparator(
    collator: Collator,
    descending: Boolean = false,
    selector: (T) -> String?,
): Comparator<T> = Comparator { leftItem, rightItem ->
    val left = selector(leftItem)?.trim().orEmpty()
    val right = selector(rightItem)?.trim().orEmpty()
    when {
        left.isEmpty() && right.isEmpty() -> 0
        left.isEmpty() -> 1
        right.isEmpty() -> -1
        else -> {
            val result = collator.compare(left, right)
            if (descending) -result else result
        }
    }
}

fun <T> nullableLongComparator(
    descending: Boolean = false,
    selector: (T) -> Long?,
): Comparator<T> = Comparator { leftItem, rightItem ->
    val left = selector(leftItem)
    val right = selector(rightItem)
    when {
        left == null && right == null -> 0
        left == null -> 1
        right == null -> -1
        left == right -> 0
        left < right -> if (descending) 1 else -1
        else -> if (descending) -1 else 1
    }
}

fun <T> nullableDateComparator(
    descending: Boolean = false,
    selector: (T) -> LocalDate?,
): Comparator<T> = Comparator { leftItem, rightItem ->
    val left = selector(leftItem)
    val right = selector(rightItem)
    when {
        left == null && right == null -> 0
        left == null -> 1
        right == null -> -1
        left == right -> 0
        left < right -> if (descending) 1 else -1
        else -> if (descending) -1 else 1
    }
}

/** Chains [other] after this comparator when the primary keys are equal. */
fun <T> Comparator<T>.thenComparing(other: Comparator<T>): Comparator<T> =
    Comparator { left, right ->
        val primary = compare(left, right)
        if (primary != 0) primary else other.compare(left, right)
    }
