package com.example.myapplication.domain

import java.util.Locale

data class Coordinate(
    val latitude: Double,
    val longitude: Double,
)

fun Coordinate.format(): String = String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
