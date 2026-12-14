package com.waypoint.nav.data

import android.content.Context
import com.waypoint.core.geo.LatLng
import com.waypoint.core.search.Place
import com.waypoint.core.theme.Appearance
import com.waypoint.core.theme.sunArea
import org.json.JSONArray
import org.json.JSONObject

enum class DriveLayout { FULL_MAP, CORNER_MINIMAP }

/** Small user preferences, stored in SharedPreferences. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("waypoint", Context.MODE_PRIVATE)

    var layout: DriveLayout
        get() = runCatching { DriveLayout.valueOf(prefs.getString("layout", null) ?: "") }.getOrDefault(DriveLayout.FULL_MAP)
        set(v) = prefs.edit().putString("layout", v.name).apply()

    /** Auto follows sunrise/sunset; Light and Dark are fixed. */
    var appearance: Appearance
        get() = runCatching { Appearance.valueOf(prefs.getString("appearance", null) ?: "") }.getOrDefault(Appearance.AUTO)
        set(v) = prefs.edit().putString("appearance", v.name).apply()

    /** Coarse last area (see [sunArea]) so Auto is right before the first fix. */
    var sunArea: LatLng?
        get() = if (prefs.contains("sunLat") && prefs.contains("sunLon"))
            sunArea(LatLng(prefs.getFloat("sunLat", 0f).toDouble(), prefs.getFloat("sunLon", 0f).toDouble())) else null
        set(v) = prefs.edit().apply {
            if (v == null) remove("sunLat").remove("sunLon")
            else putFloat("sunLat", v.lat.toFloat()).putFloat("sunLon", v.lon.toFloat())
        }.apply()

    var voice: Boolean
        get() = prefs.getBoolean("voice", true)
        set(v) = prefs.edit().putBoolean("voice", v).apply()

    /** The user's own TomTom key; falls back to one baked in at build time. */
    var tomTomKey: String
        get() = prefs.getString("tomtom", null)?.takeIf { it.isNotBlank() } ?: Config.BUILT_IN_TOMTOM_KEY
        set(v) = prefs.edit().putString("tomtom", v.trim()).apply()

    val userTomTomKey: String get() = prefs.getString("tomtom", "").orEmpty()

    var home: Place?
        get() = prefs.getString("home", null)?.let { placeFrom(JSONObject(it)) }
        set(v) = prefs.edit().putString("home", v?.let { placeJson(it).toString() }).apply()

    var work: Place?
        get() = prefs.getString("work", null)?.let { placeFrom(JSONObject(it)) }
        set(v) = prefs.edit().putString("work", v?.let { placeJson(it).toString() }).apply()

    val recents: List<Place>
        get() = runCatching {
            val a = JSONArray(prefs.getString("recents", "[]"))
            (0 until a.length()).mapNotNull { placeFrom(a.getJSONObject(it)) }
        }.getOrDefault(emptyList())

    fun addRecent(p: Place) {
        val list = (listOf(p) + recents.filterNot { it.name == p.name && it.pos == p.pos }).take(8)
        prefs.edit().putString("recents", JSONArray(list.map { placeJson(it) }).toString()).apply()
    }

    private fun placeJson(p: Place) = JSONObject().put("name", p.name).put("detail", p.detail).put("lat", p.pos.lat).put("lon", p.pos.lon)
    private fun placeFrom(o: JSONObject): Place? = runCatching {
        Place(o.getString("name"), o.optString("detail"), LatLng(o.getDouble("lat"), o.getDouble("lon")))
    }.getOrNull()
}
