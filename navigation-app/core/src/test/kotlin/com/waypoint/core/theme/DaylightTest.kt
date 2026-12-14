package com.waypoint.core.theme

import com.waypoint.core.geo.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DaylightTest {
    private val london = LatLng(51.5072, -0.1276)
    private val edinburgh = LatLng(55.9533, -3.1883)
    private val lerwick = LatLng(60.155, -1.145)
    private fun utc(s: String) = Instant.parse(s).toEpochMilli()

    @Test fun londonMidsummerNoonIsDay() = assertTrue(isDaylight(london, utc("2026-06-21T12:00:00Z")))

    @Test fun londonMidwinterAfterSunsetIsNight() = assertFalse(isDaylight(london, utc("2026-12-21T16:30:00Z")))

    @Test fun londonMidwinterAfterSunriseIsDay() = assertTrue(isDaylight(london, utc("2026-12-21T08:30:00Z")))

    @Test fun edinburghRisesLaterThanLondon() = assertFalse(isDaylight(edinburgh, utc("2026-12-21T08:30:00Z")))

    @Test fun londonSunsetIsWithinMinutesOfTheAlmanac() {
        // Almanac: sunset 15:53 UTC on 21 Dec 2026 in London.
        assertTrue(isDaylight(london, utc("2026-12-21T15:46:00Z")))
        assertFalse(isDaylight(london, utc("2026-12-21T16:00:00Z")))
    }

    @Test fun shetlandMidsummerNightStaysFinite() {
        val e = sunElevationDegrees(lerwick, utc("2026-06-21T23:59:00Z"))
        assertTrue(e.isFinite())
        assertTrue(e > -8 && e < 0) // the sun only just dips below the horizon
    }

    @Test fun autoWithoutPositionFollowsTheSystem() {
        assertTrue(resolveDark(Appearance.AUTO, null, utc("2026-06-21T12:00:00Z"), systemDark = true))
        assertFalse(resolveDark(Appearance.AUTO, null, utc("2026-12-21T23:00:00Z"), systemDark = false))
    }

    @Test fun autoWithPositionFollowsTheSun() {
        assertFalse(resolveDark(Appearance.AUTO, london, utc("2026-06-21T12:00:00Z"), systemDark = true))
        assertTrue(resolveDark(Appearance.AUTO, london, utc("2026-12-21T20:00:00Z"), systemDark = false))
    }

    @Test fun lightAndDarkAreFixed() {
        assertEquals(false, resolveDark(Appearance.LIGHT, london, utc("2026-12-21T23:00:00Z"), systemDark = true))
        assertEquals(true, resolveDark(Appearance.DARK, london, utc("2026-06-21T12:00:00Z"), systemDark = false))
    }

    @Test fun sunAreaIsCoarseToAboutTenKilometres() =
        assertEquals(LatLng(51.5, -0.1), sunArea(LatLng(51.5072, -0.1276)))

    @Test fun sunAreaKeepsSunsetWithinAMinuteOrSo() {
        // Rounding moves Penzance by at most ~5 km: sunset shifts by well under a minute.
        val penzance = LatLng(50.1186, -5.5372)
        val t = utc("2026-12-21T16:05:00Z")
        assertEquals(sunElevationDegrees(penzance, t), sunElevationDegrees(sunArea(penzance), t), 0.15)
    }
}
