package io.github.flassuu.talex.feature.recurring

import io.github.flassuu.talex.domain.model.Frequency
import io.github.flassuu.talex.domain.model.RecurringRule
import kotlin.math.roundToLong

/**
 * The rule's signed amount normalized to one calendar month: weekly rules are
 * multiplied by 52/12, yearly rules divided by 12, monthly rules stay unchanged.
 * The overview totals are labelled "per month", so they must not add a yearly
 * insurance premium as if it were charged monthly.
 */
fun monthlyAmount(rule: RecurringRule): Long = when (rule.frequency) {
    Frequency.WEEKLY -> (rule.amount.amountMinor * 52.0 / 12.0).roundToLong()
    Frequency.MONTHLY -> rule.amount.amountMinor
    Frequency.YEARLY -> (rule.amount.amountMinor / 12.0).roundToLong()
}
