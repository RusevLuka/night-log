package com.rusevluka.nightlog.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.rusevluka.nightlog.data.SleepSessionEntity
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.ui.NightLogUiState
import com.rusevluka.nightlog.ui.components.QualityBadge
import com.rusevluka.nightlog.ui.theme.CalmTeal
import com.rusevluka.nightlog.ui.theme.DeepIndigoContainer
import com.rusevluka.nightlog.ui.theme.NightBackground
import com.rusevluka.nightlog.ui.theme.NightOutline
import com.rusevluka.nightlog.ui.theme.NightSurface
import com.rusevluka.nightlog.ui.theme.NightSurfaceElevated
import com.rusevluka.nightlog.ui.theme.SoftRose
import com.rusevluka.nightlog.ui.theme.StarlightPeriwinkle
import com.rusevluka.nightlog.ui.theme.TextMuted
import com.rusevluka.nightlog.ui.theme.TextSecondary
import com.rusevluka.nightlog.ui.theme.WarmAmber
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToLong
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    uiState: NightLogUiState,
    onStartSleep: () -> Unit,
    onWakeUp: () -> Unit,
    onCancelSleep: () -> Unit,
    onManualLog: () -> Unit,
    onEditSession: (SleepSessionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    val zone = remember { ZoneId.systemDefault() }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val currentHour = Instant.ofEpochMilli(nowMillis).atZone(zone).hour
    val greeting = SleepFormatters.greetingForHour(currentHour)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${SleepFormatters.formatShortDate(nowMillis, zone)} · ${SleepFormatters.formatTime(nowMillis, zone)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                if (uiState.currentStreakDays > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = WarmAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = WarmAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${uiState.currentStreakDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmAmber
                            )
                        }
                    }
                }
            }
        }

        // Main Sleep Timer Card
        item {
            val activeStart = uiState.activeSleepStartMillis
            if (activeStart == null) {
                AwakeHeroCard(
                    sleepGoalMinutes = uiState.sleepGoalMinutes,
                    onStartSleep = onStartSleep,
                    onManualLog = onManualLog
                )
            } else {
                ActiveSleepHeroCard(
                    startMillis = activeStart,
                    nowMillis = nowMillis,
                    zone = zone,
                    onWakeUp = onWakeUp,
                    onRequestCancel = { showCancelConfirm = true }
                )
            }
        }

        // Last Night Card
        uiState.lastSession?.let { last ->
            item {
                LastNightCard(
                    session = last,
                    goalMinutes = uiState.sleepGoalMinutes,
                    zone = zone,
                    onClick = { onEditSession(last) }
                )
            }
        }

        // 7-Day Summary
        item {
            WeeklySnapshotSection(
                uiState = uiState
            )
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel sleep timer?") },
            text = { Text("Your current sleep session will be discarded without saving.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        onCancelSleep()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = SoftRose)
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("Keep Sleeping")
                }
            }
        )
    }
}

@Composable
private fun AwakeHeroCard(
    sleepGoalMinutes: Int,
    onStartSleep: () -> Unit,
    onManualLog: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, StarlightPeriwinkle.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepIndigoContainer.copy(alpha = 0.92f),
                            NightSurface
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StarlightPeriwinkle.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = StarlightPeriwinkle,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Ready to sleep?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sleep goal: ${SleepFormatters.formatDuration(sleepGoalMinutes.toLong())} · Tap below when heading to bed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onStartSleep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StarlightPeriwinkle,
                        contentColor = NightBackground
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Start Sleep",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedButton(
                    onClick = onManualLog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NightOutline)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Log Past Sleep Manually")
                }
            }
        }
    }
}

@Composable
private fun ActiveSleepHeroCard(
    startMillis: Long,
    nowMillis: Long,
    zone: ZoneId,
    onWakeUp: () -> Unit,
    onRequestCancel: () -> Unit
) {
    val elapsedMillis = (nowMillis - startMillis).coerceAtLeast(0L)

    Surface(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.2.dp, WarmAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NightSurfaceElevated,
                            NightSurface
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CalmTeal.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CalmTeal)
                        )
                        Text(
                            text = "SLEEPING SINCE ${SleepFormatters.formatTime(startMillis, zone)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CalmTeal
                        )
                    }
                }

                Text(
                    text = SleepFormatters.formatLiveElapsed(elapsedMillis),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Safe to close the app — your sleep timer keeps running.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onWakeUp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarmAmber,
                        contentColor = NightBackground
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "I'm Awake — Rate Sleep",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                TextButton(
                    onClick = onRequestCancel,
                    colors = ButtonDefaults.textButtonColors(contentColor = TextMuted)
                ) {
                    Text("Cancel session")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LastNightCard(
    session: SleepSessionEntity,
    goalMinutes: Int,
    zone: ZoneId,
    onClick: () -> Unit
) {
    val durationMins = session.durationMinutes()
    val metGoal = durationMins >= goalMinutes
    val tags = session.tags()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = NightSurface,
        border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Latest Sleep · ${SleepFormatters.formatShortDate(session.wakeEndEpochMillis, zone)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Edit entry",
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SleepFormatters.formatDuration(durationMins),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (metGoal) CalmTeal else MaterialTheme.colorScheme.onSurface
                )
                QualityBadge(quality = session.quality)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = StarlightPeriwinkle,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = SleepFormatters.formatTime(session.sleepStartEpochMillis, zone),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Text("→", color = TextMuted)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = WarmAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = SleepFormatters.formatTime(session.wakeEndEpochMillis, zone),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.take(4).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = NightSurfaceElevated
                        ) {
                            Text(
                                text = tag.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun WeeklySnapshotSection(
    uiState: NightLogUiState
) {
    val weekStats = uiState.weeklyStats
    val hasData = weekStats.sessionCount > 0
    val goalProgress = if (hasData && uiState.sleepGoalMinutes > 0) {
        (weekStats.averageDurationMinutes / uiState.sleepGoalMinutes.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Last 7 Days",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NightSurface,
                border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Avg Duration",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = if (hasData) {
                            SleepFormatters.formatDuration(weekStats.averageDurationMinutes.roundToLong())
                        } else {
                            "--"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (goalProgress >= 1f) CalmTeal else StarlightPeriwinkle,
                        trackColor = NightSurfaceElevated,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "Goal ${SleepFormatters.formatDuration(uiState.sleepGoalMinutes.toLong())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NightSurface,
                border = BorderStroke(1.dp, NightOutline.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Avg Quality",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (hasData) {
                                String.format(Locale.US, "%.1f", weekStats.averageQuality)
                            } else {
                                "--"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmAmber
                        )
                        if (hasData) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasData) {
                            "${weekStats.sessionCount} night${if (weekStats.sessionCount == 1) "" else "s"} logged"
                        } else {
                            "No logs yet"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}
