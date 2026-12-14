package com.waypoint.nav.nav

import android.content.Context
import android.location.Location
import com.waypoint.core.geo.LatLng
import com.waypoint.nav.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Auto appearance needs an area on the first frame, before the next launch's first fix. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SunAreaTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test fun aFixIsRememberedAsACoarseSunArea() {
        NavigationSession.init(context)
        NavigationSession.onLocation(Location("test").apply { latitude = 53.7997; longitude = -1.5492 })
        assertEquals(LatLng(53.8, -1.5), NavigationSession.state.value.sunArea)
        assertEquals(LatLng(53.8, -1.5), Settings(context).sunArea)
    }
}
