package com.waypoint.nav.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.waypoint.core.geo.LatLng
import com.waypoint.core.incidents.Incident
import com.waypoint.core.map.GeoJson
import com.waypoint.core.route.Route
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.geometry.LatLng as MlLatLng

/**
 * Drives one MapView with the Waypoint neon style. Calls made before the style has
 * loaded are remembered and applied once it is ready.
 */
class MapController(context: Context) {
    private val assets = context.assets
    private val styles = HashMap<Boolean, String>()
    private fun styleJson(dark: Boolean) = styles.getOrPut(dark) {
        assets.open(if (dark) "waypoint-style-dark.json" else "waypoint-style-light.json").bufferedReader().use { it.readText() }
    }
    private var dark = true
    private var map: MapLibreMap? = null
    private var style: Style? = null
    private val density = context.resources.displayMetrics.density

    private var routesJson = GeoJson.routes(emptyList(), 0)
    private var incidentsJson = GeoJson.incidents(emptyList())
    private var destinationJson = GeoJson.point(null)
    private var carJson = GeoJson.point(null)

    /** True once the user drags the map; follow mode stops until [recenter]. */
    var userMovedMap = false
        private set

    fun attach(view: MapView, interactive: Boolean = true, dark: Boolean = true) {
        this.dark = dark
        view.getMapAsync { m ->
            map = m
            m.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = true
                isRotateGesturesEnabled = interactive
                isScrollGesturesEnabled = interactive
                isZoomGesturesEnabled = interactive
                isTiltGesturesEnabled = false
            }
            m.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) userMovedMap = true
            }
            m.moveCamera(CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder().target(MlLatLng(51.5072, -0.1276)).zoom(12.0).build()))
            loadStyle(m)
        }
    }

    /**
     * Switches between the day and night styles. The camera stays where it is, and the
     * routes, incidents, destination and car are pushed into the new style once it loads.
     */
    fun setDark(dark: Boolean) {
        if (dark == this.dark) return
        this.dark = dark
        map?.let { loadStyle(it) }
    }

    private fun loadStyle(m: MapLibreMap) {
        val wanted = dark
        style = null
        m.setStyle(Style.Builder().fromJson(styleJson(wanted))) { s ->
            if (wanted != dark) return@setStyle // a newer switch is already loading
            s.addImage("car-arrow", carArrow((40 * density).toInt(), wanted))
            style = s
            push()
        }
    }

    fun detach() {
        map = null
        style = null
    }

    fun showRoutes(routes: List<Route>, selected: Int) {
        routesJson = GeoJson.routes(routes, selected)
        push()
    }

    fun showIncidents(list: List<Incident>) {
        incidentsJson = GeoJson.incidents(list)
        push()
    }

    fun showDestination(pos: LatLng?) {
        destinationJson = GeoJson.point(pos)
        push()
    }

    fun showCar(pos: LatLng?, bearing: Double) {
        carJson = GeoJson.point(pos, bearing)
        push()
    }

    private fun push() {
        val s = style ?: return
        s.getSourceAs<GeoJsonSource>("routes")?.setGeoJson(routesJson)
        s.getSourceAs<GeoJsonSource>("incidents")?.setGeoJson(incidentsJson)
        s.getSourceAs<GeoJsonSource>("destination")?.setGeoJson(destinationJson)
        s.getSourceAs<GeoJsonSource>("car")?.setGeoJson(carJson)
    }

    /** Driving camera: tilted, heading-up, car low on screen. */
    fun follow(pos: LatLng, bearing: Double, driving: Boolean, bottomPaddingPx: Int = 0) {
        val m = map ?: return
        if (userMovedMap) return
        val cam = CameraPosition.Builder()
            .target(MlLatLng(pos.lat, pos.lon))
            .zoom(if (driving) 16.3 else 15.0)
            .bearing(if (driving) bearing else 0.0)
            .tilt(if (driving) 45.0 else 0.0)
            .padding(0.0, if (driving) (m.height * 0.35) else 0.0, 0.0, bottomPaddingPx.toDouble())
            .build()
        m.easeCamera(CameraUpdateFactory.newCameraPosition(cam), 900)
    }

    fun fit(points: List<LatLng>, paddingPx: Int, bottomExtraPx: Int = 0) {
        val m = map ?: return
        if (points.size < 2) return
        userMovedMap = true
        val b = LatLngBounds.Builder()
        points.forEach { b.include(MlLatLng(it.lat, it.lon)) }
        m.easeCamera(
            CameraUpdateFactory.newLatLngBounds(b.build(), paddingPx, paddingPx, paddingPx, paddingPx + bottomExtraPx),
            700,
        )
    }

    fun zoomBy(delta: Double) {
        map?.easeCamera(CameraUpdateFactory.zoomBy(delta), 300)
    }

    /** Pans the map by a screen offset (Android Auto touchpad / touchscreen drag). */
    fun scrollBy(dx: Float, dy: Float) {
        val m = map ?: return
        userMovedMap = true
        m.scrollBy(dx, dy, 0)
    }

    fun recenter() {
        userMovedMap = false
    }

    /** White arrow with a navy edge at night; navy arrow with a white edge by day. */
    private fun carArrow(size: Int, dark: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size / 40f
        val path = Path().apply {
            moveTo(20f * s, 4f * s); lineTo(34f * s, 36f * s); lineTo(20f * s, 29f * s); lineTo(6f * s, 36f * s); close()
        }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(if (dark) "#F5F7FB" else "#141A2B"); style = Paint.Style.FILL })
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(if (dark) "#0A0E1A" else "#FFFFFF"); this.style = Paint.Style.STROKE; strokeWidth = 2.5f * s; strokeJoin = Paint.Join.ROUND
        })
        return bmp
    }
}
