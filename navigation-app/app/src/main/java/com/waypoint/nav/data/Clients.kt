package com.waypoint.nav.data

import com.waypoint.core.api.Endpoints
import com.waypoint.core.geo.BBox
import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.distanceMeters
import com.waypoint.core.incidents.Incident
import com.waypoint.core.incidents.LastKnown
import com.waypoint.core.incidents.parseOverpassCameras
import com.waypoint.core.incidents.parseTfl
import com.waypoint.core.incidents.parseTomTom
import com.waypoint.core.route.Route
import com.waypoint.core.route.parseOsrm
import com.waypoint.core.search.Place
import com.waypoint.core.search.parsePhoton
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

object RoutingClient {
    suspend fun route(from: LatLng, to: LatLng): List<Route> =
        parseOsrm(Http.get(Endpoints.osrmRoute(Config.ROUTING_BASE, from, to)))
}

object SearchClient {
    suspend fun search(query: String, near: LatLng?): List<Place> =
        parsePhoton(Http.get(Endpoints.photon(Config.PHOTON_BASE, query, near)))
}

/** Live incidents from every source. One failing source never hides the others. */
object IncidentClient {
    private var cameras: List<Incident> = emptyList()
    private var camerasCenter: LatLng? = null

    private val lastKnown = LastKnown()

    /** A source that fails keeps its last list; see [LastKnown]. */
    suspend fun incidents(center: LatLng, box: BBox, tomTomKey: String): List<Incident> = coroutineScope {
        val tfl = async { runCatching { parseTfl(Http.get(Config.TFL_DISRUPTIONS)).filter { box.contains(it.pos) } }.getOrNull() }
        val tomTom = async {
            if (tomTomKey.isBlank()) emptyList()
            else runCatching { parseTomTom(Http.get(Endpoints.tomTom(tomTomKey, box))) }.getOrNull()
        }
        val cams = async { camerasNear(center, box) }
        val results = listOf("tfl" to tfl.await(), "tomtom" to tomTom.await(), "cameras" to cams.await())
        synchronized(lastKnown) {
            results.forEach { (source, list) -> lastKnown.update(source, list) }
            lastKnown.all()
        }
    }

    /** Cameras don't move: refetch only after travelling 10 km from the last fetch. */
    private suspend fun camerasNear(center: LatLng, box: BBox): List<Incident> {
        val last = camerasCenter
        if (last != null && distanceMeters(last, center) < 10_000) return cameras
        runCatching { parseOverpassCameras(Http.postForm(Config.OVERPASS, mapOf("data" to Endpoints.overpassCameras(box)))) }
            .onSuccess { cameras = it; camerasCenter = center }
        return cameras
    }
}
