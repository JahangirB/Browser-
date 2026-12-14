package com.waypoint.nav.nav

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * GPS updates every second while anyone needs them (the visible app, the navigation
 * service, Android Auto). Reference counted so one stopping doesn't cut off the others.
 */
object LocationSource {
    private var users = 0
    private var callback: LocationCallback? = null

    @SuppressLint("MissingPermission")
    @Synchronized
    fun acquire(context: Context) {
        users++
        if (callback != null) return
        val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { NavigationSession.onLocation(it) }
            }
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L).setMinUpdateIntervalMillis(500L).build()
        try {
            client.requestLocationUpdates(request, cb, Looper.getMainLooper())
            client.lastLocation.addOnSuccessListener { loc: Location? -> loc?.let { NavigationSession.onLocation(it) } }
            callback = cb
        } catch (e: SecurityException) {
            users--
            NavigationSession.showMessage("Allow location access to navigate.")
        }
    }

    @Synchronized
    fun release(context: Context) {
        if (users > 0) users--
        if (users == 0) {
            callback?.let { LocationServices.getFusedLocationProviderClient(context.applicationContext).removeLocationUpdates(it) }
            callback = null
        }
    }
}
