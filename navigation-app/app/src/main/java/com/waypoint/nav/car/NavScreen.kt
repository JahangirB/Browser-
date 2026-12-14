package com.waypoint.nav.car

import androidx.activity.OnBackPressedCallback
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.Template
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import androidx.car.app.navigation.model.Destination
import androidx.car.app.navigation.model.MessageInfo
import androidx.car.app.navigation.model.NavigationTemplate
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
        val hasPosition: Boolean,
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
                        s.muted, s.destination?.name, s.position != null,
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
        val estimate = CarTemplates.estimate(nav.distanceRemaining, nav.durationRemaining)
        runCatching {
            navManager.updateTrip(
                Trip.Builder()
                    .addStep(CarTemplates.carStep(step), CarTemplates.estimate(nav.distanceToManeuver, 0.0))
                    .addDestination(Destination.Builder().setName(s.destination?.name ?: "Destination").build(), estimate)
                    .setCurrentRoad(roadLabel(route.steps.getOrNull(nav.stepIndex - 1) ?: step))
                    .build(),
            )
        }
    }

    override fun onGetTemplate(): Template {
        val s = NavigationSession.state.value
        return when (s.mode) {
            Mode.BROWSE -> NavigationSession.settings.let { st ->
                CarTemplates.places(
                    st.home, st.work, st.recents, s.position,
                    onPick = { NavigationSession.planRoute(it) },
                    onSearch = { screenManager.push(CarSearchScreen(carContext)) },
                )
            }
            Mode.CHOOSE -> CarTemplates.routeChoice(
                s,
                onSelect = { NavigationSession.selectRoute(it) },
                onDrive = { NavigationSession.startDriving() },
                onBack = { NavigationSession.cancelRoute() },
            )
            Mode.DRIVE -> CarTemplates.driving(
                s,
                mapActions = carContext.carAppApiLevel >= 2,
                DriveActions(
                    report = { screenManager.push(CarReportScreen(carContext)) },
                    mute = { NavigationSession.toggleMute() },
                    end = { NavigationSession.endDriving() },
                    zoomIn = { renderer.zoomBy(1.0) },
                    zoomOut = { renderer.zoomBy(-1.0) },
                    recenter = { renderer.recenter() },
                ),
            )
            Mode.ARRIVED -> CarTemplates.arrived(s) { NavigationSession.cancelRoute() }
        }
    }
}
