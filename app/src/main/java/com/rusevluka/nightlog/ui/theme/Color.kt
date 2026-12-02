package com.rusevluka.nightlog.ui.theme

import androidx.compose.ui.graphics.Color

val NightBackground = Color(0xFF0B1021)
val NightSurface = Color(0xFF131A33)
val NightSurfaceElevated = Color(0xFF1A2342)
val NightSurfaceHigh = Color(0xFF232F57)
val NightOutline = Color(0xFF334173)

val StarlightPeriwinkle = Color(0xFF9BB1FF)
val DeepIndigoContainer = Color(0xFF283566)
val OnDeepIndigo = Color(0xFFE6ECFF)

val WarmAmber = Color(0xFFF6C177)
val WarmAmberContainer = Color(0xFF3A2E1E)

val CalmTeal = Color(0xFF6EE7B7)
val CalmTealContainer = Color(0xFF14352B)

val SoftRose = Color(0xFFF87171)
val SoftRoseContainer = Color(0xFF3D1D24)

val TextPrimary = Color(0xFFEEF2FF)
val TextSecondary = Color(0xFFA5B1D6)
val TextMuted = Color(0xFF7582AD)

fun qualityColor(quality: Int): Color = when (quality.coerceIn(1, 5)) {
    1 -> SoftRose
    2 -> Color(0xFFFB923C)
    3 -> WarmAmber
    4 -> StarlightPeriwinkle
    else -> CalmTeal
}
