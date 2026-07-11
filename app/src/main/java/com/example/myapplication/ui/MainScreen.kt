package com.example.myapplication.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.myapplication.R
import com.example.myapplication.domain.Coordinate
import com.example.myapplication.domain.MockGpsEvent
import com.example.myapplication.domain.MockGpsRepository
import com.example.myapplication.domain.MockGpsState
import com.example.myapplication.domain.MockMode
import com.example.myapplication.domain.format
import com.example.myapplication.service.MockLocationService
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val state by MockGpsRepository.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showInputSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current
    val eventMessages = mapOf(
        MockGpsEvent.APPLIED to stringResource(R.string.msg_applied),
        MockGpsEvent.STOPPED to stringResource(R.string.msg_stopped),
        MockGpsEvent.ARRIVED to stringResource(R.string.msg_arrived),
    )
    LaunchedEffect(state.lastEvent) {
        val event = state.lastEvent ?: return@LaunchedEffect
        val mode = state.mode
        MockGpsRepository.consumeEvent()
        if (event == MockGpsEvent.APPLIED || event == MockGpsEvent.ARRIVED) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (event == MockGpsEvent.APPLIED && mode == MockMode.FIXED) {
            MockGpsRepository.clearInput()
        }
        eventMessages[event]?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            MapCard(
                state = state,
                onPick = MockGpsRepository::selectOnMap,
                modifier = Modifier.fillMaxSize(),
            )

            TopOverlay(
                state = state,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                onOpenDevSettings = { openDeveloperSettings(context) },
            )

            ControlPanel(
                state = state,
                context = context,
                onOpenInput = { showInputSheet = true },
                onOpenSpeed = { showSpeedSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            )
        }
    }

    if (showInputSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInputSheet = false },
            sheetState = sheetState,
        ) {
            InputSheetContent(
                state = state,
                onApply = { coordinate ->
                    applyFixed(context, coordinate)
                    showInputSheet = false
                },
            )
        }
    }

    if (showSpeedSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                SpeedSelector(state.speedKmh, MockGpsRepository::setSpeed)
            }
        }
    }
}

