package com.example.myapplication.domain

data class MockGpsState(
    val rawInput: String = "",
    val parsedCoordinate: Coordinate? = null,
    val activeCoordinate: Coordinate? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isActive: Boolean = false,
)
