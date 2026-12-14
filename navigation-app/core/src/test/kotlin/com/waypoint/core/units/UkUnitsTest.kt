package com.waypoint.core.units

import org.junit.Assert.assertEquals
import org.junit.Test

class UkUnitsTest {
    private val mile = 1609.344
    @Test fun shortDistanceInYardsRoundedToTen() = assertEquals("50 yd", UkUnits.distance(50.0))
    @Test fun underTenthMileStaysYards() = assertEquals("170 yd", UkUnits.distance(155.0))
    @Test fun milesOneDecimal() = assertEquals("2.3 mi", UkUnits.distance(mile * 2.34))
    @Test fun tenthOfAMile() = assertEquals("0.1 mi", UkUnits.distance(mile * 0.1))
    @Test fun longDistanceWholeMiles() = assertEquals("13 mi", UkUnits.distance(mile * 12.6))
    @Test fun mphFromMetresPerSecond() = assertEquals(30, UkUnits.mph(13.4112))
    @Test fun durationMinutes() = assertEquals("12 min", UkUnits.duration(12 * 60.0 + 10))
    @Test fun durationHours() = assertEquals("1 h 05 min", UkUnits.duration(3900.0))

    @Test fun maneuverAtOrJustPassedReadsNow() {
        assertEquals("Now", UkUnits.maneuverDistance(0.0))
        assertEquals("Now", UkUnits.maneuverDistance(9.0))
        assertEquals("20 yd", UkUnits.maneuverDistance(20.0))
        assertEquals("0.6 mi", UkUnits.maneuverDistance(1000.0))
    }
}
