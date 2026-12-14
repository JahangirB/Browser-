package com.waypoint.nav.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waypoint.core.incidents.Alert
import com.waypoint.core.route.instructionText
import com.waypoint.core.units.UkUnits
import com.waypoint.nav.nav.NavigationSession
import com.waypoint.nav.nav.UiState
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val clock = DateTimeFormatter.ofPattern("HH:mm")
fun etaText(seconds: Double): String = LocalTime.now().plusSeconds(seconds.toLong()).format(clock)

/** Reference speed for the speed bar until real speed limits exist (UK national motorway limit). */
private const val SPEED_BAR_MAX_MPS = 31.2928

@Composable
fun TurnCard(ui: UiState, big: Boolean, modifier: Modifier = Modifier) {
    val nav = ui.nav
    val route = ui.route
    val step = route?.steps?.getOrNull(nav?.stepIndex ?: 1)
    val dist = nav?.distanceToManeuver ?: step?.let { route.steps.first().distanceMeters }
    val tile = if (big) 92.dp else 64.dp
    Row(
        modifier.fillMaxWidth().floating(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(W.Translucent)
            .border(1.dp, W.Line, RoundedCornerShape(18.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(tile).clip(RoundedCornerShape(14.dp)).background(W.Pink), contentAlignment = Alignment.Center) {
            ManeuverIcon(step, W.OnAccent, tile * 0.58f)
        }
        Column {
            BasicText(dist?.let { UkUnits.maneuverDistance(it) } ?: "", style = hud(if (big) 60.sp else 40.sp))
            BasicText(
                step?.let { instructionText(it) }?.uppercase() ?: "",
                style = hud(if (big) 21.sp else 19.sp, FontWeight.Bold).copy(letterSpacing = 0.6.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AlertCard(alert: Alert, modifier: Modifier = Modifier) {
    val c = incidentColor(alert.incident.type)
    Column(
        modifier.floating(RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(W.Panel).border(1.dp, c, RoundedCornerShape(16.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(32.dp).clip(CircleShape).border(2.dp, c, CircleShape), contentAlignment = Alignment.Center) {
                SvgIcon(incidentIcon(alert.incident.type), c, 18.dp)
            }
            Column(Modifier.weight(1f)) {
                BasicText(alert.incident.title, style = body(14.sp, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                BasicText("${UkUnits.distance(alert.distanceAhead)} ahead · ${alert.incident.source}", style = body(12.sp, color = W.Soft))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("Still there", { NavigationSession.vote(alert.incident, true) }, Modifier.weight(1f), height = 44.dp)
            PillButton("Gone", { NavigationSession.vote(alert.incident, false) }, Modifier.weight(1f), height = 44.dp)
        }
    }
}

@Composable
private fun SpeedBlock(ui: UiState) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(UkUnits.mph(ui.speedMps).toString(), style = hud(46.sp))
        BasicText("mph", style = body(12.sp, color = W.Muted), modifier = Modifier.padding(bottom = 8.dp))
    }
}

@Composable
private fun EtaBlock(ui: UiState, alignEnd: Boolean) {
    val nav = ui.nav
    val remaining = nav?.durationRemaining ?: ui.route?.durationSeconds ?: 0.0
    val dist = nav?.distanceRemaining ?: ui.route?.distanceMeters ?: 0.0
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        BasicText(etaText(remaining), style = hud(26.sp, FontWeight.Bold))
        BasicText("${UkUnits.duration(remaining)} · ${UkUnits.distance(dist)}", style = body(12.sp, color = W.Soft))
    }
}

@Composable
private fun SideButtons(ui: UiState, onReport: () -> Unit, onRecenter: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundButton(if (ui.muted) IconPaths.MUTED else IconPaths.SPEAKER, if (ui.muted) "Unmute voice" else "Mute voice", { NavigationSession.toggleMute() })
        RoundButton(IconPaths.TARGET, "Recenter map", onRecenter)
        RoundButton(IconPaths.WARNING, "Report a hazard", onReport, size = 64.dp, fill = W.Orange, tint = W.OnAccent, border = false)
    }
}

/** Board 1: the whole screen is the map. */
@Composable
fun BoxScope.DriveHud(ui: UiState, onReport: () -> Unit, onRecenter: () -> Unit) {
    Column(Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TurnCard(ui, big = false)
        val then = ui.route?.steps?.getOrNull((ui.nav?.stepIndex ?: 1) + 1)
        if (then != null) {
            Row(
                Modifier.floating(RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(W.Translucent).border(1.dp, W.Line, RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ManeuverIcon(then, W.Soft, 14.dp)
                BasicText("Then ${instructionText(then).replaceFirstChar { it.lowercase() }}", style = body(13.sp, color = W.Soft), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        ui.alert?.let { AlertCard(it, Modifier.width(260.dp)) }
    }
    Box(Modifier.align(Alignment.CenterEnd).padding(end = 14.dp, top = 120.dp)) { SideButtons(ui, onReport, onRecenter) }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().floating(RectangleShape).background(W.Translucent).navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SpeedBlock(ui)
            Spacer(Modifier.weight(1f))
            EtaBlock(ui, alignEnd = true)
            PillButton("End", { NavigationSession.endDriving() }, danger = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bar((ui.speedMps / SPEED_BAR_MAX_MPS).toFloat(), W.Teal, "Speed", Modifier.weight(1f))
            Bar((ui.nav?.progressFraction ?: 0.0).toFloat(), W.Pink, "Trip progress", Modifier.weight(1f))
        }
    }
}

/** Board 2: rounded-square minimap in the corner; the map itself is placed by the root. */
@Composable
fun BoxScope.CompactDriveHud(ui: UiState, onReport: () -> Unit, onRecenter: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        TurnCard(ui, big = true)
        val steps = ui.route?.steps.orEmpty()
        val next = ((ui.nav?.stepIndex ?: 1) + 1 until steps.size).take(3).map { steps[it] }
        if (next.isNotEmpty()) {
            Column {
                BasicText("NEXT", style = hud(14.sp, FontWeight.Bold, W.Muted).copy(letterSpacing = 2.sp))
                next.forEach { s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ManeuverIcon(s, W.Soft, 22.dp)
                        BasicText(instructionText(s), style = body(15.sp), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BasicText(UkUnits.distance(s.distanceMeters), style = body(13.sp, color = W.Muted))
                    }
                }
            }
        }
        ui.alert?.let { AlertCard(it, Modifier.fillMaxWidth()) }
    }
    Column(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(start = 20.dp, bottom = 16.dp).width(210.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Bar((ui.speedMps / SPEED_BAR_MAX_MPS).toFloat(), W.Teal, "", Modifier.weight(1f))
            Bar((ui.nav?.progressFraction ?: 0.0).toFloat(), W.Pink, "", Modifier.weight(1f))
        }
    }
    Column(
        Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SideButtons(ui, onReport, onRecenter)
        SpeedBlock(ui)
        EtaBlock(ui, alignEnd = true)
        PillButton("End", { NavigationSession.endDriving() }, danger = true)
    }
}

/** Map box position for board 2, shared with the root so the map moves into the corner. */
val COMPACT_MAP_SIZE = 210.dp
val COMPACT_MAP_BOTTOM = 40.dp
