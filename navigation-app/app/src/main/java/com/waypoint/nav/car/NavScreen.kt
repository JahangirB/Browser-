package com.waypoint.nav.car

import androidx.activity.OnBackPressedCallback
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import androidx.car.app.navigation.model.Destination
import androidx.car.app.navigation.model.MessageInfo
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.PlaceListNavigationTemplate
import androidx.car.app.navigation.model.RoutePreviewNavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.TravelEstimate
import androidx.car.app.navigation.model.Trip
import androidx.lifecycle.lifecycleScope
import com.waypoint.core.route.Step
import com.waypoint.core.route.instructionText
import com.waypoint.core.route.roadLabel
import com.waypoint.core.units.UkUnits
import com.waypoint.nav.nav.Mode
import com.waypoint.nav.nav.NavigationSession
import com.waypoint.nav.nav.UiState
import com.waypoint.nav.ui.IconPaths
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.ZonedDateTime
import androidx.car.app.navigation.model.Step as CarStep

/**
 * The single root screen on the car. Its template follows the shared session's mode:
 * places to drive to, route choice, turn-by-turn, arrival.
 */
class NavScreen(carContext: CarContext, private val renderer: CarMapRenderer) : Screen(carContext) {
    private val navManager = carContext.getCarService(NavigationManager::class.java)
    private val appManager = carContext.getCarService(AppManager::class.java)
    private var navigating = false
    private var lastAlertId: String? = null

