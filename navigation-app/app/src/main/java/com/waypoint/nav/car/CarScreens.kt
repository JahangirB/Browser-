package com.waypoint.nav.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.SearchTemplate
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.waypoint.core.incidents.IncidentType
import com.waypoint.core.reports.ReportRules
import com.waypoint.core.search.Place
import com.waypoint.nav.data.SearchClient
import com.waypoint.nav.nav.NavigationSession
import com.waypoint.nav.ui.IconPaths
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One-tap reports from the car: the six types that matter at speed. */
class CarReportScreen(carContext: CarContext) : Screen(carContext) {
    private val types = listOf(
        IncidentType.POLICE to IconPaths.POLICE,
        IncidentType.CRASH to IconPaths.CRASH,
        IncidentType.HAZARD to IconPaths.WARNING,
        IncidentType.TRAFFIC to IconPaths.TRAFFIC,
        IncidentType.CAMERA to IconPaths.CAMERA,
        IncidentType.CLOSURE to IconPaths.CLOSURE,
    )

    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        types.forEach { (type, icon) ->
            list.addItem(
                Row.Builder()
                    .setTitle(ReportRules.label(type))
                    .setImage(CarIcons.icon(icon))
                    .setOnClickListener {
                        NavigationSession.report(type)
                        screenManager.pop()
                    }
                    .build(),
            )
        }
        return ListTemplate.Builder().setTitle("Report").setHeaderAction(Action.BACK).setSingleList(list.build()).build()
    }
}

/** Place search on the car (the host disables typing while the car moves). */
class CarSearchScreen(carContext: CarContext) : Screen(carContext) {
    private var results: List<Place> = emptyList()
    private var loading = false
    private var job: Job? = null

    private fun search(text: String, delayMs: Long) {
        job?.cancel()
        if (text.isBlank()) {
            results = emptyList()
            invalidate()
            return
        }
        job = lifecycleScope.launch {
            delay(delayMs)
            loading = true
            invalidate()
            results = runCatching { SearchClient.search(text, NavigationSession.state.value.position) }.getOrDefault(emptyList())
            loading = false
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        val b = SearchTemplate.Builder(object : SearchTemplate.SearchCallback {
            override fun onSearchTextChanged(searchText: String) = search(searchText, 450)
            override fun onSearchSubmitted(searchText: String) = search(searchText, 0)
        })
            .setHeaderAction(Action.BACK)
            .setSearchHint("Search UK places")
            .setShowKeyboardByDefault(true)
        if (loading) return b.setLoading(true).build()
        val list = ItemList.Builder().setNoItemsMessage("Type a place, postcode or address")
        results.take(6).forEach { p ->
            val row = Row.Builder().setTitle(p.name).setOnClickListener {
                NavigationSession.planRoute(p)
                screenManager.pop()
            }
            if (p.detail.isNotBlank()) row.addText(p.detail)
            list.addItem(row.build())
        }
        return b.setItemList(list.build()).build()
    }
}
