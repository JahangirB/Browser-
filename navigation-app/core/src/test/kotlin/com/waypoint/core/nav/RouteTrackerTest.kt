package com.waypoint.core.nav

import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.cumulativeDistances
import com.waypoint.core.geo.pointAlong
import com.waypoint.core.route.parseOsrm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteTrackerTest {
    private val route = parseOsrm(javaClass.getResource("/osrm_route.json")!!.readText())[0]
    private val cum = cumulativeDistances(route.geometry)
    private var t = 0L

    private fun fixAt(along: Double, offsetNorthMeters: Double = 0.0, speed: Double = 10.0): Fix {
        val p = pointAlong(route.geometry, cum, along)
        t += 1000
        return Fix(LatLng(p.lat + offsetNorthMeters / 111_195.0, p.lon), speed, t, 5.0)
    }

    private fun drive(tracker: RouteTracker, step: Double = 10.0): List<NavEvent> {
        val events = mutableListOf<NavEvent>()
        var a = 0.0
        while (a <= cum.last() + 1) { events += tracker.update(fixAt(a)); a += step }
        return events
    }

    @Test
    fun drivingTheRouteAdvancesStepsAndArrivesOnce() {
        val tracker = RouteTracker(route)
        val events = drive(tracker)
        val indices = events.filterIsInstance<NavEvent.Progress>().map { it.state.stepIndex }
        assertTrue(indices.zipWithNext().all { (a, b) -> b >= a })
        assertEquals(route.steps.lastIndex, indices.last())
        assertEquals(1, events.count { it is NavEvent.Arrived })
        assertEquals(0, events.count { it is NavEvent.OffRoute })
    }

    @Test
    fun firstUpcomingManeuverIsStepOne() {
        val tracker = RouteTracker(route)
        tracker.update(fixAt(0.0))
        assertEquals(1, tracker.state.stepIndex)
        assertEquals(79.0, tracker.state.distanceToManeuver, 15.0)
    }

    @Test
    fun eachSpokenPromptIsUniqueAndTurnsAreAnnounced() {
        val speaks = drive(RouteTracker(route)).filterIsInstance<NavEvent.Speak>().map { it.text }
        assertEquals(speaks.size, speaks.toSet().size)
        assertTrue(speaks.any { it == "Turn right onto Duncannon Street" })
        assertTrue(speaks.any { it.startsWith("In a quarter of a mile, continue onto Aldwych") })
        assertTrue(speaks.first().startsWith("Head off on Charing Cross"))
    }

    @Test
    fun threeFixesOffRouteEmitOneOffRoute() {
        val tracker = RouteTracker(route)
        tracker.update(fixAt(300.0))
        val events = (1..3).flatMap { tracker.update(fixAt(310.0 + it, offsetNorthMeters = 60.0)) }
        assertEquals(1, events.count { it is NavEvent.OffRoute })
    }

    @Test
    fun twoFixesOffThenBackIsNotOffRoute() {
        val tracker = RouteTracker(route)
        val events = mutableListOf<NavEvent>()
        events += tracker.update(fixAt(300.0))
        events += tracker.update(fixAt(305.0, offsetNorthMeters = 60.0))
        events += tracker.update(fixAt(310.0, offsetNorthMeters = 60.0))
        events += tracker.update(fixAt(315.0))
        events += tracker.update(fixAt(320.0, offsetNorthMeters = 60.0))
        assertEquals(0, events.count { it is NavEvent.OffRoute })
    }

    @Test
    fun gpsJitterAtStandstillKeepsStepAndRoute() {
        val tracker = RouteTracker(route)
        tracker.update(fixAt(450.0))
        val step = tracker.state.stepIndex
        val jitter = listOf(12.0, -14.0, 9.0, -11.0, 14.0, -13.0, 10.0, -12.0, 13.0, -9.0)
        val events = jitter.flatMap { tracker.update(fixAt(450.0 + it / 2, offsetNorthMeters = it, speed = 0.0)) }
        assertEquals(0, events.count { it is NavEvent.OffRoute })
        assertEquals(step, tracker.state.stepIndex)
    }

    @Test
    fun remainingDistanceShrinks() {
        val tracker = RouteTracker(route)
        tracker.update(fixAt(1000.0))
        assertEquals(cum.last() - 1000.0, tracker.state.distanceRemaining, 5.0)
        assertEquals(1000.0 / cum.last(), tracker.state.progressFraction, 0.01)
    }
}
