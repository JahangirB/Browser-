package com.waypoint.core.units

import kotlin.math.roundToInt
import kotlin.math.roundToLong

object UkUnits {
    const val METERS_PER_MILE = 1609.344
    const val METERS_PER_YARD = 0.9144

    /** Yards (to the nearest 10) below 0.1 mi, one decimal below 10 mi, whole miles above. */
    fun distance(meters: Double): String {
        val miles = meters / METERS_PER_MILE
        return when {
            miles < 0.1 - 1e-9 -> "${((meters / METERS_PER_YARD) / 10).roundToLong() * 10} yd"
            miles < 9.95 -> "%.1f mi".format(java.util.Locale.UK, miles)
            else -> "${miles.roundToLong()} mi"
        }
    }

    /** Banner distance to the next maneuver: "Now" once it is (almost) reached. */
    fun maneuverDistance(meters: Double): String = if (meters < NOW_METERS) "Now" else distance(meters)

    private const val NOW_METERS = 10.0

    fun mph(metersPerSecond: Double): Int = (metersPerSecond * 2.2369362921).roundToInt()

    fun duration(seconds: Double): String {
        val totalMin = (seconds / 60).roundToInt().coerceAtLeast(1)
        return if (totalMin < 60) "$totalMin min" else "${totalMin / 60} h %02d min".format(totalMin % 60)
    }
}
