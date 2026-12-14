package com.waypoint.nav.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.waypoint.nav.R

object W {
    val Night = Color(0xFF0A0E1A)
    val Panel = Color(0xFF141A2B)
    val PanelDeep = Color(0xFF0F1422)
    val Line = Color(0xFF2E3954)
    val LineSoft = Color(0xFF1C2438)
    val Text = Color(0xFFEEF1F7)
    val Soft = Color(0xFFC3CADB)
    val Muted = Color(0xFF9AA4BC)
    val Pink = Color(0xFFFF4FA3)
    val Teal = Color(0xFF34E5D2)
    val Orange = Color(0xFFFFB347)
    val Yellow = Color(0xFFFFD84D)
    val Blue = Color(0xFF5B9BFF)
    val Red = Color(0xFFFF4F5E)
    val RedText = Color(0xFFFF8A94)
    val Translucent = Color(0xEB0A0E1A)
}

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: Int) = Font(
    R.font.inter, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Barlow = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_condensed_bold, FontWeight.Bold),
    Font(R.font.barlow_condensed_extrabold, FontWeight.ExtraBold),
)
val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700))

fun hud(size: TextUnit, weight: FontWeight = FontWeight.ExtraBold, color: Color = W.Text) =
    TextStyle(fontFamily = Barlow, fontWeight = weight, fontSize = size, color = color, lineHeight = size * 1.05)

fun body(size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Normal, color: Color = W.Text) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size, color = color, lineHeight = size * 1.4)
