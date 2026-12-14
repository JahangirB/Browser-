package com.waypoint.core.route

import com.waypoint.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OsrmParserTest {
    private val json = javaClass.getResource("/osrm_route.json")!!.readText()

    @Test
    fun parsesRealRoute() {
        val routes = parseOsrm(json)
        assertEquals(1, routes.size)
        val r = routes[0]
        assertEquals(2797.6, r.distanceMeters, 0.1)
        assertEquals(453.6, r.durationSeconds, 0.1)
        assertEquals(12, r.steps.size)
        assertEquals("Strand, Aldwych", r.summary)
        assertTrue(r.geometry.size > 20)
        assertEquals(51.5076, r.geometry.first().lat, 0.001)
    }

    @Test
    fun mapsManeuverKinds() {
        val s = parseOsrm(json)[0].steps
        assertEquals(ManeuverKind.DEPART, s[0].kind)
        assertEquals(ManeuverKind.ROUNDABOUT_EXIT, s[1].kind)
        assertEquals(3, s[1].exit)
        assertEquals("A4", s[1].ref)
        assertEquals(ManeuverKind.TURN, s[2].kind)
        assertEquals("right", s[2].modifier)
        assertEquals(ManeuverKind.NEW_NAME, s[4].kind)
        assertEquals(ManeuverKind.ARRIVE, s[11].kind)
        assertEquals(LatLng(51.50757, -0.12771), s[1].location)
    }

    @Test(expected = RouteError::class)
    fun errorCodeThrows() {
        parseOsrm("""{"code":"NoRoute","message":"Impossible route between points"}""")
    }
}
