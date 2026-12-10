package io.github.flassuu.talex.core.appearance

/**
 * The curated category icon set (Phase 9.3). Keys are persisted in the nullable
 * `categories.icon` column, so they must stay stable; labels are UI-only and the
 * glyph comes from the Material icon set in the UI layer.
 */
enum class CategoryIcon(val key: String) {
    FOOD("food"),
    CAFE("cafe"),
    GROCERIES("groceries"),
    TRANSPORT("transport"),
    CAR("car"),
    HOME("home"),
    BILLS("bills"),
    SHOPPING("shopping"),
    CLOTHES("clothes"),
    HEALTH("health"),
    FITNESS("fitness"),
    EDUCATION("education"),
    ENTERTAINMENT("entertainment"),
    TRAVEL("travel"),
    SUBSCRIPTIONS("subscriptions"),
    GIFTS("gifts"),
    PETS("pets"),
    SALARY("salary"),
    WORK("work"),
    INVESTMENT("investment"),
    SAVINGS("savings"),
    OTHER("other"),
    ;

    companion object {
        fun fromKey(key: String?): CategoryIcon? = entries.firstOrNull { it.key == key }
    }
}
