package com.example.myapplication.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

object MockGpsRepository {
    private val mutableState = MutableStateFlow(MockGpsState())
    val state: StateFlow<MockGpsState> = mutableState

    fun updateInput(rawInput: String) {
        val parsed = CoordinateParser.parse(rawInput)
        mutableState.update {
            it.copy(
                rawInput = rawInput,
                parsedCoordinate = parsed.getOrNull(),
                errorMessage = parsed.exceptionOrNull()?.message,
                successMessage = null,
            )
        }
    }

    fun clearInput() {
        mutableState.update {
            it.copy(
                rawInput = "",
                parsedCoordinate = null,
                errorMessage = null,
                successMessage = null,
            )
        }
    }

    fun markActive(coordinate: Coordinate) {
        mutableState.update {
            it.copy(
                parsedCoordinate = coordinate,
                activeCoordinate = coordinate,
                errorMessage = null,
                successMessage = "Applied ${coordinate.latitude}, ${coordinate.longitude}",
                isActive = true,
            )
        }
    }

    fun markInactive() {
        mutableState.update {
            it.copy(
                activeCoordinate = null,
                errorMessage = null,
                successMessage = "Stopped mock location.",
                isActive = false,
            )
        }
    }

    fun reportError(message: String) {
        mutableState.update { it.copy(errorMessage = message, successMessage = null) }
    }
}
