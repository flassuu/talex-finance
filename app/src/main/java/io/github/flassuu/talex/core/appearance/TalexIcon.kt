package io.github.flassuu.talex.core.appearance

/** The sections of the shared icon picker. */
enum class IconGroup {
    FOOD,
    HOME,
    TRANSPORT,
    SHOPPING,
    HEALTH,
    LEISURE,
    FINANCE,
    WORK,
    OTHER,
}

/**
 * The curated icon set shared by categories, accounts and labels. Keys are
 * persisted in the encrypted database, so they must stay stable; labels and
 * glyphs live in the UI layer.
 */
enum class TalexIcon(val key: String, val group: IconGroup) {
    FOOD("food", IconGroup.FOOD),
    CAFE("cafe", IconGroup.FOOD),
    GROCERIES("groceries", IconGroup.FOOD),
    FASTFOOD("fastfood", IconGroup.FOOD),
    LUNCH("lunch", IconGroup.FOOD),
    DINNER("dinner", IconGroup.FOOD),
    PIZZA("pizza", IconGroup.FOOD),
    DRINK("drink", IconGroup.FOOD),

    HOME("home", IconGroup.HOME),
    UTILITIES("utilities", IconGroup.HOME),
    WATER("water", IconGroup.HOME),
    CLEANING("cleaning", IconGroup.HOME),
    FURNITURE("furniture", IconGroup.HOME),
    LIGHT("light", IconGroup.HOME),
    INTERNET("internet", IconGroup.HOME),

    TRANSPORT("transport", IconGroup.TRANSPORT),
    CAR("car", IconGroup.TRANSPORT),
    TRAIN("train", IconGroup.TRANSPORT),
    BIKE("bike", IconGroup.TRANSPORT),
    FUEL("fuel", IconGroup.TRANSPORT),
    WALK("walk", IconGroup.TRANSPORT),
    PARKING("parking", IconGroup.TRANSPORT),
    BOAT("boat", IconGroup.TRANSPORT),

    SHOPPING("shopping", IconGroup.SHOPPING),
    CLOTHES("clothes", IconGroup.SHOPPING),
    STORE("store", IconGroup.SHOPPING),
    GIFTS("gifts", IconGroup.SHOPPING),
    BASKET("basket", IconGroup.SHOPPING),
    MALL("mall", IconGroup.SHOPPING),
    SELL("sell", IconGroup.SHOPPING),

    HEALTH("health", IconGroup.HEALTH),
    PHARMACY("pharmacy", IconGroup.HEALTH),
    FITNESS("fitness", IconGroup.HEALTH),
    HOSPITAL("hospital", IconGroup.HEALTH),
    MEDICATION("medication", IconGroup.HEALTH),
    SPA("spa", IconGroup.HEALTH),
    SELF_CARE("selfcare", IconGroup.HEALTH),

    ENTERTAINMENT("entertainment", IconGroup.LEISURE),
    SPORTS("sports", IconGroup.LEISURE),
    TRAVEL("travel", IconGroup.LEISURE),
    PETS("pets", IconGroup.LEISURE),
    MOVIE("movie", IconGroup.LEISURE),
    MUSIC("music", IconGroup.LEISURE),
    GAMES("games", IconGroup.LEISURE),
    BEACH("beach", IconGroup.LEISURE),
    MUSEUM("museum", IconGroup.LEISURE),
    PARK("park", IconGroup.LEISURE),

    BILLS("bills", IconGroup.FINANCE),
    SALARY("salary", IconGroup.FINANCE),
    INVESTMENT("investment", IconGroup.FINANCE),
    SAVINGS("savings", IconGroup.FINANCE),
    BANK("bank", IconGroup.FINANCE),
    CARD("card", IconGroup.FINANCE),
    EXCHANGE("exchange", IconGroup.FINANCE),
    SUBSCRIPTIONS("subscriptions", IconGroup.FINANCE),
    WALLET("wallet", IconGroup.FINANCE),
    PIE("pie", IconGroup.FINANCE),
    BAR("bar", IconGroup.FINANCE),
    PAID("paid", IconGroup.FINANCE),
    QUOTE("quote", IconGroup.FINANCE),

    WORK("work", IconGroup.WORK),
    EDUCATION("education", IconGroup.WORK),
    BUSINESS("business", IconGroup.WORK),
    CODE("code", IconGroup.WORK),
    COMPUTER("computer", IconGroup.WORK),
    DESIGN("design", IconGroup.WORK),

    OTHER("other", IconGroup.OTHER),
    FAVORITE("favorite", IconGroup.OTHER),
    STAR("star", IconGroup.OTHER),
    BOOKMARK("bookmark", IconGroup.OTHER),
    FLAG("flag", IconGroup.OTHER),
    LABEL("label", IconGroup.OTHER),
    BOOK("book", IconGroup.OTHER),
    ;

    companion object {
        fun fromKey(key: String?): TalexIcon? = entries.firstOrNull { it.key == key }

        fun grouped(): List<Pair<IconGroup, List<TalexIcon>>> =
            IconGroup.entries.map { group -> group to entries.filter { it.group == group } }
    }
}
