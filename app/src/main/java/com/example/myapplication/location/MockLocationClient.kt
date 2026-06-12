package com.example.myapplication.location

import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import com.example.myapplication.domain.Coordinate

class MockLocationClient(context: Context) {
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val providerName = LocationManager.GPS_PROVIDER

    @Suppress("DEPRECATION")
    fun apply(coordinate: Coordinate): Result<Unit> = runCatching {
        ensureProvider()
        val location = Location(providerName).apply {
            latitude = coordinate.latitude
            longitude = coordinate.longitude
            accuracy = 5f
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }
        locationManager.setTestProviderLocation(providerName, location)
    }.mapError()

    @Suppress("DEPRECATION")
    fun stop(): Result<Unit> = runCatching {
        try {
            locationManager.setTestProviderEnabled(providerName, false)
        } catch (_: IllegalArgumentException) {
        }
        try {
            locationManager.removeTestProvider(providerName)
        } catch (_: IllegalArgumentException) {
        }
    }.mapError()

    @Suppress("DEPRECATION")
    private fun ensureProvider() {
        try {
            locationManager.addTestProvider(
                providerName,
                false,
                false,
                false,
                false,
                true,
                true,
                true,
                Criteria.POWER_LOW,
                Criteria.ACCURACY_FINE,
            )
        } catch (_: IllegalArgumentException) {
        }
        locationManager.setTestProviderEnabled(providerName, true)
    }

    private fun Result<Unit>.mapError(): Result<Unit> {
        return recoverCatching { error ->
            val message = when (error) {
                is SecurityException -> "Select this app as the mock location app in Developer options."
                is IllegalArgumentException -> "Mock location provider is not available on this device."
                else -> error.message ?: "Could not update mock location."
            }
            throw IllegalStateException(message, error)
        }
    }
}
