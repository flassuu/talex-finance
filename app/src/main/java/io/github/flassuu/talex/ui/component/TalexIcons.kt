package io.github.flassuu.talex.ui.component

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalPharmacy
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.IconGroup
import io.github.flassuu.talex.core.appearance.TalexIcon

/** The vector for a persisted icon key; `null` keeps the colour-only tile. */
val TalexIcon.vector: ImageVector
    get() = when (this) {
        TalexIcon.FOOD -> Icons.Outlined.Restaurant
        TalexIcon.CAFE -> Icons.Outlined.LocalCafe
        TalexIcon.GROCERIES -> Icons.Outlined.ShoppingCart
        TalexIcon.FASTFOOD -> Icons.Outlined.Fastfood
        TalexIcon.HOME -> Icons.Outlined.Home
        TalexIcon.UTILITIES -> Icons.Outlined.Bolt
        TalexIcon.WATER -> Icons.Outlined.WaterDrop
        TalexIcon.TRANSPORT -> Icons.Outlined.DirectionsBus
        TalexIcon.CAR -> Icons.Outlined.DirectionsCar
        TalexIcon.TRAIN -> Icons.Outlined.Train
        TalexIcon.BIKE -> Icons.Outlined.DirectionsBike
        TalexIcon.FUEL -> Icons.Outlined.LocalGasStation
        TalexIcon.SHOPPING -> Icons.Outlined.ShoppingBag
        TalexIcon.CLOTHES -> Icons.Outlined.Checkroom
        TalexIcon.STORE -> Icons.Outlined.Storefront
        TalexIcon.GIFTS -> Icons.Outlined.CardGiftcard
        TalexIcon.HEALTH -> Icons.Outlined.MedicalServices
        TalexIcon.PHARMACY -> Icons.Outlined.LocalPharmacy
        TalexIcon.FITNESS -> Icons.Outlined.FitnessCenter
        TalexIcon.ENTERTAINMENT -> Icons.Outlined.Theaters
        TalexIcon.SPORTS -> Icons.Outlined.SportsSoccer
        TalexIcon.TRAVEL -> Icons.Outlined.Flight
        TalexIcon.PETS -> Icons.Outlined.Pets
        TalexIcon.BILLS -> Icons.Outlined.ReceiptLong
        TalexIcon.SALARY -> Icons.Outlined.Payments
        TalexIcon.INVESTMENT -> Icons.Outlined.TrendingUp
        TalexIcon.SAVINGS -> Icons.Outlined.Savings
        TalexIcon.BANK -> Icons.Outlined.AccountBalance
        TalexIcon.CARD -> Icons.Outlined.CreditCard
        TalexIcon.EXCHANGE -> Icons.Outlined.CurrencyExchange
        TalexIcon.SUBSCRIPTIONS -> Icons.Outlined.Repeat
        TalexIcon.WORK -> Icons.Outlined.Work
        TalexIcon.EDUCATION -> Icons.Outlined.School
        TalexIcon.OTHER -> Icons.Outlined.Category
        TalexIcon.FAVORITE -> Icons.Outlined.Favorite
    }

@get:StringRes
val TalexIcon.labelRes: Int
    get() = when (this) {
        TalexIcon.FOOD -> R.string.icon_food
        TalexIcon.CAFE -> R.string.icon_cafe
        TalexIcon.GROCERIES -> R.string.icon_groceries
        TalexIcon.FASTFOOD -> R.string.icon_fastfood
        TalexIcon.HOME -> R.string.icon_home
        TalexIcon.UTILITIES -> R.string.icon_utilities
        TalexIcon.WATER -> R.string.icon_water
        TalexIcon.TRANSPORT -> R.string.icon_transport
        TalexIcon.CAR -> R.string.icon_car
        TalexIcon.TRAIN -> R.string.icon_train
        TalexIcon.BIKE -> R.string.icon_bike
        TalexIcon.FUEL -> R.string.icon_fuel
        TalexIcon.SHOPPING -> R.string.icon_shopping
        TalexIcon.CLOTHES -> R.string.icon_clothes
        TalexIcon.STORE -> R.string.icon_store
        TalexIcon.GIFTS -> R.string.icon_gifts
        TalexIcon.HEALTH -> R.string.icon_health
        TalexIcon.PHARMACY -> R.string.icon_pharmacy
        TalexIcon.FITNESS -> R.string.icon_fitness
        TalexIcon.ENTERTAINMENT -> R.string.icon_entertainment
        TalexIcon.SPORTS -> R.string.icon_sports
        TalexIcon.TRAVEL -> R.string.icon_travel
        TalexIcon.PETS -> R.string.icon_pets
        TalexIcon.BILLS -> R.string.icon_bills
        TalexIcon.SALARY -> R.string.icon_salary
        TalexIcon.INVESTMENT -> R.string.icon_investment
        TalexIcon.SAVINGS -> R.string.icon_savings
        TalexIcon.BANK -> R.string.icon_bank
        TalexIcon.CARD -> R.string.icon_card
        TalexIcon.EXCHANGE -> R.string.icon_exchange
        TalexIcon.SUBSCRIPTIONS -> R.string.icon_subscriptions
        TalexIcon.WORK -> R.string.icon_work
        TalexIcon.EDUCATION -> R.string.icon_education
        TalexIcon.OTHER -> R.string.icon_other
        TalexIcon.FAVORITE -> R.string.icon_favorite
    }

@get:StringRes
val IconGroup.labelRes: Int
    get() = when (this) {
        IconGroup.FOOD -> R.string.icon_group_food
        IconGroup.HOME -> R.string.icon_group_home
        IconGroup.TRANSPORT -> R.string.icon_group_transport
        IconGroup.SHOPPING -> R.string.icon_group_shopping
        IconGroup.HEALTH -> R.string.icon_group_health
        IconGroup.LEISURE -> R.string.icon_group_leisure
        IconGroup.FINANCE -> R.string.icon_group_finance
        IconGroup.WORK -> R.string.icon_group_work
        IconGroup.OTHER -> R.string.icon_group_other
    }

/** Resolves a persisted key to its vector, or `null` when unset or unknown. */
fun talexIconVector(key: String?): ImageVector? = TalexIcon.fromKey(key)?.vector
