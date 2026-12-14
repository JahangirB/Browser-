package com.waypoint.nav.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waypoint.core.api.Endpoints
import com.waypoint.core.geo.distanceMeters
import com.waypoint.core.geo.cumulativeDistances
import com.waypoint.core.geo.projectOnto
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.reports.ReportRules
import com.waypoint.core.search.Place
import com.waypoint.core.units.UkUnits
import com.waypoint.core.theme.Appearance
import com.waypoint.nav.data.DriveLayout
import com.waypoint.nav.data.SearchClient
import com.waypoint.nav.nav.NavigationSession
import com.waypoint.nav.nav.UiState
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

enum class SearchTarget { DESTINATION, HOME, WORK }

@Composable
fun BoxScope.BrowseOverlay(ui: UiState, onSearch: () -> Unit, onSettings: () -> Unit, onReport: () -> Unit, onRecenter: () -> Unit) {
    Row(
        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp).fillMaxWidth()
            .floating(RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(W.Translucent).border(1.dp, W.Line, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onSearch).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SvgIcon(IconPaths.SEARCH, W.Muted, 22.dp)
        BasicText("WHERE TO?", style = hud(26.sp).copy(letterSpacing = 1.sp))
    }
    Column(
        Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RoundButton(IconPaths.GEAR, "Settings", onSettings)
        RoundButton(IconPaths.TARGET, "Recenter map", onRecenter)
        RoundButton(IconPaths.WARNING, "Report a hazard", onReport, size = 64.dp, fill = W.Orange, tint = W.OnAccent, border = false)
    }
    Row(
        Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(16.dp)
            .floating(RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(W.Translucent).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BasicText(UkUnits.mph(ui.speedMps).toString(), style = hud(38.sp))
        BasicText("mph", style = body(12.sp, color = W.Muted), modifier = Modifier.padding(bottom = 6.dp))
    }
}

@Composable
fun SearchScreen(ui: UiState, target: SearchTarget, onPick: (Place) -> Unit, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val settings = NavigationSession.settings

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(query) {
        error = null
        if (query.trim().length < 3) { results = emptyList(); return@LaunchedEffect }
        delay(350)
        busy = true
        runCatching { SearchClient.search(query.trim(), ui.position) }
            .onSuccess { results = it; if (it.isEmpty()) error = "Nothing found in the UK for “${query.trim()}”." }
            .onFailure { error = "Search isn't reachable. Check your connection." }
        busy = false
    }

    Column(
        Modifier.fillMaxSize().background(W.Surface).statusBarsPadding().imePadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RoundButton(IconPaths.BACK, "Back", onClose, size = 44.dp)
            BasicText(
                when (target) { SearchTarget.DESTINATION -> "WHERE TO?"; SearchTarget.HOME -> "SET HOME"; SearchTarget.WORK -> "SET WORK" },
                style = hud(36.sp).copy(letterSpacing = 1.sp),
            )
        }
        Row(
            Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(14.dp)).background(W.Panel)
                .border(2.dp, W.Pink, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SvgIcon(IconPaths.SEARCH, W.Muted, 20.dp)
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) BasicText("Place, address or postcode", style = body(17.sp, color = W.Muted))
                BasicTextField(
                    query, { query = it }, singleLine = true,
                    textStyle = body(17.sp, FontWeight.Medium), cursorBrush = SolidColor(W.Pink),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            if (query.isNotEmpty()) RoundButton(IconPaths.CLOSE, "Clear", { query = "" }, size = 36.dp, border = false, fill = W.Line)
        }
        if (target == SearchTarget.DESTINATION && query.isEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Home" to settings.home, "Work" to settings.work).forEach { (label, place) ->
                    if (place != null) PillButton(label, { onPick(place) })
                }
            }
        }
        LazyColumn(Modifier.weight(1f)) {
            val list = if (query.trim().length < 3) settings.recents else results
            val heading = if (query.trim().length < 3) (if (list.isEmpty()) null else "RECENT") else if (busy && list.isEmpty()) "SEARCHING…" else "RESULTS"
            heading?.let { h -> item { BasicText(h, style = hud(14.sp, FontWeight.Bold, W.Muted).copy(letterSpacing = 2.sp), modifier = Modifier.padding(bottom = 6.dp)) } }
            error?.let { e -> item { BasicText(e, style = body(14.sp, color = W.Soft)) } }
            items(list) { p ->
                Row44(onClick = { onPick(p) }) {
                    Box(Modifier.size(36.dp).clip(CircleShape).border(2.5.dp, W.Yellow, CircleShape), contentAlignment = Alignment.Center) {
                        SvgIcon(IconPaths.FLAG, W.Yellow, 16.dp)
                    }
                    Column(Modifier.weight(1f)) {
                        BasicText(p.name, style = body(15.sp, FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (p.detail.isNotEmpty()) BasicText(p.detail, style = body(13.sp, color = W.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    ui.position?.let { BasicText(UkUnits.distance(distanceMeters(it, p.pos)), style = body(13.sp, color = W.Muted)) }
                }
            }
        }
    }
}

@Composable
fun BoxScope.RouteChoice(ui: UiState) {
    val context = LocalContext.current
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .floating(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(W.Sheet)
            .border(1.dp, W.Line, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .navigationBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BasicText("ROUTE TO ${ui.destination?.name.orEmpty().uppercase()}", style = hud(26.sp).copy(letterSpacing = 0.6.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (ui.loadingRoute) BasicText("Finding routes…", style = body(15.sp, color = W.Soft))
        ui.routes.forEachIndexed { i, r ->
            val selected = i == ui.selected
            val reports = remember(r, ui.incidents) {
                val cum = cumulativeDistances(r.geometry)
                ui.incidents.count { projectOnto(r.geometry, it.pos, cum).distanceFromLine < 50 }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(if (selected) W.Selected else Color.Transparent)
                    .border(if (selected) 2.dp else 1.dp, if (selected) W.Pink else W.Line, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { NavigationSession.selectRoute(i) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText(UkUnits.duration(r.durationSeconds), style = hud(26.sp))
                    BasicText("${UkUnits.distance(r.distanceMeters)}${if (r.summary.isNotEmpty()) " · via ${r.summary}" else ""}", style = body(13.sp, color = W.Soft), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (i == 0) Tag("Fastest", W.Pink, W.OnAccent)
                    Tag(if (reports == 0) "No reports" else "$reports on route", W.Chip, if (reports == 0) W.Soft else W.Orange)
                }
            }
        }
        PillButton("Drive", { NavigationSession.startDriving() }, Modifier.fillMaxWidth(), primary = true, height = 56.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("Cancel", { NavigationSession.cancelRoute() }, Modifier.weight(1f), height = 44.dp)
            PillButton("Open in Waze", {
                ui.destination?.let { d ->
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Endpoints.waze(d.pos)))) }
                }
            }, Modifier.weight(1f), height = 44.dp)
        }
    }
}

@Composable
private fun Tag(text: String, bg: Color, fg: Color) {
    BasicText(text, style = body(11.sp, FontWeight.Bold, fg), modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 8.dp, vertical = 2.dp))
}

private val WHEEL = listOf(
    IncidentType.POLICE, IncidentType.CRASH, IncidentType.HAZARD, IncidentType.CAMERA,
    IncidentType.CLOSURE, IncidentType.TRAFFIC, IncidentType.FUEL, IncidentType.MAP_ISSUE,
)

/** Board 3: tap a hazard on the wheel to report it at your position. */
@Composable
fun ReportWheel(ui: UiState, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(W.Scrim).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            BasicText("REPORT", style = hud(40.sp).copy(letterSpacing = 3.sp))
            Box(Modifier.size(300.dp).clip(CircleShape).background(W.Panel.copy(alpha = 0.94f)).border(2.dp, W.Line, CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(112.dp).clip(CircleShape).background(W.Surface).border(2.dp, W.Line, CircleShape), contentAlignment = Alignment.Center) {
                    BasicText("Tap to\nsend", style = body(12.sp, color = W.Soft).copy(textAlign = TextAlign.Center))
                }
                WHEEL.forEachIndexed { i, type ->
                    val a = Math.toRadians(i * 45.0 - 90.0)
                    Column(
                        Modifier.offset(x = (cos(a) * 104).dp, y = (sin(a) * 104).dp).size(76.dp).clip(CircleShape)
                            .clickable(role = Role.Button) { NavigationSession.report(type); onClose() },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        SvgIcon(incidentIcon(type), incidentColor(type), 26.dp, 2f)
                        BasicText(ReportRules.label(type), style = body(11.sp, FontWeight.SemiBold))
                    }
                }
            }
            BasicText(
                if (ui.reportsShared) "Other drivers see it for 30–60 minutes." else "Reports stay on this phone until the reports server is set up.",
                style = body(13.sp, color = W.Soft).copy(textAlign = TextAlign.Center), modifier = Modifier.padding(horizontal = 32.dp),
            )
            PillButton("Cancel", onClose, Modifier.size(160.dp, 52.dp))
        }
    }
}

@Composable
fun SettingsScreen(onSetPlace: (SearchTarget) -> Unit, onClose: () -> Unit) {
    val s = NavigationSession.settings
    var layout by remember { mutableStateOf(s.layout) }
    var voice by remember { mutableStateOf(s.voice) }
    var appearance by remember { mutableStateOf(s.appearance) }
    var key by remember { mutableStateOf(s.userTomTomKey) }
    Column(
        Modifier.fillMaxSize().background(W.Surface).statusBarsPadding().navigationBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            RoundButton(IconPaths.BACK, "Back", { s.tomTomKey = key; onClose() }, size = 44.dp)
            BasicText("SETTINGS", style = hud(36.sp).copy(letterSpacing = 1.sp))
        }
        Section("Appearance") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Appearance.AUTO to "Auto", Appearance.LIGHT to "Light", Appearance.DARK to "Dark").forEach { (a, label) ->
                    Choice(label, appearance == a, Modifier.weight(1f)) { appearance = a; NavigationSession.setAppearance(a) }
                }
            }
            BasicText("Auto is light from sunrise to sunset where you are. In the car, Android Auto uses the car's own day and night setting.", style = body(13.sp, color = W.Soft))
        }
        Section("Driving screen") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Full map", layout == DriveLayout.FULL_MAP, Modifier.weight(1f)) { layout = DriveLayout.FULL_MAP; s.layout = layout }
                Choice("Corner minimap", layout == DriveLayout.CORNER_MINIMAP, Modifier.weight(1f)) { layout = DriveLayout.CORNER_MINIMAP; s.layout = layout }
            }
        }
        Section("Voice") {
            Choice(if (voice) "Voice prompts on" else "Voice prompts off", voice, Modifier.fillMaxWidth()) {
                NavigationSession.toggleMute(); voice = s.voice
            }
        }
        Section("Places") {
            PlaceRow("Home", s.home?.name) { onSetPlace(SearchTarget.HOME) }
            PlaceRow("Work", s.work?.name) { onSetPlace(SearchTarget.WORK) }
        }
        Section("UK-wide traffic (optional)") {
            BasicText(
                "London closures and crashes come from TfL with no setup. For crashes and jams across the UK, paste a free TomTom API key from developer.tomtom.com.",
                style = body(13.sp, color = W.Soft),
            )
            Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(12.dp)).background(W.Panel).border(1.dp, W.Line, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                if (key.isEmpty()) BasicText("TomTom API key", style = body(15.sp, color = W.Muted))
                BasicTextField(key, { key = it; s.tomTomKey = it }, singleLine = true, textStyle = body(15.sp), cursorBrush = SolidColor(W.Pink), modifier = Modifier.fillMaxWidth())
            }
        }
        Section("Data") {
            BasicText(
                "Map data © OpenStreetMap contributors. Map tiles: OpenFreeMap. Search: Photon by komoot. Routing: OSRM on FOSSGIS servers. " +
                    "Powered by TfL Open Data. Optional traffic: TomTom. Fonts: Barlow and Inter (SIL Open Font License). " +
                    "Waypoint is independent and not affiliated with Waze, Google or any game studio.",
                style = body(12.sp, color = W.Muted),
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(title.uppercase(), style = hud(15.sp, FontWeight.Bold, W.Muted).copy(letterSpacing = 2.sp))
        content()
    }
}

