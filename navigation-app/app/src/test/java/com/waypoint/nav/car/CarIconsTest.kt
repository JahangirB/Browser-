package com.waypoint.nav.car

import androidx.car.app.model.CarColor
import com.waypoint.core.geo.LatLng
import com.waypoint.core.route.ManeuverKind
import com.waypoint.core.route.Step
import com.waypoint.nav.ui.IconPaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Car screens can be light or dark; the host must pick the colour of row and action icons. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CarIconsTest {
    @Test fun rowAndActionIconsAreTintedByTheHost() =
        assertEquals(CarColor.DEFAULT, CarIcons.icon(IconPaths.FLAG).tint)

    @Test fun maneuverArrowsKeepTheirOwnColourOnTheNavigationCard() {
        val step = Step(ManeuverKind.TURN, "right", "Strand", null, null, LatLng(51.5, -0.12), 100.0, 20.0, emptyList())
        assertNull(CarIcons.maneuver(step).tint)
    }
}
