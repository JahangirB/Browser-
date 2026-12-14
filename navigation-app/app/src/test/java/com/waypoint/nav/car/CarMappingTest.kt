package com.waypoint.nav.car

import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver
import com.waypoint.core.geo.LatLng
import com.waypoint.core.route.ManeuverKind
import com.waypoint.core.route.Step
import org.junit.Assert.assertEquals
import org.junit.Test

class CarMappingTest {
    private fun step(kind: ManeuverKind, modifier: String? = null, exit: Int? = null) =
        Step(kind, modifier, "Strand", null, exit, LatLng(51.5, -0.12), 100.0, 20.0, emptyList())

    @Test fun turnsMapToSide() {
        assertEquals(Maneuver.TYPE_TURN_NORMAL_LEFT, CarMapping.maneuverType(step(ManeuverKind.TURN, "left")))
        assertEquals(Maneuver.TYPE_TURN_SHARP_RIGHT, CarMapping.maneuverType(step(ManeuverKind.TURN, "sharp right")))
        assertEquals(Maneuver.TYPE_TURN_SLIGHT_LEFT, CarMapping.maneuverType(step(ManeuverKind.TURN, "slight left")))
        assertEquals(Maneuver.TYPE_U_TURN_RIGHT, CarMapping.maneuverType(step(ManeuverKind.TURN, "uturn")))
        assertEquals(Maneuver.TYPE_STRAIGHT, CarMapping.maneuverType(step(ManeuverKind.CONTINUE, "straight")))
    }

    @Test fun ukRoundaboutsAreClockwise() {
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW, CarMapping.maneuverType(step(ManeuverKind.ROUNDABOUT, "right", 3)))
        assertEquals(Maneuver.TYPE_ROUNDABOUT_EXIT_CW, CarMapping.maneuverType(step(ManeuverKind.ROUNDABOUT_EXIT, "left")))
    }

    @Test fun roundaboutWithoutExitNumberIsPlainEnter() {
        // The car library refuses "enter and exit" without an exit number.
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_CW, CarMapping.maneuverType(step(ManeuverKind.ROUNDABOUT, "right", null)))
        val built = CarMapping.maneuver(step(ManeuverKind.ROUNDABOUT, "right", 2), null)
        assertEquals(2, built.roundaboutExitNumber)
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW, built.type)
    }

    @Test fun rampsForksMergesAndArrival() {
        assertEquals(Maneuver.TYPE_OFF_RAMP_SLIGHT_LEFT, CarMapping.maneuverType(step(ManeuverKind.OFF_RAMP, "slight left")))
        assertEquals(Maneuver.TYPE_ON_RAMP_NORMAL_RIGHT, CarMapping.maneuverType(step(ManeuverKind.ON_RAMP, "right")))
        assertEquals(Maneuver.TYPE_FORK_RIGHT, CarMapping.maneuverType(step(ManeuverKind.FORK, "slight right")))
        assertEquals(Maneuver.TYPE_MERGE_LEFT, CarMapping.maneuverType(step(ManeuverKind.MERGE, "slight left")))
        assertEquals(Maneuver.TYPE_KEEP_LEFT, CarMapping.maneuverType(step(ManeuverKind.NEW_NAME, "slight left")))
        assertEquals(Maneuver.TYPE_DESTINATION_LEFT, CarMapping.maneuverType(step(ManeuverKind.ARRIVE, "left")))
        assertEquals(Maneuver.TYPE_DESTINATION, CarMapping.maneuverType(step(ManeuverKind.ARRIVE)))
        assertEquals(Maneuver.TYPE_DEPART, CarMapping.maneuverType(step(ManeuverKind.DEPART)))
    }

    @Test fun distancesUseYardsThenMiles() {
        assertEquals(Distance.create(150.0, Distance.UNIT_YARDS), CarMapping.distance(140.0))
        assertEquals(Distance.create(0.4, Distance.UNIT_MILES_P1), CarMapping.distance(650.0))
        assertEquals(Distance.create(12.0, Distance.UNIT_MILES), CarMapping.distance(19_500.0))
    }
}
