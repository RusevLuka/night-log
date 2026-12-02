package com.rusevluka.nightlog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rusevluka.nightlog.domain.SleepFormatters
import com.rusevluka.nightlog.ui.theme.TextMuted
import com.rusevluka.nightlog.ui.theme.qualityColor

@Composable
fun QualityBadge(
    quality: Int,
    modifier: Modifier = Modifier
) {
    val safeQuality = quality.coerceIn(1, 5)
    val accent = qualityColor(safeQuality)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "$safeQuality/5 · ${SleepFormatters.qualityLabel(safeQuality)}",
            style = MaterialTheme.typography.labelMedium,
            color = accent
        )
    }
}

@Composable
fun QualityStarsRow(
    quality: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp
) {
    val safeQuality = quality.coerceIn(1, 5)
    val accent = qualityColor(safeQuality)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= safeQuality) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (i <= safeQuality) accent else TextMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}
