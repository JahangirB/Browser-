package com.waypoint.core.nav

import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.Projection
import com.waypoint.core.geo.cumulativeDistances
import com.waypoint.core.geo.distanceMeters
import com.waypoint.core.geo.projectOnto
import com.waypoint.core.route.Route
import com.waypoint.core.route.instructionText
import kotlin.math.max

data class Fix(val pos: LatLng, val speedMps: Double, val timeMillis: Long, val accuracy: Double)

data class NavState(
    /** Index into route.steps of the next maneuver. */
    val stepIndex: Int,
    val distanceToManeuver: Double,
    val distanceRemaining: Double,
    val durationRemaining: Double,
    val snapped: LatLng,
    val alongMeters: Double,
    val progressFraction: Double,
)

sealed interface NavEvent {
    data class Progress(val state: NavState) : NavEvent
    data object OffRoute : NavEvent
    data object Arrived : NavEvent
    data class Speak(val text: String) : NavEvent
}

/**
 * Follows a driver along a [Route]. Feed it every location fix; it reports progress,
 * voice prompts, off-route and arrival. Pure logic, no Android.
 */
class RouteTracker(val route: Route, private val announceStart: Boolean = true) {
    companion object {
        const val OFF_ROUTE_METERS = 40.0
        const val OFF_ROUTE_FIXES = 3
        const val ARRIVAL_METERS = 30.0
        const val MAX_USABLE_ACCURACY = 50.0
        const val FAR_PROMPT = 1609.0
        const val MID_PROMPT = 402.0
    }

    private val line = route.geometry
    private val cum = cumulativeDistances(line)
    private val total = cum.last()

    /** Along-route position of each step's maneuver point. */
    private val stepAlong: DoubleArray = run {
        val sum = route.steps.sumOf { it.distanceMeters }.takeIf { it > 0 } ?: 1.0
        val scale = total / sum
        val out = DoubleArray(route.steps.size)
        for (i in 1 until route.steps.size) out[i] = out[i - 1] + route.steps[i - 1].distanceMeters * scale
        out
    }

    private var along = 0.0
    private var upcoming = if (route.steps.size > 1) 1 else 0
    private var offCount = 0
    private var arrived = false
    private var started = false
    private var spokenLevel = 0
    private var maxSeenToManeuver = 0.0

    var state: NavState = makeState(line.firstOrNull() ?: LatLng(0.0, 0.0))
        private set

    fun update(fix: Fix): List<NavEvent> {
        if (arrived || line.size < 2) return emptyList()
        val events = mutableListOf<NavEvent>()
        val proj = if (!started) projectOnto(line, fix.pos, cum) else projectNear(fix.pos, fix.speedMps)
        if (!started) {
            started = true
            if (announceStart) route.steps.firstOrNull()?.let { events += NavEvent.Speak(instructionText(it)) }
        }
        if (proj.distanceFromLine > OFF_ROUTE_METERS) {
            if (fix.accuracy <= MAX_USABLE_ACCURACY) {
                offCount++
                if (offCount == OFF_ROUTE_FIXES || (offCount > OFF_ROUTE_FIXES && (offCount - OFF_ROUTE_FIXES) % 10 == 0)) {
                    events += NavEvent.OffRoute
                }
            }
            state = makeState(proj.point)
            events += NavEvent.Progress(state)
            return events
        }
        offCount = 0
        along = max(along, proj.alongMeters)

        while (upcoming < route.steps.lastIndex && along > stepAlong[upcoming] + 15.0) {
            upcoming++
            spokenLevel = 0
            maxSeenToManeuver = 0.0
        }

        val toManeuver = stepAlong[upcoming] - along
        maxSeenToManeuver = max(maxSeenToManeuver, toManeuver)
        prompt(toManeuver, fix.speedMps)?.let { events += NavEvent.Speak(it) }

        val destination = line.last()
        if (distanceMeters(fix.pos, destination) <= ARRIVAL_METERS || total - along <= ARRIVAL_METERS) {
            arrived = true
            upcoming = route.steps.lastIndex
        }
        state = makeState(proj.point)
        events += NavEvent.Progress(state)
        if (arrived) events += NavEvent.Arrived
        return events
    }

    /** Projects onto the part of the route near the last known position, so loops and parallel roads don't make us jump. */
    private fun projectNear(p: LatLng, speed: Double): Projection {
        val from = along - 100.0
        val to = along + max(500.0, speed * 30.0)
        var first = 0
        while (first < line.size - 2 && cum[first + 1] < from) first++
        var last = first + 1
        while (last < line.size - 1 && cum[last] < to) last++
        val sub = line.subList(first, last + 1)
        val subCum = DoubleArray(sub.size) { cum[first + it] }
        val pr = projectOnto(sub, p, subCum)
        return pr.copy(segmentIndex = pr.segmentIndex + first)
    }

    private fun prompt(toManeuver: Double, speed: Double): String? {
        val step = route.steps.getOrNull(upcoming) ?: return null
        val text = instructionText(step)
        val near = max(60.0, speed * 6.0)
        val level = when {
            toManeuver <= near -> 3
            toManeuver <= MID_PROMPT && maxSeenToManeuver > MID_PROMPT -> 2
            toManeuver <= FAR_PROMPT && maxSeenToManeuver > FAR_PROMPT -> 1
            else -> 0
        }
        if (level <= spokenLevel) return null
        spokenLevel = level
        val lower = text.replaceFirstChar { it.lowercase() }
        return when (level) {
            1 -> "In 1 mile, $lower"
            2 -> "In a quarter of a mile, $lower"
            else -> text
        }
    }

    private fun makeState(snapped: LatLng): NavState {
        val remaining = (total - along).coerceAtLeast(0.0)
        return NavState(
            stepIndex = upcoming,
            distanceToManeuver = (stepAlong.getOrElse(upcoming) { total } - along).coerceAtLeast(0.0),
            distanceRemaining = remaining,
            durationRemaining = if (total > 0) route.durationSeconds * remaining / total else 0.0,
            snapped = snapped,
            alongMeters = along,
            progressFraction = if (total > 0) along / total else 0.0,
        )
    }
}
