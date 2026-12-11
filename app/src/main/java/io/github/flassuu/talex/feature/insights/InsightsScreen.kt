package io.github.flassuu.talex.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.domain.insights.Advice
import io.github.flassuu.talex.domain.insights.AdviceKind
import io.github.flassuu.talex.domain.insights.AdviceTone
import io.github.flassuu.talex.domain.insights.Alert
import io.github.flassuu.talex.domain.insights.AlertKind
import io.github.flassuu.talex.domain.insights.Motivation
import io.github.flassuu.talex.domain.insights.MotivationKind
import io.github.flassuu.talex.domain.insights.Prediction
import io.github.flassuu.talex.domain.insights.PredictionKind
import io.github.flassuu.talex.ui.component.EmptyStateCard
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.dockContentPadding
import io.github.flassuu.talex.ui.component.formatMoney
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The insight feed: local alerts, advice, motivation and forecasts in four
 * sections. Every message is derived on the device (ADR-0036, 8.10).
 */
@Composable
fun InsightsScreen(viewModel: InsightsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val insights = state.insights

    TalexScreen(title = stringResource(R.string.insights_title)) { padding ->
        if (insights.isEmpty) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.Insights,
                    title = stringResource(R.string.insights_empty),
                    message = stringResource(R.string.insights_feed_empty_hint),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = dockContentPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (insights.alerts.isNotEmpty()) {
                    item { SectionHeader(R.string.insights_alerts_section, insights.alerts.size) }
                    items(insights.alerts) { alert ->
                        AlertRow(alert)
                    }
                }
                if (insights.advice.isNotEmpty()) {
                    item { SectionHeader(R.string.insights_advice_section, insights.advice.size) }
                    items(insights.advice) { advice ->
                        AdviceRow(advice)
                    }
                }
                if (insights.motivation.isNotEmpty()) {
                    item { SectionHeader(R.string.insights_motivation_section, insights.motivation.size) }
                    items(insights.motivation) { item ->
                        MessageRow(
                            icon = Icons.Outlined.EmojiEvents,
                            container = MaterialTheme.colorScheme.primaryContainer,
                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                            text = motivationText(item),
                        )
                    }
                }
                if (insights.predictions.isNotEmpty()) {
                    item { SectionHeader(R.string.insights_predictions_section, insights.predictions.size) }
                    items(insights.predictions) { item ->
                        MessageRow(
                            icon = Icons.Outlined.Insights,
                            container = MaterialTheme.colorScheme.tertiaryContainer,
                            content = MaterialTheme.colorScheme.onTertiaryContainer,
                            text = predictionText(item),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(titleRes: Int, count: Int) {
    Text(
        text = stringResource(titleRes) + " · " + count,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun AlertRow(alert: Alert) {
    MessageRow(
        icon = Icons.Outlined.NotificationsActive,
        container = MaterialTheme.colorScheme.errorContainer,
        content = MaterialTheme.colorScheme.onErrorContainer,
        text = alertText(alert),
    )
}

@Composable
private fun MessageRow(
    icon: ImageVector,
    container: Color,
    content: Color,
    text: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.size(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = content,
            )
        }
    }
}

@Composable
private fun AdviceRow(advice: Advice) {
    val (container, content) = when (advice.tone) {
        AdviceTone.WARNING -> MaterialTheme.colorScheme.secondaryContainer to
            MaterialTheme.colorScheme.onSecondaryContainer
        AdviceTone.NEUTRAL, AdviceTone.POSITIVE -> MaterialTheme.colorScheme.surfaceContainerHigh to
            MaterialTheme.colorScheme.onSurface
    }
    MessageRow(
        icon = Icons.Outlined.Lightbulb,
        container = container,
        content = content,
        text = adviceText(advice),
    )
}

@Composable
private fun alertText(alert: Alert): String = when (alert.kind) {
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
private fun adviceText(advice: Advice): String = when (advice.kind) {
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
private fun motivationText(item: Motivation): String = when (item.kind) {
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
private fun predictionText(item: Prediction): String = when (item.kind) {
    PredictionKind.GOAL_ETA -> {
        val name = item.goalName.orEmpty()
        if (item.etaDate != null) {
            stringResource(R.string.prediction_goal_eta_date, name, formatDate(item.etaDate))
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

/** A 0..1 share rendered as a percenlabele. */
private fun formatFraction(value: Double): String = percentText(value * 100)

/** A value already expressed in percenlabele points. */
private fun formatPercentPoints(value: Double): String = percentText(value)

/** Keeps one decimal below 10% so small goal progress does not read as 0%. */
private fun percentText(value: Double): String =
    if (value < 10.0) {
        String.format(Locale.getDefault(), "%.1f%%", value)
    } else {
        String.format(Locale.getDefault(), "%.0f%%", value)
    }

private fun formatDate(date: java.time.LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
