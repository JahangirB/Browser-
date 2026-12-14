package com.waypoint.nav.car

import android.app.Presentation
import android.content.Context
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.waypoint.nav.map.MapController
import com.waypoint.nav.nav.Mode
import com.waypoint.nav.nav.NavigationSession
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView

/**
 * Draws the Waypoint map on the car screen. The host hands us a Surface; we put a
 * VirtualDisplay on it and show a Presentation that hosts an ordinary MapView, so the
 * car gets exactly the same layers as the phone. Day or night follows the car's own
 * signal ([CarContext.isDarkMode]), not the phone's Appearance setting.
 */
class CarMapRenderer(
    private val carContext: CarContext,
    private val owner: LifecycleOwner,
) : SurfaceCallback, DefaultLifecycleObserver {

    private var display: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var mapView: MapView? = null
    private var controller: MapController? = null
    private var stateJob: Job? = null
    private var visibleArea: Rect? = null
    private var lastRouteKey: Any? = null

    init {
        owner.lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        tearDown()
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val surface = surfaceContainer.surface ?: return
        tearDown()
        val dm = carContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val vd = dm.createVirtualDisplay(
            "waypoint-car-map",
            surfaceContainer.width,
            surfaceContainer.height,
            surfaceContainer.dpi,
            surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY,
        )
        display = vd
        val p = Presentation(carContext, vd.display)
        MapLibre.getInstance(p.context)
        val view = MapView(p.context, MapLibreMapOptions.createFromAttributes(p.context).textureMode(false))
        val c = MapController(p.context)
        p.setContentView(view)
        view.onCreate(null)
        view.onStart()
        view.onResume()
        c.attach(view, interactive = false, dark = carContext.isDarkMode)
        p.show()
        presentation = p
        mapView = view
        controller = c
        lastRouteKey = null
        observe(c)
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        tearDown()
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        this.visibleArea = visibleArea
    }

    override fun onScroll(distanceX: Float, distanceY: Float) {
        controller?.scrollBy(-distanceX, -distanceY)
    }

    override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {
        val delta = when {
            scaleFactor == 2f -> 1.0 // double tap
            scaleFactor > 1f -> 0.25
            scaleFactor < 1f -> -0.25
            else -> 0.0
        }
        if (delta != 0.0) controller?.zoomBy(delta)
    }

    /** The car switched between day and night: follow it without rebuilding the display. */
    fun onCarConfigurationChanged() {
        controller?.setDark(carContext.isDarkMode)
    }

    fun zoomBy(delta: Double) = controller?.zoomBy(delta)

    fun recenter() {
        controller?.recenter()
        val s = NavigationSession.state.value
        s.position?.let { controller?.follow(it, s.bearing, s.mode == Mode.DRIVE) }
    }

    private fun observe(c: MapController) {
        stateJob?.cancel()
        stateJob = owner.lifecycleScope.launch {
            NavigationSession.state.collect { s ->
                val routeKey = s.routes to s.selected
                if (routeKey != lastRouteKey) {
                    lastRouteKey = routeKey
                    c.showRoutes(s.routes, s.selected)
                    if (s.mode == Mode.CHOOSE) {
                        s.route?.let { r -> c.fit(r.geometry, (48 * carContext.resources.displayMetrics.density).toInt()) }
                    }
                }
                c.showIncidents(s.incidents)
                c.showDestination(s.destination?.pos)
                c.showCar(s.position, s.bearing)
                if (s.mode != Mode.CHOOSE) {
                    s.position?.let { c.follow(it, s.bearing, s.mode == Mode.DRIVE) }
                }
            }
        }
    }

    private fun tearDown() {
        stateJob?.cancel()
        stateJob = null
        controller?.detach()
        controller = null
        mapView?.let {
            it.onPause()
            it.onStop()
            it.onDestroy()
        }
        mapView = null
        presentation?.dismiss()
        presentation = null
        display?.release()
        display = null
    }
}
