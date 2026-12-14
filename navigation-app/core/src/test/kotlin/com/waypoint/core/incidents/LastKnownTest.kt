package com.waypoint.core.incidents

import com.waypoint.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Test

class LastKnownTest {
    private fun inc(id: String) = Incident(id, IncidentType.CRASH, LatLng(51.5, -0.1), "Crash", "", "TfL", 0L)

    @Test fun failedSourceKeepsItsLastList() {
        val cache = LastKnown()
        cache.update("tfl", listOf(inc("a")))
        cache.update("tomtom", listOf(inc("b")))
        cache.update("tfl", null) // network failure while driving
        assertEquals(listOf("a", "b"), cache.all().map { it.id })
    }

    @Test fun successfulEmptyResultClearsTheSource() {
        val cache = LastKnown()
        cache.update("tfl", listOf(inc("a")))
        cache.update("tfl", emptyList())
        assertEquals(emptyList<String>(), cache.all().map { it.id })
    }
}
