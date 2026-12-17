package io.github.flassuu.talex.feature.entries

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.domain.model.Account
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.Category
import io.github.flassuu.talex.domain.model.CategoryKind
import io.github.flassuu.talex.domain.model.Entry
import io.github.flassuu.talex.domain.model.EntryLine
import io.github.flassuu.talex.domain.model.EntryType
import io.github.flassuu.talex.domain.model.Rate
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionSortingTest {
    private val euro = CurrencyCode.EUR
    private val dollar = CurrencyCode.USD
    private val rate = listOf(
        Rate(
            base = dollar,
            quote = euro,
            date = LocalDate.of(2026, 1, 1),
            rate = BigDecimal("0.5"),
            source = "test",
        ),
    )
    private val accounts = mapOf(
        "acc-a" to Account(
            id = "acc-a",
            name = "Äpfel",
            type = AccountType.CHECKING,
            currency = euro,
            archived = false,
            balance = Money(0, euro),
        ),
        "acc-b" to Account(
            id = "acc-b",
            name = "Zebra",
            type = AccountType.CHECKING,
            currency = euro,
            archived = false,
            balance = Money(0, euro),
        ),
    )
    private val categories = mapOf(
        "food" to Category(
            id = "food",
            kind = CategoryKind.EXPENSE,
            name = "Food",
            parentId = null,
            archived = false,
        ),
        "restaurant" to Category(
            id = "restaurant",
            kind = CategoryKind.EXPENSE,
            name = "Restaurant",
            parentId = "food",
            archived = false,
        ),
        "transport" to Category(
            id = "transport",
            kind = CategoryKind.EXPENSE,
            name = "Transport",
            parentId = null,
            archived = false,
        ),
    )

    private fun entry(
        id: String,
        type: EntryType = EntryType.EXPENSE,
        amount: Money = Money(-100, euro),
        date: LocalDate = LocalDate.of(2026, 1, 1),
        accountId: String = "acc-a",
        categoryId: String? = "food",
        lines: List<EntryLine> = emptyList(),
    ) = Entry(
        id = id,
        accountId = accountId,
        type = type,
        amount = amount,
        date = date,
        description = "Entry $id",
        categoryId = categoryId,
        lines = lines,
    )

    private fun sort(
        entries: List<Entry>,
        sort: TransactionSort,
        locale: Locale = Locale.ENGLISH,
        labels: Map<String, List<String>> = emptyMap(),
    ) = sortTransactions(
        entries = entries,
        sort = sort,
        accounts = accounts,
        categories = categories,
        labelsByEntry = labels,
        baseCurrency = euro,
        rates = rate,
        locale = locale,
    ).map { it.id }

    @Test
    fun amountSortsByConvertedMagnitudeAndPutsMissingRatesLast() {
        val entries = listOf(
            entry("eur", amount = Money(-1000, euro)),
            entry("usd", amount = Money(-3000, dollar)),
            entry("income", type = EntryType.INCOME, amount = Money(2000, euro)),
            entry("gbp", amount = Money(-9000, CurrencyCode.GBP)),
        )
        assertEquals(listOf("income", "usd", "eur", "gbp"), sort(entries, TransactionSort.AMOUNT_DESC))
        assertEquals(listOf("eur", "usd", "income", "gbp"), sort(entries, TransactionSort.AMOUNT_ASC))
    }

    @Test
    fun typeSortFollowsCanonicalDisplayOrder() {
        val entries = listOf(
            entry("refund", type = EntryType.REFUND, amount = Money(100, euro)),
            entry("transfer", type = EntryType.TRANSFER),
            entry("expense", type = EntryType.EXPENSE),
            entry("income", type = EntryType.INCOME, amount = Money(100, euro)),
        )
        assertEquals(
            listOf("income", "expense", "transfer", "refund"),
            sort(entries, TransactionSort.TYPE),
        )
    }

    @Test
    fun accountSortUsesLocaleCollatorAndMissingLast() {
        val entries = listOf(
            entry("zebra", accountId = "acc-b", date = LocalDate.of(2026, 1, 2)),
            entry("apfel", accountId = "acc-a", date = LocalDate.of(2026, 1, 1)),
            entry("missing", accountId = "missing", date = LocalDate.of(2026, 1, 3)),
        )
        assertEquals(listOf("apfel", "zebra", "missing"), sort(entries, TransactionSort.ACCOUNT, Locale.GERMAN))
    }

    @Test
    fun categorySortUsesParentPathAndHandlesSplitsAndMissing() {
        val entries = listOf(
            entry("transport", categoryId = "transport"),
            entry("restaurant", categoryId = "restaurant"),
            entry(
                "split",
                categoryId = null,
                lines = listOf(
                    EntryLine("l1", "transport", Money(-50, euro)),
                    EntryLine("l2", "restaurant", Money(-50, euro)),
                ),
            ),
            entry("none", categoryId = null),
        )
        assertEquals(
            listOf("restaurant", "split", "transport", "none"),
            sort(entries, TransactionSort.CATEGORY),
        )
    }

    @Test
    fun labelSortUsesLocaleCollatorAndPutsUnlabelledLast() {
        val entries = listOf(
            entry("z", date = LocalDate.of(2026, 1, 1)),
            entry("a", date = LocalDate.of(2026, 1, 2)),
            entry("none", date = LocalDate.of(2026, 1, 3)),
            entry("multi", date = LocalDate.of(2026, 1, 4)),
        )
        val labels = mapOf(
            "z" to listOf("Zebra"),
            "a" to listOf("Äpfel"),
            "multi" to listOf("Beta", "Alpha"),
        )
        assertEquals(
            listOf("multi", "a", "z", "none"),
            sort(entries, TransactionSort.LABEL, Locale.GERMAN, labels),
        )
    }

    @Test
    fun dateSortIsNewestFirstWithStableIdTieBreak() {
        val entries = listOf(
            entry("a", date = LocalDate.of(2026, 1, 1)),
            entry("b", date = LocalDate.of(2026, 1, 1)),
            entry("c", date = LocalDate.of(2026, 1, 2)),
        )
        assertEquals(listOf("c", "b", "a"), sort(entries, TransactionSort.DATE_DESC))
        assertEquals(listOf("a", "b", "c"), sort(entries, TransactionSort.DATE_ASC))
    }
}
