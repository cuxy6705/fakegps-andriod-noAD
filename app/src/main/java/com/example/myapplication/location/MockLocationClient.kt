package com.example.myapplication.location

import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.SystemClock
import com.example.myapplication.R
import com.example.myapplication.domain.Coordinate

class MockLocationClient(context: Context) {
    private val appContext = context.applicationContext
    private val locationManager = context.getSystemService(LocationManager::class.java)

    private val providerNames: List<String> = buildList {
        add(LocationManager.GPS_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(LocationManager.FUSED_PROVIDER)
        }
    }

    fun apply(
        coordinate: Coordinate,
        speedMetersPerSecond: Float = 0f,
        bearingDegrees: Float? = null,
    ): Result<Unit> = runCatching {
        val timeMillis = System.currentTimeMillis()
        val elapsedNanos = SystemClock.elapsedRealtimeNanos()
        providerNames.forEach { providerName ->
            ensureProvider(providerName)
            val location = Location(providerName).apply {
                latitude = coordinate.latitude
                longitude = coordinate.longitude
                accuracy = 5f
                speed = speedMetersPerSecond
                bearingDegrees?.let { bearing = it }
                time = timeMillis
                elapsedRealtimeNanos = elapsedNanos
            }
            locationManager.setTestProviderLocation(providerName, location)
        }
    }.mapError()

    fun stop(): Result<Unit> = runCatching {
        providerNames.forEach { providerName ->
            try {
                locationManager.setTestProviderEnabled(providerName, false)
            } catch (_: IllegalArgumentException) {
            }
            try {
                locationManager.removeTestProvider(providerName)
            } catch (_: IllegalArgumentException) {
            }
        }
    }.mapError()

    private fun ensureProvider(providerName: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                locationManager.addTestProvider(
                    providerName,
                    ProviderProperties.Builder()
                        .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                        .setAccuracy(ProviderProperties.ACCURACY_FINE)
                        .build(),
                )
            } else {
                @Suppress("DEPRECATION")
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
            }
        } catch (_: IllegalArgumentException) {
        }
        locationManager.setTestProviderEnabled(providerName, true)
    }

    private fun Result<Unit>.mapError(): Result<Unit> {
        return recoverCatching { error ->
            val message = when (error) {
                is SecurityException -> appContext.getString(R.string.error_select_mock_app)
                is IllegalArgumentException -> appContext.getString(R.string.error_provider_unavailable)
                else -> error.message ?: appContext.getString(R.string.error_mock_update_failed)
            }
            throw IllegalStateException(message, error)
        }
    }
}
