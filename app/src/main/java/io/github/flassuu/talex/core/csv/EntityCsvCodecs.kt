package io.github.flassuu.talex.core.csv

import io.github.flassuu.talex.core.money.CurrencyCode
import io.github.flassuu.talex.domain.model.AccountType
import io.github.flassuu.talex.domain.model.CapitalRole
import io.github.flassuu.talex.domain.model.RiskTier
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale

/** The CSV datasets that can be exported and imported (Phase 9.6). */
enum class CsvDataset(val fileStem: String) {
    ACCOUNTS("accounts"),
    CATEGORIES("categories"),
    TRANSACTIONS("transactions"),
    BUDGETS("budgets"),
    GOALS("goals"),
    GOAL_CONTRIBUTIONS("goal_contributions"),
    LABELS("labels"),
    SETTINGS("settings"),
    PREFERENCES("preferences"),
}

/**
 * Accounts CSV (ADR-0047). Amounts are major-unit decimals tied to the ISO 4217
 * currency, like the transaction file. The id makes a re-import idempotent.
 */
object AccountCsvCodec {

    val HEADERS = listOf(
        "id",
        "name",
        "type",
        "currency",
        "archived",
        "role",
        "risk",
        "reference_cash_flow",
        "include_in_total_balance",
        "include_in_analytics",
    )

    /** Columns added in schema v8; older exports without them default to included. */
    private val OPTIONAL_COLUMNS = setOf("include_in_total_balance", "include_in_analytics")

    data class Row(
        val line: Int,
        val id: String,
        val name: String,
        val type: AccountType,
        val currency: CurrencyCode,
        val archived: Boolean,
        val role: CapitalRole?,
        val risk: RiskTier?,
        val referenceCashFlowMinor: Long?,
        val includeInTotalBalance: Boolean = true,
        val includeInAnalytics: Boolean = true,
    )

    data class Source(
        val id: String,
        val name: String,
        val type: AccountType,
        val currency: CurrencyCode,
        val archived: Boolean,
        val role: CapitalRole?,
        val risk: RiskTier?,
        val referenceCashFlowMinor: Long?,
        val includeInTotalBalance: Boolean = true,
        val includeInAnalytics: Boolean = true,
    )

    fun encode(rows: List<Source>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { row ->
                add(
                    listOf(
                        row.id,
                        row.name,
                        row.type.name,
                        row.currency.value,
                        row.archived.toString(),
                        row.role?.name.orEmpty(),
                        row.risk?.name.orEmpty(),
                        row.referenceCashFlowMinor?.let {
                            moneyText(it, row.currency)
                        }.orEmpty(),
                        row.includeInTotalBalance.toString(),
                        row.includeInAnalytics.toString(),
                    ),
                )
            }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS, OPTIONAL_COLUMNS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            fun fail(reason: String): Nothing = throw CsvParseException("Line $line: $reason")

            val id = value("id").ifEmpty { fail("missing id") }
            val name = value("name").ifEmpty { fail("missing name") }
            val type = AccountType.entries.firstOrNull {
                it.name.equals(value("type"), ignoreCase = true)
            } ?: fail("unknown account type")
            val currency = parseCurrency(value("currency"), ::fail)
            val archived = parseBoolean(value("archived"))
            val role = value("role").takeIf { it.isNotEmpty() }?.let { raw ->
                CapitalRole.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                    ?: fail("unknown role")
            }
            val risk = value("risk").takeIf { it.isNotEmpty() }?.let { raw ->
                RiskTier.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                    ?: fail("unknown risk tier")
            }
            val reference = value("reference_cash_flow").takeIf { it.isNotEmpty() }?.let {
                parseMinor(it, currency, ::fail)
            }
            val includeInTotalBalance = value("include_in_total_balance")
                .takeIf { it.isNotEmpty() }?.let(::parseBoolean) ?: true
            val includeInAnalytics = value("include_in_analytics")
                .takeIf { it.isNotEmpty() }?.let(::parseBoolean) ?: true
            Row(
                line, id, name, type, currency, archived, role, risk, reference,
                includeInTotalBalance, includeInAnalytics,
            )
        }
    }
}

/** Categories CSV: one row per category, the path carries the parent chain. */
object CategoryCsvCodec {

    val HEADERS = listOf("id", "path", "kind", "stable_key", "unnecessary", "archived", "icon")

