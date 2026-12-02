package com.rusevluka.nightlog.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rusevluka.nightlog.data.SleepSessionEntity
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.ui.HistoryFilter
import com.rusevluka.nightlog.ui.NightLogUiState
import com.rusevluka.nightlog.ui.components.QualityBadge
import com.rusevluka.nightlog.ui.components.QualityStarsRow
import com.rusevluka.nightlog.ui.theme.CalmTeal
import com.rusevluka.nightlog.ui.theme.NightOutline
import com.rusevluka.nightlog.ui.theme.NightSurface
import com.rusevluka.nightlog.ui.theme.NightSurfaceElevated
import com.rusevluka.nightlog.ui.theme.StarlightPeriwinkle
import com.rusevluka.nightlog.ui.theme.TextMuted
import com.rusevluka.nightlog.ui.theme.TextSecondary
import com.rusevluka.nightlog.ui.theme.WarmAmber
import java.time.ZoneId

@Composable
fun HistoryScreen(
    uiState: NightLogUiState,
    onSelectFilter: (HistoryFilter) -> Unit,
    onEditSession: (SleepSessionEntity) -> Unit,
    onAddManual: () -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val zone = remember { ZoneId.systemDefault() }
    val filtered = uiState.filteredHistory
    val grouped = remember(filtered) {
        filtered.groupBy { SleepFormatters.formatMonthHeader(it.wakeEndEpochMillis, zone) }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Header + Export
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Sleep Log",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${uiState.sessions.size} total session${if (uiState.sessions.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            if (uiState.sessions.isNotEmpty()) {
                IconButton(onClick = onExportCsv) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Export CSV",
                        tint = StarlightPeriwinkle
                    )
                }
            }
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                val selected = uiState.historyFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = StarlightPeriwinkle.copy(alpha = 0.22f),
                        selectedLabelColor = StarlightPeriwinkle
                    )
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyHistoryState(
                hasAnySessions = uiState.sessions.isNotEmpty(),
                onAddManual = onAddManual,
                onResetFilter = { onSelectFilter(HistoryFilter.ALL) }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = 92.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                grouped.forEach { (monthTitle, monthSessions) ->
                    item(key = "header_$monthTitle") {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(
                        items = monthSessions,
                        key = { it.id }
                    ) { session ->
                        SleepHistoryItemCard(
                            session = session,
                            goalMinutes = uiState.sleepGoalMinutes,
                            zone = zone,
                            onClick = { onEditSession(session) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepHistoryItemCard(
    session: SleepSessionEntity,
    goalMinutes: Int,
    zone: ZoneId,
    onClick: () -> Unit
) {
    val duration = session.durationMinutes()
    val metGoal = duration >= goalMinutes
    val tags = session.tags()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NightSurface,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SleepFormatters.formatShortDate(session.wakeEndEpochMillis, zone),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = (if (metGoal) CalmTeal else StarlightPeriwinkle).copy(alpha = 0.16f)
                ) {
                    Text(
                        text = SleepFormatters.formatDuration(duration),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (metGoal) CalmTeal else StarlightPeriwinkle,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = StarlightPeriwinkle,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = SleepFormatters.formatTime(session.sleepStartEpochMillis, zone),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text("→", color = TextMuted)
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = WarmAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = SleepFormatters.formatTime(session.wakeEndEpochMillis, zone),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QualityStarsRow(quality = session.quality, starSize = 16.dp)
                QualityBadge(quality = session.quality)
            }

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = NightSurfaceElevated
                        ) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (session.notes.isNotBlank()) {
                Text(
                    text = session.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(
    hasAnySessions: Boolean,
    onAddManual: () -> Unit,
    onResetFilter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (hasAnySessions) "No matching entries" else "No sleep logged yet",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (hasAnySessions) {
                "Try switching your quality filter to view all nights."
            } else {
                "Start the sleep timer at bedtime or log a past night manually."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = if (hasAnySessions) onResetFilter else onAddManual,
            shape = RoundedCornerShape(14.dp)
        ) {
            if (!hasAnySessions) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(if (hasAnySessions) "Show All Nights" else "Log Sleep Entry")
        }
    }
}
