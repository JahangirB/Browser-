package com.waypoint.nav.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.waypoint.nav.nav.LocationSource
import com.waypoint.nav.nav.NavigationSession

/** One Android Auto connection: shares the phone's navigation state and draws the map. */
class WaypointSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        NavigationSession.init(carContext)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) = LocationSource.acquire(carContext)
            override fun onStop(owner: LifecycleOwner) = LocationSource.release(carContext)
        })
        val renderer = CarMapRenderer(carContext, this)
        return NavScreen(carContext, renderer)
    }
}