@Composable
private fun TopOverlay(
    state: MockGpsState,
    modifier: Modifier,
    onOpenDevSettings: () -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusPill(state, modifier = Modifier.weight(1f))
        FloatingIconButton(onClick = onOpenDevSettings) {
            Text("⚙", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun StatusPill(state: MockGpsState, modifier: Modifier = Modifier) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.isActive) {
        while (state.isActive) {
            nowMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val clipboard = LocalClipboardManager.current

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusDot(state.isActive)
                Text(
                    text = if (state.isActive) {
                        val startedAt = state.startedAtMillis ?: nowMillis
                        val elapsedSeconds = ((nowMillis - startedAt) / 1000).coerceAtLeast(0)
                        stringResource(R.string.status_active, formatElapsed(elapsedSeconds))
                    } else {
                        stringResource(R.string.status_inactive)
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            val infoMessage = state.infoMessage
            val activeCoordinate = state.activeCoordinate
            when {
                infoMessage != null -> Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Text(
                        text = infoMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.isActive && activeCoordinate != null -> Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activeCoordinate.format(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { clipboard.setText(AnnotatedString(activeCoordinate.format())) },
                        contentPadding = ButtonDefaults.TextButtonContentPadding,
                    ) {
                        Text(stringResource(R.string.action_copy))
                    }
                }
            }
            state.routeProgress?.let { progress ->
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ControlPanel(
    state: MockGpsState,
    context: Context,
    onOpenInput: () -> Unit,
    onOpenSpeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeSelector(state.mode, MockGpsRepository::setMode)
            when (state.mode) {
                MockMode.FIXED -> {
                    PillButton(
                        label = state.parsedCoordinate?.format()
                            ?: state.rawInput.ifBlank { stringResource(R.string.input_pill_hint) },
                        leading = "🔍",
                        onClick = onOpenInput,
                    )
                    ApplyStopRow(
                        applyLabel = stringResource(R.string.action_apply),
                        applyEnabled = state.parsedCoordinate != null,
                        onApply = { state.parsedCoordinate?.let { applyFixed(context, it) } },
                        stopEnabled = state.isActive,
                        context = context,
                    )
                }
                MockMode.ROUTE -> {
                    val points = state.routePoints
                    RoutePill(
                        label = stringResource(R.string.route_points_count, points.size),
                        value = points.lastOrNull()?.let {
                            stringResource(R.string.route_last_point, it.format())
                        } ?: stringResource(R.string.route_hint),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PillButton(
                            label = stringResource(R.string.speed_label, state.speedKmh.roundToInt()),
                            leading = "🚀",
                            onClick = onOpenSpeed,
                            modifier = Modifier.weight(1f),
                        )
                        if (points.isNotEmpty()) {
                            TextButton(onClick = MockGpsRepository::removeLastRoutePoint) {
                                Text(stringResource(R.string.action_undo))
                            }
                            TextButton(onClick = MockGpsRepository::clearRoute) {
                                Text(stringResource(R.string.action_clear_route))
                            }
                        }
                    }
                    ApplyStopRow(
                        applyLabel = stringResource(R.string.action_start_route),
                        applyEnabled = points.size >= 2,
                        onApply = {
                            if (points.size >= 2) {
                                ContextCompat.startForegroundService(
                                    context,
                                    MockLocationService.routeIntent(
                                        context,
                                        points,
                                        state.speedKmh.toDouble() / 3.6,
                                    ),
                                )
                            }
                        },
                        stopEnabled = state.isActive,
                        context = context,
                    )
                }
            }
        }
    }
}

@Composable
private fun InputSheetContent(
    state: MockGpsState,
    onApply: (Coordinate) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = state.rawInput,
            onValueChange = MockGpsRepository::updateInput,
            label = { Text(stringResource(R.string.label_input)) },
            modifier = Modifier.fillMaxWidth(),
            isError = state.errorMessage != null,
            supportingText = {
                val error = state.errorMessage
                val parsed = state.parsedCoordinate
                when {
                    error != null -> Text(error)
                    parsed != null -> Text(stringResource(R.string.parsed_preview, parsed.format()))
                }
            },
            trailingIcon = {
                if (state.rawInput.isNotEmpty()) {
                    IconButton(onClick = MockGpsRepository::clearInput) { Text("✕") }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                keyboard?.hide()
                state.parsedCoordinate?.let(onApply)
            }),
        )
        Button(
            onClick = { state.parsedCoordinate?.let(onApply) },
            enabled = state.parsedCoordinate != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.action_apply))
        }
    }
}

@Composable
private fun ModeSelector(mode: MockMode, onSelect: (MockMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        MockMode.entries.forEachIndexed { index, entry ->
            SegmentedButton(
                selected = mode == entry,
                onClick = { onSelect(entry) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = MockMode.entries.size),
            ) {
                Text(
                    stringResource(
                        if (entry == MockMode.FIXED) R.string.mode_fixed else R.string.mode_route,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SpeedSelector(speedKmh: Float, onSpeed: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.speed_label, speedKmh.roundToInt()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Slider(
            value = speedKmh,
            onValueChange = onSpeed,
            valueRange = 1f..120f,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeedPreset(R.string.preset_walk, 5f, speedKmh, onSpeed)
            SpeedPreset(R.string.preset_bike, 15f, speedKmh, onSpeed)
            SpeedPreset(R.string.preset_car, 60f, speedKmh, onSpeed)
        }
    }
}

@Composable
private fun SpeedPreset(labelRes: Int, value: Float, current: Float, onSpeed: (Float) -> Unit) {
    FilterChip(
        selected = abs(current - value) < 0.5f,
        onClick = { onSpeed(value) },
        label = { Text(stringResource(labelRes)) },
    )
}

@Composable
private fun ApplyStopRow(
    applyLabel: String,
    applyEnabled: Boolean,
    onApply: () -> Unit,
    stopEnabled: Boolean,
    context: Context,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Button(
            onClick = onApply,
            enabled = applyEnabled,
            modifier = Modifier.weight(1f),
        ) {
            Text(applyLabel)
        }
        OutlinedButton(
            onClick = { context.startService(MockLocationService.stopIntent(context)) },
            enabled = stopEnabled,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Text(stringResource(R.string.action_stop))
        }
    }
}

@Composable
private fun PillButton(
    label: String,
    leading: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(leading)
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RoutePill(label: String, value: String?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value ?: stringResource(R.string.route_not_set),
                style = MaterialTheme.typography.bodySmall,
                color = if (value != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun FloatingIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun StatusDot(active: Boolean) {
    val alpha = if (active) {
        rememberInfiniteTransition(label = "pulse").animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "pulseAlpha",
        ).value
    } else {
        1f
    }
    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .size(10.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(color, CircleShape),
    )
}

private fun applyFixed(context: Context, coordinate: Coordinate) {
    ContextCompat.startForegroundService(
        context,
        MockLocationService.applyIntent(context, coordinate),
    )
}

private fun formatElapsed(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun openDeveloperSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