@Composable
private fun Choice(text: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (on) W.Selected else Color.Transparent)
            .border(if (on) 2.dp else 1.dp, if (on) W.Pink else W.Line, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { BasicText(text, style = body(14.sp, FontWeight.SemiBold)) }
}

@Composable
private fun PlaceRow(label: String, value: String?, onSet: () -> Unit) {
    Row44(onClick = onSet) {
        SvgIcon(if (label == "Home") IconPaths.HOME else IconPaths.WORK, W.Soft, 22.dp)
        Column(Modifier.weight(1f)) {
            BasicText(label, style = body(15.sp, FontWeight.SemiBold))
            BasicText(value ?: "Not set", style = body(13.sp, color = W.Muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicText("Set", style = body(14.sp, FontWeight.SemiBold, W.Teal))
    }
}

@Composable
fun BoxScope.ArrivedCard(ui: UiState) {
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .floating(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(W.Sheet).navigationBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BasicText("YOU'VE ARRIVED", style = hud(36.sp, color = W.Yellow).copy(letterSpacing = 1.sp))
        ui.destination?.let { BasicText(it.name, style = body(16.sp)) }
        PillButton("Done", { NavigationSession.cancelRoute() }, Modifier.fillMaxWidth(), primary = true, height = 56.dp)
    }
}
