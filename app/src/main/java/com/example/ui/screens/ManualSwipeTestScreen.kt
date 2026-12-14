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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.theme.GuardEmerald
import com.example.ui.theme.SlateSurface

@Composable
fun ManualSwipeTestScreen(
    onAddDeadZones: (Set<Int>) -> Unit,
    onOpenInEditor: (Set<Int>) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    val responsiveCells = remember { mutableStateMapOf<Int, Boolean>() }
    var deadCandidateCells by remember { mutableStateOf<Set<Int>?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dockAtTop by remember { mutableStateOf(true) }

    val visualStates = remember(responsiveCells.size, deadCandidateCells) {
        val map = mutableMapOf<Int, CellVisualState>()
        responsiveCells.keys.forEach { map[it] = CellVisualState.RESPONSIVE }
        deadCandidateCells?.forEach { map[it] = CellVisualState.DEAD_CANDIDATE }
        map
    }

    val testableTotal = GridConfig.TOTAL_CELLS -
        (GridConfig.EMERGENCY_CORNER_ROWS * GridConfig.EMERGENCY_CORNER_COLS)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCanvas)
            .onSizeChanged { canvasSize = it }
            .pointerInput(canvasSize, deadCandidateCells) {
                if (deadCandidateCells != null) return@pointerInput
                var lastPosMap = mutableMapOf<Long, Offset>()
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val w = canvasSize.width.toFloat()
                        val h = canvasSize.height.toFloat()
                        if (event.type == PointerEventType.Press || event.type == PointerEventType.Move) {
                            event.changes.forEach { change ->
                                val prev = lastPosMap[change.id.value] ?: change.position
                                val cells = GridConfig.cellsAlongSegment(
                                    prev.x,
                                    prev.y,
                                    change.position.x,
                                    change.position.y,
                                    w,
                                    h
                                )
                                cells.forEach { idx ->
                                    if (!GridConfig.isEmergencySafeIndex(idx)) {
                                        responsiveCells[idx] = true
                                    }
                                }
                                lastPosMap[change.id.value] = change.position
                                change.consume()
                            }
                        } else if (event.type == PointerEventType.Release) {
                            event.changes.forEach { lastPosMap.remove(it.id.value) }
                        }
                    }
                }
            }
    ) {
        GridOverlayCanvas(
            cellStates = visualStates,
            safeCornerLabel = strings.safeCornerBadge,
            livePreviewMode = false
        )

        // Docked control bar (can flip top <-> bottom so broken half doesn't block controls)
        if (deadCandidateCells == null) {
            Card(
                modifier = Modifier
                    .align(if (dockAtTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .windowInsetsPadding(if (dockAtTop) WindowInsets.statusBars else WindowInsets.navigationBars)
                    .padding(14.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.94f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            FilledTonalButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("swipe_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.backBtn
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = strings.swipeTestTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.swipeResponsiveCount(responsiveCells.size, testableTotal),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GuardEmerald
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { dockAtTop = !dockAtTop },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("swipe_flip_dock_button")
                        ) {
                            Icon(Icons.Filled.SwapVert, contentDescription = strings.flipControlsBtn)
                        }
                    }

                    Text(
                        text = strings.swipeTestInstruction,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { responsiveCells.clear() },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("swipe_reset_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.resetBtn)
                        }
                        Button(
                            onClick = {
                                val dead = (0 until GridConfig.TOTAL_CELLS).filter { idx ->
                                    !GridConfig.isEmergencySafeIndex(idx) && idx !in responsiveCells
                                }.toSet()
                                deadCandidateCells = dead
                            },
                            modifier = Modifier
                                .weight(1.6f)
                                .height(52.dp)
                                .testTag("swipe_finish_button")
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.finishSwipeTestBtn)
                        }
                    }
                }
            }
        } else {
            val dead = deadCandidateCells ?: emptySet()
            val overCap = dead.size > GridConfig.MAX_BLOCKED_CELLS
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SlateSurface)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = strings.deadZonesResultTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (overCap) {
                            strings.deadZonesOverCapBody(dead.size, GridConfig.MAX_BLOCKED_CELLS)
                        } else {
                            strings.deadZonesResultBody(dead.size)
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )

                    if (dead.isNotEmpty() && !overCap) {
                        Button(
                            onClick = { onAddDeadZones(dead) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GhostRed,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("apply_dead_zones_button")
                        ) {
                            Text(strings.addDeadZonesBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    } else if (overCap) {
                        Button(
                            onClick = { onOpenInEditor(dead) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("open_dead_in_editor_button")
                        ) {
                            Text(strings.openInEditorBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                deadCandidateCells = null
                                responsiveCells.clear()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(strings.resetBtn)
                        }
                        FilledTonalButton(
                            onClick = onBack,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text(strings.discardBtn)
                        }
                    }
                }
            }
        }
    }
}
