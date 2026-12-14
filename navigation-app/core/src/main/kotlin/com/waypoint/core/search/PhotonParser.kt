package com.waypoint.core.search

import com.waypoint.core.geo.LatLng
import com.waypoint.core.json.arr
import com.waypoint.core.json.obj
import com.waypoint.core.json.parseJson
import com.waypoint.core.json.str
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive

data class Place(val name: String, val detail: String, val pos: LatLng)

/** Photon (komoot) GeoJSON search results. Items without a position or any name are skipped. */
fun parsePhoton(json: String): List<Place> = runCatching {
    parseJson(json).arr("features").orEmpty().mapNotNull { f ->
        val c = f.obj("geometry").arr("coordinates") ?: return@mapNotNull null
        if (c.size < 2) return@mapNotNull null
        val lon = c[0].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
        val lat = c[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
        val p = f.obj("properties")
        val street = p.str("street")
        val number = p.str("housenumber")
        val address = listOfNotNull(number, street).joinToString(" ").takeIf { street != null }
        val name = p.str("name") ?: address ?: return@mapNotNull null
        val town = p.str("city") ?: p.str("district") ?: p.str("county")
        val parts = mutableListOf<String>()
        if (address != null && address != name) parts += address
        if (town != null && town != name) parts += town
        p.str("postcode")?.let { parts += it }
        if (parts.isEmpty()) p.str("state")?.let { parts += it }
        Place(name, parts.joinToString(", "), LatLng(lat, lon))
    }
}.getOrDefault(emptyList())
