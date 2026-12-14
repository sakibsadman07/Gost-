package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlockMapRepository
import com.example.data.StoredBlockerConfig
import com.example.model.GridConfig
import com.example.model.ToggleResult
import com.example.service.BlockerRuntimeState
import com.example.service.BlockerRuntimeStatus
import com.example.service.TouchBlockerService
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    DASHBOARD,
    GHOST_SCAN,
    MANUAL_SWIPE_TEST,
    GRID_EDITOR
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = BlockMapRepository(appContext)

    val savedConfig: StateFlow<StoredBlockerConfig> = repository.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StoredBlockerConfig(
            blockedCells = emptySet(),
            language = AppLanguage.ENGLISH,
            showOverlayTint = false
        )
    )

    val runtimeStatus: StateFlow<BlockerRuntimeStatus> = BlockerRuntimeState.status

    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _draftBlockedCells = MutableStateFlow<Set<Int>>(emptySet())
    val draftBlockedCells: StateFlow<Set<Int>> = _draftBlockedCells.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(checkOverlayPermission())
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(checkNotificationPermission())
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _showPermissionGuide = MutableStateFlow(false)
    val showPermissionGuide: StateFlow<Boolean> = _showPermissionGuide.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun refreshPermissions() {
        _hasOverlayPermission.value = checkOverlayPermission()
        _hasNotificationPermission.value = checkNotificationPermission()
    }

    private fun checkOverlayPermission(): Boolean = Settings.canDrawOverlays(appContext)

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun toggleLanguage() {
        val next = if (savedConfig.value.language == AppLanguage.ENGLISH) {
            AppLanguage.BENGALI
        } else {
            AppLanguage.ENGLISH
        }
        viewModelScope.launch {
            repository.setLanguage(next)
            TouchBlockerService.refreshIfRunning(appContext)
        }
    }

    fun setShowOverlayTint(showTint: Boolean) {
        viewModelScope.launch {
            repository.setShowOverlayTint(showTint)
            TouchBlockerService.refreshIfRunning(appContext)
        }
    }

    fun openPermissionGuide() {
        refreshPermissions()
        _showPermissionGuide.value = true
    }

    fun closePermissionGuide() {
        _showPermissionGuide.value = false
    }

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.GRID_EDITOR) {
            _draftBlockedCells.value = GridConfig.sanitizeBlockedCells(savedConfig.value.blockedCells)
        }
        _currentScreen.value = screen
    }

    fun navigateBackToDashboard() {
        _currentScreen.value = AppScreen.DASHBOARD
    }

    fun enableBlocking() {
        refreshPermissions()
        val strings = stringsFor(savedConfig.value.language)
        if (!_hasOverlayPermission.value) {
            _showPermissionGuide.value = true
            return
        }
        if (savedConfig.value.blockedCells.isEmpty()) {
            _feedbackMessage.value = strings.noZonesToBlockWarning
            return
        }
        TouchBlockerService.startBlocking(appContext)
    }

    fun startTestBlocking() {
        refreshPermissions()
        val strings = stringsFor(savedConfig.value.language)
        if (!_hasOverlayPermission.value) {
            _showPermissionGuide.value = true
            return
        }
        if (savedConfig.value.blockedCells.isEmpty()) {
            _feedbackMessage.value = strings.noZonesToBlockWarning
            return
        }
        TouchBlockerService.startTestBlocking(appContext)
    }

    fun pauseBlocking() {
        TouchBlockerService.pauseBlocking(appContext)
    }

    fun toggleDraftCell(index: Int) {
        val strings = stringsFor(savedConfig.value.language)
        when (val result = GridConfig.tryToggleCell(_draftBlockedCells.value, index)) {
            is ToggleResult.Updated -> _draftBlockedCells.value = result.cells
            ToggleResult.SafetyCapReached -> {
                _feedbackMessage.value = strings.capReachedWarning(GridConfig.MAX_BLOCKED_CELLS)
            }
            ToggleResult.EmergencyCornerProtected -> {
                _feedbackMessage.value = strings.safeCornerProtectedMsg
            }
        }
    }

    fun clearDraftCells() {
        _draftBlockedCells.value = emptySet()
    }

    fun saveDraftCells() {
        val strings = stringsFor(savedConfig.value.language)
        val safe = GridConfig.sanitizeBlockedCells(_draftBlockedCells.value)
        _draftBlockedCells.value = safe
        viewModelScope.launch {
            repository.saveBlockedCells(safe)
            if (safe.isEmpty()) {
                TouchBlockerService.pauseBlocking(appContext)
            } else {
                TouchBlockerService.refreshIfRunning(appContext)
            }
            _feedbackMessage.value = strings.savedToastMsg
        }
    }

    fun applyDetectedCellsToEditor(detectedCells: Set<Int>) {
        val strings = stringsFor(savedConfig.value.language)
        val mergeResult = GridConfig.mergeWithCap(savedConfig.value.blockedCells, detectedCells)
        _draftBlockedCells.value = mergeResult.cells
        if (mergeResult.wasCapped) {
            _feedbackMessage.value = strings.capReachedWarning(GridConfig.MAX_BLOCKED_CELLS)
        }
        _currentScreen.value = AppScreen.GRID_EDITOR
    }

    fun replaceDraftAndOpenEditor(candidateCells: Set<Int>) {
        val strings = stringsFor(savedConfig.value.language)
        val sanitized = GridConfig.sanitizeBlockedCells(candidateCells)
        _draftBlockedCells.value = sanitized
        if (candidateCells.size > GridConfig.MAX_BLOCKED_CELLS) {
            _feedbackMessage.value = strings.capReachedWarning(GridConfig.MAX_BLOCKED_CELLS)
        }
        _currentScreen.value = AppScreen.GRID_EDITOR
    }
}
