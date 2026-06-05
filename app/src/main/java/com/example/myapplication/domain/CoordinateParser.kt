package com.example.myapplication.domain

object CoordinateParser {
    private val dmsRegex = Regex(
        """(\d{1,3})[°º]\s*(\d{1,2})['’′]\s*(\d{1,2}(?:\.\d+)?)["”″]?\s*([NSEW])""",
        RegexOption.IGNORE_CASE,
    )
    private val embeddedRegex = Regex("""!3d(-?\d+(?:\.\d+)?)!4d(-?\d+(?:\.\d+)?)""")
    private val atRegex = Regex("""@(-?\d+(?:\.\d+)?),\s*(-?\d+(?:\.\d+)?)""")
    private val queryRegex = Regex("""(?:[?&](?:q|query)=)(-?\d+(?:\.\d+)?),\s*(-?\d+(?:\.\d+)?)""")
    private val pairRegex = Regex("""(-?\d+(?:\.\d+)?)\s*[,\s]\s*(-?\d+(?:\.\d+)?)""")

    fun parse(input: String): Result<Coordinate> {
        val text = input.trim().replace("%2C", ",").replace("%2c", ",")
        if (text.isEmpty()) return failureNotFound()

        embeddedRegex.find(text)?.let { return validate(it.groupValues[1], it.groupValues[2]) }
        atRegex.find(text)?.let { return validate(it.groupValues[1], it.groupValues[2]) }
        queryRegex.find(text)?.let { return validate(it.groupValues[1], it.groupValues[2]) }
        parseDms(text)?.let { return Result.success(it) }

        val matches = pairRegex.findAll(text).toList()
        return when (matches.size) {
            0 -> failureNotFound()
            1 -> validate(matches.first().groupValues[1], matches.first().groupValues[2])
            else -> Result.failure(IllegalArgumentException("Found multiple possible coordinates. Paste one coordinate pair."))
        }
    }

    private fun parseDms(text: String): Coordinate? {
        val matches = dmsRegex.findAll(text).toList()
        val latitude = matches
            .firstOrNull { it.groupValues[4].equals("N", ignoreCase = true) || it.groupValues[4].equals("S", ignoreCase = true) }
            ?.toDecimalDegrees()
        val longitude = matches
            .firstOrNull { it.groupValues[4].equals("E", ignoreCase = true) || it.groupValues[4].equals("W", ignoreCase = true) }
            ?.toDecimalDegrees()

        return if (latitude != null && longitude != null) {
            Coordinate(latitude, longitude)
        } else {
            null
        }
    }

    private fun MatchResult.toDecimalDegrees(): Double {
        val degrees = groupValues[1].toDouble()
        val minutes = groupValues[2].toDouble()
        val seconds = groupValues[3].toDouble()
        val hemisphere = groupValues[4].uppercase()
        val sign = if (hemisphere == "S" || hemisphere == "W") -1.0 else 1.0
        return sign * (degrees + minutes / 60.0 + seconds / 3600.0)
    }

    private fun validate(latitudeText: String, longitudeText: String): Result<Coordinate> {
        val latitude = latitudeText.toDoubleOrNull() ?: return failureNotFound()
        val longitude = longitudeText.toDoubleOrNull() ?: return failureNotFound()
        if (latitude !in -90.0..90.0) {
            return Result.failure(IllegalArgumentException("Latitude must be between -90 and 90."))
        }
        if (longitude !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Longitude must be between -180 and 180."))
        }
        return Result.success(Coordinate(latitude, longitude))
    }

    private fun failureNotFound(): Result<Coordinate> {
        return Result.failure(
            IllegalArgumentException("Could not find a valid coordinate. Paste latitude/longitude or a Google Maps link."),
        )
    }
}
