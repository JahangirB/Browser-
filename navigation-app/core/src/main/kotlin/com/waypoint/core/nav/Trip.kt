package com.waypoint.core.nav

import com.waypoint.core.geo.cumulativeDistances
import com.waypoint.core.incidents.Alert
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.incidents.nextAlert
import com.waypoint.core.reports.ReportRules
import com.waypoint.core.route.Route

data class TripUpdate(
    val state: NavState,
    val speech: List<String>,
    val alert: Alert?,
    /** Set the first time an alert appears, so it is spoken once. */
    val alertToSpeak: String?,
    val needReroute: Boolean,
    val arrived: Boolean,
)

/** One drive: route tracking plus incident alerts and re-route throttling. */
class Trip(route: Route) {
    companion object {
        const val REROUTE_INTERVAL_MILLIS = 10_000L
        const val DRIVER_SOURCE = "Waypoint drivers"

        fun alertSpeech(inc: Incident): String = when {
            inc.type == IncidentType.CAMERA -> "Speed camera ahead"
            inc.source == DRIVER_SOURCE -> "${ReportRules.label(inc.type)} reported ahead"
            else -> "${ReportRules.label(inc.type)} ahead"
        }
    }

    var route: Route = route
        private set
    private var tracker = RouteTracker(route)
    private var cum = cumulativeDistances(route.geometry)
    private var incidents: List<Incident> = emptyList()
    private val announced = mutableSetOf<String>()
    private var lastRerouteAt: Long? = null

    val state: NavState get() = tracker.state

    fun setIncidents(list: List<Incident>) {
        incidents = list
    }

    /** After a re-route: follow the new route without repeating the start prompt or old alerts. */
    fun replaceRoute(newRoute: Route) {
        route = newRoute
        tracker = RouteTracker(newRoute, announceStart = false)
        cum = cumulativeDistances(newRoute.geometry)
    }

    fun onFix(fix: Fix): TripUpdate {
        val events = tracker.update(fix)
        val speech = events.filterIsInstance<NavEvent.Speak>().map { it.text }
        var reroute = false
        if (events.any { it is NavEvent.OffRoute }) {
            val last = lastRerouteAt
            if (last == null || fix.timeMillis - last >= REROUTE_INTERVAL_MILLIS) {
                reroute = true
                lastRerouteAt = fix.timeMillis
            }
        }
        val alert = nextAlert(route.geometry, cum, tracker.state.alongMeters, incidents)
        val toSpeak = alert?.takeIf { announced.add(it.incident.id) }?.let { alertSpeech(it.incident) }
        return TripUpdate(
            state = tracker.state,
            speech = speech,
            alert = alert,
            alertToSpeak = toSpeak,
            needReroute = reroute,
            arrived = events.any { it is NavEvent.Arrived },
        )
    }
}
