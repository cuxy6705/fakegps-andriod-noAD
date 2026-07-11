package com.example.myapplication.domain

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(from: Coordinate, to: Coordinate): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLat = Math.toRadians(to.latitude - from.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)
        val a = sin(deltaLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(deltaLon / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a))
    }

    fun bearingDegrees(from: Coordinate, to: Coordinate): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)
        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    // Linear interpolation; close enough for in-city routes where the
    // great-circle deviation is far below mock GPS accuracy.
    fun interpolate(from: Coordinate, to: Coordinate, fraction: Double): Coordinate {
        val f = fraction.coerceIn(0.0, 1.0)
        return Coordinate(
            from.latitude + (to.latitude - from.latitude) * f,
            from.longitude + (to.longitude - from.longitude) * f,
        )
    }

    fun pathLength(points: List<Coordinate>): Double {
        return points.zipWithNext().sumOf { (a, b) -> distanceMeters(a, b) }
    }

    data class PathSample(val coordinate: Coordinate, val bearing: Float, val arrived: Boolean)

    // Walk `traveledMeters` along a multi-point polyline and return the current
    // position plus the heading of the leg being traversed.
    fun sampleAlongPath(points: List<Coordinate>, traveledMeters: Double): PathSample {
        require(points.isNotEmpty()) { "Path must have at least one point." }
        if (points.size == 1) {
            return PathSample(points.first(), 0f, arrived = true)
        }
        var remaining = traveledMeters.coerceAtLeast(0.0)
        for ((a, b) in points.zipWithNext()) {
            val legLength = distanceMeters(a, b)
            val bearing = bearingDegrees(a, b).toFloat()
            if (remaining <= legLength || legLength == 0.0) {
                val fraction = if (legLength == 0.0) 1.0 else remaining / legLength
                return PathSample(interpolate(a, b, fraction), bearing, arrived = false)
            }
            remaining -= legLength
        }
        val last = points[points.size - 1]
        val prev = points[points.size - 2]
        return PathSample(last, bearingDegrees(prev, last).toFloat(), arrived = true)
    }
}
