package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.model.SafeZoneCorner
import com.example.model.SafeZoneTouchFilter
import com.example.model.filterSafeZoneTouches
import com.example.ui.components.CellVisualState
import com.example.ui.components.GridOverlayCanvas
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepCanvas
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GhostRed
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateSurface

@Composable
fun GridEditorScreen(
    draftCells: Set<Int>,
    safeZone: SafeZoneConfig,
    onToggleCell: (Int) -> Unit,
    onMoveSafeZone: (SafeZoneCorner) -> Unit,
    onAutoDetect: () -> Unit,
    onClearAll: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var livePreview by remember { mutableStateOf(false) }
    var dockAtBottom by remember {
        mutableStateOf(
            safeZone.corner == SafeZoneCorner.TOP_LEFT ||
                safeZone.corner == SafeZoneCorner.TOP_RIGHT
        )
    }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showMoveSafeDialog by remember { mutableStateOf(false) }

    val safeZoneFilter = remember { SafeZoneTouchFilter() }

    val visualStates = remember(draftCells) {
        draftCells.associateWith { CellVisualState.BLOCKED }
    }

    val pct = GridConfig.formatPercent(draftCells.size)
    val usageFraction = (draftCells.size.toFloat() / GridConfig.MAX_BLOCKED_CELLS.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCanvas)
            .onSizeChanged { canvasSize = it }
            .filterSafeZoneTouches(filter = safeZoneFilter)
            .pointerInput(canvasSize) {
                detectTapGestures { offset ->
                    val idx = GridConfig.pointToCellIndex(
                        offset.x,
                        offset.y,
                        canvasSize.width.toFloat(),
                        canvasSize.height.toFloat()
                    )
                    if (idx != null) {
                        onToggleCell(idx)
                    }
                }
            }
    ) {
        GridOverlayCanvas(
            cellStates = visualStates,
            safeZone = safeZone,
            safeCornerLabel = strings.safeCornerBadge,
            livePreviewMode = livePreview
        )

        Card(
            modifier = Modifier
                .align(if (dockAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                .windowInsetsPadding(if (dockAtBottom) WindowInsets.navigationBars else WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.95f))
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
                                .testTag("editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backBtn
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.editorTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.editorCellsCount(
                                    draftCells.size,
                                    GridConfig.MAX_BLOCKED_CELLS,
                                    pct
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (draftCells.size >= GridConfig.MAX_BLOCKED_CELLS) {
                                    SafetyAmber
                                } else {
                                    ElectricCyan
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = { showMoveSafeDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_move_safe_button")
                        ) {
                            Icon(Icons.Filled.OpenWith, contentDescription = strings.moveSafeZoneBtn)
                        }
                        FilledTonalButton(
                            onClick = { dockAtBottom = !dockAtBottom },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_flip_dock_button")
                        ) {
                            Icon(Icons.Filled.SwapVert, contentDescription = strings.flipControlsBtn)
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { usageFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = if (draftCells.size >= GridConfig.MAX_BLOCKED_CELLS) SafetyAmber else GhostRed
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = livePreview,
                        onClick = { livePreview = !livePreview },
                        label = {
                            Text(if (livePreview) strings.previewOverlayOn else strings.previewOverlayOff)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (livePreview) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = null
                            )
                        },
                        modifier = Modifier.testTag("editor_preview_chip")
                    )

                    OutlinedButton(
                        onClick = onAutoDetect,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("editor_auto_detect_button")
                    ) {
                        Icon(Icons.Filled.Radar, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.autoDetectBtn, maxLines = 1)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draftCells.isNotEmpty()) showClearConfirm = true
                        },
                        enabled = draftCells.isNotEmpty(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GhostRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("editor_clear_all_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.clearAllBtn)
                    }

                    Button(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(54.dp)
                            .testTag("editor_save_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.saveBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(strings.clearConfirmTitle) },
            text = { Text(strings.clearConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GhostRed)
                ) {
                    Text(strings.confirmClearBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }

    if (showMoveSafeDialog) {
        AlertDialog(
            onDismissRequest = { showMoveSafeDialog = false },
            title = { Text(strings.chooseSafeCornerTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafeZoneCorner.entries.forEach { corner ->
                        FilledTonalButton(
                            onClick = {
                                showMoveSafeDialog = false
                                onMoveSafeZone(corner)
                            },
                            enabled = corner != safeZone.corner,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(strings.cornerLabel(corner))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveSafeDialog = false }) {
                    Text(strings.cancelBtn)
                }
            }
        )
    }
}
