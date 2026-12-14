package com.waypoint.nav.nav

import android.content.Context
import android.content.Intent
import android.location.Location
import androidx.core.content.ContextCompat
import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.bboxOf
import com.waypoint.core.incidents.Alert
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.nav.Fix
import com.waypoint.core.nav.NavState
import com.waypoint.core.nav.Trip
import com.waypoint.core.reports.ReportRules
import com.waypoint.core.route.Route
import com.waypoint.core.search.Place
import com.waypoint.core.theme.Appearance
import com.waypoint.core.theme.sunArea
import com.waypoint.nav.data.Config
import com.waypoint.nav.data.IncidentClient
import com.waypoint.nav.data.ReportStore
import com.waypoint.nav.data.RoutingClient
import com.waypoint.nav.data.Settings
import com.waypoint.nav.data.defaultReportStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Mode { BROWSE, CHOOSE, DRIVE, ARRIVED }

data class UiState(
    val position: LatLng? = null,
    val bearing: Double = 0.0,
    val speedMps: Double = 0.0,
    val mode: Mode = Mode.BROWSE,
    val destination: Place? = null,
    val routes: List<Route> = emptyList(),
    val selected: Int = 0,
    val nav: NavState? = null,
    val alert: Alert? = null,
    val incidents: List<Incident> = emptyList(),
    val loadingRoute: Boolean = false,
    val message: String? = null,
    val muted: Boolean = false,
    val reportsShared: Boolean = false,
    val appearance: Appearance = Appearance.AUTO,
    /** Coarse area of the latest fix, remembered between launches; Auto uses it until a fix arrives. */
    val sunArea: LatLng? = null,
) {
    val route: Route? get() = routes.getOrNull(selected)
}

/**
 * The app's single source of truth: position, routes, the current drive, incidents.
 * Shared by the phone screens and the Android Auto screen.
 */
object NavigationSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private lateinit var app: Context
    lateinit var settings: Settings
        private set
    private lateinit var voice: Voice
    private lateinit var reports: ReportStore
    private var trip: Trip? = null
    private var refreshJob: Job? = null
    private var rerouting = false
    private val dismissed = mutableSetOf<String>()
    private var externalIncidents: List<Incident> = emptyList()
    private var reportIncidents: List<Incident> = emptyList()

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        settings = Settings(app)
        voice = Voice(app)
        reports = defaultReportStore()
        _state.update { it.copy(reportsShared = reports.shared, muted = !settings.voice, appearance = settings.appearance, sunArea = settings.sunArea) }
        refreshJob = scope.launch {
            while (isActive) {
                refreshIncidents()
                delay(120_000)
            }
        }
    }

    fun showMessage(text: String) = _state.update { it.copy(message = text) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    fun onLocation(loc: Location) {
        val pos = LatLng(loc.latitude, loc.longitude)
        val first = _state.value.position == null
        val bearing = if (loc.hasBearing() && loc.speed > 2f) loc.bearing.toDouble() else _state.value.bearing
        _state.update { it.copy(position = pos, bearing = bearing, speedMps = if (loc.hasSpeed()) loc.speed.toDouble() else 0.0) }
        if (first) scope.launch { refreshIncidents() }
        val area = sunArea(pos)
        if (area != _state.value.sunArea) {
            settings.sunArea = area
            _state.update { it.copy(sunArea = area) }
        }

        val t = trip ?: return
        if (_state.value.mode != Mode.DRIVE) return
        val u = t.onFix(Fix(pos, loc.speed.toDouble(), loc.time, if (loc.hasAccuracy()) loc.accuracy.toDouble() else 10.0))
        val alert = u.alert?.takeIf { it.incident.id !in dismissed }
        _state.update { it.copy(nav = u.state, alert = alert) }
        u.speech.forEach { speak(it) }
        if (alert != null) u.alertToSpeak?.let { speak(it) }
        if (u.arrived) arrive()
        else if (u.needReroute) reroute(pos)
    }

    private fun speak(text: String) {
        if (!_state.value.muted) voice.say(text)
    }

    fun planRoute(dest: Place) {
        val from = _state.value.position
        settings.addRecent(dest)
        if (from == null) {
            showMessage("Waiting for your location…")
            return
        }
        _state.update { it.copy(mode = Mode.CHOOSE, destination = dest, routes = emptyList(), selected = 0, loadingRoute = true) }
        scope.launch {
            runCatching { RoutingClient.route(from, dest.pos) }
                .onSuccess { routes ->
                    if (routes.isEmpty()) showMessage("No driving route found to ${dest.name}.")
                    _state.update { it.copy(routes = routes, loadingRoute = false) }
                }
                .onFailure {
                    _state.update { s -> s.copy(loadingRoute = false) }
                    showMessage("Couldn't get a route. Check your connection and try again.")
                }
        }
    }

    fun selectRoute(i: Int) = _state.update { it.copy(selected = i.coerceIn(0, (it.routes.size - 1).coerceAtLeast(0))) }

    fun startDriving() {
        val route = _state.value.route ?: return
        trip = Trip(route).also { it.setIncidents(allIncidents()) }
        _state.update { it.copy(mode = Mode.DRIVE, routes = listOf(route), selected = 0, nav = null, alert = null) }
        ContextCompat.startForegroundService(app, Intent(app, NavigationService::class.java))
        scope.launch { refreshIncidents() }
    }

    fun cancelRoute() {
        trip = null
        _state.update { it.copy(mode = Mode.BROWSE, destination = null, routes = emptyList(), nav = null, alert = null, loadingRoute = false) }
    }

    fun endDriving() {
        voice.stop()
        app.stopService(Intent(app, NavigationService::class.java))
        cancelRoute()
    }

    private fun arrive() {
        trip = null
        app.stopService(Intent(app, NavigationService::class.java))
        _state.update { it.copy(mode = Mode.ARRIVED, alert = null) }
    }

    private fun reroute(from: LatLng) {
        val dest = _state.value.destination ?: return
        if (rerouting) return
        rerouting = true
        scope.launch {
            runCatching { RoutingClient.route(from, dest.pos) }
                .onSuccess { routes ->
                    val r = routes.firstOrNull()
                    if (r != null) {
                        trip?.replaceRoute(r)
                        _state.update { it.copy(routes = listOf(r), selected = 0) }
                        speak("Route updated")
                    }
                }
            rerouting = false
        }
    }

    fun setAppearance(a: Appearance) {
        settings.appearance = a
        _state.update { it.copy(appearance = a) }
    }

    fun toggleMute() {
        val muted = !_state.value.muted
        if (muted) voice.stop()
        settings.voice = !muted
        _state.update { it.copy(muted = muted) }
    }

    fun report(type: IncidentType) {
        val pos = _state.value.position ?: run { showMessage("Waiting for your location…"); return }
        scope.launch {
            runCatching { reports.send(type, pos) }
                .onSuccess { r ->
                    reportIncidents = reportIncidents + ReportRules.toIncident(r)
                    publishIncidents()
                    showMessage(
                        if (reports.shared) "${ReportRules.label(type)} reported. Thanks!"
                        else "${ReportRules.label(type)} saved on this phone. Sharing with other drivers needs the reports server (see the app's README).",
                    )
                }
                .onFailure { showMessage("Couldn't send the report. Check your connection.") }
        }
    }

    fun vote(incident: Incident, stillThere: Boolean) {
        if (!stillThere) dismissed += incident.id
        _state.update { it.copy(alert = if (stillThere) it.alert else null) }
        if (incident.id.startsWith("report-")) {
            scope.launch { runCatching { reports.vote(incident.id.removePrefix("report-"), stillThere) } }
        }
        if (!stillThere) publishIncidents()
    }

    private suspend fun refreshIncidents() {
        val pos = _state.value.position ?: return
        val box = bboxOf(listOf(pos), Config.INCIDENT_RADIUS_METERS)
        externalIncidents = IncidentClient.incidents(pos, box, settings.tomTomKey)
        runCatching { reports.nearby(box) }.onSuccess { list -> reportIncidents = list.map { ReportRules.toIncident(it) } }
        publishIncidents()
    }

    private fun allIncidents(): List<Incident> = (externalIncidents + reportIncidents).filter { it.id !in dismissed }

    private fun publishIncidents() {
        val all = allIncidents()
        trip?.setIncidents(all)
        _state.update { it.copy(incidents = all) }
    }
}
