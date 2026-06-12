package com.example.myapplication.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.myapplication.R
import com.example.myapplication.domain.Coordinate
import com.example.myapplication.domain.MockGpsRepository
import com.example.myapplication.location.MockLocationClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MockLocationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var client: MockLocationClient
    private var emitJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        client = MockLocationClient(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_APPLY -> {
                val latitude = intent.getDoubleExtra(EXTRA_LATITUDE, Double.NaN)
                val longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, Double.NaN)
                if (latitude.isNaN() || longitude.isNaN()) {
                    MockGpsRepository.reportError("Could not update mock location.")
                    stopSelf()
                } else {
                    apply(Coordinate(latitude, longitude))
                }
            }
            ACTION_STOP -> stopMocking()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        emitJob?.cancel()
        scope.cancel()
        client.stop()
        super.onDestroy()
    }

    private fun apply(coordinate: Coordinate) {
        val notification = notification(coordinate)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        emitJob?.cancel()
        emitJob = scope.launch {
            while (true) {
                val result = client.apply(coordinate)
                if (result.isSuccess) {
                    MockGpsRepository.markActive(coordinate)
                } else {
                    MockGpsRepository.reportError(
                        result.exceptionOrNull()?.message ?: "Could not update mock location.",
                    )
                    stopSelf()
                    return@launch
                }
                delay(1_000)
            }
        }
    }

    private fun stopMocking() {
        emitJob?.cancel()
        client.stop()
        MockGpsRepository.markInactive()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(coordinate: Coordinate): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText("${coordinate.latitude}, ${coordinate.longitude}")
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "mock_gps_session"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_APPLY = "com.example.myapplication.APPLY"
        private const val ACTION_STOP = "com.example.myapplication.STOP"
        private const val EXTRA_LATITUDE = "latitude"
        private const val EXTRA_LONGITUDE = "longitude"

        fun applyIntent(context: Context, coordinate: Coordinate): Intent {
            return Intent(context, MockLocationService::class.java).apply {
                action = ACTION_APPLY
                putExtra(EXTRA_LATITUDE, coordinate.latitude)
                putExtra(EXTRA_LONGITUDE, coordinate.longitude)
            }
        }

        fun stopIntent(context: Context): Intent {
            return Intent(context, MockLocationService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }
}
