package com.waypoint.nav.data

import com.waypoint.core.api.Endpoints
import com.waypoint.core.geo.BBox
import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.reports.Report
import com.waypoint.core.reports.ReportRules
import com.waypoint.core.reports.parseReports
import org.json.JSONObject
import java.time.Instant
import java.util.UUID

interface ReportStore {
    /** True when reports are shared with other drivers. */
    val shared: Boolean
    suspend fun nearby(box: BBox): List<Report>
    suspend fun send(type: IncidentType, pos: LatLng): Report
    suspend fun vote(reportId: String, stillThere: Boolean)
}

/** Shared reports in a Supabase table (see navigation-app/supabase/reports.sql). */
class SupabaseReportStore(private val base: String, private val anonKey: String) : ReportStore {
    override val shared = true
    private val headers get() = mapOf("apikey" to anonKey, "Authorization" to "Bearer $anonKey")

    override suspend fun nearby(box: BBox): List<Report> {
        val since = Instant.now().minusSeconds(2 * 3600).toString()
        return parseReports(Http.get(Endpoints.supabaseNearby(base, box, since), headers))
            .filter { ReportRules.isActive(it, System.currentTimeMillis()) }
    }

    override suspend fun send(type: IncidentType, pos: LatLng): Report {
        val body = JSONObject().put("type", ReportRules.code(type)).put("lat", pos.lat).put("lon", pos.lon).toString()
        val text = Http.postJson("$base/rest/v1/reports", body, headers + ("Prefer" to "return=representation"))
        return parseReports(text).firstOrNull() ?: Report(UUID.randomUUID().toString(), type, pos, System.currentTimeMillis(), System.currentTimeMillis(), 0)
    }

    override suspend fun vote(reportId: String, stillThere: Boolean) {
        val body = JSONObject().put("report_id", reportId).put("still_there", stillThere).toString()
        Http.postJson("$base/rest/v1/rpc/vote_report", body, headers)
    }
}

/** Used when no Supabase project is configured: reports stay on this phone. */
class LocalReportStore : ReportStore {
    override val shared = false
    private val reports = mutableListOf<Report>()

    override suspend fun nearby(box: BBox): List<Report> {
        val now = System.currentTimeMillis()
        return synchronized(reports) { reports.filter { box.contains(it.pos) && ReportRules.isActive(it, now) } }
    }

    override suspend fun send(type: IncidentType, pos: LatLng): Report {
        val now = System.currentTimeMillis()
        return Report(UUID.randomUUID().toString(), type, pos, now, now, 0).also { synchronized(reports) { reports += it } }
    }

    override suspend fun vote(reportId: String, stillThere: Boolean) {
        synchronized(reports) {
            val i = reports.indexOfFirst { it.id == reportId }
            if (i < 0) return
            val r = reports[i]
            reports[i] = if (stillThere) r.copy(confirmedAt = System.currentTimeMillis()) else r.copy(goneVotes = r.goneVotes + 1)
        }
    }
}

fun defaultReportStore(): ReportStore =
    if (Config.SUPABASE_URL.isNotBlank() && Config.SUPABASE_ANON_KEY.isNotBlank()) SupabaseReportStore(Config.SUPABASE_URL, Config.SUPABASE_ANON_KEY)
    else LocalReportStore()
