package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StoredBlockerConfig
import com.example.model.FilterDecision
import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.model.SafeZoneCorner
import com.example.model.SafeZoneSize
import com.example.model.SafeZoneTouchFilter
import com.example.model.filterSafeZoneTouches
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepCanvas
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GhostRed
import com.example.ui.theme.GuardEmerald
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant

@Composable
fun SettingsScreen(
    config: StoredBlockerConfig,
    onSelectSafeZoneSize: (SafeZoneSize) -> Unit,
    onSelectSafeZoneCorner: (SafeZoneCorner) -> Unit,
    onToggleOverlayTint: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenPermissionGuide: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    BackHandler(onBack = onBack)

    val touchFilter = remember { SafeZoneTouchFilter() }
    var acceptedCount by remember { mutableIntStateOf(0) }
    var filteredCount by remember { mutableIntStateOf(0) }
    var lastStatusText by remember { mutableStateOf<String?>(null) }
    var lastStatusColor by remember { mutableStateOf(ElectricCyan) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepCanvas)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onBack,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.backBtn
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            // SAFE Zone Size & Corner Card
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.safeZoneSectionTitle,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = strings.safetyRuleCorner(
                                        strings.cornerLabel(config.safeZone.corner),
                                        strings.sizeLabel(config.safeZone.size)
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ElectricCyan
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            SafeZonePreviewThumbnail(
                                blockedCells = config.blockedCells,
                                safeZone = config.safeZone,
                                modifier = Modifier
                                    .width(52.dp)
                                    .aspectRatio(12f / 24f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DeepCanvas)
                            )
                        }

                        // Size selector
                        Text(
                            text = strings.safeZoneSizeLabel,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SafeZoneSize.entries.forEach { size ->
                                val selected = config.safeZone.size == size
                                FilledTonalButton(
                                    onClick = { onSelectSafeZoneSize(size) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (selected) {
                                            ElectricCyan
                                        } else {
                                            SlateSurfaceVariant
                                        },
                                        contentColor = if (selected) {
                                            Color(0xFF002B33)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("safe_size_${size.name.lowercase()}"),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = strings.sizeLabel(size),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Corner selector (2x2 grid of large buttons)
                        Text(
                            text = strings.safeZoneCornerLabel,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CornerChoiceButton(
                                    label = strings.cornerTopLeft,
                                    selected = config.safeZone.corner == SafeZoneCorner.TOP_LEFT,
                                    testTag = "safe_corner_top_left",
                                    onClick = { onSelectSafeZoneCorner(SafeZoneCorner.TOP_LEFT) },
                                    modifier = Modifier.weight(1f)
                                )
                                CornerChoiceButton(
                                    label = strings.cornerTopRight,
                                    selected = config.safeZone.corner == SafeZoneCorner.TOP_RIGHT,
                                    testTag = "safe_corner_top_right",
                                    onClick = { onSelectSafeZoneCorner(SafeZoneCorner.TOP_RIGHT) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CornerChoiceButton(
                                    label = strings.cornerBottomLeft,
                                    selected = config.safeZone.corner == SafeZoneCorner.BOTTOM_LEFT,
                                    testTag = "safe_corner_bottom_left",
                                    onClick = { onSelectSafeZoneCorner(SafeZoneCorner.BOTTOM_LEFT) },
                                    modifier = Modifier.weight(1f)
                                )
                                CornerChoiceButton(
                                    label = strings.cornerBottomRight,
                                    selected = config.safeZone.corner == SafeZoneCorner.BOTTOM_RIGHT,
                                    testTag = "safe_corner_bottom_right",
                                    onClick = { onSelectSafeZoneCorner(SafeZoneCorner.BOTTOM_RIGHT) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // SAFE Zone Ghost Touch Filter Card (<80ms / >5 taps per sec)
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = GuardEmerald
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.safeZoneFilterTitle,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        Text(
                            text = strings.safeZoneFilterDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Interactive Filter Test Pad protected by SafeZoneTouchFilter
                        Surface(
                            onClick = {
                                // Only reached if SafeZoneTouchFilter accepted the tap (>=80ms & <=5/s)
                            },
                            color = SlateSurfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .filterSafeZoneTouches(filter = touchFilter) { decision ->
                                    acceptedCount = touchFilter.acceptedCount
                                    filteredCount = touchFilter.filteredCount
                                    when (decision) {
                                        is FilterDecision.Accepted -> {
                                            lastStatusText = strings.safeZoneFilterAccepted(decision.durationMs)
                                            lastStatusColor = GuardEmerald
                                        }
                                        is FilterDecision.IgnoredTooShort -> {
                                            lastStatusText = strings.safeZoneFilterRejectedShort(decision.durationMs)
                                            lastStatusColor = SafetyAmber
                                        }
                                        is FilterDecision.IgnoredTooFast -> {
                                            lastStatusText = strings.safeZoneFilterRejectedFast(decision.tapsInLastSecond)
                                            lastStatusColor = GhostRed
                                        }
                                    }
                                }
                                .testTag("safe_zone_filter_test_pad")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = strings.safeZoneFilterTestBtn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.safeZoneFilterStats(acceptedCount, filteredCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                                lastStatusText?.let { status ->
                                    Text(
                                        text = status,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = lastStatusColor
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // General Preferences & Permissions Card
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurfaceVariant),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleOverlayTint(!config.showOverlayTint) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.overlayTintLabel,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.overlayTintDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = config.showOverlayTint,
                                onCheckedChange = onToggleOverlayTint,
                                modifier = Modifier.testTag("settings_overlay_tint_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_language_button")
                        ) {
                            Icon(Icons.Filled.Translate, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (config.language == AppLanguage.ENGLISH) {
                                    "Switch to বাংলা (Bengali)"
                                } else {
                                    "Switch to English (EN)"
                                }
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenPermissionGuide,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_permission_guide_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.permissionSetupCardBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerChoiceButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) ElectricCyan else SlateSurfaceVariant,
            contentColor = if (selected) Color(0xFF002B33) else MaterialTheme.colorScheme.onSurface
        ),
        modifier = modifier
            .height(54.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun SafeZonePreviewThumbnail(
    blockedCells: Set<Int>,
    safeZone: SafeZoneConfig,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cw = size.width / GridConfig.COLS
        val ch = size.height / GridConfig.ROWS

        for (idx in blockedCells) {
            val r = GridConfig.rowOf(idx)
            val c = GridConfig.colOf(idx)
            drawRect(
                color = GhostRed,
                topLeft = Offset(c * cw, r * ch),
                size = Size(cw.coerceAtLeast(1f), ch.coerceAtLeast(1f))
            )
        }

        val safeRect = GridConfig.safeZoneRect(safeZone)
        drawRect(
            color = ElectricCyan.copy(alpha = 0.72f),
            topLeft = Offset(safeRect.startCol * cw, safeRect.startRow * ch),
            size = Size(safeRect.colSpan * cw, safeRect.rowSpan * ch)
        )

        drawRect(
            color = SlateOutline,
            topLeft = Offset.Zero,
            size = size,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}
