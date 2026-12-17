package io.github.flassuu.talex.feature.accounts

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.convertMinor
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.countsTowardTotalBalance

/**
 * The Accounts screen Total balance: the base-currency sum of non-archived
 * accounts included in Total balance (ADR-0060).
 */
internal fun computeTotalBalance(
    accounts: List<Account>,
    base: CurrencyCode,
    rates: Map<Pair<String, String>, String>,
): Money {
    val total = accounts
        .filter { it.countsTowardTotalBalance }
        .sumOf { convertMinor(it.balance.amountMinor, it.balance.currency, base, rates) }
    return Money(total, base)
}
