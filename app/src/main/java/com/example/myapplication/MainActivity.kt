package com.example.myapplication

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.domain.AddressGeocoder
import com.example.myapplication.domain.Coordinate
import com.example.myapplication.domain.CoordinateParser
import com.example.myapplication.domain.MapUrlResolver
import com.example.myapplication.domain.MockGpsRepository
import com.example.myapplication.domain.SharedLocationText
import com.example.myapplication.service.MockLocationService
import com.example.myapplication.ui.MainScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        // The setup screen reflects permission state after the system dialog closes.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestRuntimePermissions()
        setContent {
            MyApplicationTheme {
                MainScreen()
            }
        }
        handleSharedIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedIntent(intent)
    }

    private fun requestRuntimePermissions() {
        val permissions = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun handleSharedIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("text/") != true) return

        val sharedText = SharedLocationText.from(
            title = intent.getCharSequenceExtra(Intent.EXTRA_TITLE),
            text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT),
        )
        if (sharedText.isBlank()) return

        MockGpsRepository.updateInput(sharedText)
        applySharedText(sharedText)
    }

    private fun applySharedText(sharedText: String) {
        CoordinateParser.parse(sharedText)
            .onSuccess { applyCoordinate(it) }
            .onFailure { resolveThenApply(sharedText) }
    }

    private fun resolveThenApply(sharedText: String) {
        val url = SharedLocationText.firstUrl(sharedText)
        if (url == null) {
            geocodeThenApply(sharedText)
            return
        }

        MockGpsRepository.reportError("Resolving shared Google Maps link...")
        lifecycleScope.launch {
            val resolvedUrl = withContext(Dispatchers.IO) {
                MapUrlResolver.resolve(url).getOrNull()
            }
            if (resolvedUrl == null) {
                geocodeThenApply(sharedText)
                return@launch
            }

            val combinedText = "$sharedText\n$resolvedUrl"
            MockGpsRepository.updateInput(combinedText)
            CoordinateParser.parse(combinedText)
                .onSuccess { applyCoordinate(it) }
                .onFailure { geocodeThenApply(sharedText) }
        }
    }

    private fun geocodeThenApply(sharedText: String) {
        val query = SharedLocationText.firstAddressQuery(sharedText)
        if (query == null) {
            MockGpsRepository.reportError("The shared text did not include coordinates or an address.")
            return
        }

        MockGpsRepository.reportError("Looking up shared address...")
        lifecycleScope.launch {
            val coordinate = withContext(Dispatchers.IO) {
                AddressGeocoder.geocode(this@MainActivity, query).getOrNull()
            }
            if (coordinate == null) {
                MockGpsRepository.reportError("Could not find coordinates for: $query")
                return@launch
            }

            MockGpsRepository.updateInput("$sharedText\n${coordinate.latitude}, ${coordinate.longitude}")
            applyCoordinate(coordinate)
        }
    }

    private fun applyCoordinate(coordinate: Coordinate) {
        ContextCompat.startForegroundService(
            this,
            MockLocationService.applyIntent(this, coordinate),
        )
    }
}
