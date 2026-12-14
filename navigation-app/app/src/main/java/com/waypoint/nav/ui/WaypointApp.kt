package com.waypoint.nav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import com.waypoint.nav.nav.UiState
import com.waypoint.core.theme.resolveDark
import com.waypoint.core.theme.Appearance
import com.waypoint.core.geo.LatLng
import androidx.compose.runtime.produceState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.waypoint.nav.data.DriveLayout
import com.waypoint.nav.map.MapController
import com.waypoint.nav.map.WaypointMap
import com.waypoint.nav.nav.Mode
import com.waypoint.nav.nav.NavigationSession
import kotlinx.coroutines.delay

private sealed interface Overlay {
    data object None : Overlay
    data class Search(val target: SearchTarget) : Overlay
    data object Settings : Overlay
    data object Report : Overlay
}

/** Root: resolves light/dark from the Appearance setting, then draws the app in that theme. */
@Composable
fun WaypointApp(onThemeChanged: (dark: Boolean) -> Unit = {}) {
    val ui by NavigationSession.state.collectAsStateWithLifecycle()
    val dark = rememberDark(ui.appearance, ui.position ?: ui.sunArea)
    LaunchedEffect(dark) { onThemeChanged(dark) }
    WaypointTheme(dark) { AppContent(ui, dark) }
}

/**
 * Light or dark right now. Auto re-checks the sun every minute; before the first GPS fix
 * it follows the phone's dark setting. Only whether we have a position matters for that
 * fallback, so the theme doesn't flicker as the position updates.
 */
@Composable
private fun rememberDark(appearance: Appearance, position: LatLng?): Boolean {
    val systemDark = isSystemInDarkTheme()
    val now by produceState(System.currentTimeMillis()) {
        while (true) { delay(60_000); value = System.currentTimeMillis() }
    }
    return resolveDark(appearance, position, now, systemDark)
}

@Composable
private fun AppContent(ui: UiState, dark: Boolean) {
    val context = LocalContext.current
    val controller = remember { MapController(context) }
    var overlay by remember { mutableStateOf<Overlay>(Overlay.None) }
    var layout by remember { mutableStateOf(NavigationSession.settings.layout) }
    val density = LocalDensity.current

    val compact = ui.mode == Mode.DRIVE && layout == DriveLayout.CORNER_MINIMAP
    val driving = ui.mode == Mode.DRIVE

    LaunchedEffect(ui.routes, ui.selected) { controller.showRoutes(ui.routes, ui.selected) }
    LaunchedEffect(ui.incidents) { controller.showIncidents(ui.incidents) }
    LaunchedEffect(ui.destination) { controller.showDestination(ui.destination?.pos) }
    LaunchedEffect(ui.position, ui.bearing, driving, compact) {
        val p = ui.position ?: return@LaunchedEffect
        controller.showCar(p, ui.bearing)
        if (ui.mode != Mode.CHOOSE) controller.follow(p, ui.bearing, driving)
    }
    LaunchedEffect(ui.mode, ui.routes) {
        if (ui.mode == Mode.CHOOSE && ui.routes.isNotEmpty()) {
            val pts = ui.routes.flatMap { it.geometry }
            with(density) { controller.fit(pts, 48.dp.roundToPx(), 380.dp.roundToPx()) }
        }
        if (ui.mode == Mode.DRIVE) controller.recenter()
    }
    LaunchedEffect(ui.message) { if (ui.message != null) { delay(4500); NavigationSession.clearMessage() } }

    BackHandler(enabled = overlay != Overlay.None || ui.mode == Mode.CHOOSE) {
        if (overlay != Overlay.None) overlay = Overlay.None else NavigationSession.cancelRoute()
    }

    val recenter: () -> Unit = { controller.recenter(); ui.position?.let { controller.follow(it, ui.bearing, driving) } }
    val openReport: () -> Unit = { overlay = Overlay.Report }

    Box(Modifier.fillMaxSize().background(W.Surface)) {
        WaypointMap(
            controller,
            dark,
            if (compact) Modifier.align(Alignment.BottomStart).navigationBarsPadding()
                .padding(start = 20.dp, bottom = COMPACT_MAP_BOTTOM).size(COMPACT_MAP_SIZE)
                .clip(RoundedCornerShape(30.dp)).border(2.dp, W.Line, RoundedCornerShape(30.dp))
            else Modifier.fillMaxSize(),
        )
        when (ui.mode) {
            Mode.BROWSE -> BrowseOverlay(ui, { overlay = Overlay.Search(SearchTarget.DESTINATION) }, { overlay = Overlay.Settings }, openReport, recenter)
            Mode.CHOOSE -> RouteChoice(ui)
            Mode.DRIVE -> if (compact) CompactDriveHud(ui, openReport, recenter) else DriveHud(ui, openReport, recenter)
            Mode.ARRIVED -> ArrivedCard(ui)
        }
        when (val o = overlay) {
            is Overlay.Search -> SearchScreen(ui, o.target, onPick = { place ->
                when (o.target) {
                    SearchTarget.DESTINATION -> { overlay = Overlay.None; NavigationSession.planRoute(place) }
                    SearchTarget.HOME -> { NavigationSession.settings.home = place; overlay = Overlay.Settings }
                    SearchTarget.WORK -> { NavigationSession.settings.work = place; overlay = Overlay.Settings }
                }
            }, onClose = { overlay = if (o.target == SearchTarget.DESTINATION) Overlay.None else Overlay.Settings })
            Overlay.Settings -> SettingsScreen(onSetPlace = { overlay = Overlay.Search(it) }, onClose = {
                layout = NavigationSession.settings.layout
                overlay = Overlay.None
            })
            Overlay.Report -> ReportWheel(ui) { overlay = Overlay.None }
            Overlay.None -> Unit
        }
        ui.message?.let { msg ->
            BasicText(
                msg, style = body(14.sp),
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 90.dp, start = 24.dp, end = 24.dp)
                    .floating(RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(W.Panel).border(1.dp, W.Teal, RoundedCornerShape(14.dp))
                    .clickable { NavigationSession.clearMessage() }.padding(14.dp),
            )
        }
    }
}
