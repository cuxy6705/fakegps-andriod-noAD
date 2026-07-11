package com.example.myapplication.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import android.Manifest
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import com.example.myapplication.domain.Coordinate
import com.example.myapplication.domain.MockGpsState
import com.example.myapplication.domain.MockMode
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapCard(
    state: MockGpsState,
    onPick: (Coordinate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnPick by rememberUpdatedState(onPick)
    val tileSource: ITileSource = MapTileSources.LIGHT
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            MapView(context).apply {
                setTileSource(tileSource)
                setMultiTouchControls(true)
                isTilesScaledToDpi = true
                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                controller.setZoom(DEFAULT_ZOOM)
                controller.setCenter(initialCenter())
                overlays.add(
                    MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            currentOnPick(Coordinate(p.latitude, p.longitude))
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }),
                )
            }
        },
        update = { map ->
            if (map.tileProvider.tileSource != tileSource) {
                map.setTileSource(tileSource)
            }
            map.render(state)
        },
        onRelease = { map -> map.onDetach() },
    )
}

private fun MapView.render(state: MockGpsState) {
    overlays.removeAll { it is Marker || it is Polyline }

    when (state.mode) {
        MockMode.FIXED -> state.parsedCoordinate?.let {
            addPin(it, context.getString(R.string.marker_selected), PIN_SELECTED)
        }
        MockMode.ROUTE -> {
            val points = state.routePoints
            points.forEachIndexed { index, point ->
                val tint = when {
                    index == 0 -> PIN_START
                    index == points.lastIndex && points.size > 1 -> PIN_END
                    else -> PIN_MID
                }
                val label = when {
                    index == 0 -> context.getString(R.string.route_start_label)
                    index == points.lastIndex && points.size > 1 -> context.getString(R.string.route_end_label)
                    else -> context.getString(R.string.route_waypoint_label, index)
                }
                addPin(point, label, tint)
            }
            if (points.size >= 2) {
                overlays.add(
                    Polyline(this).apply {
                        setPoints(points.map { it.toGeoPoint() })
                        outlinePaint.color = PIN_START
                        outlinePaint.strokeWidth = 8f
                    },
                )
            }
        }
    }
    if (state.isActive) {
        state.activeCoordinate?.let {
            addPin(it, context.getString(R.string.marker_active), PIN_ACTIVE)
        }
    }

    val focus = when (state.mode) {
        MockMode.FIXED -> state.parsedCoordinate
        MockMode.ROUTE -> state.routePoints.lastOrNull()
    } ?: state.activeCoordinate
    if (focus != null && tag != focus) {
        tag = focus
        controller.animateTo(focus.toGeoPoint(), maxOf(zoomLevelDouble, FOCUS_ZOOM), null)
    }
    invalidate()
}

private fun MapView.addPin(coordinate: Coordinate, titleText: String, tint: Int) {
    val pin = Marker(this).apply {
        position = coordinate.toGeoPoint()
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        title = titleText
        icon = ContextCompat.getDrawable(context, org.osmdroid.library.R.drawable.marker_default)
            ?.mutate()
            ?.apply { setTint(tint) }
    }
    overlays.add(pin)
}

private fun Coordinate.toGeoPoint(): GeoPoint = GeoPoint(latitude, longitude)

// Center on the device's last known location on first load; fall back to
// Taipei when permission is missing or no fix is cached yet (e.g. first launch).
private fun MapView.initialCenter(): GeoPoint {
    val fallback = GeoPoint(25.0340, 121.5645)
    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    if (!granted) return fallback

    val manager = context.getSystemService(LocationManager::class.java) ?: return fallback
    val lastKnown = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .firstNotNullOfOrNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
    return lastKnown?.let { GeoPoint(it.latitude, it.longitude) } ?: fallback
}

private const val DEFAULT_ZOOM = 12.0
private const val FOCUS_ZOOM = 14.0
private const val PIN_SELECTED = 0xFF534AB7.toInt()
private const val PIN_START = 0xFF0F6E56.toInt()
private const val PIN_END = 0xFFA32D2D.toInt()
private const val PIN_MID = 0xFFBA7517.toInt()
private const val PIN_ACTIVE = 0xFF185FA5.toInt()
