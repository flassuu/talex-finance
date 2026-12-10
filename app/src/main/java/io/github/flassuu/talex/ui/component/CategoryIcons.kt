package io.github.flassuu.talex.ui.component

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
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
import androidx.compose.material.icons.outlined.Theaters
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.appearance.CategoryIcon

/** The vector for a persisted category icon key; `null` keeps the colour tile. */
val CategoryIcon.vector: ImageVector
    get() = when (this) {
        CategoryIcon.FOOD -> Icons.Outlined.Restaurant
        CategoryIcon.CAFE -> Icons.Outlined.LocalCafe
        CategoryIcon.GROCERIES -> Icons.Outlined.ShoppingCart
        CategoryIcon.TRANSPORT -> Icons.Outlined.DirectionsBus
        CategoryIcon.CAR -> Icons.Outlined.DirectionsCar
        CategoryIcon.HOME -> Icons.Outlined.Home
        CategoryIcon.BILLS -> Icons.Outlined.ReceiptLong
        CategoryIcon.SHOPPING -> Icons.Outlined.ShoppingBag
        CategoryIcon.CLOTHES -> Icons.Outlined.Checkroom
        CategoryIcon.HEALTH -> Icons.Outlined.MedicalServices
        CategoryIcon.FITNESS -> Icons.Outlined.FitnessCenter
        CategoryIcon.EDUCATION -> Icons.Outlined.School
        CategoryIcon.ENTERTAINMENT -> Icons.Outlined.Theaters
        CategoryIcon.TRAVEL -> Icons.Outlined.Flight
        CategoryIcon.SUBSCRIPTIONS -> Icons.Outlined.Repeat
        CategoryIcon.GIFTS -> Icons.Outlined.CardGiftcard
        CategoryIcon.PETS -> Icons.Outlined.Pets
        CategoryIcon.SALARY -> Icons.Outlined.Payments
        CategoryIcon.WORK -> Icons.Outlined.Work
        CategoryIcon.INVESTMENT -> Icons.Outlined.TrendingUp
        CategoryIcon.SAVINGS -> Icons.Outlined.Savings
        CategoryIcon.OTHER -> Icons.Outlined.Category
    }

@get:StringRes
val CategoryIcon.labelRes: Int
    get() = when (this) {
        CategoryIcon.FOOD -> R.string.category_icon_food
        CategoryIcon.CAFE -> R.string.category_icon_cafe
        CategoryIcon.GROCERIES -> R.string.category_icon_groceries
        CategoryIcon.TRANSPORT -> R.string.category_icon_transport
        CategoryIcon.CAR -> R.string.category_icon_car
        CategoryIcon.HOME -> R.string.category_icon_home
        CategoryIcon.BILLS -> R.string.category_icon_bills
        CategoryIcon.SHOPPING -> R.string.category_icon_shopping
        CategoryIcon.CLOTHES -> R.string.category_icon_clothes
        CategoryIcon.HEALTH -> R.string.category_icon_health
        CategoryIcon.FITNESS -> R.string.category_icon_fitness
        CategoryIcon.EDUCATION -> R.string.category_icon_education
        CategoryIcon.ENTERTAINMENT -> R.string.category_icon_entertainment
        CategoryIcon.TRAVEL -> R.string.category_icon_travel
        CategoryIcon.SUBSCRIPTIONS -> R.string.category_icon_subscriptions
        CategoryIcon.GIFTS -> R.string.category_icon_gifts
        CategoryIcon.PETS -> R.string.category_icon_pets
        CategoryIcon.SALARY -> R.string.category_icon_salary
        CategoryIcon.WORK -> R.string.category_icon_work
        CategoryIcon.INVESTMENT -> R.string.category_icon_investment
        CategoryIcon.SAVINGS -> R.string.category_icon_savings
        CategoryIcon.OTHER -> R.string.category_icon_other
    }

/** Resolves a persisted key to its vector, or `null` when unset or unknown. */
fun categoryIconVector(key: String?): ImageVector? = CategoryIcon.fromKey(key)?.vector
