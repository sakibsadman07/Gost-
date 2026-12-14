package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StoredBlockerConfig
import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.service.BlockerRuntimeStatus
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepCanvas
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GhostRed
import com.example.ui.theme.GuardEmerald
import com.example.ui.theme.SafetyAmber
import com.example.ui.theme.SafetyAmberContainer
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SlateSurfaceVariant

@Composable
fun DashboardScreen(
    config: StoredBlockerConfig,
    runtimeStatus: BlockerRuntimeStatus,
    hasOverlayPermission: Boolean,
    onToggleLanguage: () -> Unit,
    onEnableBlocking: () -> Unit,
    onPauseBlocking: () -> Unit,
    onTestBlocking: () -> Unit,
    onOpenGhostScan: () -> Unit,
    onOpenSwipeTest: () -> Unit,
    onOpenGridEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleOverlayTint: (Boolean) -> Unit,
    onOpenPermissionGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val savedCount = config.blockedCells.size
    val savedPct = GridConfig.formatPercent(savedCount)

    val heroAccent by animateColorAsState(
        targetValue = when {
            runtimeStatus.isRunning && runtimeStatus.isTestMode -> SafetyAmber
            runtimeStatus.isRunning -> GuardEmerald
            else -> ElectricCyan
        },
        label = "heroAccent"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E1826),
                        DeepCanvas,
                        DeepCanvas
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand, Settings & Bilingual Toggle Row
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(heroAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = strings.appTitle,
                                tint = heroAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = strings.appSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("top_settings_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = strings.settingsBtn,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        FilledTonalButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("language_toggle_button"),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (config.language == AppLanguage.ENGLISH) "বাংলা" else "EN",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Missing Overlay Permission Banner
            if (!hasOverlayPermission) {
                item {
                    Card(
                        modifier = Modifier
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SafetyAmberContainer),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = SafetyAmber
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.permissionGuideTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFFFE599)
                                )
                            }
                            Button(
                                onClick = onOpenPermissionGuide,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyAmber,
                                    contentColor = Color(0xFF1F1400)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("banner_permission_guide_button")
                            ) {
                                Text(
                                    text = strings.permissionSetupCardBtn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Hero Protection Status Card + Oversized Primary Buttons
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        heroAccent.copy(alpha = 0.14f),
                                        SlateSurface
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(heroAccent)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = when {
                                            runtimeStatus.isRunning && runtimeStatus.isTestMode ->
                                                strings.statusTestTitle(runtimeStatus.testSecondsRemaining)
                                            runtimeStatus.isRunning -> strings.statusActiveTitle
                                            else -> strings.statusPausedTitle
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = heroAccent
                                    )
                                }

                                Text(
                                    text = when {
                                        runtimeStatus.isRunning ->
                                            strings.statusActiveSubtitle(savedCount, savedPct)
                                        savedCount > 0 ->
                                            strings.statusPausedSubtitle(savedCount, savedPct)
                                        else -> strings.statusNoZonesSubtitle
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            MiniGridThumbnail(
                                blockedCells = config.blockedCells,
                                safeZone = config.safeZone,
                                modifier = Modifier
                                    .width(58.dp)
                                    .aspectRatio(12f / 24f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DeepCanvas)
                                    .clickable(onClick = onOpenGridEditor)
                            )
                        }

                        Button(
                            onClick = {
                                if (runtimeStatus.isRunning) onPauseBlocking() else onEnableBlocking()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (runtimeStatus.isRunning) GhostRed else GuardEmerald,
                                contentColor = if (runtimeStatus.isRunning) Color.White else Color(0xFF002411)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .testTag("toggle_blocking_button")
                        ) {
                            Icon(
                                imageVector = if (runtimeStatus.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (runtimeStatus.isRunning) {
                                    strings.pauseBlockingBtn
                                } else {
                                    strings.enableBlockingBtn
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onTestBlocking,
                            enabled = !runtimeStatus.isRunning,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("test_blocking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = null,
                                tint = SafetyAmber
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.testBlockingBtn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = strings.testBlockingSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Large Diagnostic, Grid Editing & SAFE Zone Settings Cards
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BigActionCard(
                        icon = Icons.Filled.Radar,
                        iconTint = GhostRed,
                        title = strings.detectGhostBtn,
                        subtitle = strings.detectGhostSubtitle,
                        testTag = "open_ghost_scan_button",
                        onClick = onOpenGhostScan
                    )

                    BigActionCard(
                        icon = Icons.Filled.Gesture,
                        iconTint = GuardEmerald,
                        title = strings.manualTestBtn,
                        subtitle = strings.manualTestSubtitle,
                        testTag = "open_swipe_test_button",
                        onClick = onOpenSwipeTest
                    )

                    BigActionCard(
                        icon = Icons.Filled.Edit,
                        iconTint = ElectricCyan,
                        title = strings.editGridBtn,
                        subtitle = strings.editGridSubtitle,
                        testTag = "open_grid_editor_button",
                        onClick = onOpenGridEditor
                    )

                    BigActionCard(
                        icon = Icons.Filled.Tune,
                        iconTint = SafetyAmber,
                        title = strings.settingsBtn,
                        subtitle = "${strings.cornerLabel(config.safeZone.corner)} · ${strings.sizeLabel(config.safeZone.size)}",
                        testTag = "open_settings_button",
                        onClick = onOpenSettings
                    )
                }
            }

            // Overlay Visual Tint Toggle & Permission Setup Shortcut
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurfaceVariant),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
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
                                modifier = Modifier.testTag("overlay_tint_switch")
                            )
                        }

                        FilledTonalButton(
                            onClick = onOpenPermissionGuide,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("open_permission_guide_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.permissionSetupCardBtn)
                        }
                    }
                }
            }

            // Built-in Safety & Reboot Policy Card
            item {
                Card(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = ElectricCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.safetyRulesTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "• ${strings.safetyRuleCap(GridConfig.MAX_BLOCKED_CELLS, GridConfig.TOTAL_CELLS)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• ${strings.safetyRuleCorner(strings.cornerLabel(config.safeZone.corner), strings.sizeLabel(config.safeZone.size))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• ${strings.safetyRuleReboot}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GuardEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BigActionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = SlateSurfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniGridThumbnail(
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
            color = ElectricCyan.copy(alpha = 0.65f),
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
