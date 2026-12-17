package io.github.flassuu.talex.ui.component

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DesignServices
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.DirectionsBoat
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalMall
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.LocalPizza
import androidx.compose.material.icons.outlined.LunchDining
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Museum
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.AccountBalanceWallet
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
        TalexIcon.LUNCH -> Icons.Outlined.LunchDining
        TalexIcon.DINNER -> Icons.Outlined.DinnerDining
        TalexIcon.PIZZA -> Icons.Outlined.LocalPizza
        TalexIcon.DRINK -> Icons.Outlined.LocalDrink
        TalexIcon.HOME -> Icons.Outlined.Home
        TalexIcon.UTILITIES -> Icons.Outlined.Bolt
        TalexIcon.WATER -> Icons.Outlined.WaterDrop
        TalexIcon.CLEANING -> Icons.Outlined.CleaningServices
        TalexIcon.FURNITURE -> Icons.Outlined.Chair
        TalexIcon.LIGHT -> Icons.Outlined.Lightbulb
        TalexIcon.INTERNET -> Icons.Outlined.Wifi
        TalexIcon.TRANSPORT -> Icons.Outlined.DirectionsBus
        TalexIcon.CAR -> Icons.Outlined.DirectionsCar
        TalexIcon.TRAIN -> Icons.Outlined.Train
        TalexIcon.BIKE -> Icons.Outlined.DirectionsBike
        TalexIcon.FUEL -> Icons.Outlined.LocalGasStation
        TalexIcon.WALK -> Icons.Outlined.DirectionsWalk
        TalexIcon.PARKING -> Icons.Outlined.LocalParking
        TalexIcon.BOAT -> Icons.Outlined.DirectionsBoat
        TalexIcon.SHOPPING -> Icons.Outlined.ShoppingBag
        TalexIcon.CLOTHES -> Icons.Outlined.Checkroom
        TalexIcon.STORE -> Icons.Outlined.Storefront
        TalexIcon.GIFTS -> Icons.Outlined.CardGiftcard
        TalexIcon.BASKET -> Icons.Outlined.ShoppingBasket
        TalexIcon.MALL -> Icons.Outlined.LocalMall
        TalexIcon.SELL -> Icons.Outlined.Sell
        TalexIcon.HEALTH -> Icons.Outlined.MedicalServices
        TalexIcon.PHARMACY -> Icons.Outlined.LocalPharmacy
        TalexIcon.FITNESS -> Icons.Outlined.FitnessCenter
        TalexIcon.HOSPITAL -> Icons.Outlined.LocalHospital
        TalexIcon.MEDICATION -> Icons.Outlined.Medication
        TalexIcon.SPA -> Icons.Outlined.Spa
        TalexIcon.SELF_CARE -> Icons.Outlined.SelfImprovement
        TalexIcon.ENTERTAINMENT -> Icons.Outlined.Theaters
        TalexIcon.SPORTS -> Icons.Outlined.SportsSoccer
        TalexIcon.TRAVEL -> Icons.Outlined.Flight
        TalexIcon.PETS -> Icons.Outlined.Pets
        TalexIcon.MOVIE -> Icons.Outlined.Movie
        TalexIcon.MUSIC -> Icons.Outlined.MusicNote
        TalexIcon.GAMES -> Icons.Outlined.SportsEsports
        TalexIcon.BEACH -> Icons.Outlined.BeachAccess
        TalexIcon.MUSEUM -> Icons.Outlined.Museum
        TalexIcon.PARK -> Icons.Outlined.Park
        TalexIcon.BILLS -> Icons.Outlined.ReceiptLong
        TalexIcon.SALARY -> Icons.Outlined.Payments
        TalexIcon.INVESTMENT -> Icons.Outlined.TrendingUp
        TalexIcon.SAVINGS -> Icons.Outlined.Savings
        TalexIcon.BANK -> Icons.Outlined.AccountBalance
        TalexIcon.CARD -> Icons.Outlined.CreditCard
        TalexIcon.EXCHANGE -> Icons.Outlined.CurrencyExchange
        TalexIcon.SUBSCRIPTIONS -> Icons.Outlined.Repeat
        TalexIcon.WALLET -> Icons.Outlined.AccountBalanceWallet
        TalexIcon.PIE -> Icons.Outlined.PieChart
        TalexIcon.BAR -> Icons.Outlined.BarChart
        TalexIcon.PAID -> Icons.Outlined.Paid
        TalexIcon.QUOTE -> Icons.Outlined.RequestQuote
        TalexIcon.WORK -> Icons.Outlined.Work
        TalexIcon.EDUCATION -> Icons.Outlined.School
        TalexIcon.BUSINESS -> Icons.Outlined.BusinessCenter
        TalexIcon.CODE -> Icons.Outlined.Code
        TalexIcon.COMPUTER -> Icons.Outlined.Computer
        TalexIcon.DESIGN -> Icons.Outlined.DesignServices
        TalexIcon.OTHER -> Icons.Outlined.Category
        TalexIcon.FAVORITE -> Icons.Outlined.Favorite
        TalexIcon.STAR -> Icons.Outlined.Star
        TalexIcon.BOOKMARK -> Icons.Outlined.Bookmark
        TalexIcon.FLAG -> Icons.Outlined.Flag
        TalexIcon.LABEL -> Icons.Outlined.Label
        TalexIcon.BOOK -> Icons.Outlined.MenuBook
    }

