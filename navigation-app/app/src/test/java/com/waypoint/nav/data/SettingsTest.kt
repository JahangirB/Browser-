package com.waypoint.nav.data

import android.content.Context
import org.robolectric.RuntimeEnvironment
import com.waypoint.core.geo.LatLng
import com.waypoint.core.theme.Appearance
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    @Test fun appearanceDefaultsToAuto() = assertEquals(Appearance.AUTO, Settings(context).appearance)

    @Test fun appearanceIsRemembered() {
        Settings(context).appearance = Appearance.LIGHT
        assertEquals(Appearance.LIGHT, Settings(context).appearance)
    }

    @Test fun unknownStoredAppearanceFallsBackToAuto() {
        context.getSharedPreferences("waypoint", Context.MODE_PRIVATE).edit().putString("appearance", "SEPIA").commit()
        assertEquals(Appearance.AUTO, Settings(context).appearance)
    }

    @Test fun sunAreaStartsUnknown() = assertNull(Settings(context).sunArea)

    @Test fun sunAreaIsRemembered() {
        Settings(context).sunArea = LatLng(53.8, -1.5)
        assertEquals(LatLng(53.8, -1.5), Settings(context).sunArea)
    }
}
