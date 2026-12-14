package com.waypoint.core.incidents

import com.waypoint.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncidentParsersTest {
    private fun res(name: String) = javaClass.getResource("/$name")!!.readText()

    @Test fun tflKeepsSeriousCrashesAndClosuresOnly() {
        val list = parseTfl(res("tfl_disruptions.json"))
        assertEquals(listOf("TIMS-235104", "TIMS-239351", "TIMS-236361", "TIMS-T1", "TIMS-T2"), list.map { it.id })
    }
    @Test fun tflMapsTypesAndPoint() {
        val list = parseTfl(res("tfl_disruptions.json")).associateBy { it.id }
        assertEquals(IncidentType.ROADWORKS, list["TIMS-235104"]!!.type)
        assertEquals(IncidentType.CRASH, list["TIMS-T1"]!!.type)
        assertEquals(IncidentType.CLOSURE, list["TIMS-T2"]!!.type)
        assertEquals(LatLng(51.344424, -0.316455), list["TIMS-235104"]!!.pos)
        assertEquals("TfL", list["TIMS-T1"]!!.source)
        assertTrue(list["TIMS-235104"]!!.title.contains("LEATHERHEAD ROAD", ignoreCase = true))
    }
    @Test fun tflGarbageGivesEmpty() = assertEquals(emptyList<Incident>(), parseTfl("""{"message":"rate limited"}"""))

    @Test fun tomTomMapsIconCategories() {
        val list = parseTomTom(res("tomtom_incidents.json"))
        assertEquals(listOf(IncidentType.CRASH, IncidentType.TRAFFIC, IncidentType.CLOSURE, IncidentType.HAZARD), list.map { it.type })
        assertEquals(LatLng(51.6, -0.2), list[1].pos)
        assertEquals("Stationary traffic · A406", list[1].title)
        assertEquals("Brent Cross to Staples Corner", list[1].detail)
        assertEquals(1797260400000L, list[1].reportedAtMillis)
    }

    @Test fun overpassCamerasAreNodesOnly() {
        val list = parseOverpassCameras(res("overpass_cameras.json"))
        assertEquals(2, list.size)
        assertEquals(IncidentType.CAMERA, list[0].type)
        assertEquals("Speed camera · 30 mph", list[0].title)
        assertEquals("osm-101", list[0].id)
    }
}
