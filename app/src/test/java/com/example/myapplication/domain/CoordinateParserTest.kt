package com.example.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateParserTest {
    @Test
    fun parsesCommaSeparatedLatLng() {
        assertEquals(
            Coordinate(25.0330, 121.5654),
            CoordinateParser.parse("25.0330, 121.5654").getOrThrow(),
        )
    }

    @Test
    fun parsesSpaceSeparatedLatLng() {
        assertEquals(
            Coordinate(25.0330, 121.5654),
            CoordinateParser.parse("25.0330 121.5654").getOrThrow(),
        )
    }

    @Test
    fun parsesGoogleMapsAtCoordinates() {
        val input = "https://www.google.com/maps/@25.0330,121.5654,17z"

        assertEquals(
            Coordinate(25.0330, 121.5654),
            CoordinateParser.parse(input).getOrThrow(),
        )
    }

    @Test
    fun parsesGoogleMapsQueryCoordinates() {
        val input = "https://www.google.com/maps/search/?api=1&query=25.0330,121.5654"

        assertEquals(
            Coordinate(25.0330, 121.5654),
            CoordinateParser.parse(input).getOrThrow(),
        )
    }

    @Test
    fun parsesUrlEncodedGoogleMapsQueryCoordinates() {
        val input = "https://www.google.com/maps/search/?api=1&query=25.0330%2C121.5654"

        assertEquals(
            Coordinate(25.0330, 121.5654),
            CoordinateParser.parse(input).getOrThrow(),
        )
    }

    @Test
    fun parsesGoogleMapsEmbeddedCoordinates() {
        val input = "https://www.google.com/maps/place/Taipei+101/data=!3d25.0330!4d121.5654"

        assertEquals(
            Coordinate(25.0330, 121.5654),
            CoordinateParser.parse(input).getOrThrow(),
        )
    }

    @Test
    fun parsesGoogleMapsSharedDegreesMinutesSecondsCoordinates() {
        val input = """
            22°37'35.8"N 120°23'17.9"E
            https://goo.gl/maps/BBaKE4VVseiEaaSc7
        """.trimIndent()

        assertEquals(
            Coordinate(22.62661111111111, 120.38830555555556),
            CoordinateParser.parse(input).getOrThrow(),
        )
    }

    @Test
    fun rejectsInvalidText() {
        val result = CoordinateParser.parse("Taipei 101")

        assertTrue(result.isFailure)
        assertEquals(
            "Could not find a valid coordinate. Paste latitude/longitude or a Google Maps link.",
            result.exceptionOrNull()?.message,
        )
    }

    @Test
    fun rejectsLatitudeOutOfRange() {
        val result = CoordinateParser.parse("91, 121")

        assertTrue(result.isFailure)
        assertEquals("Latitude must be between -90 and 90.", result.exceptionOrNull()?.message)
    }

    @Test
    fun rejectsLongitudeOutOfRange() {
        val result = CoordinateParser.parse("25, 181")

        assertTrue(result.isFailure)
        assertEquals("Longitude must be between -180 and 180.", result.exceptionOrNull()?.message)
    }

    @Test
    fun rejectsAmbiguousGenericText() {
        val result = CoordinateParser.parse("first 25.0, 121.0 second 24.0, 120.0")

        assertTrue(result.isFailure)
        assertEquals(
            "Found multiple possible coordinates. Paste one coordinate pair.",
            result.exceptionOrNull()?.message,
        )
    }
}