    data class Row(
        val line: Int,
        val id: String,
        val path: String,
        val kind: String,
        val stableKey: String,
        val unnecessary: Boolean,
        val archived: Boolean,
        val icon: String,
    ) {
        val parentPath: String
            get() = path.substringBeforeLast('/', "")
        val name: String
            get() = path.substringAfterLast('/')
    }

    data class Source(
        val id: String,
        val path: String,
        val kind: String,
        val stableKey: String,
        val unnecessary: Boolean,
        val archived: Boolean,
        val icon: String,
    )

    fun encode(rows: List<Source>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedWith(compareBy({ it.kind }, { it.path.lowercase(Locale.ROOT) }))
                .forEach { row ->
                    add(
                        listOf(
                            row.id,
                            row.path,
                            row.kind,
                            row.stableKey,
                            row.unnecessary.toString(),
                            row.archived.toString(),
                            row.icon,
                        ),
                    )
                }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            val id = value("id").ifEmpty { throw CsvParseException("Line $line: missing id") }
            val path = value("path").ifEmpty { throw CsvParseException("Line $line: missing path") }
            val kind = value("kind").lowercase(Locale.ROOT)
            if (kind != "income" && kind != "expense") {
                throw CsvParseException("Line $line: unknown category kind")
            }
            if (path.startsWith("/") || path.endsWith("/") || path.count { it == '/' } > 1) {
                throw CsvParseException("Line $line: invalid category path")
            }
            Row(
                line = line,
                id = id,
                path = path,
                kind = kind,
                stableKey = value("stable_key"),
                unnecessary = parseBoolean(value("unnecessary")),
                archived = parseBoolean(value("archived")),
                icon = value("icon"),
            )
        }
    }
}

/** Budgets CSV: the category path is the stable reference, the id is the version. */
object BudgetCsvCodec {

    val HEADERS = listOf(
        "id",
        "category_path",
        "amount",
        "currency",
        "effective_from",
        "closed_at",
    )

    data class Row(
        val line: Int,
        val id: String,
        val categoryPath: String,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val effectiveFrom: LocalDate,
        val closedAt: LocalDate?,
    )

    data class Source(
        val id: String,
        val categoryPath: String,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val effectiveFrom: String,
        val closedAt: String?,
    )

    fun encode(rows: List<Source>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedWith(compareBy({ it.categoryPath.lowercase(Locale.ROOT) }, { it.effectiveFrom }))
                .forEach { row ->
                    val currency = CurrencyCode.of(row.currency.value)
                    add(
                        listOf(
                            row.id,
                            row.categoryPath,
                            moneyText(row.amountMinor, currency),
                            row.currency.value,
                            row.effectiveFrom,
                            row.closedAt.orEmpty(),
                        ),
                    )
                }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            fun fail(reason: String): Nothing = throw CsvParseException("Line $line: $reason")

            val id = value("id").ifEmpty { fail("missing id") }
            val path = value("category_path").ifEmpty { fail("missing category") }
            val currency = parseCurrency(value("currency"), ::fail)
            val amount = parseMinor(value("amount"), currency, ::fail)
            if (amount <= 0L) fail("budget must be positive")
            val from = parseDate(value("effective_from"), ::fail)
            val closed = value("closed_at").takeIf { it.isNotEmpty() }?.let {
                parseDate(it, ::fail)
            }
            Row(line, id, path, amount, currency, from, closed)
        }
    }
}

/** Goals CSV: one row per goal, the target in major units. */
object GoalCsvCodec {

    val HEADERS = listOf("id", "name", "target", "currency", "target_date")

    data class Row(
        val line: Int,
        val id: String,
        val name: String,
        val targetMinor: Long,
        val currency: CurrencyCode,
        val targetDate: LocalDate?,
    )

    data class Source(
        val id: String,
        val name: String,
        val targetMinor: Long,
        val currency: CurrencyCode,
        val targetDate: String?,
    )

