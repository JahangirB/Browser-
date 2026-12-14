package com.waypoint.core.route

import com.waypoint.core.geo.LatLng

enum class ManeuverKind {
    DEPART, TURN, NEW_NAME, MERGE, ON_RAMP, OFF_RAMP, FORK, END_OF_ROAD, CONTINUE,
    ROUNDABOUT, ROUNDABOUT_EXIT, ARRIVE, OTHER,
}

data class Step(
    val kind: ManeuverKind,
    val modifier: String?,
    val roadName: String,
    val ref: String?,
    val exit: Int?,
    val location: LatLng,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val geometry: List<LatLng>,
)

data class Route(
    val geometry: List<LatLng>,
    val steps: List<Step>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val summary: String,
)

class RouteError(message: String) : Exception(message)
