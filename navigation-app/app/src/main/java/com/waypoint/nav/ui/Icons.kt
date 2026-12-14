package com.waypoint.nav.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.waypoint.core.route.ManeuverKind
import com.waypoint.core.route.Step

/** Stroke icons drawn from 24×24 SVG path data (original artwork). */
object IconPaths {
    const val TURN_RIGHT = "M6 21V12a4 4 0 0 1 4-4h9 M15 4l4 4-4 4"
    const val STRAIGHT = "M12 21V4 M6 10l6-6 6 6"
    const val UTURN = "M8 21V10a4 4 0 0 1 8 0v4 M12 11l4 4 4-4"
    const val ROUNDABOUT = "M12 21v-5 M12 4a5 5 0 1 0 0.01 0 M12 4V1 M9.5 3.5L12 1l2.5 2.5"
    const val FLAG = "M6 21V3 M6 4h11l-3 4 3 4H6"
    const val MERGE = "M7 21v-6l5-5 M17 21v-6l-5-5V3 M8.5 6.5L12 3l3.5 3.5"
    const val SPEAKER = "M4 9v6h4l5 4V5L8 9H4z M16.5 8.5a5 5 0 0 1 0 7"
    const val MUTED = "M4 9v6h4l5 4V5L8 9H4z M16 9l5 6 M21 9l-5 6"
    const val TARGET = "M12 5a7 7 0 1 0 0.01 0 M12 2v4 M12 18v4 M2 12h4 M18 12h4"
    const val WARNING = "M12 3l10 17H2z M12 10v4 M12 17v0.5"
    const val SEARCH = "M11 4.5a6.5 6.5 0 1 0 0.01 0 M16 16l4.5 4.5"
    const val BACK = "M15 5l-7 7 7 7"
    const val GEAR = "M12 8.5a3.5 3.5 0 1 0 0.01 0 M12 2v3 M12 19v3 M2 12h3 M19 12h3 M4.9 4.9l2.1 2.1 M17 17l2.1 2.1 M4.9 19.1L7 17 M17 7l2.1-2.1"
    const val CLOCK = "M12 3.5a8.5 8.5 0 1 0 0.01 0 M12 7v5l3 2"
    const val THUMB_UP = "M7 11v9H4v-9z M7 11l4-7a2 2 0 0 1 3 2l-1 4h6a2 2 0 0 1 2 2l-2 7a2 2 0 0 1-2 1H7"
    const val CLOSE = "M6 6l12 12 M18 6L6 18"
    const val PLUS = "M12 5v14 M5 12h14"
    const val MINUS = "M5 12h14"
    const val HOME = "M4 11l8-7 8 7 M6 10v10h12V10"
    const val WORK = "M4 8h16v12H4z M9 8V5h6v3"
    const val CRASH = "M5 17h14l-2-6H7z M8 18.5a1.5 1.5 0 1 0 0.01 0 M16 18.5a1.5 1.5 0 1 0 0.01 0 M12 3v4 M7 5l2 3 M17 5l-2 3"
    const val CAMERA = "M3 8h13v9H3z M16 11l5-3v9l-5-3z"
    const val CLOSURE = "M12 3a9 9 0 1 0 0.01 0 M7 12h10"
    const val TRAFFIC = "M4 7h10 M4 12h16 M4 17h7"
    const val FUEL = "M4 4h10v16H4z M4 10h10 M14 7l4 3v7a1.5 1.5 0 0 0 3 0V9l-3-3"
    const val MAP = "M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2z M9 4v14 M15 6v14"
    const val POLICE = "M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6z M9.5 12l2 2 3.5-4"
    const val WORKS = "M4 20h16 M7 20l5-14 5 14 M9 14h6"
}

@Composable
fun SvgIcon(path: String, color: Color, size: Dp = 24.dp, strokeWidth: Float = 2.2f, modifier: Modifier = Modifier, mirror: Boolean = false, rotate: Float = 0f) {
    val p = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        withTransform({
            if (mirror) scale(-1f, 1f)
            if (rotate != 0f) rotate(rotate)
        }) {
            scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                drawPath(p, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Arrow for a route step. */
@Composable
fun ManeuverIcon(step: Step?, color: Color, size: Dp) {
    val m = step?.modifier.orEmpty()
    val right = m.endsWith("right")
    val left = m.endsWith("left")
    when {
        step == null -> SvgIcon(IconPaths.STRAIGHT, color, size, 2.6f)
        step.kind == ManeuverKind.ARRIVE -> SvgIcon(IconPaths.FLAG, color, size, 2.6f)
        step.kind == ManeuverKind.ROUNDABOUT -> SvgIcon(IconPaths.ROUNDABOUT, color, size, 2.4f)
        step.kind == ManeuverKind.MERGE || step.kind == ManeuverKind.ON_RAMP -> SvgIcon(IconPaths.MERGE, color, size, 2.4f, mirror = left)
        m == "uturn" -> SvgIcon(IconPaths.UTURN, color, size, 2.6f, mirror = right)
        m.startsWith("slight") -> SvgIcon(IconPaths.STRAIGHT, color, size, 2.6f, rotate = if (right) 35f else -35f)
        right || left -> SvgIcon(IconPaths.TURN_RIGHT, color, size, 2.6f, mirror = left)
        else -> SvgIcon(IconPaths.STRAIGHT, color, size, 2.6f)
    }
}

/** Filled round blip used for places. */
@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Canvas(Modifier.size(size)) { drawCircle(color, style = Fill) }
}
