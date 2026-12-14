package com.waypoint.nav

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.waypoint.nav.nav.LocationSource
import com.waypoint.nav.nav.NavigationSession
import com.waypoint.nav.ui.WaypointApp

class MainActivity : ComponentActivity() {
    private var holdingLocation = false

    private val askPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasLocation()) startLocation()
        else NavigationSession.showMessage("Waypoint needs location access to navigate. You can allow it in Android settings.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        NavigationSession.init(this)
        setContent {
            WaypointApp(onThemeChanged = { dark ->
                // Status/navigation bar icons: light icons on the dark theme, dark icons on the light one.
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            })
        }
        val wanted = buildList {
            if (!hasLocation()) { add(Manifest.permission.ACCESS_FINE_LOCATION); add(Manifest.permission.ACCESS_COARSE_LOCATION) }
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (wanted.isNotEmpty()) askPermissions.launch(wanted.toTypedArray())
    }

    override fun onStart() {
        super.onStart()
        if (hasLocation()) startLocation()
    }

    override fun onStop() {
        if (holdingLocation) { LocationSource.release(this); holdingLocation = false }
        super.onStop()
    }

    private fun startLocation() {
        if (holdingLocation) return
        LocationSource.acquire(this)
        holdingLocation = true
    }

    private fun hasLocation() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
}
