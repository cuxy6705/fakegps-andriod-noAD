package com.example.myapplication.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.myapplication.domain.CoordinateParser
import com.example.myapplication.domain.MockGpsRepository
import com.example.myapplication.service.MockLocationService

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val state by MockGpsRepository.state.collectAsState()
    val activeText = state.activeCoordinate?.let { "${it.latitude}, ${it.longitude}" } ?: "Inactive"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Fake GPS No Ad", color = Color(0xFF102A2A), style = MaterialTheme.typography.headlineSmall)
        Text("Mock location app: select this app in Developer options.", color = Color(0xFF243B3B))
        Text("Active: $activeText", color = Color(0xFF243B3B))

        Button(
            onClick = { openDeveloperSettings(context) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Open Developer options")
        }

        OutlinedTextField(
            value = state.rawInput,
            onValueChange = MockGpsRepository::updateInput,
            label = { Text("Coordinate or Google Maps URL") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color(0xFF102A2A),
                unfocusedTextColor = Color(0xFF102A2A),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedLabelColor = Color(0xFF0F766E),
                unfocusedLabelColor = Color(0xFF4B6363),
                cursorColor = Color(0xFF0F766E),
                focusedBorderColor = Color(0xFF0F766E),
                unfocusedBorderColor = Color(0xFF90A4A4),
            ),
        )

        state.errorMessage?.let { Text(it, color = Color(0xFFB42318)) }
        state.successMessage?.let { Text(it, color = Color(0xFF087443)) }

        Button(
            onClick = {
                CoordinateParser.parse(state.rawInput)
                    .onSuccess {
                        ContextCompat.startForegroundService(
                            context,
                            MockLocationService.applyIntent(context, it),
                        )
                    }
                    .onFailure { MockGpsRepository.reportError(it.message ?: "Could not parse coordinate.") }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Apply")
        }

        Button(
            onClick = MockGpsRepository::clearInput,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Clear input")
        }

        Button(
            onClick = { context.startService(MockLocationService.stopIntent(context)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Stop")
        }
    }
}

private fun openDeveloperSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
