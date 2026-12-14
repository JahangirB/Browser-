package com.waypoint.core.nav

import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.cumulativeDistances
import com.waypoint.core.geo.pointAlong
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.route.parseOsrm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTest {
    private val route = parseOsrm(javaClass.getResource("/osrm_route.json")!!.readText())[0]
    private val cum = cumulativeDistances(route.geometry)
    private fun fix(along: Double, t: Long, northM: Double = 0.0): Fix {
        val p = pointAlong(route.geometry, cum, along)
        return Fix(LatLng(p.lat + northM / 111_195.0, p.lon), 10.0, t, 5.0)
    }
    private val police = Incident("p1", IncidentType.POLICE, pointAlong(route.geometry, cum, 900.0), "Police reported", "", "Waypoint drivers", null)

    @Test fun alertIsAnnouncedOnce() {
        val trip = Trip(route)
        trip.setIncidents(listOf(police))
        val first = trip.onFix(fix(100.0, 1_000))
        assertEquals("p1", first.alert?.incident?.id)
        assertEquals("Police reported ahead", first.alertToSpeak)
        val second = trip.onFix(fix(150.0, 2_000))
        assertEquals("p1", second.alert?.incident?.id)
        assertNull(second.alertToSpeak)
    }

    @Test fun passedAlertDisappears() {
        val trip = Trip(route)
        trip.setIncidents(listOf(police))
        var last: TripUpdate? = null
        for (i in 0..95) last = trip.onFix(fix(i * 10.0, i * 1_000L))
        assertNull(last!!.alert)
    }

    @Test fun rerouteRequestedOnOffRouteThenThrottled() {
        val trip = Trip(route)
        trip.onFix(fix(300.0, 0))
        val ups = (1..3).map { trip.onFix(fix(305.0 + it, it * 1_000L, northM = 80.0)) }
        assertTrue(ups.last().needReroute)
        // Still off route: the tracker re-signals after 10 more fixes, but only 10 s later may we ask again.
        val later = (4..13).map { trip.onFix(fix(305.0 + it, 3_000L + it * 500L, northM = 80.0)) }
        assertFalse(later.any { it.needReroute })
        val muchLater = (14..30).map { trip.onFix(fix(305.0 + it, 20_000L + it * 1_000L, northM = 80.0)) }
        assertTrue(muchLater.any { it.needReroute })
    }

    @Test fun replacingRouteKeepsAnnouncedAlerts() {
        val trip = Trip(route)
        trip.setIncidents(listOf(police))
        trip.onFix(fix(100.0, 1_000))
        trip.replaceRoute(route)
        assertNull(trip.onFix(fix(120.0, 2_000)).alertToSpeak)
    }

    @Test fun speechListsVoiceThenAlert() {
        val trip = Trip(route)
        val u = trip.onFix(fix(0.0, 1_000))
        assertTrue(u.speech.first().startsWith("Head off"))
    }
}
