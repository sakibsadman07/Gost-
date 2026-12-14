package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.model.SafeZoneCorner
import com.example.ui.components.CellVisualState
import com.example.ui.components.GridOverlayCanvas
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepCanvas
import com.example.ui.theme.GhostRed
import com.example.ui.theme.SlateSurface
import kotlinx.coroutines.delay

private enum class GhostScanPhase {
    READY,
    PREP,
    SCANNING,
    FINISHED
}

private val WarningOrange = Color(0xFFFF9100)

@Composable
fun GhostDetectionScreen(
    safeZone: SafeZoneConfig,
    onApplyDetected: (Set<Int>) -> Unit,
    onMoveSafeZone: (SafeZoneCorner) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    var phase by remember { mutableStateOf(GhostScanPhase.READY) }
    var prepSeconds by remember { mutableIntStateOf(3) }
    var scanSeconds by remember { mutableIntStateOf(30) }
    var totalEvents by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var stopButtonBounds by remember { mutableStateOf(Rect.Zero) }
    var showMoveCornerDialog by remember { mutableStateOf(false) }

    val cellHits = remember { mutableStateMapOf<Int, Int>() }

    LaunchedEffect(phase) {
        when (phase) {
            GhostScanPhase.PREP -> {
                cellHits.clear()
                totalEvents = 0
                for (sec in 3 downTo 1) {
                    prepSeconds = sec
                    delay(1000L)
                }
                scanSeconds = 30
                phase = GhostScanPhase.SCANNING
            }

            GhostScanPhase.SCANNING -> {
                for (sec in 30 downTo 1) {
                    scanSeconds = sec
                    delay(1000L)
                }
                phase = GhostScanPhase.FINISHED
            }

            else -> Unit
        }
    }

    // Separate ghost hits inside SAFE zone (orange warning) vs outside SAFE zone (red blockable)
    val safeZoneWarningHits = cellHits.keys.filter { GridConfig.isEmergencySafeIndex(it, safeZone) }
    val blockableHits = cellHits.keys.filter { !GridConfig.isEmergencySafeIndex(it, safeZone) }

    val visualStates = remember(cellHits.toMap(), safeZone) {
        cellHits.keys.associateWith { idx ->
            if (GridConfig.isEmergencySafeIndex(idx, safeZone)) {
                CellVisualState.SAFE_ZONE_GHOST_WARNING
            } else {
                CellVisualState.BLOCKED
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCanvas)
            .onSizeChanged { canvasSize = it }
            .pointerInput(phase, canvasSize, stopButtonBounds) {
                if (phase != GhostScanPhase.SCANNING) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press || event.type == PointerEventType.Move) {
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            event.changes.forEach { change ->
                                val isStopButtonTap = stopButtonBounds.contains(change.position)
                                if (!isStopButtonTap) {
                                    val idx = GridConfig.pointToCellIndex(
                                        change.position.x,
                                        change.position.y,
                                        w,
                                        h
                                    )
                                    // Record ALL cells including SAFE zone cells so orange warnings show up
                                    if (idx != null) {
                                        cellHits[idx] = (cellHits[idx] ?: 0) + 1
                                        totalEvents++
                                    }
                                }
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        GridOverlayCanvas(
            cellStates = visualStates,
            safeZone = safeZone,
            hitCounts = cellHits,
            safeCornerLabel = strings.safeCornerBadge,
            livePreviewMode = false
        )

        // Top HUD card during READY / PREP / SCANNING
        if (phase != GhostScanPhase.FINISHED) {
            // Place HUD at bottom if SAFE zone is at top so SAFE zone stays unobstructed during scan
            val hudAtBottom = safeZone.corner == SafeZoneCorner.TOP_LEFT ||
                safeZone.corner == SafeZoneCorner.TOP_RIGHT

            Card(
                modifier = Modifier
                    .align(if (hudAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                    .windowInsetsPadding(if (hudAtBottom) WindowInsets.navigationBars else WindowInsets.statusBars)
                    .padding(16.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = SlateSurface.copy(alpha = 0.94f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (phase == GhostScanPhase.READY) {
                            FilledTonalButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ghost_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backBtn
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Text(
                            text = strings.ghostScanTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    when (phase) {
                        GhostScanPhase.READY -> {
                            Text(
                                text = strings.detectGhostSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { phase = GhostScanPhase.PREP },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .testTag("start_ghost_scan_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.startScanBtn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(
                                onClick = { showMoveCornerDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ready_move_safe_zone_button")
                            ) {
                                Icon(Icons.Filled.OpenWith, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${strings.moveSafeZoneBtn} (${strings.cornerLabel(safeZone.corner)})"
                                )
                            }
                        }

                        GhostScanPhase.PREP -> {
                            Text(
                                text = strings.ghostPrepHint(prepSeconds),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            LinearProgressIndicator(
                                progress = { (4 - prepSeconds) / 3f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        GhostScanPhase.SCANNING -> {
                            Text(
                                text = strings.ghostScanningHint(scanSeconds),
                                style = MaterialTheme.typography.titleMedium,
                                color = GhostRed
                            )
                            LinearProgressIndicator(
                                progress = { (30 - scanSeconds) / 30f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = GhostRed
                            )
                            Text(
                                text = strings.ghostHitsCounter(
                                    blockableHits.size,
                                    safeZoneWarningHits.size,
                                    totalEvents
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (safeZoneWarningHits.isNotEmpty()) {
                                    WarningOrange
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            OutlinedButton(
                                onClick = { phase = GhostScanPhase.FINISHED },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .onGloballyPositioned { stopButtonBounds = it.boundsInRoot() }
                                    .testTag("stop_ghost_scan_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.stopScanBtn)
                            }
                        }

                        GhostScanPhase.FINISHED -> Unit
                    }
                }
            }
        }

        // Result modal card when scan finishes
        if (phase == GhostScanPhase.FINISHED) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (cellHits.isNotEmpty()) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = when {
                                safeZoneWarningHits.isNotEmpty() -> WarningOrange
                                blockableHits.isNotEmpty() -> GhostRed
                                else -> MaterialTheme.colorScheme.secondary
                            },
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.scanCompleteTitle,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }

                    Text(
                        text = if (cellHits.isEmpty()) {
                            strings.scanNoneFoundBody
                        } else {
                            strings.scanCompleteBody(blockableHits.size)
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )

                    if (safeZoneWarningHits.isNotEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = WarningOrange.copy(alpha = 0.16f)
                            )
                        ) {
                            Text(
                                text = strings.scanSafeZoneWarningBody(safeZoneWarningHits.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFFFD180),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Prominent "Move SAFE zone" button so user can relocate away from ghost touches and re-test
                    FilledTonalButton(
                        onClick = { showMoveCornerDialog = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (safeZoneWarningHits.isNotEmpty()) {
                                WarningOrange
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            contentColor = if (safeZoneWarningHits.isNotEmpty()) {
                                Color(0xFF261200)
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("move_safe_zone_button")
                    ) {
                        Icon(Icons.Filled.OpenWith, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.moveSafeZoneBtn,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (blockableHits.isNotEmpty()) {
                        Button(
                            onClick = { onApplyDetected(blockableHits.toSet()) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GhostRed,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("apply_ghost_cells_button")
                        ) {
                            Text(
                                text = strings.applyToGridBtn,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { phase = GhostScanPhase.PREP },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("rescan_ghost_button")
                        ) {
                            Text(strings.resetBtn)
                        }
                        FilledTonalButton(
                            onClick = onBack,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("discard_ghost_button")
                        ) {
                            Text(strings.discardBtn)
                        }
                    }
                }
            }
        }
    }

    if (showMoveCornerDialog) {
        val cleanestCorner = remember(cellHits.keys.toSet(), safeZone) {
            GridConfig.findCleanestCorner(cellHits.keys, safeZone.size, safeZone.corner)
        }
        AlertDialog(
            onDismissRequest = { showMoveCornerDialog = false },
            title = { Text(strings.chooseSafeCornerTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.chooseSafeCornerHint(strings.cornerLabel(cleanestCorner)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    SafeZoneCorner.entries.forEach { corner ->
                        val isCurrent = corner == safeZone.corner
                        val isRecommended = corner == cleanestCorner
                        val cornerHits = cellHits.keys.count {
                            GridConfig.isEmergencySafeIndex(
                                it,
                                safeZone.copy(corner = corner)
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                showMoveCornerDialog = false
                                onMoveSafeZone(corner)
                                cellHits.clear()
                                totalEvents = 0
                                phase = GhostScanPhase.READY
                            },
                            enabled = !isCurrent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pick_corner_${corner.name.lowercase()}")
                        ) {
                            val badge = buildString {
                                append(strings.cornerLabel(corner))
                                if (cornerHits > 0) append(" ($cornerHits)")
                                else if (isRecommended) append(" ★")
                            }
                            Text(badge)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveCornerDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}
