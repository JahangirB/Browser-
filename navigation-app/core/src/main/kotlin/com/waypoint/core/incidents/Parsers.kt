package com.waypoint.core.incidents

import com.waypoint.core.geo.LatLng
import com.waypoint.core.json.arr
import com.waypoint.core.json.asArray
import com.waypoint.core.json.dbl
import com.waypoint.core.json.int
import com.waypoint.core.json.long
import com.waypoint.core.json.obj
import com.waypoint.core.json.parseJson
import com.waypoint.core.json.prim
import com.waypoint.core.json.str
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.OffsetDateTime

internal fun isoMillis(s: String?): Long? = s?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

/**
 * TfL Road Disruption feed (London). Keeps collisions, closures and anything Moderate or worse;
 * the many "Minimal" works would bury the map.
 */
fun parseTfl(json: String): List<Incident> = runCatching {
    parseJson(json).asArray().orEmpty().mapNotNull { d ->
        val point = d.str("point")?.trim('[', ']')?.split(',')?.mapNotNull { it.trim().toDoubleOrNull() }
        if (point == null || point.size != 2) return@mapNotNull null
        val category = d.str("category").orEmpty()
        val severity = d.str("severity").orEmpty()
        val closed = d.prim("hasClosures")?.booleanOrNull == true
        if (d.str("status")?.startsWith("Active") == false) return@mapNotNull null
        val type = when {
            closed -> IncidentType.CLOSURE
            category.startsWith("Collision") -> IncidentType.CRASH
            category.contains("Works") -> IncidentType.ROADWORKS
            category.startsWith("Planned") || category.contains("Congestion") -> IncidentType.TRAFFIC
            else -> IncidentType.HAZARD
        }
        val important = type == IncidentType.CRASH || type == IncidentType.CLOSURE || severity == "Moderate" || severity == "Serious"
        if (!important) return@mapNotNull null
        Incident(
            id = d.str("id") ?: return@mapNotNull null,
            type = type,
            pos = LatLng(point[1], point[0]),
            title = d.str("location") ?: category,
            detail = (d.str("currentUpdate")?.takeIf { it.isNotBlank() } ?: d.str("comments")).orEmpty().trim(),
            source = "TfL",
            reportedAtMillis = isoMillis(d.str("lastModifiedTime") ?: d.str("startDateTime")),
        )
    }
}.getOrDefault(emptyList())

/** TomTom Incident Details API v5. */
fun parseTomTom(json: String): List<Incident> = runCatching {
    parseJson(json).arr("incidents").orEmpty().mapNotNull { f ->
        val p = f.obj("properties")
        val pos = firstCoordinate(f.obj("geometry")) ?: return@mapNotNull null
        val type = when (p.int("iconCategory")) {
            1 -> IncidentType.CRASH
            6 -> IncidentType.TRAFFIC
            7, 8 -> IncidentType.CLOSURE
            9 -> IncidentType.ROADWORKS
            else -> IncidentType.HAZARD
        }
        val description = p.arr("events")?.firstOrNull()?.str("description") ?: "Incident"
        val road = p.arr("roadNumbers")?.mapNotNull { it.jsonPrimitive.content.takeIf { s -> s.isNotBlank() } }?.firstOrNull()
        val from = p.str("from")
        val to = p.str("to")
        Incident(
            id = p.str("id") ?: return@mapNotNull null,
            type = type,
            pos = pos,
            title = if (road != null) "$description · $road" else description,
            detail = if (from != null && to != null) "$from to $to" else from ?: to ?: "",
            source = "TomTom",
            reportedAtMillis = isoMillis(p.str("startTime")),
        )
    }
}.getOrDefault(emptyList())

private fun firstCoordinate(geometry: JsonElement?): LatLng? {
    val coords = geometry.arr("coordinates") ?: return null
    val first: JsonArray = if (coords.firstOrNull() is JsonArray) coords.first() as JsonArray else coords
    if (first.size < 2) return null
    val lon = first[0].jsonPrimitive.doubleOrNull ?: return null
    val lat = first[1].jsonPrimitive.doubleOrNull ?: return null
    return LatLng(lat, lon)
}

/** Overpass API result for `node[highway=speed_camera]`. */
fun parseOverpassCameras(json: String): List<Incident> = runCatching {
    parseJson(json).arr("elements").orEmpty().mapNotNull { e ->
        if (e.str("type") != "node") return@mapNotNull null
        val lat = e.dbl("lat") ?: return@mapNotNull null
        val lon = e.dbl("lon") ?: return@mapNotNull null
        val limit = e.obj("tags").str("maxspeed")
        Incident(
            id = "osm-${e.long("id") ?: return@mapNotNull null}",
            type = IncidentType.CAMERA,
            pos = LatLng(lat, lon),
            title = if (limit != null) "Speed camera · $limit" else "Speed camera",
            detail = "",
            source = "OpenStreetMap",
            reportedAtMillis = null,
        )
    }
}.getOrDefault(emptyList())
