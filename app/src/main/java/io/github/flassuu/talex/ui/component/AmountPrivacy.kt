package io.github.flassuu.talex.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.flassuu.talex.R
import io.github.flassuu.talex.core.money.Money
import io.github.flassuu.talex.core.money.MoneyFormat

/** Shown instead of a formatted amount while the privacy switch is on. */
const val HIDDEN_AMOUNT = "•••••"

/**
 * Carries the privacy switch to every screen without threading the flag through
 * each composable. Provided once in the unlocked shell.
 */
val LocalAmountsHidden = staticCompositionLocalOf { false }

/** The single way screens format money; masks the value when privacy is on. */
@Composable
fun formatMoney(money: Money): String =
    if (LocalAmountsHidden.current) HIDDEN_AMOUNT else MoneyFormat.format(money)

/**
 * Replaces the spoken text of a money label with "Amount hidden" while privacy
 * is on, so TalkBack never reads a masked balance as digits.
 */
@Composable
fun Modifier.amountSemantics(): Modifier {
    if (!LocalAmountsHidden.current) return this
    val label = stringResource(R.string.cd_amount_hidden)
    return semantics { contentDescription = label }
}
