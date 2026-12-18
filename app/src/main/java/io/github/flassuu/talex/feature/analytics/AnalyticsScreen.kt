package io.github.flassuu.talex.feature.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.flassuu.talex.R
import io.github.flassuu.talex.ui.component.CategoryShareBar
import io.github.flassuu.talex.ui.component.DockClearance
import io.github.flassuu.talex.ui.component.DonutChart
import io.github.flassuu.talex.ui.component.GroupedBarChart
import io.github.flassuu.talex.ui.component.LineChart
import io.github.flassuu.talex.ui.component.LocalAmountsHidden
import io.github.flassuu.talex.ui.component.MetricTile
import io.github.flassuu.talex.ui.component.PeriodSelector
import io.github.flassuu.talex.ui.component.SignedBarChart
import io.github.flassuu.talex.ui.component.TalexLoadingScreen
import io.github.flassuu.talex.ui.component.TalexScreen
import io.github.flassuu.talex.ui.component.categoryDisplayName
import io.github.flassuu.talex.ui.component.formatMoney
import io.github.flassuu.talex.ui.motion.TalexMotion

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val hidden = LocalAmountsHidden.current
    val chartHidden = stringResource(R.string.cd_chart_hidden)

    TalexScreen(title = stringResource(R.string.analytics_title)) { padding ->
        val data = state.data
        if (data == null) {
            TalexLoadingScreen(modifier = Modifier.padding(padding))
            return@TalexScreen
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + DockClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PeriodSelector(period = state.period, onPeriodChange = viewModel::setPeriod)

            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricTile(
                    title = stringResource(R.string.analytics_income),
                    value = formatMoney(data.totalIncome),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                MetricTile(
                    title = stringResource(R.string.analytics_expenses),
                    value = formatMoney(data.totalExpenses),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            MetricTile(
                title = stringResource(R.string.analytics_cash_flow_total),
                value = formatMoney(data.totalCashFlow),
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )

            if (data.incomplete) {
                Text(
                    text = stringResource(R.string.analytics_incomplete),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            ChartCard(title = stringResource(R.string.analytics_income_expenses)) {
                Legend()
                Spacer(Modifier.height(8.dp))
                GroupedBarChart(
                    values = data.points.map { it.income.amountMinor to it.expenses.amountMinor },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentDescription = if (hidden) {
                        chartHidden
                    } else {
                        stringResource(
                            R.string.cd_chart_income_expenses,
                            formatMoney(data.totalIncome),
                            formatMoney(data.totalExpenses),
                        )
                    },
                )
                Spacer(Modifier.height(4.dp))
                BucketLabels(data.points.map { it.label })
            }

            ChartCard(
                title = stringResource(R.string.analytics_cash_flow),
                metric = formatMoney(data.totalCashFlow),
            ) {
                SignedBarChart(
                    values = data.points.map { it.cashFlow.amountMinor },
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    contentDescription = if (hidden) {
                        chartHidden
                    } else {
                        stringResource(R.string.cd_chart_cash_flow, formatMoney(data.totalCashFlow))
                    },
                )
                Spacer(Modifier.height(4.dp))
                BucketLabels(data.points.map { it.label })
            }

            ChartCard(title = stringResource(R.string.analytics_categories)) {
                if (data.categories.isEmpty()) {
                    EmptyHint(stringResource(R.string.analytics_categories_empty))
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DonutChart(
                            values = data.categories.take(MAX_CATEGORIES).map { it.amount.amountMinor },
                            colors = data.categories.take(MAX_CATEGORIES).map { slice ->
                                Color(state.colors[slice.category.id] ?: 0xFFBDBDBD)
                            },
                            modifier = Modifier.size(160.dp),
                            contentDescription = if (hidden) {
                                chartHidden
                            } else {
                                stringResource(
                                    R.string.cd_chart_categories,
                                    data.categories.take(MAX_CATEGORIES).size,
                                )
                            },
                        )
                    }
                    val max = data.categories.maxOf { it.amount.amountMinor }.coerceAtLeast(1L)
                    data.categories.take(MAX_CATEGORIES).forEach { slice ->
                        val color = Color(state.colors[slice.category.id] ?: 0xFFBDBDBD)
                        val fraction by animateFloatAsState(
                            targetValue = slice.amount.amountMinor.toFloat() / max,
                            animationSpec = TalexMotion.SpatialDefault,
                            label = "categoryShare",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                            Text(
                                text = categoryDisplayName(slice.category),
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatMoney(slice.amount),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                        CategoryShareBar(
                            fraction = fraction,
                            color = color,
                            modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                        )
                    }
                }
            }

            ChartCard(
                title = stringResource(R.string.analytics_net_worth),
                metric = if (data.netWorth.all { it.isZero }) null else formatMoney(data.netWorth.last()),
            ) {
                if (data.netWorth.all { it.isZero }) {
                    EmptyHint(stringResource(R.string.analytics_net_worth_empty))
                } else {
                    LineChart(
                        values = data.netWorth.map { it.amountMinor },
                        modifier = Modifier.fillMaxWidth().height(110.dp),
                        contentDescription = if (hidden) {
                            chartHidden
                        } else {
                            stringResource(R.string.cd_chart_net_worth, formatMoney(data.netWorth.last()))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartCard(
    title: String,
    metric: String? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (metric != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = metric,
                    style = MaterialTheme.typography.displaySmall,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = 20.sp,
                        maxFontSize = 36.sp,
                        stepSize = 1.sp,
                    ),
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun Legend() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LegendDot(label = stringResource(R.string.analytics_income), color = MaterialTheme.colorScheme.primary)
        LegendDot(label = stringResource(R.string.analytics_expenses), color = MaterialTheme.colorScheme.tertiary)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Shows up to a handful of evenly spaced bucket labels under a chart. */
@Composable
private fun BucketLabels(labels: List<String>) {
    if (labels.isEmpty()) return
    val maxLabels = 5
    val step = ((labels.size - 1).coerceAtLeast(1)) / maxLabels + 1
    val shown = labels.filterIndexed { index, _ -> index % step == 0 || index == labels.lastIndex }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        shown.forEach {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private const val MAX_CATEGORIES = 10