    /** Only the parts of the state the templates show; the map follows position separately. */
    private data class Shown(
        val mode: Mode,
        val routes: Int,
        val selected: Int,
        val loading: Boolean,
        val step: Int?,
        val toManeuver: Any?,
        val remaining: Any?,
        val muted: Boolean,
        val destination: String?,
    )

    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = NavigationSession.cancelRoute()
    }

    init {
        carContext.onBackPressedDispatcher.addCallback(this, back)
        navManager.setNavigationManagerCallback(object : NavigationManagerCallback {
            override fun onStopNavigation() = NavigationSession.endDriving()
        })
        lifecycleScope.launch {
            NavigationSession.state
                .map { s ->
                    Shown(
                        s.mode, s.routes.size, s.selected, s.loadingRoute, s.nav?.stepIndex,
                        s.nav?.let { CarMapping.distance(it.distanceToManeuver) },
                        s.nav?.let { CarMapping.distance(it.distanceRemaining) to (it.durationRemaining / 60).toInt() },
                        s.muted, s.destination?.name,
                    )
                }
                .distinctUntilChanged()
                .collect {
                    back.isEnabled = it.mode == Mode.CHOOSE
                    syncNavigation(NavigationSession.state.value)
                    invalidate()
                }
        }
        lifecycleScope.launch {
            NavigationSession.state.map { it.message }.distinctUntilChanged().collect { msg ->
                if (msg != null) appManager.showToast(msg, CarToast.LENGTH_LONG)
            }
        }
        lifecycleScope.launch {
            NavigationSession.state.map { it.alert }.distinctUntilChanged { a, b -> a?.incident?.id == b?.incident?.id }.collect { a ->
                if (a != null && a.incident.id != lastAlertId) {
                    lastAlertId = a.incident.id
                    appManager.showToast("${a.incident.title} · ${UkUnits.distance(a.distanceAhead)} ahead", CarToast.LENGTH_LONG)
                }
            }
        }
    }

    /** Tells the car host when turn-by-turn starts and stops, and feeds the instrument cluster. */
    private fun syncNavigation(s: UiState) {
        val driving = s.mode == Mode.DRIVE
        if (driving && !navigating) {
            navManager.navigationStarted()
            navigating = true
        } else if (!driving && navigating) {
            navManager.navigationEnded()
            navigating = false
        }
        if (!driving) return
        val route = s.route ?: return
        val nav = s.nav ?: return
        val step = route.steps.getOrNull(nav.stepIndex) ?: return
        val estimate = estimate(nav.distanceRemaining, nav.durationRemaining)
        runCatching {
            navManager.updateTrip(
                Trip.Builder()
                    .addStep(carStep(step), estimate(nav.distanceToManeuver, 0.0))
                    .addDestination(Destination.Builder().setName(s.destination?.name ?: "Destination").build(), estimate)
                    .setCurrentRoad(roadLabel(route.steps.getOrNull(nav.stepIndex - 1) ?: step))
                    .build(),
            )
        }
    }

    override fun onGetTemplate(): Template {
        val s = NavigationSession.state.value
        return when (s.mode) {
            Mode.BROWSE -> places(s)
            Mode.CHOOSE -> routeChoice(s)
            Mode.DRIVE -> driving(s)
            Mode.ARRIVED -> arrived(s)
        }
    }

    private fun places(s: UiState): Template {
        val settings = NavigationSession.settings
        val list = ItemList.Builder().setNoItemsMessage("Search for a place, or set Home and Work in the phone app")
        settings.home?.let { list.addItem(placeRow("Home", it.name, IconPaths.HOME) { NavigationSession.planRoute(it) }) }
        settings.work?.let { list.addItem(placeRow("Work", it.name, IconPaths.WORK) { NavigationSession.planRoute(it) }) }
        settings.recents.take(4).forEach { p ->
            list.addItem(placeRow(p.name, p.detail, IconPaths.CLOCK) { NavigationSession.planRoute(p) })
        }
        return PlaceListNavigationTemplate.Builder()
            .setTitle("Where to?")
            .setHeaderAction(Action.APP_ICON)
            .setItemList(list.build())
            .setActionStrip(
                ActionStrip.Builder()
                    .addAction(textAction("Search") { screenManager.push(CarSearchScreen(carContext)) })
                    .build(),
            )
            .build()
    }

    private fun placeRow(title: String, text: String, icon: String, onClick: () -> Unit): Row {
        val row = Row.Builder().setTitle(title).setImage(CarIcons.icon(icon)).setOnClickListener(onClick)
        if (text.isNotBlank()) row.addText(text)
        return row.build()
    }

    private fun routeChoice(s: UiState): Template {
        val b = RoutePreviewNavigationTemplate.Builder()
            .setTitle(s.destination?.name ?: "Route")
            .setHeaderAction(Action.BACK)
        if (s.loadingRoute) return b.setLoading(true).build()
        val list = ItemList.Builder()
            .setNoItemsMessage("No driving route found")
            .setOnSelectedListener { NavigationSession.selectRoute(it) }
        s.routes.forEachIndexed { i, r ->
            val row = Row.Builder().setTitle("${UkUnits.duration(r.durationSeconds)} · ${UkUnits.distance(r.distanceMeters)}")
            val via = if (r.summary.isNotBlank()) "via ${r.summary}" else if (i == 0) "Fastest" else "Alternative"
            row.addText(via)
            list.addItem(row.build())
        }
        if (s.routes.isNotEmpty()) list.setSelectedIndex(s.selected.coerceIn(0, s.routes.size - 1))
        return b.setItemList(list.build())
            .setNavigateAction(textAction("Drive") { NavigationSession.startDriving() })
            .build()
    }

    private fun driving(s: UiState): Template {
        val route = s.route
        val nav = s.nav
        val info = if (route == null || nav == null) {
            RoutingInfo.Builder().setLoading(true).build()
        } else {
            val step = route.steps.getOrNull(nav.stepIndex) ?: route.steps.last()
            val b = RoutingInfo.Builder().setCurrentStep(carStep(step), CarMapping.distance(nav.distanceToManeuver))
            route.steps.getOrNull(nav.stepIndex + 1)?.let { b.setNextStep(carStep(it)) }
            b.build()
        }
        val t = NavigationTemplate.Builder()
            .setNavigationInfo(info)
            .setActionStrip(
                ActionStrip.Builder()
                    .addAction(textAction("Report") { screenManager.push(CarReportScreen(carContext)) })
                    .addAction(textAction(if (s.muted) "Unmute" else "Mute") { NavigationSession.toggleMute() })
                    .addAction(textAction("End") { NavigationSession.endDriving() })
                    .build(),
            )
        if (nav != null) t.setDestinationTravelEstimate(estimate(nav.distanceRemaining, nav.durationRemaining))
        if (carContext.carAppApiLevel >= 2) {
            t.setMapActionStrip(
                ActionStrip.Builder()
                    .addAction(Action.PAN)
                    .addAction(iconAction(IconPaths.PLUS) { renderer.zoomBy(1.0) })
                    .addAction(iconAction(IconPaths.MINUS) { renderer.zoomBy(-1.0) })
                    .addAction(iconAction(IconPaths.TARGET) { renderer.recenter() })
                    .build(),
            )
            t.setPanModeListener { }
        }
        return t.build()
    }

    private fun arrived(s: UiState): Template =
        NavigationTemplate.Builder()
            .setNavigationInfo(MessageInfo.Builder("You've arrived").setText(s.destination?.name ?: "").setImage(CarIcons.icon(IconPaths.FLAG)).build())
            .setActionStrip(ActionStrip.Builder().addAction(textAction("Done") { NavigationSession.cancelRoute() }).build())
            .build()

    private fun carStep(step: Step): CarStep {
        val b = CarStep.Builder(instructionText(step)).setManeuver(CarMapping.maneuver(step, CarIcons.maneuver(step)))
        val road = roadLabel(step)
        if (road.isNotBlank()) b.setRoad(road)
        return b.build()
    }

    private fun estimate(meters: Double, seconds: Double): TravelEstimate {
        val secs = seconds.coerceAtLeast(0.0).toLong()
        return TravelEstimate.Builder(CarMapping.distance(meters), ZonedDateTime.now().plusSeconds(secs))
            .setRemainingTimeSeconds(secs)
            .build()
    }

    private fun textAction(title: String, onClick: () -> Unit): Action =
        Action.Builder().setTitle(title).setOnClickListener(onClick).build()

    private fun iconAction(path: String, onClick: () -> Unit): Action =
        Action.Builder().setIcon(CarIcons.icon(path)).setOnClickListener(onClick).build()
}
