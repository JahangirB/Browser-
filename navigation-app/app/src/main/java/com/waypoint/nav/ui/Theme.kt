package com.waypoint.nav.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.waypoint.core.theme.Palette
import com.waypoint.core.theme.Palettes
import com.waypoint.nav.R

/** Colour roles for one theme. Built from the core palettes; screens read them through [W]. */
@Immutable
class WColors(p: Palette, val isDark: Boolean) {
    val Surface = Color(p.surface)
    val Panel = Color(p.panel)
    val Sheet = Color(p.sheet)
    val Line = Color(p.line)
    val LineSoft = Color(p.lineSoft)
    val Chip = Color(p.chip)
    val Text = Color(p.text)
    val Soft = Color(p.soft)
    val Muted = Color(p.muted)
    val Translucent = Color(p.translucent)
    val OnAccent = Color(p.onAccent)
    val Pink = Color(p.pink)
    val Teal = Color(p.teal)
    val Orange = Color(p.orange)
    val Yellow = Color(p.yellow)
    val Blue = Color(p.blue)
    val Red = Color(p.red)
    val RedText = Color(p.redText)
    val Selected = Color(p.selected)
    val Scrim = Color(p.scrim)
}

private val DarkColors = WColors(Palettes.DARK, isDark = true)
private val LightColors = WColors(Palettes.LIGHT, isDark = false)

val LocalW = staticCompositionLocalOf { DarkColors }

/** The current theme's colours. */
val W: WColors
    @Composable @ReadOnlyComposable get() = LocalW.current

@Composable
fun WaypointTheme(dark: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalW provides if (dark) DarkColors else LightColors, content = content)

/**
 * Lift for cards floating over the map. In light mode a translucent white card alone
 * doesn't separate from a light map, so it gets a soft shadow; dark mode stays flat.
 */
@Composable
fun Modifier.floating(shape: Shape): Modifier =
    if (W.isDark) this else this.shadow(10.dp, shape, clip = false, ambientColor = Color(0x33111726), spotColor = Color(0x40111726))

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

@Composable
@ReadOnlyComposable
fun hud(size: TextUnit, weight: FontWeight = FontWeight.ExtraBold, color: Color = W.Text) =
    TextStyle(fontFamily = Barlow, fontWeight = weight, fontSize = size, color = color, lineHeight = size * 1.05)

@Composable
@ReadOnlyComposable
fun body(size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Normal, color: Color = W.Text) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size, color = color, lineHeight = size * 1.4)