@get:StringRes
val TalexIcon.labelRes: Int
    get() = when (this) {
        TalexIcon.FOOD -> R.string.icon_food
        TalexIcon.CAFE -> R.string.icon_cafe
        TalexIcon.GROCERIES -> R.string.icon_groceries
        TalexIcon.FASTFOOD -> R.string.icon_fastfood
        TalexIcon.LUNCH -> R.string.icon_lunch
        TalexIcon.DINNER -> R.string.icon_dinner
        TalexIcon.PIZZA -> R.string.icon_pizza
        TalexIcon.DRINK -> R.string.icon_drink
        TalexIcon.HOME -> R.string.icon_home
        TalexIcon.UTILITIES -> R.string.icon_utilities
        TalexIcon.WATER -> R.string.icon_water
        TalexIcon.CLEANING -> R.string.icon_cleaning
        TalexIcon.FURNITURE -> R.string.icon_furniture
        TalexIcon.LIGHT -> R.string.icon_light
        TalexIcon.INTERNET -> R.string.icon_internet
        TalexIcon.TRANSPORT -> R.string.icon_transport
        TalexIcon.CAR -> R.string.icon_car
        TalexIcon.TRAIN -> R.string.icon_train
        TalexIcon.BIKE -> R.string.icon_bike
        TalexIcon.FUEL -> R.string.icon_fuel
        TalexIcon.WALK -> R.string.icon_walk
        TalexIcon.PARKING -> R.string.icon_parking
        TalexIcon.BOAT -> R.string.icon_boat
        TalexIcon.SHOPPING -> R.string.icon_shopping
        TalexIcon.CLOTHES -> R.string.icon_clothes
        TalexIcon.STORE -> R.string.icon_store
        TalexIcon.GIFTS -> R.string.icon_gifts
        TalexIcon.BASKET -> R.string.icon_basket
        TalexIcon.MALL -> R.string.icon_mall
        TalexIcon.SELL -> R.string.icon_sell
        TalexIcon.HEALTH -> R.string.icon_health
        TalexIcon.PHARMACY -> R.string.icon_pharmacy
        TalexIcon.FITNESS -> R.string.icon_fitness
        TalexIcon.HOSPITAL -> R.string.icon_hospital
        TalexIcon.MEDICATION -> R.string.icon_medication
        TalexIcon.SPA -> R.string.icon_spa
        TalexIcon.SELF_CARE -> R.string.icon_selfcare
        TalexIcon.ENTERTAINMENT -> R.string.icon_entertainment
        TalexIcon.SPORTS -> R.string.icon_sports
        TalexIcon.TRAVEL -> R.string.icon_travel
        TalexIcon.PETS -> R.string.icon_pets
        TalexIcon.MOVIE -> R.string.icon_movie
        TalexIcon.MUSIC -> R.string.icon_music
        TalexIcon.GAMES -> R.string.icon_games
        TalexIcon.BEACH -> R.string.icon_beach
        TalexIcon.MUSEUM -> R.string.icon_museum
        TalexIcon.PARK -> R.string.icon_park
        TalexIcon.BILLS -> R.string.icon_bills
        TalexIcon.SALARY -> R.string.icon_salary
        TalexIcon.INVESTMENT -> R.string.icon_investment
        TalexIcon.SAVINGS -> R.string.icon_savings
        TalexIcon.BANK -> R.string.icon_bank
        TalexIcon.CARD -> R.string.icon_card
        TalexIcon.EXCHANGE -> R.string.icon_exchange
        TalexIcon.SUBSCRIPTIONS -> R.string.icon_subscriptions
        TalexIcon.WALLET -> R.string.icon_wallet
        TalexIcon.PIE -> R.string.icon_pie
        TalexIcon.BAR -> R.string.icon_bar
        TalexIcon.PAID -> R.string.icon_paid
        TalexIcon.QUOTE -> R.string.icon_quote
        TalexIcon.WORK -> R.string.icon_work
        TalexIcon.EDUCATION -> R.string.icon_education
        TalexIcon.BUSINESS -> R.string.icon_business
        TalexIcon.CODE -> R.string.icon_code
        TalexIcon.COMPUTER -> R.string.icon_computer
        TalexIcon.DESIGN -> R.string.icon_design
        TalexIcon.OTHER -> R.string.icon_other
        TalexIcon.FAVORITE -> R.string.icon_favorite
        TalexIcon.STAR -> R.string.icon_star
        TalexIcon.BOOKMARK -> R.string.icon_bookmark
        TalexIcon.FLAG -> R.string.icon_flag
        TalexIcon.LABEL -> R.string.icon_label
        TalexIcon.BOOK -> R.string.icon_book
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
