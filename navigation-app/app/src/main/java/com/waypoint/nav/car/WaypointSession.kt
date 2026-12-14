package com.waypoint.nav.car

import android.content.Intent
import android.content.res.Configuration
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.waypoint.nav.nav.LocationSource
import com.waypoint.nav.nav.NavigationSession

/** One Android Auto connection: shares the phone's navigation state and draws the map. */
class WaypointSession : Session() {
    private var renderer: CarMapRenderer? = null

    override fun onCarConfigurationChanged(newConfiguration: Configuration) {
        renderer?.onCarConfigurationChanged()
    }

    override fun onCreateScreen(intent: Intent): Screen {
        NavigationSession.init(carContext)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = LocationSource.acquire(carContext)
            override fun onStop(owner: LifecycleOwner) = LocationSource.release(carContext)
        })
        val r = CarMapRenderer(carContext, this)
        renderer = r
        return NavScreen(carContext, r)
    }
}
