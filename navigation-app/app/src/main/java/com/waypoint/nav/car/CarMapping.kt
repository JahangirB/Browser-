package com.waypoint.nav.car

import androidx.car.app.model.CarIcon
import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver
import com.waypoint.core.route.ManeuverKind
import com.waypoint.core.route.Step
import com.waypoint.core.units.UkUnits
import kotlin.math.roundToLong

/** Translates route steps and distances into Car App Library values (UK conventions). */
object CarMapping {

    fun maneuverType(step: Step): Int {
        val m = step.modifier.orEmpty()
        val left = m.endsWith("left")
        val right = m.endsWith("right")
        fun side(l: Int, r: Int, none: Int) = if (left) l else if (right) r else none
        return when (step.kind) {
            ManeuverKind.DEPART -> Maneuver.TYPE_DEPART
            ManeuverKind.ARRIVE -> side(Maneuver.TYPE_DESTINATION_LEFT, Maneuver.TYPE_DESTINATION_RIGHT, Maneuver.TYPE_DESTINATION)
            // The UK drives on the left, so roundabouts run clockwise.
            // "Enter and exit" needs the exit number; without one the car shows a plain entry.
            ManeuverKind.ROUNDABOUT ->
                if ((step.exit ?: 0) > 0) Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW else Maneuver.TYPE_ROUNDABOUT_ENTER_CW
            ManeuverKind.ROUNDABOUT_EXIT -> Maneuver.TYPE_ROUNDABOUT_EXIT_CW
            ManeuverKind.MERGE -> side(Maneuver.TYPE_MERGE_LEFT, Maneuver.TYPE_MERGE_RIGHT, Maneuver.TYPE_MERGE_SIDE_UNSPECIFIED)
            ManeuverKind.FORK -> side(Maneuver.TYPE_FORK_LEFT, Maneuver.TYPE_FORK_RIGHT, Maneuver.TYPE_STRAIGHT)
            ManeuverKind.ON_RAMP -> when {
                m.startsWith("slight") -> side(Maneuver.TYPE_ON_RAMP_SLIGHT_LEFT, Maneuver.TYPE_ON_RAMP_SLIGHT_RIGHT, Maneuver.TYPE_STRAIGHT)
                m.startsWith("sharp") -> side(Maneuver.TYPE_ON_RAMP_SHARP_LEFT, Maneuver.TYPE_ON_RAMP_SHARP_RIGHT, Maneuver.TYPE_STRAIGHT)
                else -> side(Maneuver.TYPE_ON_RAMP_NORMAL_LEFT, Maneuver.TYPE_ON_RAMP_NORMAL_RIGHT, Maneuver.TYPE_STRAIGHT)
            }
            ManeuverKind.OFF_RAMP -> if (m.startsWith("slight")) {
                side(Maneuver.TYPE_OFF_RAMP_SLIGHT_LEFT, Maneuver.TYPE_OFF_RAMP_SLIGHT_RIGHT, Maneuver.TYPE_STRAIGHT)
            } else {
                side(Maneuver.TYPE_OFF_RAMP_NORMAL_LEFT, Maneuver.TYPE_OFF_RAMP_NORMAL_RIGHT, Maneuver.TYPE_STRAIGHT)
            }
            ManeuverKind.NEW_NAME, ManeuverKind.CONTINUE -> when {
                m == "uturn" -> Maneuver.TYPE_U_TURN_RIGHT
                m.startsWith("slight") -> side(Maneuver.TYPE_KEEP_LEFT, Maneuver.TYPE_KEEP_RIGHT, Maneuver.TYPE_STRAIGHT)
                left || right -> turn(m, left, right)
                else -> Maneuver.TYPE_STRAIGHT
            }
            else -> if (m == "uturn") Maneuver.TYPE_U_TURN_RIGHT else turn(m, left, right)
        }
    }

    /** Full car maneuver; [icon] is optional so this stays usable off-device. */
    fun maneuver(step: Step, icon: CarIcon?): Maneuver {
        val b = Maneuver.Builder(maneuverType(step))
        step.exit?.takeIf { step.kind == ManeuverKind.ROUNDABOUT && it > 0 }?.let { b.setRoundaboutExitNumber(it) }
        icon?.let { b.setIcon(it) }
        return b.build()
    }

    private fun turn(m: String, left: Boolean, right: Boolean): Int = when {
        m.startsWith("slight") -> if (left) Maneuver.TYPE_TURN_SLIGHT_LEFT else Maneuver.TYPE_TURN_SLIGHT_RIGHT
        m.startsWith("sharp") -> if (left) Maneuver.TYPE_TURN_SHARP_LEFT else Maneuver.TYPE_TURN_SHARP_RIGHT
        left -> Maneuver.TYPE_TURN_NORMAL_LEFT
        right -> Maneuver.TYPE_TURN_NORMAL_RIGHT
        else -> Maneuver.TYPE_STRAIGHT
    }

    /** Same rounding as [UkUnits.distance]: yards to 10 below 0.1 mi, then 0.1 mi, then whole miles. */
    fun distance(meters: Double): Distance {
        val miles = meters / UkUnits.METERS_PER_MILE
        return when {
            miles < 0.1 - 1e-9 -> Distance.create(((meters / UkUnits.METERS_PER_YARD) / 10).roundToLong() * 10.0, Distance.UNIT_YARDS)
            miles < 9.95 -> Distance.create(Math.round(miles * 10) / 10.0, Distance.UNIT_MILES_P1)
            else -> Distance.create(miles.roundToLong().toDouble(), Distance.UNIT_MILES)
        }
    }
}
