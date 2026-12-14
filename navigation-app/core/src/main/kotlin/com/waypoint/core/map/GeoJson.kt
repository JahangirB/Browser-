package com.waypoint.core.map

import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.Incident
import com.waypoint.core.reports.ReportRules
import com.waypoint.core.route.Route
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** GeoJSON strings for the map's own sources (routes, incidents, destination, car). */
object GeoJson {
    private fun coords(p: LatLng) = buildJsonArray { add(JsonPrimitive(p.lon)); add(JsonPrimitive(p.lat)) }

    private fun collection(features: List<JsonObject>) = buildJsonObject {
        put("type", "FeatureCollection")
        put("features", JsonArray(features))
    }.toString()

    private fun feature(geometry: JsonObject, props: JsonObject) = buildJsonObject {
        put("type", "Feature")
        put("geometry", geometry)
        put("properties", props)
    }

    fun routes(routes: List<Route>, selected: Int): String {
        val order = routes.indices.sortedBy { it == selected }
        return collection(order.map { i ->
            feature(
                buildJsonObject {
                    put("type", "LineString")
                    put("coordinates", JsonArray(routes[i].geometry.map { coords(it) }))
                },
                buildJsonObject { put("selected", i == selected); put("index", i) },
            )
        })
    }

    fun incidents(list: List<Incident>): String = collection(list.map { inc ->
        feature(
            buildJsonObject { put("type", "Point"); put("coordinates", coords(inc.pos)) },
            buildJsonObject {
                put("id", inc.id)
                put("type", ReportRules.code(inc.type))
                put("title", inc.title)
            },
        )
    })

    fun point(p: LatLng?, bearing: Double = 0.0): String =
        if (p == null) collection(emptyList()) else collection(listOf(
            feature(
                buildJsonObject { put("type", "Point"); put("coordinates", coords(p)) },
                buildJsonObject { put("bearing", bearing) },
            ),
        ))
}
