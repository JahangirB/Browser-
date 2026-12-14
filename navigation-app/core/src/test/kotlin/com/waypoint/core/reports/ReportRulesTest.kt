package com.waypoint.core.reports

import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.IncidentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportRulesTest {
    private val min = 60_000L
    private fun r(type: IncidentType, created: Long, confirmed: Long = created, gone: Int = 0) =
        Report("id", type, LatLng(51.5, -0.1), created, confirmed, gone)

    @Test fun policeExpiresAfter30Minutes() = assertFalse(ReportRules.isActive(r(IncidentType.POLICE, 0), 31 * min))
    @Test fun policeActiveAt29Minutes() = assertTrue(ReportRules.isActive(r(IncidentType.POLICE, 0), 29 * min))
    @Test fun confirmResetsTimer() = assertTrue(ReportRules.isActive(r(IncidentType.POLICE, 0, confirmed = 25 * min), 50 * min))
    @Test fun hazardLastsAnHour() = assertTrue(ReportRules.isActive(r(IncidentType.HAZARD, 0), 59 * min))
    @Test fun threeGoneVotesRemove() = assertFalse(ReportRules.isActive(r(IncidentType.HAZARD, 0, gone = 3), 1 * min))
    @Test fun toIncidentKeepsTypeAndSource() {
        val i = ReportRules.toIncident(r(IncidentType.CRASH, 5 * min))
        assertEquals(IncidentType.CRASH, i.type)
        assertEquals("Crash reported", i.title)
        assertEquals("Waypoint drivers", i.source)
        assertEquals(5 * min, i.reportedAtMillis)
    }
    @Test fun parsesSupabaseRows() {
        val rows = parseReports(javaClass.getResource("/supabase_reports.json")!!.readText())
        assertEquals(2, rows.size)
        assertEquals(IncidentType.POLICE, rows[0].type)
        assertEquals(1797260400000L, rows[0].createdAt)
        assertEquals(1797261000000L, rows[1].confirmedAt)
        assertEquals(1, rows[1].goneVotes)
    }
    @Test fun typeCodesRoundTrip() = IncidentType.entries.forEach { assertEquals(it, ReportRules.typeFromCode(ReportRules.code(it))) }
}
