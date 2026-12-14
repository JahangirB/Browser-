package com.waypoint.nav.car

import android.text.SpannableString
import android.text.Spanned
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.DistanceSpan
import androidx.car.app.model.DurationSpan
import androidx.car.app.model.ItemList
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.PlaceListNavigationTemplate
import androidx.car.app.navigation.model.RoutePreviewNavigationTemplate
import com.waypoint.core.geo.LatLng
import com.waypoint.core.geo.distanceMeters
import com.waypoint.core.search.Place
import com.waypoint.nav.nav.UiState
import com.waypoint.nav.ui.IconPaths
import androidx.car.app.navigation.model.MessageInfo
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.TravelEstimate
import com.waypoint.core.route.Step
import com.waypoint.core.route.instructionText
import com.waypoint.core.route.roadLabel
import java.time.ZonedDateTime
import androidx.car.app.navigation.model.Step as CarStep

/**
 * Car templates that need no CarContext, so unit tests can build them. The Car App
 * Library validates templates while building them, which is what those tests check.
 */
object CarTemplates {

    fun routeChoice(s: UiState, onSelect: (Int) -> Unit, onDrive: () -> Unit, onBack: () -> Unit): Template {
        val title = s.destination?.name ?: "Route"
        if (!s.loadingRoute && s.routes.isEmpty()) {
            // A selectable list may not be empty, so "no route" gets its own screen.
            return MessageTemplate.Builder("No driving route found to $title.")
                .setTitle(title)
                .setHeaderAction(Action.BACK)
                .addAction(Action.Builder().setTitle("Back").setOnClickListener { onBack() }.build())
                .build()
        }
        val b = RoutePreviewNavigationTemplate.Builder().setTitle(title).setHeaderAction(Action.BACK)
        if (s.loadingRoute) return b.setLoading(true).build()
        val list = ItemList.Builder().setOnSelectedListener { onSelect(it) }
        s.routes.forEachIndexed { i, r ->
            // Route rows must carry a duration or distance span; the host formats both.
            val text = SpannableString("0 · 0")
            text.setSpan(DurationSpan.create(r.durationSeconds.toLong()), 0, 1, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
            text.setSpan(DistanceSpan.create(CarMapping.distance(r.distanceMeters)), 4, 5, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
            list.addItem(
                Row.Builder()
                    .setTitle(text)
                    .addText(if (r.summary.isNotBlank()) "via ${r.summary}" else if (i == 0) "Fastest" else "Alternative")
                    .build(),
            )
        }
        list.setSelectedIndex(s.selected.coerceIn(0, s.routes.size - 1))
        return b.setItemList(list.build())
            .setNavigateAction(Action.Builder().setTitle("Drive").setOnClickListener { onDrive() }.build())
            .build()
    }

    fun places(
        home: Place?,
        work: Place?,
        recents: List<Place>,
        position: LatLng?,
        onPick: (Place) -> Unit,
        onSearch: () -> Unit,
    ): Template {
        val list = ItemList.Builder().setNoItemsMessage("Search for a place, or set Home and Work in the phone app")
        home?.let { list.addItem(placeRow("Home", it, IconPaths.HOME, position, onPick)) }
        work?.let { list.addItem(placeRow("Work", it, IconPaths.WORK, position, onPick)) }
        recents.take(4).forEach { list.addItem(placeRow(it.name, it, IconPaths.CLOCK, position, onPick)) }
        return PlaceListNavigationTemplate.Builder()
            .setTitle("Where to?")
            .setHeaderAction(Action.APP_ICON)
            .setItemList(list.build())
            .setActionStrip(
                ActionStrip.Builder()
                    .addAction(Action.Builder().setTitle("Search").setOnClickListener { onSearch() }.build())
                    .build(),
            )
            .build()
    }

    /**
     * Place rows must show a distance unless they are browsable. Before the first GPS fix
     * there is no distance to show, so the row is marked browsable instead.
     */
    private fun placeRow(title: String, place: Place, icon: String, position: LatLng?, onPick: (Place) -> Unit): Row {
        val detail = if (title == place.name) place.detail else place.name
        val row = Row.Builder().setTitle(title).setImage(CarIcons.icon(icon)).setOnClickListener { onPick(place) }
        if (position != null) {
            val text = SpannableString(if (detail.isBlank()) "0" else "0 · $detail")
            text.setSpan(DistanceSpan.create(CarMapping.distance(distanceMeters(position, place.pos))), 0, 1, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
            row.addText(text)
        } else {
            if (detail.isNotBlank()) row.addText(detail)
            row.setBrowsable(true)
        }
        return row.build()
    }

    fun driving(s: UiState, mapActions: Boolean, a: DriveActions): Template {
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
                    .addAction(textAction("Report", a.report))
                    .addAction(textAction(if (s.muted) "Unmute" else "Mute", a.mute))
                    .addAction(textAction("End", a.end))
                    .build(),
            )
        if (nav != null) t.setDestinationTravelEstimate(estimate(nav.distanceRemaining, nav.durationRemaining))
        if (mapActions) {
            t.setMapActionStrip(
                ActionStrip.Builder()
                    .addAction(Action.PAN)
                    .addAction(iconAction(IconPaths.PLUS, a.zoomIn))
                    .addAction(iconAction(IconPaths.MINUS, a.zoomOut))
                    .addAction(iconAction(IconPaths.TARGET, a.recenter))
                    .build(),
            )
            t.setPanModeListener { }
        }
        return t.build()
    }

    fun arrived(s: UiState, onDone: () -> Unit): Template =
        NavigationTemplate.Builder()
            .setNavigationInfo(MessageInfo.Builder("You've arrived").setText(s.destination?.name ?: "").setImage(CarIcons.icon(IconPaths.FLAG)).build())
            .setActionStrip(ActionStrip.Builder().addAction(textAction("Done", onDone)).build())
            .build()

    fun carStep(step: Step): CarStep {
        val b = CarStep.Builder(instructionText(step)).setManeuver(CarMapping.maneuver(step, CarIcons.maneuver(step)))
        val road = roadLabel(step)
        if (road.isNotBlank()) b.setRoad(road)
        return b.build()
    }

    fun estimate(meters: Double, seconds: Double): TravelEstimate {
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

class DriveActions(
    val report: () -> Unit,
    val mute: () -> Unit,
    val end: () -> Unit,
    val zoomIn: () -> Unit,
    val zoomOut: () -> Unit,
    val recenter: () -> Unit,
)
