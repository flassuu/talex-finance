package io.github.flassuu.talex.domain.money

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.domain.model.Rate

/**
 * Currencies a picker may offer: the base currency plus every currency that
 * already has a stored rate against the base (direct or inverse pair). New
 * currencies are added on the Exchange rates screen, never from a picker.
 */
fun pickableCurrencies(base: CurrencyCode, rates: List<Rate>): List<CurrencyCode> {
    val codes = linkedSetOf(base)
    rates.forEach { rate ->
        when (base) {
            rate.base -> codes.add(rate.quote)
            rate.quote -> codes.add(rate.base)
        }
    }
    return codes.sortedWith(
        compareBy<CurrencyCode> { code ->
            val index = CurrencyCode.common.indexOf(code)
            if (index >= 0) index else CurrencyCode.common.size
        }.thenBy { it.value },
    )
}
