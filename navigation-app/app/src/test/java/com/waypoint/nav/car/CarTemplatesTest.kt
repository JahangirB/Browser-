package com.waypoint.nav.car

import androidx.car.app.model.MessageTemplate
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.PlaceListNavigationTemplate
import androidx.car.app.navigation.model.RoutePreviewNavigationTemplate
import com.waypoint.core.geo.LatLng
import com.waypoint.core.nav.NavState
import com.waypoint.core.route.Route
import com.waypoint.core.search.Place
import com.waypoint.nav.nav.Mode
import com.waypoint.nav.nav.UiState
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Builds each car template for real: the Car App Library throws on templates a car would reject. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CarTemplatesTest {
    private val leeds = Place("Leeds", "West Yorkshire", LatLng(53.8, -1.55))
    private val york = Place("York Minster", "", LatLng(53.962, -1.082))
    private val route = Route(listOf(LatLng(53.80, -1.55), LatLng(53.81, -1.54)), emptyList(), 1500.0, 240.0, "A64")

    @Test fun noRouteFoundShowsAMessageInsteadOfCrashing() {
        val s = UiState(mode = Mode.CHOOSE, destination = leeds, routes = emptyList(), loadingRoute = false)
        assertTrue(CarTemplates.routeChoice(s, {}, {}, {}) is MessageTemplate)
    }

    @Test fun routesGiveAPreviewList() {
        val s = UiState(mode = Mode.CHOOSE, destination = leeds, routes = listOf(route, route.copy(summary = "")), selected = 1)
        assertTrue(CarTemplates.routeChoice(s, {}, {}, {}) is RoutePreviewNavigationTemplate)
    }

    @Test fun loadingGivesAPreviewInLoadingState() {
        val s = UiState(mode = Mode.CHOOSE, destination = leeds, loadingRoute = true)
        assertTrue(CarTemplates.routeChoice(s, {}, {}, {}) is RoutePreviewNavigationTemplate)
    }

    @Test fun placesBuildWithKnownPosition() {
        val t = CarTemplates.places(leeds, null, listOf(york), LatLng(53.79, -1.54), {}, {})
        assertTrue(t is PlaceListNavigationTemplate)
    }

    @Test fun placesBuildBeforeTheFirstGpsFix() {
        val t = CarTemplates.places(leeds, york, listOf(york), null, {}, {})
        assertTrue(t is PlaceListNavigationTemplate)
    }

    @Test fun noPlacesYetStillBuilds() {
        assertTrue(CarTemplates.places(null, null, emptyList(), null, {}, {}) is PlaceListNavigationTemplate)
    }

    private val actions = DriveActions({}, {}, {}, {}, {}, {})
    private val londonRoute by lazy {
        com.waypoint.core.route.parseOsrm(javaClass.getResource("/osrm_route.json")!!.readText()).first()
    }

    @Test fun drivingBeforeTheFirstFixShowsLoading() {
        val s = UiState(mode = Mode.DRIVE, destination = leeds, routes = listOf(londonRoute))
        assertTrue(CarTemplates.driving(s, mapActions = true, actions) is NavigationTemplate)
    }

    @Test fun drivingEveryStepOfARealRouteBuilds() {
        londonRoute.steps.indices.forEach { i ->
            val nav = NavState(i, 0.0, 1200.0, 300.0, londonRoute.geometry.first(), 0.0, 0.1)
            val s = UiState(mode = Mode.DRIVE, destination = leeds, routes = listOf(londonRoute), nav = nav, muted = i % 2 == 0)
            assertTrue(CarTemplates.driving(s, mapActions = i % 2 == 0, actions) is NavigationTemplate)
        }
    }

    @Test fun arrivalBuildsWithAndWithoutADestinationName() {
        assertTrue(CarTemplates.arrived(UiState(mode = Mode.ARRIVED, destination = leeds)) {} is NavigationTemplate)
        assertTrue(CarTemplates.arrived(UiState(mode = Mode.ARRIVED)) {} is NavigationTemplate)
    }
}
