package com.example.myapplication.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.domain.Coordinate
import com.example.myapplication.domain.GeoMath
import com.example.myapplication.domain.MockGpsRepository
import com.example.myapplication.domain.format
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
                val coordinate = intent.coordinate(EXTRA_LATITUDE, EXTRA_LONGITUDE)
                if (coordinate == null) failToStart() else applyFixed(coordinate)
            }
            ACTION_ROUTE -> {
                val points = intent.coordinateList(EXTRA_ROUTE_POINTS)
                val speed = intent.getDoubleExtra(EXTRA_SPEED_MPS, Double.NaN)
                if (points.size < 2 || speed.isNaN() || speed <= 0.0) {
                    failToStart()
                } else {
                    applyRoute(points, speed)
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

    private fun Intent.coordinate(latitudeKey: String, longitudeKey: String): Coordinate? {
        val latitude = getDoubleExtra(latitudeKey, Double.NaN)
        val longitude = getDoubleExtra(longitudeKey, Double.NaN)
        return if (latitude.isNaN() || longitude.isNaN()) null else Coordinate(latitude, longitude)
    }

    private fun Intent.coordinateList(key: String): List<Coordinate> {
        val flat = getDoubleArrayExtra(key) ?: return emptyList()
        return flat.toList().chunked(2).mapNotNull { pair ->
            if (pair.size == 2) Coordinate(pair[0], pair[1]) else null
        }
    }

    private fun failToStart() {
        MockGpsRepository.reportError(getString(R.string.error_mock_update_failed))
        stopSelf()
    }

    private fun applyFixed(coordinate: Coordinate) {
        beginForeground(coordinate)
        emitJob?.cancel()
        emitJob = scope.launch {
            var announce = true
            while (true) {
                if (!emit(coordinate, 0f, null, announce)) return@launch
                announce = false
                delay(EMIT_INTERVAL_MS)
            }
        }
    }

    private fun applyRoute(points: List<Coordinate>, speedMetersPerSecond: Double) {
        beginForeground(points.first())
        emitJob?.cancel()
        emitJob = scope.launch {
            val totalMeters = GeoMath.pathLength(points)
            val startedAt = SystemClock.elapsedRealtime()
            var announce = true
            while (true) {
                val traveledMeters = speedMetersPerSecond * (SystemClock.elapsedRealtime() - startedAt) / 1000.0
                val sample = GeoMath.sampleAlongPath(points, traveledMeters)
                val arrived = traveledMeters >= totalMeters || sample.arrived
                val speed = if (arrived) 0f else speedMetersPerSecond.toFloat()
                if (!emit(sample.coordinate, speed, sample.bearing, announce)) return@launch
                announce = false
                val fraction = if (totalMeters <= 0.0) 1f else (traveledMeters / totalMeters).coerceAtMost(1.0).toFloat()
                MockGpsRepository.updateRouteProgress(fraction)
                updateNotification(sample.coordinate)
                if (arrived) break
                delay(EMIT_INTERVAL_MS)
            }
            MockGpsRepository.markArrived()
            val destination = points.last()
            val finalBearing = GeoMath.sampleAlongPath(points, totalMeters).bearing
            while (true) {
                delay(EMIT_INTERVAL_MS)
                if (!emit(destination, 0f, finalBearing, false)) return@launch
            }
        }
    }

    private fun emit(coordinate: Coordinate, speed: Float, bearing: Float?, announce: Boolean): Boolean {
        val result = client.apply(coordinate, speed, bearing)
        return if (result.isSuccess) {
            MockGpsRepository.markActive(coordinate, announce)
            true
        } else {
            MockGpsRepository.reportError(
                result.exceptionOrNull()?.message ?: getString(R.string.error_mock_update_failed),
            )
            stopSelf()
            false
        }
    }

    private fun stopMocking() {
        emitJob?.cancel()
        client.stop()
        MockGpsRepository.markInactive()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun beginForeground(coordinate: Coordinate) {
        val notification = notification(coordinate)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(coordinate: Coordinate) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(coordinate))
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
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            stopIntent(this),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_location)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(coordinate.format())
            .setContentIntent(openIntent)
            .addAction(0, getString(R.string.notification_stop), stopIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "mock_gps_session"
        private const val NOTIFICATION_ID = 1001
        private const val EMIT_INTERVAL_MS = 1_000L
        private const val ACTION_APPLY = "com.example.myapplication.APPLY"
        private const val ACTION_ROUTE = "com.example.myapplication.ROUTE"
        private const val ACTION_STOP = "com.example.myapplication.STOP"
        private const val EXTRA_LATITUDE = "latitude"
        private const val EXTRA_LONGITUDE = "longitude"
        private const val EXTRA_ROUTE_POINTS = "route_points"
        private const val EXTRA_SPEED_MPS = "speed_mps"

        fun applyIntent(context: Context, coordinate: Coordinate): Intent {
            return Intent(context, MockLocationService::class.java).apply {
                action = ACTION_APPLY
                putExtra(EXTRA_LATITUDE, coordinate.latitude)
                putExtra(EXTRA_LONGITUDE, coordinate.longitude)
            }
        }

        fun routeIntent(
            context: Context,
            points: List<Coordinate>,
            speedMetersPerSecond: Double,
        ): Intent {
            val flat = DoubleArray(points.size * 2)
            points.forEachIndexed { index, point ->
                flat[index * 2] = point.latitude
                flat[index * 2 + 1] = point.longitude
            }
            return Intent(context, MockLocationService::class.java).apply {
                action = ACTION_ROUTE
                putExtra(EXTRA_ROUTE_POINTS, flat)
                putExtra(EXTRA_SPEED_MPS, speedMetersPerSecond)
            }
        }

        fun stopIntent(context: Context): Intent {
            return Intent(context, MockLocationService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }
}
