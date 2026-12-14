package com.waypoint.core.geo

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lon: Double)

data class BBox(val south: Double, val west: Double, val north: Double, val east: Double) {
    fun contains(p: LatLng): Boolean = p.lat in south..north && p.lon in west..east
}

data class Projection(
    val point: LatLng,
    val distanceFromLine: Double,
    val alongMeters: Double,
    val segmentIndex: Int,
)

const val EARTH_RADIUS_M = 6_371_008.8
private const val METERS_PER_DEGREE_LAT = 111_195.0

private fun Double.rad() = Math.toRadians(this)

fun distanceMeters(a: LatLng, b: LatLng): Double {
    val dLat = (b.lat - a.lat).rad()
    val dLon = (b.lon - a.lon).rad()
    val h = sin(dLat / 2).let { it * it } +
        cos(a.lat.rad()) * cos(b.lat.rad()) * sin(dLon / 2).let { it * it }
    return 2 * EARTH_RADIUS_M * atan2(sqrt(h), sqrt(1 - h))
}

fun bearingDegrees(a: LatLng, b: LatLng): Double {
    val y = sin((b.lon - a.lon).rad()) * cos(b.lat.rad())
    val x = cos(a.lat.rad()) * sin(b.lat.rad()) -
        sin(a.lat.rad()) * cos(b.lat.rad()) * cos((b.lon - a.lon).rad())
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}

/** Decodes an encoded polyline (Google algorithm); OSRM `polyline6` uses precision 6. */
fun decodePolyline(encoded: String, precision: Int = 6): List<LatLng> {
    val factor = Math.pow(10.0, precision.toDouble())
    val out = ArrayList<LatLng>()
    var index = 0
    var lat = 0L
    var lon = 0L
    fun next(): Long {
        var result = 0L
        var shift = 0
        var b: Int
        do {
            b = encoded[index++].code - 63
            result = result or ((b and 0x1f).toLong() shl shift)
            shift += 5
        } while (b >= 0x20)
        return if (result and 1L != 0L) (result shr 1).inv() else result shr 1
    }
    while (index < encoded.length) {
        lat += next()
        lon += next()
        out += LatLng(lat / factor, lon / factor)
    }
    return out
}

fun cumulativeDistances(line: List<LatLng>): DoubleArray {
    val out = DoubleArray(line.size)
    for (i in 1 until line.size) out[i] = out[i - 1] + distanceMeters(line[i - 1], line[i])
    return out
}

/**
 * Closest point on [line] to [p]. Uses a local equirectangular plane per segment,
 * accurate to well under a metre at road scales.
 */
fun projectOnto(line: List<LatLng>, p: LatLng, cumulative: DoubleArray = cumulativeDistances(line)): Projection {
    require(line.isNotEmpty())
    if (line.size == 1) return Projection(line[0], distanceMeters(line[0], p), 0.0, 0)
    var best: Projection? = null
    for (i in 0 until line.size - 1) {
        val a = line[i]
        val b = line[i + 1]
        val kx = cos(a.lat.rad()) * METERS_PER_DEGREE_LAT
        val ky = METERS_PER_DEGREE_LAT
        val bx = (b.lon - a.lon) * kx
        val by = (b.lat - a.lat) * ky
        val px = (p.lon - a.lon) * kx
        val py = (p.lat - a.lat) * ky
        val len2 = bx * bx + by * by
        val t = if (len2 == 0.0) 0.0 else max(0.0, min(1.0, (px * bx + py * by) / len2))
        val q = LatLng(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
        val d = distanceMeters(q, p)
        if (best == null || d < best.distanceFromLine) {
            best = Projection(q, d, cumulative[i] + (cumulative[i + 1] - cumulative[i]) * t, i)
        }
    }
    return best!!
}

fun bboxOf(points: List<LatLng>, paddingMeters: Double = 0.0): BBox {
    require(points.isNotEmpty())
    val padLat = paddingMeters / METERS_PER_DEGREE_LAT
    val midLat = (points.minOf { it.lat } + points.maxOf { it.lat }) / 2
    val padLon = paddingMeters / (METERS_PER_DEGREE_LAT * cos(midLat.rad()))
    return BBox(
        south = points.minOf { it.lat } - padLat,
        west = points.minOf { it.lon } - padLon,
        north = points.maxOf { it.lat } + padLat,
        east = points.maxOf { it.lon } + padLon,
    )
}

/** Point at [along] metres along [line]. */
fun pointAlong(line: List<LatLng>, cumulative: DoubleArray, along: Double): LatLng {
    if (along <= 0) return line.first()
    if (along >= cumulative.last()) return line.last()
    var i = 1
    while (cumulative[i] < along) i++
    val seg = cumulative[i] - cumulative[i - 1]
    val t = if (seg == 0.0) 0.0 else (along - cumulative[i - 1]) / seg
    val a = line[i - 1]
    val b = line[i]
    return LatLng(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
}
