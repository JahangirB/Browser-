package com.waypoint.core.route

import com.waypoint.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Test

class InstructionsTest {
    private fun step(kind: ManeuverKind, modifier: String? = null, name: String = "", ref: String? = null, exit: Int? = null) =
        Step(kind, modifier, name, ref, exit, LatLng(0.0, 0.0), 100.0, 10.0, emptyList())

    @Test fun turnRight() = assertEquals("Turn right onto Duncannon Street", instructionText(step(ManeuverKind.TURN, "right", "Duncannon Street")))
    @Test fun slightLeftIsBear() = assertEquals("Bear left onto Strand (A4)", instructionText(step(ManeuverKind.TURN, "slight left", "Strand", "A4")))
    @Test fun roundaboutExit() = assertEquals("At the roundabout, take the 3rd exit onto A4", instructionText(step(ManeuverKind.ROUNDABOUT, "straight", "", "A4", 3)))
    @Test fun roundaboutFirstExit() = assertEquals("At the roundabout, take the 1st exit onto High Street", instructionText(step(ManeuverKind.ROUNDABOUT, null, "High Street", null, 1)))
    @Test fun leaveRoundabout() = assertEquals("Exit the roundabout onto Trafalgar Square (A4)", instructionText(step(ManeuverKind.ROUNDABOUT_EXIT, "straight", "Trafalgar Square", "A4", 3)))
    @Test fun newName() = assertEquals("Continue onto Aldwych (A4)", instructionText(step(ManeuverKind.NEW_NAME, "straight", "Aldwych", "A4")))
    @Test fun onRampUsesSlipRoad() = assertEquals("Take the slip road onto M25", instructionText(step(ManeuverKind.ON_RAMP, "left", "", "M25")))
    @Test fun forkKeep() = assertEquals("Keep left onto A3", instructionText(step(ManeuverKind.FORK, "slight left", "", "A3")))
    @Test fun uTurn() = assertEquals("Make a U-turn", instructionText(step(ManeuverKind.TURN, "uturn")))
    @Test fun arriveWithSide() = assertEquals("Arrive at your destination, on the left", instructionText(step(ManeuverKind.ARRIVE, "left", "Lindsey Street")))
    @Test fun unnamedRoadOmitsOnto() = assertEquals("Turn left", instructionText(step(ManeuverKind.TURN, "left")))
    @Test fun departLabelsRoad() = assertEquals("Head off on Charing Cross", instructionText(step(ManeuverKind.DEPART, null, "Charing Cross")))
}
