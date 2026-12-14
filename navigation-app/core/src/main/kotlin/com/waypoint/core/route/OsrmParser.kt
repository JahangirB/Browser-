package com.waypoint.core.route

import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.decodePolyline
import com.waypoint.core.json.arr
import com.waypoint.core.json.asArray
import com.waypoint.core.json.dbl
import com.waypoint.core.json.int
import com.waypoint.core.json.obj
import com.waypoint.core.json.parseJson
import com.waypoint.core.json.str
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Parses an OSRM v5 `route` response requested with `geometries=polyline6&steps=true`. */
fun parseOsrm(json: String): List<Route> {
    val root = parseJson(json)
    val code = root.str("code")
    if (code != "Ok") throw RouteError(root.str("message") ?: code ?: "Routing failed")
    return root.arr("routes").orEmpty().map { parseRoute(it) }
}

private fun parseRoute(r: JsonElement): Route {
    val legs = r.arr("legs").orEmpty()
    return Route(
        geometry = decodePolyline(r.str("geometry").orEmpty(), 6),
        steps = legs.flatMap { leg -> leg.arr("steps").orEmpty().map { parseStep(it) } },
        distanceMeters = r.dbl("distance") ?: 0.0,
        durationSeconds = r.dbl("duration") ?: 0.0,
        summary = legs.mapNotNull { it.str("summary") }.filter { it.isNotBlank() }.joinToString(", "),
    )
}

private fun parseStep(s: JsonElement): Step {
    val m = s.obj("maneuver")
    val loc = m.arr("location")
    val location = if (loc != null && loc.size == 2) {
        LatLng(loc[1].jsonPrimitive.doubleOrNull ?: 0.0, loc[0].jsonPrimitive.doubleOrNull ?: 0.0)
    } else LatLng(0.0, 0.0)
    return Step(
        kind = kindOf(m.str("type")),
        modifier = m.str("modifier"),
        roadName = s.str("name").orEmpty(),
        ref = s.str("ref")?.takeIf { it.isNotBlank() },
        exit = m.int("exit"),
        location = location,
        distanceMeters = s.dbl("distance") ?: 0.0,
        durationSeconds = s.dbl("duration") ?: 0.0,
        geometry = s.str("geometry")?.let { decodePolyline(it, 6) }.orEmpty(),
    )
}

private fun kindOf(type: String?): ManeuverKind = when (type) {
    "depart" -> ManeuverKind.DEPART
    "turn" -> ManeuverKind.TURN
    "new name" -> ManeuverKind.NEW_NAME
    "merge" -> ManeuverKind.MERGE
    "on ramp" -> ManeuverKind.ON_RAMP
    "off ramp" -> ManeuverKind.OFF_RAMP
    "fork" -> ManeuverKind.FORK
    "end of road" -> ManeuverKind.END_OF_ROAD
    "continue" -> ManeuverKind.CONTINUE
    "roundabout", "rotary", "roundabout turn" -> ManeuverKind.ROUNDABOUT
    "exit roundabout", "exit rotary" -> ManeuverKind.ROUNDABOUT_EXIT
    "arrive" -> ManeuverKind.ARRIVE
    else -> ManeuverKind.OTHER
}
