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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.GridConfig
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

@Composable
fun GhostDetectionScreen(
    onApplyDetected: (Set<Int>) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    var phase by remember { mutableStateOf(GhostScanPhase.READY) }
    var prepSeconds by remember { mutableIntStateOf(3) }
    var scanSeconds by remember { mutableIntStateOf(30) }
    var totalEvents by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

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

    val visualStates = remember(cellHits.toMap()) {
        cellHits.keys.associateWith { CellVisualState.BLOCKED }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCanvas)
            .onSizeChanged { canvasSize = it }
            .pointerInput(phase, canvasSize) {
                if (phase != GhostScanPhase.SCANNING) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press || event.type == PointerEventType.Move) {
                            val w = canvasSize.width.toFloat()
                            val h = canvasSize.height.toFloat()
                            event.changes.forEach { change ->
                                val idx = GridConfig.pointToCellIndex(
                                    change.position.x,
                                    change.position.y,
                                    w,
                                    h
                                )
                                if (idx != null && !GridConfig.isEmergencySafeIndex(idx)) {
                                    cellHits[idx] = (cellHits[idx] ?: 0) + 1
                                    totalEvents++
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
            hitCounts = cellHits,
            safeCornerLabel = strings.safeCornerBadge,
            livePreviewMode = false
        )

        // Top HUD card during READY / PREP / SCANNING
        if (phase != GhostScanPhase.FINISHED) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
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
                                text = strings.ghostHitsCounter(cellHits.size, totalEvents),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { phase = GhostScanPhase.FINISHED },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (cellHits.isNotEmpty()) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (cellHits.isNotEmpty()) GhostRed else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = strings.scanCompleteTitle,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }

                    Text(
                        text = if (cellHits.isNotEmpty()) {
                            strings.scanCompleteBody(cellHits.size)
                        } else {
                            strings.scanNoneFoundBody
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )

                    if (cellHits.isNotEmpty()) {
                        Button(
                            onClick = { onApplyDetected(cellHits.keys.toSet()) },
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
}
