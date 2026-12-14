package com.waypoint.core.incidents

import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.projectOnto

data class Alert(val incident: Incident, val distanceAhead: Double)

const val ALERT_AHEAD_METERS = 1609.0
const val ALERT_ROUTE_DISTANCE_METERS = 50.0

/** Nearest incident within 1 mile ahead along the route and within 50 m of it. */
fun nextAlert(route: List<LatLng>, cumulative: DoubleArray, alongNow: Double, incidents: List<Incident>): Alert? {
    if (route.size < 2) return null
    return incidents.mapNotNull { inc ->
        val p = projectOnto(route, inc.pos, cumulative)
        val ahead = p.alongMeters - alongNow
        if (p.distanceFromLine <= ALERT_ROUTE_DISTANCE_METERS && ahead > 0 && ahead <= ALERT_AHEAD_METERS) Alert(inc, ahead) else null
    }.minByOrNull { it.distanceAhead }
}
