package io.github.flassuu.talex.feature.entries

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class EntriesMathTest {

    private val eur = CurrencyCode.EUR
    private val usd = CurrencyCode.USD
    private val date = LocalDate.of(2026, 12, 1)

    @Test
    fun ignoresOpeningAdjustmentAndTransferEntries() {
        val entries = listOf(
            entry("opening", EntryType.OPENING, 100_000, eur),
            entry("adjustment", EntryType.ADJUSTMENT, -500, eur),
            entry("transfer", EntryType.TRANSFER, -2_000, eur),
            entry("income", EntryType.INCOME, 3_000, eur),
            entry("expense", EntryType.EXPENSE, -1_000, eur),
        )

        assertEquals(Money(2_000, eur), dayNet(entries))
    }

    @Test
    fun aRefundReducesTheOriginalExpense() {
        val expense = entry("expense", EntryType.EXPENSE, -1_000, eur)
        val refund = entry("refund", EntryType.REFUND, 400, eur, refundedEntryId = expense.id)

        assertEquals(Money(-600, eur), dayNet(listOf(expense, refund)))
    }

    @Test
    fun returnsNullForMixedCurrencies() {
        val entries = listOf(
            entry("income", EntryType.INCOME, 1_000, eur),
            entry("expense", EntryType.EXPENSE, -1_000, usd),
        )

        assertNull(dayNet(entries))
    }

    @Test
    fun returnsNullWhenThereAreNoIncomeOrExpenseFlows() {
        val entries = listOf(
            entry("opening", EntryType.OPENING, 100_000, eur),
            entry("transfer", EntryType.TRANSFER, -2_000, eur),
        )

        assertNull(dayNet(entries))
    }

    private fun entry(
        id: String,
        type: EntryType,
        minor: Long,
        currency: CurrencyCode,
        refundedEntryId: String? = null,
    ) = Entry(
        id = id,
        accountId = "account",
        type = type,
        amount = Money(minor, currency),
        date = date,
        description = id,
        refundedEntryId = refundedEntryId,
    )
}
