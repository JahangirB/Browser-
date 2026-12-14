package com.waypoint.core.geo

import org.junit.Assert.assertEquals
import org.junit.Test

class GeoTest {
    @Test
    fun decodesPolyline6() {
        // Google's example at precision 5, re-encoded at precision 6 by scaling 10x.
        val pts = decodePolyline("_izlhA~rlgdF_{geC~ywl@_kwzCn`{nI", 6)
        assertEquals(3, pts.size)
        assertEquals(38.5, pts[0].lat, 1e-6)
        assertEquals(-120.2, pts[0].lon, 1e-6)
        assertEquals(40.7, pts[1].lat, 1e-6)
        assertEquals(-120.95, pts[1].lon, 1e-6)
        assertEquals(43.252, pts[2].lat, 1e-6)
        assertEquals(-126.453, pts[2].lon, 1e-6)
    }

    @Test
    fun decodesPolyline5() {
        val pts = decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@", 5)
        assertEquals(43.252, pts[2].lat, 1e-6)
        assertEquals(-126.453, pts[2].lon, 1e-6)
    }

    @Test
    fun haversineLondonParis() {
        val d = distanceMeters(LatLng(51.5074, -0.1278), LatLng(48.8566, 2.3522))
        assertEquals(343_500.0, d, 1_000.0)
    }

    @Test
    fun bearingDueEast() {
        assertEquals(90.0, bearingDegrees(LatLng(51.5, 0.0), LatLng(51.5, 0.01)), 0.5)
    }

    @Test
    fun projectsPointOntoLine() {
        val a = LatLng(51.5, -0.1)
        val b = LatLng(51.5, -0.09) // ~694 m east
        val mid = LatLng(51.5 + 20.0 / 111_195.0, -0.095) // 20 m north of the midpoint
        val p = projectOnto(listOf(a, b), mid)
        assertEquals(20.0, p.distanceFromLine, 0.5)
        assertEquals(distanceMeters(a, b) / 2, p.alongMeters, 1.0)
        assertEquals(0, p.segmentIndex)
    }

    @Test
    fun projectsBeyondEndClampsToEnd() {
        val line = listOf(LatLng(51.5, -0.1), LatLng(51.5, -0.09))
        val p = projectOnto(line, LatLng(51.5, -0.08))
        assertEquals(distanceMeters(line[0], line[1]), p.alongMeters, 1.0)
    }

    @Test
    fun cumulativeDistancesStartAtZero() {
        val line = listOf(LatLng(51.5, -0.1), LatLng(51.5, -0.09), LatLng(51.51, -0.09))
        val c = cumulativeDistances(line)
        assertEquals(0.0, c[0], 0.0)
        assertEquals(distanceMeters(line[0], line[1]) + distanceMeters(line[1], line[2]), c[2], 0.01)
    }

    @Test
    fun bboxPadsAllSides() {
        val bb = bboxOf(listOf(LatLng(51.5, -0.1), LatLng(51.6, -0.2)), 1000.0)
        assertEquals(51.5 - 1000.0 / 111_195.0, bb.south, 1e-4)
        assertEquals(51.6 + 1000.0 / 111_195.0, bb.north, 1e-4)
        assert(bb.west < -0.2 && bb.east > -0.1)
    }

    @Test
    fun pointAlongInterpolates() {
        val line = listOf(LatLng(51.5, -0.1), LatLng(51.5, -0.09))
        val c = cumulativeDistances(line)
        val mid = pointAlong(line, c, c[1] / 2)
        assertEquals(-0.095, mid.lon, 1e-6)
        assertEquals(line.last(), pointAlong(line, c, c[1] + 100))
    }
}
