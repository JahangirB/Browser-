package com.waypoint.core.route

/** "Strand (A4)", "A4", "Strand" or "" for an unnamed road. */
fun roadLabel(step: Step): String = when {
    step.roadName.isNotBlank() && step.ref != null && step.ref != step.roadName -> "${step.roadName} (${step.ref})"
    step.roadName.isNotBlank() -> step.roadName
    step.ref != null -> step.ref
    else -> ""
}

fun ordinal(n: Int): String = n.toString() + when {
    n % 100 in 11..13 -> "th"
    n % 10 == 1 -> "st"
    n % 10 == 2 -> "nd"
    n % 10 == 3 -> "rd"
    else -> "th"
}

private fun side(modifier: String?): String = when {
    modifier == null -> ""
    modifier.endsWith("left") -> "left"
    modifier.endsWith("right") -> "right"
    else -> ""
}

private fun turnVerb(modifier: String?): String = when (modifier) {
    "right" -> "Turn right"
    "left" -> "Turn left"
    "slight right" -> "Bear right"
    "slight left" -> "Bear left"
    "sharp right" -> "Turn sharp right"
    "sharp left" -> "Turn sharp left"
    "uturn" -> "Make a U-turn"
    else -> "Continue"
}

/** UK-English instruction for a route step. */
fun instructionText(step: Step): String {
    val road = roadLabel(step)
    val onto = if (road.isEmpty()) "" else " onto $road"
    val s = side(step.modifier)
    return when (step.kind) {
        ManeuverKind.DEPART -> if (road.isEmpty()) "Head off" else "Head off on $road"
        ManeuverKind.ARRIVE -> "Arrive at your destination" + if (s.isEmpty()) "" else ", on the $s"
        ManeuverKind.ROUNDABOUT -> step.exit?.let { "At the roundabout, take the ${ordinal(it)} exit$onto" }
            ?: "Go through the roundabout$onto"
        ManeuverKind.ROUNDABOUT_EXIT -> "Exit the roundabout$onto"
        ManeuverKind.NEW_NAME, ManeuverKind.CONTINUE -> if (step.modifier == "uturn") "Make a U-turn" else "Continue$onto"
        ManeuverKind.MERGE -> "Merge$onto"
        ManeuverKind.ON_RAMP -> "Take the slip road$onto"
        ManeuverKind.OFF_RAMP -> "Take the exit" + (if (s.isEmpty()) "" else " on the $s") + onto
        ManeuverKind.FORK -> (if (s.isEmpty()) "Keep straight" else "Keep $s") + onto
        ManeuverKind.END_OF_ROAD -> "At the end of the road, ${turnVerb(step.modifier).lowercase()}$onto"
        ManeuverKind.TURN, ManeuverKind.OTHER ->
            if (step.modifier == "uturn") "Make a U-turn" else turnVerb(step.modifier) + onto
    }
}
