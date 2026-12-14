package com.waypoint.core.map

import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.route.Route
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class GeoJsonTest {
    private fun features(s: String) = Json.parseToJsonElement(s).jsonObject["features"]!!.jsonArray.map { it.jsonObject }
    private fun JsonObject.prop(k: String) = this["properties"]!!.jsonObject[k]!!.jsonPrimitive

    private val a = Route(listOf(LatLng(51.0, -1.0), LatLng(51.1, -1.1)), emptyList(), 1.0, 1.0, "A")
    private val b = Route(listOf(LatLng(52.0, -2.0), LatLng(52.1, -2.1)), emptyList(), 1.0, 1.0, "B")

    @Test fun routesPutSelectedLastWithLonLatOrder() {
        val f = features(GeoJson.routes(listOf(a, b), selected = 0))
        assertEquals(2, f.size)
        assertEquals(false, f[0].prop("selected").boolean)
        assertEquals(true, f[1].prop("selected").boolean)
        val first = f[1]["geometry"]!!.jsonObject["coordinates"]!!.jsonArray[0].jsonArray
        assertEquals(-1.0, first[0].jsonPrimitive.double, 0.0)
        assertEquals(51.0, first[1].jsonPrimitive.double, 0.0)
    }

    @Test fun incidentsCarryTypeCode() {
        val f = features(GeoJson.incidents(listOf(Incident("x", IncidentType.POLICE, LatLng(51.5, -0.1), "Police \"reported\"", "", "s", null))))
        assertEquals("police", f[0].prop("type").content)
        assertEquals("Police \"reported\"", f[0].prop("title").content)
    }

    @Test fun nullPointIsEmptyCollection() = assertEquals(0, features(GeoJson.point(null)).size)

    @Test fun pointHasBearing() {
        val f = features(GeoJson.point(LatLng(51.5, -0.1), bearing = 45.0))
        assertEquals(45.0, f[0].prop("bearing").double, 0.0)
    }
}
