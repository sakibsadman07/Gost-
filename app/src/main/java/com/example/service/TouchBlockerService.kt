package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BlockMapRepository
import com.example.data.StoredBlockerConfig
import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TouchBlockerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var repository: BlockMapRepository

    private val overlayViews = mutableListOf<View>()
    private var currentConfig: StoredBlockerConfig? = null
    private var isTestMode = false
    private var testTimerJob: Job? = null
    private var activeOperationJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = BlockMapRepository(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE_BLOCKING -> {
                stopBlockingAndSelf()
                return START_NOT_STICKY
            }

            ACTION_START_TEST_MODE -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopBlockingAndSelf()
                    return START_NOT_STICKY
                }
                startBlockingSession(testMode = true)
            }

            ACTION_REFRESH_OVERLAYS -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopBlockingAndSelf()
                    return START_NOT_STICKY
                }
                if (BlockerRuntimeState.status.value.isRunning) {
                    startBlockingSession(testMode = isTestMode)
                } else {
                    stopBlockingAndSelf()
                }
            }

            ACTION_START_BLOCKING, null -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopBlockingAndSelf()
                    return START_NOT_STICKY
                }
                startBlockingSession(testMode = false)
            }
        }
        return START_NOT_STICKY
    }

    private fun startBlockingSession(testMode: Boolean) {
        isTestMode = testMode
        // Promote immediately to foreground to satisfy Android 8+ / 14+ foreground timeout rules
        val initialLang = currentConfig?.language ?: AppLanguage.ENGLISH
        val initialNotif = buildNotification(
            language = initialLang,
            blockedCount = currentConfig?.blockedCells?.size ?: 0,
            testMode = testMode,
            secondsRemaining = if (testMode) TEST_DURATION_SECONDS else 0
        )
        startForegroundCompat(initialNotif)

        activeOperationJob?.cancel()
        activeOperationJob = serviceScope.launch {
            val config = repository.getCurrentConfig()
            currentConfig = config
            val safeCells = GridConfig.sanitizeBlockedCells(config.blockedCells, config.safeZone)

            if (safeCells.isEmpty()) {
                stopBlockingAndSelf()
                return@launch
            }

            rebuildOverlayViews(safeCells, config.showOverlayTint, config.safeZone)

            if (testMode) {
                startTestCountdown(config.language, safeCells.size)
            } else {
                testTimerJob?.cancel()
                val notif = buildNotification(
                    language = config.language,
                    blockedCount = safeCells.size,
                    testMode = false,
                    secondsRemaining = 0
                )
                updateNotification(notif)
                BlockerRuntimeState.update(
                    BlockerRuntimeStatus(
                        isRunning = true,
                        isTestMode = false,
                        testSecondsRemaining = 0,
                        activeZoneCount = safeCells.size
                    )
                )
            }
        }
    }

    private fun startTestCountdown(language: AppLanguage, blockedCount: Int) {
        testTimerJob?.cancel()
        testTimerJob = serviceScope.launch {
            for (remaining in TEST_DURATION_SECONDS downTo 1) {
                BlockerRuntimeState.update(
                    BlockerRuntimeStatus(
                        isRunning = true,
                        isTestMode = true,
                        testSecondsRemaining = remaining,
                        activeZoneCount = blockedCount
                    )
                )
                val notif = buildNotification(
                    language = language,
                    blockedCount = blockedCount,
                    testMode = true,
                    secondsRemaining = remaining
                )
                updateNotification(notif)
                delay(1000L)
            }
            stopBlockingAndSelf()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun rebuildOverlayViews(
        blockedCells: Set<Int>,
        showTint: Boolean,
        safeZone: SafeZoneConfig
    ) {
        removeAllOverlayViews()

        val (screenWidth, screenHeight) = getScreenDimensionsPx()
        if (screenWidth <= 0 || screenHeight <= 0) return

        val rects = GridConfig.mergeCellsIntoRects(blockedCells, safeZone)
        val overlayColor = if (showTint) Color.argb(42, 255, 59, 92) else Color.TRANSPARENT

        for (rect in rects) {
            val left = (rect.startCol * screenWidth) / GridConfig.COLS
            val right = ((rect.endColInclusive + 1) * screenWidth) / GridConfig.COLS
            val top = (rect.startRow * screenHeight) / GridConfig.ROWS
            val bottom = ((rect.endRowInclusive + 1) * screenHeight) / GridConfig.ROWS

            val viewWidth = (right - left).coerceAtLeast(1)
            val viewHeight = (bottom - top).coerceAtLeast(1)

            val blockerView = View(this).apply {
                setBackgroundColor(overlayColor)
                // Consume and swallow all touch events in blocked zones system-wide
                setOnTouchListener { _, _ -> true }
                isClickable = true
                isFocusable = false
            }

            val params = WindowManager.LayoutParams(
                viewWidth,
                viewHeight,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = left
                y = top
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
            }

            try {
                windowManager.addView(blockerView, params)
                overlayViews.add(blockerView)
            } catch (_: Exception) {
                // Ignore if window token/overlay permission revoked mid-flight
            }
        }
    }

    private fun removeAllOverlayViews() {
        for (view in overlayViews) {
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {
                try {
                    windowManager.removeView(view)
                } catch (_: Exception) {
                }
            }
        }
        overlayViews.clear()
    }

    private fun getScreenDimensionsPx(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val config = currentConfig ?: return
        if (BlockerRuntimeState.status.value.isRunning) {
            rebuildOverlayViews(config.blockedCells, config.showOverlayTint, config.safeZone)
        }
    }

    private fun stopBlockingAndSelf() {
        testTimerJob?.cancel()
        activeOperationJob?.cancel()
        removeAllOverlayViews()
        BlockerRuntimeState.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        testTimerJob?.cancel()
        activeOperationJob?.cancel()
        removeAllOverlayViews()
        BlockerRuntimeState.reset()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundCompat(notification: Notification) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification(notification: Notification) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(
        language: AppLanguage,
        blockedCount: Int,
        testMode: Boolean,
        secondsRemaining: Int
    ): Notification {
        val strings = stringsFor(language)
        val pct = GridConfig.formatPercent(blockedCount)

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = Intent(this, TouchBlockerService::class.java).apply {
            action = ACTION_PAUSE_BLOCKING
        }
        val pausePendingIntent = PendingIntent.getService(
            this,
            1,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (testMode) strings.notifTitleTest else strings.notifTitleActive
        val body = if (testMode) {
            strings.notifBodyTest(secondsRemaining)
        } else {
            strings.notifBodyActive(blockedCount, pct)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_shield_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_pause_notif,
                strings.notifActionPause,
                pausePendingIntent
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "ghost_touch_blocker_channel"
        const val NOTIFICATION_ID = 4041
        const val TEST_DURATION_SECONDS = 10

        const val ACTION_START_BLOCKING = "com.example.action.START_BLOCKING"
        const val ACTION_START_TEST_MODE = "com.example.action.START_TEST_MODE"
        const val ACTION_REFRESH_OVERLAYS = "com.example.action.REFRESH_OVERLAYS"
        const val ACTION_PAUSE_BLOCKING = "com.example.action.PAUSE_BLOCKING"

        fun startBlocking(context: Context) {
            val intent = Intent(context, TouchBlockerService::class.java).apply {
                action = ACTION_START_BLOCKING
            }
            context.startForegroundService(intent)
        }

        fun startTestBlocking(context: Context) {
            val intent = Intent(context, TouchBlockerService::class.java).apply {
                action = ACTION_START_TEST_MODE
            }
            context.startForegroundService(intent)
        }

        fun refreshIfRunning(context: Context) {
            if (BlockerRuntimeState.status.value.isRunning) {
                val intent = Intent(context, TouchBlockerService::class.java).apply {
                    action = ACTION_REFRESH_OVERLAYS
                }
                context.startService(intent)
            }
        }

        fun pauseBlocking(context: Context) {
            if (BlockerRuntimeState.status.value.isRunning) {
                val intent = Intent(context, TouchBlockerService::class.java).apply {
                    action = ACTION_PAUSE_BLOCKING
                }
                context.startService(intent)
            }
        }
    }
}
