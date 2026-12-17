package io.github.flassuu.talex.feature.entries

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.sort.nullableLongComparator
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.money.convertAtDate
import java.text.Collator
import java.util.Locale
import kotlin.math.abs

enum class TransactionSort(val key: String) {
    DATE_DESC("date_desc"),
    DATE_ASC("date_asc"),
    AMOUNT_DESC("amount_desc"),
    AMOUNT_ASC("amount_asc"),
    TYPE("type"),
    ACCOUNT("account"),
    CATEGORY("category"),
    LABEL("label"),
    ;

    companion object {
        fun fromKey(key: String?): TransactionSort? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Canonical display order for the Type sort: the filter sheet's common order
 * first, with the system-only types last. The content is grouped by this key,
 * never by English enum identifiers.
 */
private val TypeSortOrder = listOf(
    EntryType.INCOME,
    EntryType.EXPENSE,
    EntryType.TRANSFER,
    EntryType.REFUND,
    EntryType.ADJUSTMENT,
    EntryType.OPENING,
)

internal fun sortTransactions(
    entries: List<Entry>,
    sort: TransactionSort,
    accounts: Map<String, Account>,
    categories: Map<String, Category>,
    labelsByEntry: Map<String, List<String>> = emptyMap(),
    baseCurrency: CurrencyCode,
    rates: List<Rate>,
    locale: Locale = Locale.getDefault(),
): List<Entry> {
    val collator = localeCollator(locale)
    val comparator = when (sort) {
        TransactionSort.DATE_DESC -> compareByDescending<Entry> { it.date }
            .thenByDescending { it.id }

        TransactionSort.DATE_ASC -> compareBy<Entry> { it.date }
            .thenBy { it.id }

        TransactionSort.AMOUNT_DESC, TransactionSort.AMOUNT_ASC -> {
            val amounts = entries.associate { entry ->
                entry.id to convertAtDate(entry.amount, baseCurrency, rates, entry.date)?.let(::abs)
            }
            val descending = sort == TransactionSort.AMOUNT_DESC
            nullableLongComparator<Entry>(descending = descending) { amounts[it.id] }
                .thenByDescending { it.date }
                .thenByDescending { it.id }
        }

        TransactionSort.TYPE -> compareBy<Entry> { entry ->
            TypeSortOrder.indexOf(entry.type).let { if (it < 0) TypeSortOrder.size else it }
        }
            .thenByDescending { it.date }
            .thenByDescending { it.id }

        TransactionSort.ACCOUNT -> collatorComparator<Entry>(collator) { entry ->
            accounts[entry.accountId]?.name
        }
            .thenByDescending { it.date }
            .thenByDescending { it.id }

        TransactionSort.CATEGORY -> {
            val paths = entries.associate { it.id to categoryPath(it, categories, collator) }
            collatorComparator<Entry>(collator) { paths[it.id] }
                .thenByDescending { it.date }
                .thenByDescending { it.id }
        }

        TransactionSort.LABEL -> {
            val paths = entries.associate { entry ->
                entry.id to labelsByEntry[entry.id]
                    .orEmpty()
                    .filter { it.isNotBlank() }
                    .sortedWith(collator)
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString(" · ")
            }
            collatorComparator<Entry>(collator) { paths[it.id] }
                .thenByDescending { it.date }
                .thenByDescending { it.id }
        }
    }
    return entries.sortedWith(comparator)
}

private fun categoryPath(
    entry: Entry,
    categories: Map<String, Category>,
    collator: Collator,
): String? {
    val ids = if (entry.lines.isNotEmpty()) {
        entry.lines.map { it.categoryId }.distinct()
    } else {
        listOfNotNull(entry.categoryId)
    }
    val names = ids.mapNotNull { id ->
        val category = categories[id] ?: return@mapNotNull null
        val parent = category.parentId?.let { categories[it] }
        if (parent != null) "${parent.name} / ${category.name}" else category.name
    }.filter { it.isNotBlank() }.sortedWith(collator)
    return names.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}
