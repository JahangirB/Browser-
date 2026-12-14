package com.waypoint.core.incidents

import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.cumulativeDistances
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlertFilterTest {
    // Straight line due east along 51.5 N, ~3.5 km.
    private val route = listOf(LatLng(51.5, -0.15), LatLng(51.5, -0.10))
    private val cum = cumulativeDistances(route)
    private val degPerM = 1.0 / (111_195.0 * Math.cos(Math.toRadians(51.5)))
    private fun at(alongM: Double, northM: Double = 0.0) = LatLng(51.5 + northM / 111_195.0, -0.15 + alongM * degPerM)
    private fun inc(id: String, p: LatLng) = Incident(id, IncidentType.POLICE, p, "Police", "", "Waypoint", null)

    @Test fun picksNearestAhead() {
        val a = nextAlert(route, cum, 1000.0, listOf(inc("far", at(2400.0)), inc("near", at(1500.0))))
        assertEquals("near", a!!.incident.id)
        assertEquals(500.0, a.distanceAhead, 3.0)
    }
    @Test fun ignoresBehind() = assertNull(nextAlert(route, cum, 1000.0, listOf(inc("b", at(900.0)))))
    @Test fun ignoresBeyondOneMile() = assertNull(nextAlert(route, cum, 0.0, listOf(inc("x", at(1700.0)))))
    @Test fun ignoresOffRoute() = assertNull(nextAlert(route, cum, 0.0, listOf(inc("x", at(500.0, northM = 70.0)))))
    @Test fun keepsSlightlyOffRoute() = assertEquals("x", nextAlert(route, cum, 0.0, listOf(inc("x", at(500.0, northM = 30.0))))!!.incident.id)
}
