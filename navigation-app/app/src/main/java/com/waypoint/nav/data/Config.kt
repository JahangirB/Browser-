package com.waypoint.nav.data

import com.waypoint.nav.BuildConfig

/** Every outside service in one place, so any of them can be swapped for a self-hosted one. */
object Config {
    const val ROUTING_BASE = "https://routing.openstreetmap.de/routed-car"
    const val PHOTON_BASE = "https://photon.komoot.io"
    const val TFL_DISRUPTIONS = "https://api.tfl.gov.uk/Road/all/Disruption"
    const val OVERPASS = "https://overpass-api.de/api/interpreter"
    val SUPABASE_URL: String = BuildConfig.SUPABASE_URL.trimEnd('/')
    val SUPABASE_ANON_KEY: String = BuildConfig.SUPABASE_ANON_KEY
    val BUILT_IN_TOMTOM_KEY: String = BuildConfig.TOMTOM_KEY

    /** Radius around the driver for incidents and reports. TomTom allows up to 10,000 km² per call. */
    const val INCIDENT_RADIUS_METERS = 25_000.0
}
