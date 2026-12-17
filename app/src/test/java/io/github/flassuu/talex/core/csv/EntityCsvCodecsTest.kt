package io.github.flassuu.talex.core.csv

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.RiskTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class EntityCsvCodecsTest {

    @Test
    fun accountsRoundTrip() {
        val text = AccountCsvCodec.encode(
            listOf(
                AccountCsvCodec.Source(
                    id = "a1",
                    name = "Checking",
                    type = AccountType.CHECKING,
                    currency = CurrencyCode.EUR,
                    archived = false,
                    role = null,
                    risk = RiskTier.LOW,
                    referenceCashFlowMinor = null,
                ),
                AccountCsvCodec.Source(
                    id = "a2",
                    name = "Apartment",
                    type = AccountType.PROPERTY,
                    currency = CurrencyCode.EUR,
                    archived = true,
                    role = CapitalRole.INCOME,
                    risk = RiskTier.MEDIUM,
                    referenceCashFlowMinor = 12_500,
                ),
            ),
        )
        val rows = AccountCsvCodec.decode(text)
        assertEquals(2, rows.size)
        val apartment = rows.first { it.id == "a2" }
        assertEquals(AccountType.PROPERTY, apartment.type)
        assertEquals(CapitalRole.INCOME, apartment.role)
        assertEquals(RiskTier.MEDIUM, apartment.risk)
        assertEquals(12_500L, apartment.referenceCashFlowMinor)
        assertEquals(true, apartment.archived)
        assertNull(rows.first { it.id == "a1" }.referenceCashFlowMinor)
        assertEquals(true, rows.first { it.id == "a1" }.includeInTotalBalance)
        assertEquals(true, rows.first { it.id == "a1" }.includeInAnalytics)
    }

    @Test
    fun accountsRoundTripInclusionFlags() {
        val text = AccountCsvCodec.encode(
            listOf(
                AccountCsvCodec.Source(
                    id = "a1",
                    name = "Checking",
                    type = AccountType.CHECKING,
                    currency = CurrencyCode.EUR,
                    archived = false,
                    role = null,
                    risk = RiskTier.LOW,
                    referenceCashFlowMinor = null,
                    includeInTotalBalance = false,
                    includeInAnalytics = true,
                ),
            ),
        )
        val row = AccountCsvCodec.decode(text).single()
        assertEquals(false, row.includeInTotalBalance)
        assertEquals(true, row.includeInAnalytics)
    }

    @Test
    fun olderAccountCsvDefaultsBothInclusionFlagsToTrue() {
        val text = "id,name,type,currency,archived,role,risk,reference_cash_flow\n" +
            "a1,Checking,CHECKING,EUR,false,,,\n"
        val row = AccountCsvCodec.decode(text).single()
        assertEquals(true, row.includeInTotalBalance)
        assertEquals(true, row.includeInAnalytics)
    }

    @Test
    fun accountsRejectAnUnknownType() {
        val text = AccountCsvCodec.encode(
            listOf(
                AccountCsvCodec.Source(
                    "a1", "X", AccountType.CASH, CurrencyCode.EUR, false, null, null, null,
                ),
            ),
        ).replace("CASH", "SPACESHIP")
        assertThrows(CsvParseException::class.java) { AccountCsvCodec.decode(text) }
    }

    @Test
    fun categoriesKeepThePathAndParent() {
        val text = CategoryCsvCodec.encode(
            listOf(
                CategoryCsvCodec.Source("c1", "Food", "expense", "food", false, false, "food"),
                CategoryCsvCodec.Source(
                    "c2", "Food/Cafe", "expense", "", false, false, "cafe",
                ),
            ),
        )
        val child = CategoryCsvCodec.decode(text).first { it.id == "c2" }
        assertEquals("Food", child.parentPath)
        assertEquals("Cafe", child.name)
        assertEquals("expense", child.kind)
    }

    @Test
    fun categoriesRejectAThreeLevelPath() {
        val text = CategoryCsvCodec.encode(
            listOf(CategoryCsvCodec.Source("c1", "A/B/C", "expense", "", false, false, "")),
        )
        assertThrows(CsvParseException::class.java) { CategoryCsvCodec.decode(text) }
    }

    @Test
    fun budgetsRoundTrip() {
        val text = BudgetCsvCodec.encode(
            listOf(
                BudgetCsvCodec.Source(
                    id = "b1",
                    categoryPath = "Food",
                    amountMinor = 35_000,
                    currency = CurrencyCode.EUR,
                    effectiveFrom = "2026-01-01",
                    closedAt = "2026-06-01",
                ),
            ),
        )
        val row = BudgetCsvCodec.decode(text).single()
        assertEquals("Food", row.categoryPath)
        assertEquals(35_000L, row.amountMinor)
        assertEquals(LocalDate.of(2026, 1, 1), row.effectiveFrom)
        assertEquals(LocalDate.of(2026, 6, 1), row.closedAt)
    }

    @Test
    fun budgetsRejectANonPositiveLimit() {
        val text = BudgetCsvCodec.encode(
            listOf(
                BudgetCsvCodec.Source("b1", "Food", 0, CurrencyCode.EUR, "2026-01-01", null),
            ),
        )
        assertThrows(CsvParseException::class.java) { BudgetCsvCodec.decode(text) }
    }

    @Test
    fun goalsRoundTrip() {
        val text = GoalCsvCodec.encode(
            listOf(
                GoalCsvCodec.Source("g1", "Holiday", 200_000, CurrencyCode.EUR, "2026-08-01"),
                GoalCsvCodec.Source("g2", "Frame", 50_000, CurrencyCode.USD, null),
            ),
        )
        val rows = GoalCsvCodec.decode(text)
        assertEquals(2, rows.size)
        assertEquals(LocalDate.of(2026, 8, 1), rows.first { it.id == "g1" }.targetDate)
        assertNull(rows.first { it.id == "g2" }.targetDate)
        assertEquals(CurrencyCode.USD, rows.first { it.id == "g2" }.currency)
    }

    @Test
    fun contributionsRoundTripIncludingANegativeWithdrawal() {
        val text = GoalContributionCsvCodec.encode(
            listOf(
                GoalContributionCsvCodec.Source("x1", "g1", 30_000, CurrencyCode.EUR, "2026-01-05", "January"),
                GoalContributionCsvCodec.Source("x2", "g1", -5_000, CurrencyCode.EUR, "2026-02-05", ""),
            ),
        )
        val rows = GoalContributionCsvCodec.decode(text)
        assertEquals(2, rows.size)
        assertEquals(-5_000L, rows.first { it.id == "x2" }.amountMinor)
        assertEquals("January", rows.first { it.id == "x1" }.note)
    }

    @Test
    fun everyDatasetHasAFileStem() {
        assertEquals(
            CsvDataset.entries.size,
            CsvDataset.entries.map { it.fileStem }.toSet().size,
        )
    }
}