    fun encode(rows: List<Source>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { row ->
                val currency = CurrencyCode.of(row.currency.value)
                add(
                    listOf(
                        row.id,
                        row.name,
                        moneyText(row.targetMinor, currency),
                        row.currency.value,
                        row.targetDate.orEmpty(),
                    ),
                )
            }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            fun fail(reason: String): Nothing = throw CsvParseException("Line $line: $reason")

            val id = value("id").ifEmpty { fail("missing id") }
            val name = value("name").ifEmpty { fail("missing name") }
            val currency = parseCurrency(value("currency"), ::fail)
            val target = parseMinor(value("target"), currency, ::fail)
            if (target <= 0L) fail("target must be positive")
            val date = value("target_date").takeIf { it.isNotEmpty() }?.let {
                parseDate(it, ::fail)
            }
            Row(line, id, name, target, currency, date)
        }
    }
}

/** Goal contributions CSV: the log behind each goal, keyed by its own id. */
object GoalContributionCsvCodec {

    val HEADERS = listOf("id", "goal_id", "amount", "currency", "date", "note")

    data class Row(
        val line: Int,
        val id: String,
        val goalId: String,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val date: LocalDate,
        val note: String,
    )

    data class Source(
        val id: String,
        val goalId: String,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val date: String,
        val note: String,
    )

    fun encode(rows: List<Source>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedWith(compareBy({ it.goalId }, { it.date }, { it.id })).forEach { row ->
                val currency = CurrencyCode.of(row.currency.value)
                add(
                    listOf(
                        row.id,
                        row.goalId,
                        moneyText(row.amountMinor, currency),
                        row.currency.value,
                        row.date,
                        row.note,
                    ),
                )
            }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            fun fail(reason: String): Nothing = throw CsvParseException("Line $line: $reason")

            val id = value("id").ifEmpty { fail("missing id") }
            val goalId = value("goal_id").ifEmpty { fail("missing goal") }
            val currency = parseCurrency(value("currency"), ::fail)
            val amount = parseMinor(value("amount"), currency, ::fail)
            if (amount == 0L) fail("zero contribution")
            val date = parseDate(value("date"), ::fail)
            Row(line, id, goalId, amount, currency, date, value("note"))
        }
    }
}

/**
 * Combined goals CSV: each row is either a goal (`record=goal`) or one of its
 * contributions (`record=contribution`), so a single file carries both the
 * targets and the contribution log. Legacy goals-only files still import.
 */
object GoalBundleCsvCodec {

    val HEADERS = listOf(
        "record",
        "id",
        "goal_id",
        "name",
        "target",
        "currency",
        "target_date",
        "amount",
        "date",
        "note",
    )

    sealed interface Row {
        val line: Int
    }

    data class Goal(
        override val line: Int,
        val id: String,
        val name: String,
        val targetMinor: Long,
        val currency: CurrencyCode,
        val targetDate: LocalDate?,
    ) : Row

    data class Contribution(
        override val line: Int,
        val id: String,
        val goalId: String,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val date: LocalDate,
        val note: String,
    ) : Row

    data class GoalSource(
        val id: String,
        val name: String,
        val targetMinor: Long,
        val currency: CurrencyCode,
        val targetDate: String?,
    )

    data class ContributionSource(
        val id: String,
        val goalId: String,
        val amountMinor: Long,
        val currency: CurrencyCode,
        val date: String,
        val note: String,
    )

    fun isBundle(text: String): Boolean = runCatching {
        Csv.decode(text).headers.any { it.trim().equals("record", ignoreCase = true) }
    }.getOrDefault(false)

