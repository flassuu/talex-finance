package io.github.flassuu.talex.feature.insights

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.flassuu.talex.R
import io.github.flassuu.talex.domain.insights.Advice
import io.github.flassuu.talex.domain.insights.AdviceKind
import io.github.flassuu.talex.domain.insights.Alert
import io.github.flassuu.talex.domain.insights.AlertKind
import io.github.flassuu.talex.domain.insights.Motivation
import io.github.flassuu.talex.domain.insights.MotivationKind
import io.github.flassuu.talex.domain.insights.Prediction
import io.github.flassuu.talex.domain.insights.PredictionKind
import io.github.flassuu.talex.ui.component.formatMoney
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Localized message text for one insight, shared by the Insights feed and Overview. */
@Composable
internal fun insightAlertText(alert: Alert): String = when (alert.kind) {
    AlertKind.NEGATIVE_CASH_FLOW -> pluralStringResource(
        R.plurals.alert_negative_cash_flow,
        alert.months,
        alert.months,
    )

    AlertKind.NET_WORTH_DECLINE -> stringResource(R.string.alert_net_worth_decline, alert.months)
    AlertKind.BUDGET_EXCEEDED -> pluralStringResource(
        R.plurals.alert_budget_exceeded,
        alert.budgetCount,
        alert.budgetCount,
    )
    AlertKind.IDLE_CASH -> stringResource(R.string.alert_idle_cash, alert.accountName.orEmpty())
    AlertKind.RISKY_ALLOCATION -> stringResource(
        R.string.alert_risky_allocation,
        formatFraction(alert.share),
    )
}

@Composable
internal fun insightAdviceText(advice: Advice): String = when (advice.kind) {
    AdviceKind.RISING_CATEGORY -> stringResource(
        R.string.advice_rising_category,
        advice.categoryName.orEmpty(),
        formatFraction(advice.percent),
    )

    AdviceKind.UNBUDGETED_CATEGORY -> stringResource(
        R.string.advice_unbudgeted_category,
        advice.categoryName.orEmpty(),
        advice.amount?.let { formatMoney(it) }.orEmpty(),
    )

    AdviceKind.SAVINGS_RATE_TREND -> stringResource(
        R.string.advice_savings_rate,
        String.format(Locale.getDefault(), "%.1f", advice.points),
    )
}

@Composable
internal fun insightMotivationText(item: Motivation): String = when (item.kind) {
    MotivationKind.GOAL_COMPLETED -> stringResource(
        R.string.motivation_goal_completed,
        item.goalName.orEmpty(),
        formatPercentPoints(item.percent),
    )

    MotivationKind.GOAL_PROGRESS -> stringResource(
        R.string.motivation_goal_progress,
        formatPercentPoints(item.percent),
        item.goalName.orEmpty(),
    )

    MotivationKind.BUDGET_STREAK -> pluralStringResource(
        R.plurals.motivation_budget_streak,
        item.months,
        item.months,
    )

    MotivationKind.BUDGET_HEADROOM -> stringResource(
        R.string.motivation_budget_headroom,
        item.amount?.let { formatMoney(it) }.orEmpty(),
    )

    MotivationKind.SAVINGS_STREAK -> pluralStringResource(
        R.plurals.motivation_savings_streak,
        item.months,
        item.months,
    )

    MotivationKind.NET_WORTH_GROWTH -> stringResource(
        R.string.motivation_net_worth_growth,
        formatPercentPoints(item.percent),
        item.months,
    )
}

@Composable
internal fun insightPredictionText(item: Prediction): String = when (item.kind) {
    PredictionKind.GOAL_ETA -> {
        val name = item.goalName.orEmpty()
        if (item.etaDate != null) {
            stringResource(R.string.prediction_goal_eta_date, name, formatInsightDate(item.etaDate))
        } else {
            pluralStringResource(
                R.plurals.prediction_goal_eta,
                item.months,
                name,
                item.months,
            )
        }
    }

    PredictionKind.BUDGET_FORECAST -> stringResource(
        R.string.prediction_budget_forecast,
        item.categoryName.orEmpty(),
        item.amount?.let { formatMoney(it) }.orEmpty(),
    )

    PredictionKind.RECURRING_DUE -> pluralStringResource(
        R.plurals.prediction_recurring_due,
        item.count,
        item.count,
        item.amount?.let { formatMoney(it) }.orEmpty(),
    )
}

internal fun formatInsightDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))

/** A 0..1 share rendered as a percentage. */
private fun formatFraction(value: Double): String = percentText(value * 100)

/** A value already expressed in percentage points. */
private fun formatPercentPoints(value: Double): String = percentText(value)

/** Keeps one decimal below 10% so small goal progress does not read as 0%. */
private fun percentText(value: Double): String =
    if (value < 10.0) {
        String.format(Locale.getDefault(), "%.1f%%", value)
    } else {
        String.format(Locale.getDefault(), "%.0f%%", value)
    }
