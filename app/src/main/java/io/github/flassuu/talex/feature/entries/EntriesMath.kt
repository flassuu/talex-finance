package io.github.flassuu.talex.feature.entries

import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.ledger.refundFactor
import io.github.flassuu.talex.domain.ledger.refundsByOriginal
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import kotlin.math.roundToLong

/**
 * The signed money movement of one day, or null when the day has no income or
 * expense flows or mixes currencies. Transfers, opening balances and balance
 * adjustments are movements, not income or expenses, so they never contribute;
 * refunds reduce the original expense, matching analytics (ADR-0038).
 */
fun dayNet(entries: List<Entry>): Money? {
    val flows = entries.filter { it.type == EntryType.INCOME || it.type == EntryType.EXPENSE }
    if (flows.isEmpty()) return null
    val currencies = flows.map { it.amount.currency }.distinct()
    if (currencies.size != 1) return null

    val refunds = refundsByOriginal(entries)
    var total = 0L
    flows.forEach { entry ->
        total += if (entry.type == EntryType.INCOME) {
            entry.amount.amountMinor
        } else {
            (entry.amount.amountMinor * refundFactor(entry, refunds)).roundToLong()
        }
    }
    return Money(total, currencies.first())
}
