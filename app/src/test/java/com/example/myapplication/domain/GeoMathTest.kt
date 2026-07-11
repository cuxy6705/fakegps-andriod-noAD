package com.example.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {
    private val taipei = Coordinate(25.0340, 121.5645)
    private val tokyo = Coordinate(35.6586, 139.7454)

    @Test
    fun `distance between same point is zero`() {
        assertEquals(0.0, GeoMath.distanceMeters(taipei, taipei), 0.001)
    }

    @Test
    fun `distance taipei to tokyo is about 2100 km`() {
        val km = GeoMath.distanceMeters(taipei, tokyo) / 1000.0
        assertTrue("expected ~2100 km but was $km", km in 2000.0..2200.0)
    }

    @Test
    fun `bearing due north is zero`() {
        assertEquals(0.0, GeoMath.bearingDegrees(Coordinate(0.0, 0.0), Coordinate(1.0, 0.0)), 0.01)
    }

    @Test
    fun `bearing due east is ninety`() {
        assertEquals(90.0, GeoMath.bearingDegrees(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0)), 0.01)
    }

    @Test
    fun `interpolate midpoint`() {
        val mid = GeoMath.interpolate(Coordinate(0.0, 0.0), Coordinate(10.0, 20.0), 0.5)
        assertEquals(5.0, mid.latitude, 0.0001)
        assertEquals(10.0, mid.longitude, 0.0001)
    }

    @Test
    fun `interpolate clamps fraction`() {
        val past = GeoMath.interpolate(Coordinate(0.0, 0.0), Coordinate(10.0, 20.0), 1.5)
        assertEquals(10.0, past.latitude, 0.0001)
        assertEquals(20.0, past.longitude, 0.0001)
    }

    @Test
    fun `path length sums legs`() {
        val points = listOf(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0), Coordinate(0.0, 2.0))
        val single = GeoMath.distanceMeters(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0))
        assertEquals(single * 2, GeoMath.pathLength(points), 1.0)
    }

    @Test
    fun `sample at start of path`() {
        val points = listOf(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0), Coordinate(0.0, 2.0))
        val sample = GeoMath.sampleAlongPath(points, 0.0)
        assertEquals(0.0, sample.coordinate.longitude, 0.0001)
        assertEquals(false, sample.arrived)
    }

    @Test
    fun `sample lands on second leg`() {
        val points = listOf(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0), Coordinate(0.0, 2.0))
        val legLength = GeoMath.distanceMeters(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0))
        val sample = GeoMath.sampleAlongPath(points, legLength * 1.5)
        assertTrue("expected longitude past 1.0 but was ${sample.coordinate.longitude}", sample.coordinate.longitude > 1.0)
        assertEquals(false, sample.arrived)
    }

    @Test
    fun `sample past end marks arrived at last point`() {
        val points = listOf(Coordinate(0.0, 0.0), Coordinate(0.0, 1.0), Coordinate(0.0, 2.0))
        val sample = GeoMath.sampleAlongPath(points, GeoMath.pathLength(points) * 2)
        assertEquals(2.0, sample.coordinate.longitude, 0.0001)
        assertEquals(true, sample.arrived)
    }
}
