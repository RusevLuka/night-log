package com.rusevluka.nightlog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rusevluka.nightlog.data.SleepSessionEntity
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.ui.theme.CalmTeal
import com.rusevluka.nightlog.ui.theme.NightOutline
import com.rusevluka.nightlog.ui.theme.NightSurfaceHigh
import com.rusevluka.nightlog.ui.theme.StarlightPeriwinkle
import com.rusevluka.nightlog.ui.theme.TextMuted
import com.rusevluka.nightlog.ui.theme.TextSecondary
import com.rusevluka.nightlog.ui.theme.WarmAmber
import com.rusevluka.nightlog.ui.theme.qualityColor
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun SleepDurationBarChart(
    sessions: List<SleepSessionEntity>,
    goalMinutes: Int,
    modifier: Modifier = Modifier
) {
    if (sessions.isEmpty()) return

    val maxMinutes = max(
        goalMinutes.toFloat() + 60f,
        (sessions.maxOfOrNull { it.durationMinutes() } ?: 480L).toFloat()
    )
    val maxHours = max(10f, ceil(maxMinutes / 60f))
    val maxScaleMinutes = maxHours * 60f
    val goalHoursLabel = SleepFormatters.formatDuration(goalMinutes.toLong())

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sleep Duration",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Goal: $goalHoursLabel",
                style = MaterialTheme.typography.labelMedium,
                color = CalmTeal
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis hour ticks
            Column(
                modifier = Modifier
                    .height(160.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${maxHours.toInt()}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = "${(maxHours / 2f).toInt()}h",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = "0h",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(160.dp)
            ) {
                val width = size.width
                val height = size.height
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                // Horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { fraction ->
                    val y = height * fraction
                    drawLine(
                        color = NightOutline.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Bars
                val count = sessions.size
                val slotWidth = width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                sessions.forEachIndexed { index, session ->
                    val fraction = (session.durationMinutes() / maxScaleMinutes).coerceIn(0.03f, 1f)
                    val barHeight = height * fraction
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    val top = height - barHeight

                    val metGoal = session.durationMinutes() >= goalMinutes
                    val topColor = if (metGoal) CalmTeal else StarlightPeriwinkle
                    val bottomColor = if (metGoal) {
                        CalmTeal.copy(alpha = 0.35f)
                    } else {
                        StarlightPeriwinkle.copy(alpha = 0.35f)
                    }

                    drawRoundRect(
                        color = NightSurfaceHigh.copy(alpha = 0.3f),
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, height),
                        cornerRadius = corner
                    )

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(topColor, bottomColor),
                            startY = top,
                            endY = height
                        ),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = corner
                    )
                }

                // Target sleep goal line
                val goalY = height - (goalMinutes / maxScaleMinutes).coerceIn(0f, 1f) * height
                drawLine(
                    color = CalmTeal.copy(alpha = 0.85f),
                    start = Offset(0f, goalY),
                    end = Offset(width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dashEffect
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // X-axis date labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val useCompact = sessions.size > 7
            val step = if (sessions.size > 10) 2 else 1
            sessions.forEachIndexed { index, session ->
                val label = when {
                    index % step != 0 && index != sessions.lastIndex -> ""
                    useCompact -> SleepFormatters.formatMonthDay(session.wakeEndEpochMillis)
                    else -> SleepFormatters.formatDayLabel(session.wakeEndEpochMillis)
                }
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
fun SleepQualityTrendChart(
    sessions: List<SleepSessionEntity>,
    modifier: Modifier = Modifier
) {
    if (sessions.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quality Trend",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "1 (Poor) – 5 (Great)",
                style = MaterialTheme.typography.labelMedium,
                color = WarmAmber
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(130.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("5★", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text("3★", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text("1★", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(130.dp)
            ) {
                val width = size.width
                val height = size.height
                val vPad = 10.dp.toPx()
                val usableHeight = (height - 2 * vPad).coerceAtLeast(1f)

                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = vPad + usableHeight * frac
                    drawLine(
                        color = NightOutline.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val count = sessions.size
                val points = sessions.mapIndexed { index, session ->
                    val x = if (count == 1) {
                        width / 2f
                    } else {
                        val hPad = 12.dp.toPx()
                        hPad + (width - 2 * hPad) * (index.toFloat() / (count - 1).toFloat())
                    }
                    val qNorm = (session.quality.coerceIn(1, 5) - 1) / 4f
                    val y = vPad + usableHeight * (1f - qNorm)
                    Offset(x, y) to session.quality.coerceIn(1, 5)
                }

                if (points.size >= 2) {
                    val fillPath = Path().apply {
                        moveTo(points.first().first.x, height)
                        points.forEach { (pt, _) -> lineTo(pt.x, pt.y) }
                        lineTo(points.last().first.x, height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                WarmAmber.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = height
                        )
                    )

                    val linePath = Path().apply {
                        moveTo(points.first().first.x, points.first().first.y)
                        points.drop(1).forEach { (pt, _) -> lineTo(pt.x, pt.y) }
                    }
                    drawPath(
                        path = linePath,
                        color = WarmAmber,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                points.forEach { (pt, quality) ->
                    drawCircle(
                        color = Color(0xFF131A33),
                        radius = 6.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = qualityColor(quality),
                        radius = 4.dp.toPx(),
                        center = pt
                    )
                }
            }
        }
    }
}
