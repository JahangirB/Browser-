package com.waypoint.core.theme

import kotlin.math.pow
import kotlin.math.roundToLong

/** UI colour roles as ARGB values. Screens use roles, never raw colours. */
data class Palette(
    val surface: Long,
    val panel: Long,
    /** Bottom sheets docked over the map (route choice, arrival). Must stand off the land colour. */
    val sheet: Long,
    val line: Long,
    val lineSoft: Long,
    /** Background of small tags/chips that carry accent-coloured text. */
    val chip: Long,
    val text: Long,
    val soft: Long,
    val muted: Long,
    /** Floating cards over the map. */
    val translucent: Long,
    /** Icons and text drawn on a filled accent (pink turn tile, orange report button). */
    val onAccent: Long,
    val pink: Long,
    val teal: Long,
    val orange: Long,
    val yellow: Long,
    val blue: Long,
    val red: Long,
    val redText: Long,
    /** Behind a chosen option (route row, settings choice). */
    val selected: Long,
    /** Dims the map behind a modal such as the report wheel. */
    val scrim: Long,
)

object Palettes {
    /** The original neon night theme. */
    val DARK = Palette(
        surface = 0xFF0A0E1A, panel = 0xFF141A2B, sheet = 0xFF0F1422,
        line = 0xFF2E3954, lineSoft = 0xFF1C2438, chip = 0xFF1C2438,
        text = 0xFFEEF1F7, soft = 0xFFC3CADB, muted = 0xFF9AA4BC,
        translucent = 0xEB0A0E1A, onAccent = 0xFF0A0E1A,
        pink = 0xFFFF4FA3, teal = 0xFF34E5D2, orange = 0xFFFFB347, yellow = 0xFFFFD84D,
        blue = 0xFF5B9BFF, red = 0xFFFF4F5E, redText = 0xFFFF8A94,
        selected = 0xFF1A1424, scrim = 0xC705070E,
    )

    /** "Waypoint Day": designed for glare; deeper accents that keep contrast on white. */
    val LIGHT = Palette(
        surface = 0xFFF3F5F9, panel = 0xFFFFFFFF, sheet = 0xFFFFFFFF,
        line = 0xFFD3D9E3, lineSoft = 0xFFE5E9F0, chip = 0xFFF3F5F9,
        text = 0xFF111726, soft = 0xFF384156, muted = 0xFF5E6880,
        translucent = 0xF5FFFFFF, onAccent = 0xFFFFFFFF,
        pink = 0xFFE0287D, teal = 0xFF0A7D73, orange = 0xFFA9570A, yellow = 0xFF976000,
        blue = 0xFF2563EB, red = 0xFFD92D43, redText = 0xFFB81F33,
        selected = 0xFFFCE9F2, scrim = 0x8C1B2233,
    )
}

/** Key colours of the light map style (waypoint-style-light.json), shared with its tests. */
object LightMap {
    const val LAND = 0xFFECEFF4
    const val ROAD_FILL = 0xFFFFFFFF
    const val ROUTE_CORE = 0xFFE0287D
    const val ROUTE_CASING = 0xFF8F1450
    const val ROAD_LABEL = 0xFF465066
}

/** WCAG 2 contrast. */
object Contrast {
    fun ratio(fg: Long, bg: Long): Double {
        val base = over(bg, 0xFFFFFFFF)
        val a = luminance(over(fg, base))
        val b = luminance(base)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    /** Composites a possibly translucent colour over an opaque base. */
    fun over(top: Long, base: Long): Long {
        val alpha = ((top shr 24) and 0xFF) / 255.0
        fun ch(shift: Int): Long {
            val t = (top shr shift) and 0xFF
            val b = (base shr shift) and 0xFF
            return (t * alpha + b * (1 - alpha)).roundToLong().coerceIn(0, 255)
        }
        return (0xFFL shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    private fun luminance(argb: Long): Double {
        fun lin(c: Long): Double {
            val s = c / 255.0
            return if (s <= 0.04045) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * lin((argb shr 16) and 0xFF) + 0.7152 * lin((argb shr 8) and 0xFF) + 0.0722 * lin(argb and 0xFF)
    }
}