    fun encode(
        goals: List<GoalSource>,
        contributions: List<ContributionSource>,
    ): String = Csv.encode(
        buildList {
            add(HEADERS)
            goals.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { goal ->
                add(
                    listOf(
                        "goal",
                        goal.id,
                        "",
                        goal.name,
                        moneyText(goal.targetMinor, goal.currency),
                        goal.currency.value,
                        goal.targetDate.orEmpty(),
                        "",
                        "",
                        "",
                    ),
                )
            }
            contributions
                .sortedWith(compareBy({ it.goalId }, { it.date }, { it.id }))
                .forEach { contribution ->
                    add(
                        listOf(
                            "contribution",
                            contribution.id,
                            contribution.goalId,
                            "",
                            "",
                            contribution.currency.value,
                            "",
                            moneyText(contribution.amountMinor, contribution.currency),
                            contribution.date,
                            contribution.note,
                        ),
                    )
                }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexedNotNull { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            fun fail(reason: String): Nothing = throw CsvParseException("Line $line: $reason")
            when (value("record").lowercase(Locale.ROOT)) {
                "goal" -> {
                    val id = value("id").ifEmpty { fail("missing id") }
                    val name = value("name").ifEmpty { fail("missing name") }
                    val currency = parseCurrency(value("currency"), ::fail)
                    val target = parseMinor(value("target"), currency, ::fail)
                    if (target <= 0L) fail("target must be positive")
                    val date = value("target_date").takeIf { it.isNotEmpty() }?.let {
                        parseDate(it, ::fail)
                    }
                    Goal(line, id, name, target, currency, date)
                }

                "contribution" -> {
                    val id = value("id").ifEmpty { fail("missing id") }
                    val goalId = value("goal_id").ifEmpty { fail("missing goal") }
                    val currency = parseCurrency(value("currency"), ::fail)
                    val amount = parseMinor(value("amount"), currency, ::fail)
                    if (amount == 0L) fail("zero contribution")
                    val date = parseDate(value("date"), ::fail)
                    Contribution(line, id, goalId, amount, currency, date, value("note"))
                }

                else -> fail("unknown record")
            }
        }
    }
}

private fun columns(
    headers: List<String>,
    canonical: List<String>,
    optional: Set<String> = emptySet(),
): Map<String, Int> {
    val normalize = headers.map { it.trim().lowercase(Locale.ROOT) }
    return canonical.associateWith { field -> normalize.indexOf(field) }.also { map ->
        map.forEach { (field, index) ->
            if (index < 0 && field !in optional) throw CsvParseException("Missing column: $field")
        }
    }
}

private fun fieldValue(row: List<String>, columns: Map<String, Int>, field: String): String {
    val index = columns[field] ?: return ""
    return if (index in row.indices) row[index].trim() else ""
}

private fun parseCurrency(raw: String, fail: (String) -> Nothing): CurrencyCode =
    runCatching { CurrencyCode.of(raw) }.getOrElse { fail("invalid currency") }

private fun parseDate(raw: String, fail: (String) -> Nothing): LocalDate = try {
    LocalDate.parse(raw)
} catch (e: DateTimeParseException) {
    fail("invalid date")
}

private fun parseBoolean(raw: String): Boolean =
    raw.equals("true", ignoreCase = true) || raw == "1"

private fun parseMinor(
    raw: String,
    currency: CurrencyCode,
    fail: (String) -> Nothing,
): Long = runCatching {
    BigDecimal(raw.replace(" ", "").replace(',', '.'))
        .movePointRight(currency.fractionDigits)
        .setScale(0, RoundingMode.HALF_UP)
        .longValueExact()
}.getOrElse { fail("invalid amount") }

private fun moneyText(minor: Long, currency: CurrencyCode): String =
    BigDecimal(minor)
        .movePointLeft(currency.fractionDigits)
        .setScale(currency.fractionDigits, RoundingMode.UNNECESSARY)
        .toPlainString()

/** Labels CSV: the id keeps a re-import idempotent, the icon key is optional. */
object LabelCsvCodec {

    val HEADERS = listOf("id", "name", "icon")

    data class Row(val line: Int, val id: String, val name: String, val icon: String)

    data class Source(val id: String, val name: String, val icon: String)

    fun encode(rows: List<Source>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedBy { it.name.lowercase(Locale.ROOT) }.forEach { row ->
                add(listOf(row.id, row.name, row.icon))
            }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            val id = value("id").ifEmpty { throw CsvParseException("Line $line: missing id") }
            val name = value("name").ifEmpty { throw CsvParseException("Line $line: missing name") }
            Row(line, id, name, value("icon"))
        }
    }
}

/** Settings CSV: a plain key/value pair per row (base currency, thresholds). */
object SettingCsvCodec {

    val HEADERS = listOf("key", "value")

    data class Row(val line: Int, val key: String, val value: String)

    fun encode(rows: List<Pair<String, String>>): String = Csv.encode(
        buildList {
            add(HEADERS)
            rows.sortedBy { it.first }.forEach { (key, value) -> add(listOf(key, value)) }
        },
    )

    fun decode(text: String): List<Row> {
        val table = Csv.decode(text)
        val columns = columns(table.headers, HEADERS)
        return table.rows.mapIndexed { index, row ->
            val line = index + 2
            fun value(field: String) = fieldValue(row, columns, field)
            val key = value("key").ifEmpty { throw CsvParseException("Line $line: missing key") }
            Row(line, key, value("value"))
        }
    }
}
