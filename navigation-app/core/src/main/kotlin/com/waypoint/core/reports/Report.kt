package com.waypoint.core.reports

import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.incidents.isoMillis
import com.waypoint.core.json.asArray
import com.waypoint.core.json.dbl
import com.waypoint.core.json.int
import com.waypoint.core.json.parseJson
import com.waypoint.core.json.str

data class Report(
    val id: String,
    val type: IncidentType,
    val pos: LatLng,
    val createdAt: Long,
    val confirmedAt: Long,
    val goneVotes: Int,
)

object ReportRules {
    private const val MINUTE = 60_000L
    const val GONE_VOTES_TO_REMOVE = 3

    fun lifetimeMillis(type: IncidentType): Long = if (type == IncidentType.POLICE) 30 * MINUTE else 60 * MINUTE

    fun isActive(r: Report, now: Long): Boolean =
        r.goneVotes < GONE_VOTES_TO_REMOVE && now - maxOf(r.createdAt, r.confirmedAt) <= lifetimeMillis(r.type)

    fun label(type: IncidentType): String = when (type) {
        IncidentType.POLICE -> "Police"
        IncidentType.CRASH -> "Crash"
        IncidentType.HAZARD -> "Hazard"
        IncidentType.CAMERA -> "Camera"
        IncidentType.CLOSURE -> "Closure"
        IncidentType.TRAFFIC -> "Traffic"
        IncidentType.ROADWORKS -> "Roadworks"
        IncidentType.FUEL -> "Fuel price"
        IncidentType.MAP_ISSUE -> "Map issue"
    }

    fun toIncident(r: Report) = Incident(
        id = "report-${r.id}",
        type = r.type,
        pos = r.pos,
        title = "${label(r.type)} reported",
        detail = "",
        source = "Waypoint drivers",
        reportedAtMillis = r.createdAt,
    )

    fun code(type: IncidentType): String = type.name.lowercase()
    fun typeFromCode(code: String?): IncidentType? = IncidentType.entries.firstOrNull { it.name.equals(code, ignoreCase = true) }
}

/** Rows from the Supabase `reports` table. Rows with an unknown type or no time are skipped. */
fun parseReports(json: String): List<Report> = runCatching {
    parseJson(json).asArray().orEmpty().mapNotNull { r ->
        val type = ReportRules.typeFromCode(r.str("type")) ?: return@mapNotNull null
        val created = isoMillis(r.str("created_at")) ?: return@mapNotNull null
        Report(
            id = r.str("id") ?: return@mapNotNull null,
            type = type,
            pos = LatLng(r.dbl("lat") ?: return@mapNotNull null, r.dbl("lon") ?: return@mapNotNull null),
            createdAt = created,
            confirmedAt = isoMillis(r.str("confirmed_at")) ?: created,
            goneVotes = r.int("gone_votes") ?: 0,
        )
    }
}.getOrDefault(emptyList())
