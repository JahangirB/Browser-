package com.waypoint.core.incidents

/**
 * Latest incident list per source. A source that fails (null) keeps its previous list,
 * so a dropped connection while driving doesn't make known incidents disappear.
 */
class LastKnown {
    private val bySource = LinkedHashMap<String, List<Incident>>()

    fun update(source: String, result: List<Incident>?) {
        if (result != null) bySource[source] = result
    }

    fun all(): List<Incident> = bySource.values.flatten()
}
