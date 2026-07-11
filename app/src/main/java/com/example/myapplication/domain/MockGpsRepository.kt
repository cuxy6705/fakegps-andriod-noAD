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
                errorMessage = if (rawInput.isBlank()) null else parsed.exceptionOrNull()?.message,
                infoMessage = null,
            )
        }
    }

    fun clearInput() {
        mutableState.update {
            it.copy(
                rawInput = "",
                parsedCoordinate = null,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun setMode(mode: MockMode) {
        mutableState.update { it.copy(mode = mode) }
    }

    fun setSpeed(speedKmh: Float) {
        mutableState.update { it.copy(speedKmh = speedKmh) }
    }

    fun selectOnMap(coordinate: Coordinate) {
        mutableState.update { state ->
            if (state.mode == MockMode.FIXED) {
                state.copy(
                    rawInput = coordinate.format(),
                    parsedCoordinate = coordinate,
                    errorMessage = null,
                    infoMessage = null,
                )
            } else {
                state.copy(routePoints = state.routePoints + coordinate)
            }
        }
    }

    fun removeLastRoutePoint() {
        mutableState.update {
            it.copy(routePoints = it.routePoints.dropLast(1))
        }
    }

    fun clearRoute() {
        mutableState.update { it.copy(routePoints = emptyList()) }
    }

    fun markActive(coordinate: Coordinate, announce: Boolean = false) {
        mutableState.update {
            it.copy(
                activeCoordinate = coordinate,
                errorMessage = null,
                infoMessage = null,
                isActive = true,
                startedAtMillis = if (announce) System.currentTimeMillis() else it.startedAtMillis ?: System.currentTimeMillis(),
                lastEvent = if (announce) MockGpsEvent.APPLIED else it.lastEvent,
            )
        }
    }

    fun markInactive() {
        mutableState.update {
            it.copy(
                activeCoordinate = null,
                errorMessage = null,
                isActive = false,
                startedAtMillis = null,
                routeProgress = null,
                lastEvent = MockGpsEvent.STOPPED,
            )
        }
    }

    fun markArrived() {
        mutableState.update { it.copy(routeProgress = 1f, lastEvent = MockGpsEvent.ARRIVED) }
    }

    fun updateRouteProgress(progress: Float) {
        mutableState.update { it.copy(routeProgress = progress) }
    }

    fun reportProgress(message: String) {
        mutableState.update { it.copy(infoMessage = message, errorMessage = null) }
    }

    fun reportError(message: String) {
        mutableState.update { it.copy(errorMessage = message, infoMessage = null) }
    }

    fun consumeEvent() {
        mutableState.update { it.copy(lastEvent = null) }
    }
}
