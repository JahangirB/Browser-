package com.waypoint.core.api

import com.waypoint.core.geo.BBox
import com.waypoint.core.geo.LatLng
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLEncoder

/** URLs for every outside service. Numbers are written locale-independently (always a dot). */
object Endpoints {
    const val UK_BBOX = "-8.75,49.8,1.85,60.95"
    private const val TOMTOM_FIELDS =
        "{incidents{type,geometry{type,coordinates},properties{id,iconCategory,magnitudeOfDelay,events{description,code,iconCategory},startTime,from,to,roadNumbers}}}"

    fun num(x: Double): String = BigDecimal(x).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun osrmRoute(base: String, from: LatLng, to: LatLng): String =
        "$base/route/v1/driving/${num(from.lon)},${num(from.lat)};${num(to.lon)},${num(to.lat)}" +
            "?overview=full&steps=true&geometries=polyline6&alternatives=3"

    fun photon(base: String, query: String, near: LatLng?): String =
        "$base/api/?q=${enc(query)}&limit=8&lang=en&bbox=$UK_BBOX" +
            (near?.let { "&lat=${num(it.lat)}&lon=${num(it.lon)}" } ?: "")

    fun tomTom(key: String, b: BBox): String =
        "https://api.tomtom.com/traffic/services/5/incidentDetails?key=${enc(key)}" +
            "&bbox=${num(b.west)},${num(b.south)},${num(b.east)},${num(b.north)}" +
            "&fields=${enc(TOMTOM_FIELDS)}&language=en-GB&timeValidityFilter=present"

    fun overpassCameras(b: BBox): String =
        "[out:json][timeout:15];node[highway=speed_camera](${num(b.south)},${num(b.west)},${num(b.north)},${num(b.east)});out;"

    fun supabaseNearby(base: String, b: BBox, sinceIso: String): String =
        "$base/rest/v1/reports?select=*&lat=gte.${num(b.south)}&lat=lte.${num(b.north)}" +
            "&lon=gte.${num(b.west)}&lon=lte.${num(b.east)}&created_at=gte.$sinceIso&order=created_at.desc&limit=200"

    fun waze(p: LatLng): String = "https://waze.com/ul?ll=${num(p.lat)},${num(p.lon)}&navigate=yes"
}
