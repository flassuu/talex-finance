package io.github.flassuu.talex.feature.overview

import java.time.LocalDate

/** The chart scope of the Net worth hero: a month of days, six months of weeks, or the year. */
enum class NetWorthRange {
    DAYS,
    WEEKS,
    MONTHS,
}

/** One net-worth point: a date and the capital value at the end of that day. */
data class NetWorthPoint(
    val date: LocalDate,
    val amountMinor: Long,
)
