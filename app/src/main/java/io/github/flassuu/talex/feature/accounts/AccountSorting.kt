package io.github.flassuu.talex.feature.accounts

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.sort.collatorComparator
import io.github.flassuu.talex.core.sort.localeCollator
import io.github.flassuu.talex.core.sort.nullableLongComparator
import io.github.flassuu.talex.core.sort.thenComparing
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.Rate
import io.github.flassuu.talex.domain.money.convertAtDate
import java.time.LocalDate
import java.util.Locale

internal enum class AccountSort(val key: String) {
    NAME_ASC("name_asc"),
    NAME_DESC("name_desc"),
    BALANCE_DESC("balance_desc"),
    BALANCE_ASC("balance_asc"),
    ;

    companion object {
        fun fromKey(key: String?): AccountSort? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Sort key applied inside each account type group. Balances are converted to
 * the base currency before comparing, so mixed-currency groups order by value
 * rather than raw minor units. Unconvertible balances sort last.
 */
internal fun accountComparator(
    sortKey: String,
    baseCurrency: CurrencyCode,
    rates: List<Rate>,
    locale: Locale = Locale.getDefault(),
): Comparator<Account> {
    val collator = localeCollator(locale)
    val byName = collatorComparator<Account>(collator) { it.name }
    return when (sortKey) {
        AccountSort.NAME_DESC.key -> collatorComparator<Account>(
            collator = collator,
            descending = true,
            selector = { it.name },
        ).thenBy { it.id }

        AccountSort.BALANCE_DESC.key, AccountSort.BALANCE_ASC.key -> {
            val today = LocalDate.now()
            val descending = sortKey == AccountSort.BALANCE_DESC.key
            nullableLongComparator<Account>(descending = descending) { account ->
                convertAtDate(account.balance, baseCurrency, rates, today)
            }
                .thenComparing(byName)
                .thenBy { it.id }
        }

        else -> byName.thenBy { it.id }
    }
}
