package io.github.flassuu.talex.core.navigation

/**
 * A transaction type that can appear as a sector of the quick-add fan (ADR-0046).
 *
 * The set is presentation chrome: it is stored in plaintext preferences and never
 * affects the ledger. [key] is the persisted form and doubles as the entry-route
 * argument (`entry_new/{type}`), except for transfers, which have their own route.
 */
enum class QuickAddType(val key: String) {
    EXPENSE("EXPENSE"),
    INCOME("INCOME"),
    SPLIT("SPLIT"),
    TRANSFER("TRANSFER"),
    REFUND("REFUND"),
    ;

    companion object {
        /** The shipped fan: four sectors, left to right, as in the owner's sketch. */
        val DEFAULT_ORDER: List<QuickAddType> = listOf(TRANSFER, EXPENSE, INCOME, REFUND)

        /** A fan has at least two and at most five sectors. */
        const val MIN_SECTORS = 2
        const val MAX_SECTORS = 5

        fun fromKey(key: String?): QuickAddType? = entries.firstOrNull { it.key == key }

        /**
         * Normalizes a persisted key list: unknown keys are dropped, duplicates
         * collapse, and the result is padded from the default order until it has
         * [MIN_SECTORS] entries and truncated to [MAX_SECTORS].
         */
        fun sanitize(keys: List<String>): List<QuickAddType> {
            val resolved = mutableListOf<QuickAddType>()
            keys.forEach { key ->
                val type = fromKey(key) ?: return@forEach
                if (type !in resolved && resolved.size < MAX_SECTORS) resolved.add(type)
            }
            DEFAULT_ORDER.forEach { type ->
                if (resolved.size < MIN_SECTORS && type !in resolved) resolved.add(type)
            }
            entries.forEach { type ->
                if (resolved.size < MIN_SECTORS && type !in resolved) resolved.add(type)
            }
            return resolved
        }
    }
}
