package com.example.myapplication.domain

enum class MockMode { FIXED, ROUTE }

enum class MockGpsEvent { APPLIED, STOPPED, ARRIVED }

data class MockGpsState(
    val rawInput: String = "",
    val parsedCoordinate: Coordinate? = null,
    val activeCoordinate: Coordinate? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val lastEvent: MockGpsEvent? = null,
    val isActive: Boolean = false,
    val startedAtMillis: Long? = null,
    val mode: MockMode = MockMode.FIXED,
    val routePoints: List<Coordinate> = emptyList(),
    val speedKmh: Float = 5f,
    val routeProgress: Float? = null,
)
