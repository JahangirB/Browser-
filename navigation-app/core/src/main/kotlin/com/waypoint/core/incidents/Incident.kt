package com.waypoint.core.incidents

import com.waypoint.core.geo.LatLng

enum class IncidentType { POLICE, CRASH, HAZARD, CAMERA, CLOSURE, TRAFFIC, ROADWORKS, FUEL, MAP_ISSUE }

data class Incident(
    val id: String,
    val type: IncidentType,
    val pos: LatLng,
    val title: String,
    val detail: String,
    val source: String,
    val reportedAtMillis: Long?,
)
