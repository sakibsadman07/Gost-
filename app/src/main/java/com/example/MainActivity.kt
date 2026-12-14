package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PermissionGuideDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GhostDetectionScreen
import com.example.ui.screens.GridEditorScreen
import com.example.ui.screens.ManualSwipeTestScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.GhostTouchBlockerTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: MainViewModel = viewModel()
            val config by vm.savedConfig.collectAsStateWithLifecycle()
            val runtimeStatus by vm.runtimeStatus.collectAsStateWithLifecycle()
            val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
            val draftCells by vm.draftBlockedCells.collectAsStateWithLifecycle()
            val hasOverlayPermission by vm.hasOverlayPermission.collectAsStateWithLifecycle()
            val hasNotifPermission by vm.hasNotificationPermission.collectAsStateWithLifecycle()
            val showPermissionGuide by vm.showPermissionGuide.collectAsStateWithLifecycle()
            val feedbackMessage by vm.feedbackMessage.collectAsStateWithLifecycle()

            val strings = remember(config.language) { stringsFor(config.language) }
            val snackbarHostState = remember { SnackbarHostState() }

            val notifLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                vm.refreshPermissions()
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissions()
            }

            LaunchedEffect(feedbackMessage) {
                val msg = feedbackMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                vm.clearFeedback()
            }

            CompositionLocalProvider(LocalAppStrings provides strings) {
                GhostTouchBlockerTheme(darkTheme = true) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            AppScreen.DASHBOARD -> {
                                DashboardScreen(
                                    config = config,
                                    runtimeStatus = runtimeStatus,
                                    hasOverlayPermission = hasOverlayPermission,
                                    onToggleLanguage = vm::toggleLanguage,
                                    onEnableBlocking = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        vm.enableBlocking()
                                    },
                                    onPauseBlocking = vm::pauseBlocking,
                                    onTestBlocking = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        vm.startTestBlocking()
                                    },
                                    onOpenGhostScan = { vm.navigateTo(AppScreen.GHOST_SCAN) },
                                    onOpenSwipeTest = { vm.navigateTo(AppScreen.MANUAL_SWIPE_TEST) },
                                    onOpenGridEditor = { vm.navigateTo(AppScreen.GRID_EDITOR) },
                                    onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                                    onToggleOverlayTint = vm::setShowOverlayTint,
                                    onOpenPermissionGuide = vm::openPermissionGuide
                                )
                            }

                            AppScreen.GHOST_SCAN -> {
                                GhostDetectionScreen(
                                    safeZone = config.safeZone,
                                    onApplyDetected = { detected ->
                                        vm.applyDetectedCellsToEditor(detected)
                                    },
                                    onMoveSafeZone = { newCorner ->
                                        vm.updateSafeZoneCorner(newCorner, showToast = true)
                                    },
                                    onBack = vm::navigateBackToDashboard
                                )
                            }

                            AppScreen.MANUAL_SWIPE_TEST -> {
                                ManualSwipeTestScreen(
                                    safeZone = config.safeZone,
                                    onAddDeadZones = { dead ->
                                        vm.applyDetectedCellsToEditor(dead)
                                    },
                                    onOpenInEditor = { dead ->
                                        vm.replaceDraftAndOpenEditor(dead)
                                    },
                                    onBack = vm::navigateBackToDashboard
                                )
                            }

                            AppScreen.GRID_EDITOR -> {
                                GridEditorScreen(
                                    draftCells = draftCells,
                                    safeZone = config.safeZone,
                                    onToggleCell = vm::toggleDraftCell,
                                    onMoveSafeZone = { newCorner ->
                                        vm.updateSafeZoneCorner(newCorner, showToast = true)
                                    },
                                    onAutoDetect = { vm.navigateTo(AppScreen.GHOST_SCAN) },
                                    onClearAll = vm::clearDraftCells,
                                    onSave = vm::saveDraftCells,
                                    onBack = vm::navigateBackToDashboard
                                )
                            }

                            AppScreen.SETTINGS -> {
                                SettingsScreen(
                                    config = config,
                                    onSelectSafeZoneSize = vm::updateSafeZoneSize,
                                    onSelectSafeZoneCorner = { corner ->
                                        vm.updateSafeZoneCorner(corner, showToast = false)
                                    },
                                    onToggleOverlayTint = vm::setShowOverlayTint,
                                    onToggleLanguage = vm::toggleLanguage,
                                    onOpenPermissionGuide = vm::openPermissionGuide,
                                    onBack = vm::navigateBackToDashboard
                                )
                            }
                        }

                        if (showPermissionGuide) {
                            PermissionGuideDialog(
                                hasOverlayPermission = hasOverlayPermission,
                                hasNotificationPermission = hasNotifPermission,
                                onOpenOverlaySettings = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                    startActivity(intent)
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onDismiss = vm::closePermissionGuide
                            )
                        }

                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                        )
                    }
                }
            }
        }
    }
}
