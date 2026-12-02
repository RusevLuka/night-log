package com.rusevluka.nightlog.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rusevluka.nightlog.data.SleepPreferences
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.domain.SleepStats
import com.rusevluka.nightlog.domain.StatsRange
import com.rusevluka.nightlog.ui.NightLogUiState
import com.rusevluka.nightlog.ui.components.SleepDurationBarChart
import com.rusevluka.nightlog.ui.components.SleepQualityTrendChart
import com.rusevluka.nightlog.ui.theme.CalmTeal
import com.rusevluka.nightlog.ui.theme.NightOutline
import com.rusevluka.nightlog.ui.theme.NightSurface
import com.rusevluka.nightlog.ui.theme.NightSurfaceElevated
import com.rusevluka.nightlog.ui.theme.StarlightPeriwinkle
import com.rusevluka.nightlog.ui.theme.TextMuted
import com.rusevluka.nightlog.ui.theme.TextSecondary
import com.rusevluka.nightlog.ui.theme.WarmAmber
import com.rusevluka.nightlog.ui.theme.qualityColor
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun StatsScreen(
    uiState: NightLogUiState,
    onSelectRange: (StatsRange) -> Unit,
    onUpdateGoal: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = uiState.selectedRangeStats

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Range selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sleep Insights",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatsRange.entries.forEach { range ->
                        val selected = uiState.selectedStatsRange == range
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRange(range) },
                            label = { Text(range.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StarlightPeriwinkle.copy(alpha = 0.22f),
                                selectedLabelColor = StarlightPeriwinkle
                            )
                        )
                    }
                }
            }
        }

        if (stats.sessionCount == 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = NightSurface,
                    border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No sleep data in this range",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Log a few nights of sleep to see duration charts, average bedtimes, and quality trends.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            title = "Avg Duration",
                            value = SleepFormatters.formatDuration(stats.averageDurationMinutes.roundToLong()),
                            subtitle = "Goal hit ${stats.goalMetPercent}% (${stats.goalMetCount}/${stats.sessionCount})",
                            icon = Icons.Rounded.Schedule,
                            accent = CalmTeal,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = "Avg Quality",
                            value = String.format(Locale.US, "%.1f / 5", stats.averageQuality),
                            subtitle = "${stats.sessionCount} night${if (stats.sessionCount == 1) "" else "s"} tracked",
                            icon = Icons.Rounded.Star,
                            accent = WarmAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            title = "Avg Bedtime",
                            value = stats.averageBedtimeMinuteOfDay?.let {
                                SleepFormatters.formatMinuteOfDay(it)
                            } ?: "--",
                            subtitle = "Shortest: ${SleepFormatters.formatDuration(stats.shortestSleepMinutes)}",
                            icon = Icons.Rounded.Bedtime,
                            accent = StarlightPeriwinkle,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = "Avg Wake-up",
                            value = stats.averageWakeMinuteOfDay?.let {
                                SleepFormatters.formatMinuteOfDay(it)
                            } ?: "--",
                            subtitle = "Longest: ${SleepFormatters.formatDuration(stats.longestSleepMinutes)}",
                            icon = Icons.Rounded.WbSunny,
                            accent = WarmAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Duration Bar Chart
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = NightSurface,
                    border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SleepDurationBarChart(
                        sessions = stats.chartSessions,
                        goalMinutes = uiState.sleepGoalMinutes,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            // Quality Trend Line Chart
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = NightSurface,
                    border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SleepQualityTrendChart(
                        sessions = stats.chartSessions,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }

            // Quality Breakdown
            item {
                QualityDistributionCard(stats = stats)
            }

            // Sleep Factor Correlations
            if (stats.tagInsights.isNotEmpty()) {
                item {
                    TagInsightsCard(stats = stats)
                }
            }
        }

        // Daily Sleep Goal Setting Card (always visible)
        item {
            SleepGoalCard(
                goalMinutes = uiState.sleepGoalMinutes,
                onUpdateGoal = onUpdateGoal
            )
        }
    }
}

@Composable
private fun StatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NightSurface,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun QualityDistributionCard(stats: SleepStats) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NightSurface,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Quality Breakdown",
                style = MaterialTheme.typography.titleMedium
            )

            for (rating in 5 downTo 1) {
                val count = stats.qualityDistribution[rating] ?: 0
                val fraction = if (stats.sessionCount > 0) {
                    count.toFloat() / stats.sessionCount.toFloat()
                } else {
                    0f
                }
                val accent = qualityColor(rating)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "$rating★ ${SleepFormatters.qualityLabel(rating)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.weight(0.32f)
                    )
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .weight(0.56f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = accent,
                        trackColor = NightSurfaceElevated,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.12f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TagInsightsCard(stats: SleepStats) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NightSurface,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Sleep Factors & Quality",
                style = MaterialTheme.typography.titleMedium
            )

            stats.tagInsights.take(6).forEach { insight ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = insight.tag.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${insight.count} night${if (insight.count == 1) "" else "s"} · avg ${SleepFormatters.formatDuration(insight.averageDurationMinutes.roundToLong())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    val roundedRating = insight.averageQuality.roundToInt().coerceIn(1, 5)
                    val accent = qualityColor(roundedRating)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f★", insight.averageQuality),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepGoalCard(
    goalMinutes: Int,
    onUpdateGoal: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NightSurface,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = CalmTeal,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Nightly Sleep Goal",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = SleepFormatters.formatDuration(goalMinutes.toLong()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CalmTeal
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = { onUpdateGoal(goalMinutes - 15) },
                    enabled = goalMinutes > SleepPreferences.MIN_SLEEP_GOAL_MINUTES
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease goal by 15 minutes"
                    )
                }
                FilledTonalIconButton(
                    onClick = { onUpdateGoal(goalMinutes + 15) },
                    enabled = goalMinutes < SleepPreferences.MAX_SLEEP_GOAL_MINUTES
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase goal by 15 minutes"
                    )
                }
            }
        }
    }
}
