package com.waypoint.nav.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import com.waypoint.core.incidents.IncidentType

@Composable
fun RoundButton(icon: String, label: String, onClick: () -> Unit, size: Dp = 48.dp, fill: Color = W.Translucent, tint: Color = W.Text, border: Boolean = true) {
    Box(
        Modifier.size(size).floating(CircleShape).clip(CircleShape).background(fill)
            .then(if (border) Modifier.border(1.dp, W.Line, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { SvgIcon(icon, tint, size * 0.46f) }
}

@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, danger: Boolean = false, height: Dp = 48.dp) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(height).clip(shape)
            .background(if (primary) W.Pink else Color.Transparent)
            .then(if (!primary) Modifier.border(1.dp, if (danger) W.Red else W.Line, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            style = if (primary) hud(22.sp, color = W.OnAccent).copy(letterSpacing = 1.5.sp)
            else body(14.sp, FontWeight.SemiBold, if (danger) W.RedText else W.Text),
        )
    }
}

@Composable
fun Bar(fraction: Float, color: Color, label: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(W.LineSoft)) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(6.dp).background(color))
        }
        if (label.isNotEmpty()) BasicText(label, style = body(11.sp, color = W.Muted))
    }
}

@Composable
@ReadOnlyComposable
fun incidentColor(type: IncidentType): Color = when (type) {
    IncidentType.POLICE -> W.Blue
    IncidentType.CRASH, IncidentType.CLOSURE -> W.Red
    IncidentType.CAMERA -> W.Teal
    IncidentType.HAZARD, IncidentType.TRAFFIC, IncidentType.ROADWORKS -> W.Orange
    IncidentType.FUEL, IncidentType.MAP_ISSUE -> W.Muted
}

fun incidentIcon(type: IncidentType): String = when (type) {
    IncidentType.POLICE -> IconPaths.POLICE
    IncidentType.CRASH -> IconPaths.CRASH
    IncidentType.HAZARD -> IconPaths.WARNING
    IncidentType.CAMERA -> IconPaths.CAMERA
    IncidentType.CLOSURE -> IconPaths.CLOSURE
    IncidentType.TRAFFIC -> IconPaths.TRAFFIC
    IncidentType.ROADWORKS -> IconPaths.WORKS
    IncidentType.FUEL -> IconPaths.FUEL
    IncidentType.MAP_ISSUE -> IconPaths.MAP
}

@Composable
fun Row44(modifier: Modifier = Modifier, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}
