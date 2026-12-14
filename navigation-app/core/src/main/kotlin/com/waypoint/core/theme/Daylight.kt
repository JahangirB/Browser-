package com.waypoint.core.theme

import com.waypoint.core.geo.LatLng
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class Appearance { AUTO, LIGHT, DARK }

/** Official sunrise/sunset: the sun's upper edge on the horizon, refraction included. */
private const val HORIZON_DEGREES = -0.833

/** Sun elevation above the horizon (NOAA solar position formulas, accurate to about a minute in the UK). */
fun sunElevationDegrees(pos: LatLng, epochMillis: Long): Double {
    val jd = epochMillis / 86_400_000.0 + 2440587.5
    val t = (jd - 2451545.0) / 36525.0
    val l0 = ((280.46646 + t * (36000.76983 + t * 0.0003032)) % 360 + 360) % 360
    val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
    val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
    val mr = Math.toRadians(m)
    val center = sin(mr) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
        sin(2 * mr) * (0.019993 - 0.000101 * t) + sin(3 * mr) * 0.000289
    val omega = Math.toRadians(125.04 - 1934.136 * t)
    val lambda = Math.toRadians(l0 + center - 0.00569 - 0.00478 * sin(omega))
    val eps0 = 23 + (26 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60) / 60
    val eps = Math.toRadians(eps0 + 0.00256 * cos(omega))
    val decl = asin(sin(eps) * sin(lambda))

    val y = tan(eps / 2).let { it * it }
    val l0r = Math.toRadians(l0)
    val eqTimeMinutes = 4 * Math.toDegrees(
        y * sin(2 * l0r) - 2 * e * sin(mr) + 4 * e * y * sin(mr) * cos(2 * l0r) -
            0.5 * y * y * sin(4 * l0r) - 1.25 * e * e * sin(2 * mr),
    )
    val utcMinutes = Math.floorMod(epochMillis, 86_400_000L) / 60_000.0
    val solarMinutes = ((utcMinutes + eqTimeMinutes + 4 * pos.lon) % 1440 + 1440) % 1440
    val hourAngle = Math.toRadians(solarMinutes / 4 - 180)

    val lat = Math.toRadians(pos.lat)
    val cosZenith = (sin(lat) * sin(decl) + cos(lat) * cos(decl) * cos(hourAngle)).coerceIn(-1.0, 1.0)
    return 90 - Math.toDegrees(acos(cosZenith))
}

fun isDaylight(pos: LatLng, epochMillis: Long): Boolean = sunElevationDegrees(pos, epochMillis) > HORIZON_DEGREES

/** True when the dark theme should show. Auto follows the sun, or the phone's setting before the first GPS fix. */
fun resolveDark(appearance: Appearance, pos: LatLng?, epochMillis: Long, systemDark: Boolean): Boolean = when (appearance) {
    Appearance.LIGHT -> false
    Appearance.DARK -> true
    Appearance.AUTO -> if (pos == null) systemDark else !isDaylight(pos, epochMillis)
}

/**
 * A position rounded to 0.1° (about 10 km), kept between launches so Auto can pick day or
 * night on the very first frame, before a location fix arrives. Sunrise and sunset move by
 * well under a minute across that distance.
 */
fun sunArea(pos: LatLng): LatLng =
    LatLng(Math.round(pos.lat * 10) / 10.0, Math.round(pos.lon * 10) / 10.0)
