package com.openpal.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.openpal.MainActivity
import com.openpal.OpenPalApplication
import com.openpal.R
import com.openpal.blocking.BlockingCoordinator
import com.openpal.data.AppSettings
import com.openpal.data.PlatformTotals
import com.openpal.model.Platform
import com.openpal.overlay.BlockOverlayView
import com.openpal.overlay.FloatingWidgetView
import com.openpal.state.LiveRuntimeState
import com.openpal.state.LiveSessionState
import com.openpal.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground overlay service that displays:
 * 1. The floating counter pill whenever Instagram or YouTube is open.
 * 2. The full-screen block shield when Reels/Shorts blocking is active in Overlay Shield mode.
 */
class OverlayService : Service() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var windowManager: WindowManager
  private lateinit var appMonitor: ForegroundAppMonitor
  private var floatingWidget: FloatingWidgetView? = null
  private var blockOverlay: BlockOverlayView? = null
  private var monitorJob: Job? = null
  /** Cached state so the widget toggle, snooze guard, and stop guard can read it synchronously. */
  @Volatile private var cachedTodayTotal: Int = 0
  private var lastNotifiedHardLock: Boolean = false

  private fun isHardLockedNow(): Boolean {
    val app = OpenPalApplication.from(this)
    val todayKey = app.refreshCurrentDateKey()
    return cachedTodayTotal >= AppSettings.HARD_LOCK_THRESHOLD ||
      app.prefsManager.settings.value.isHardLockedOn(todayKey)
  }

  private val screenOffReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_SCREEN_OFF) {
          LiveSessionState.setActivePlatform(null)
          ScreenReaderService.onScreenTurnedOff()
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    appMonitor = ForegroundAppMonitor(this)
    createNotificationChannel()
    startForeground(NOTIFICATION_ID, buildNotification())
    LiveSessionState.setOverlayRunning(true)

    val app = OpenPalApplication.from(this)
    val prefs = app.prefsManager

    floatingWidget =
      FloatingWidgetView(
        context = this,
        windowManager = windowManager,
        initialX = prefs.settings.value.widgetPosX,
        initialY = prefs.settings.value.widgetPosY,
        onToggleBlock = { platform, enabled ->
          // Hard lock: if today's total has reached the threshold or date is locked, refuse disable
          if (!enabled && isHardLockedNow()) {
            prefs.activateHardLockForToday()
          } else {
            prefs.setBlocking(platform, enabled)
          }
        },
        onOpenDashboard = { openDashboardActivity() },
        onDismissForSession = {
          LiveSessionState.dismissWidgetUntilNextOpen(LiveSessionState.state.value.activePlatform)
        },
        onPositionCommitted = { x, y -> prefs.saveWidgetPosition(x, y) },
      )

    blockOverlay =
      BlockOverlayView(
        context = this,
        windowManager = windowManager,
        onLeaveRequested = { _ -> ScreenReaderService.requestBackFromShield() },
        onSnoozeRequested = { platform ->
          // Hard lock: snooze is permanently disabled for the day
          if (!isHardLockedNow()) {
            prefs.snoozeBlocking(
              platform,
              System.currentTimeMillis() + BlockingCoordinator.SNOOZE_DURATION_MS,
            )
            LiveSessionState.setBlockedShieldPlatform(null)
            ScreenReaderService.notifySnoozed()
          }
        },
        onOpenAppRequested = {
          LiveSessionState.setBlockedShieldPlatform(null)
          openDashboardActivity()
        },
      )

    registerScreenReceiver()
    observeOverlayState(app)
    startForegroundAppPolling()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP && !isHardLockedNow()) {
      stopSelf()
      return START_NOT_STICKY
    }
    return START_STICKY
  }

  override fun onDestroy() {
    monitorJob?.cancel()
    runCatching { unregisterReceiver(screenOffReceiver) }
    floatingWidget?.detach()
    blockOverlay?.hide()
    LiveSessionState.setOverlayRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun observeOverlayState(app: OpenPalApplication) {
    serviceScope.launch {
      combine(
        LiveSessionState.state,
        app.viewRepository.observeTodayTotals(),
        app.prefsManager.settings,
      ) { runtime, totals, settings ->
        Triple(runtime, totals, settings)
      }.collect { (runtime, totals, settings) ->
        renderOverlays(runtime, totals, settings)
      }
    }
  }

  private fun renderOverlays(
    runtime: LiveRuntimeState,
    totals: PlatformTotals,
    settings: AppSettings,
  ) {
    val app = OpenPalApplication.from(this)
    val todayKey = app.refreshCurrentDateKey()
    cachedTodayTotal = totals.totalCount // keep widget guard in sync

    if (totals.totalCount >= AppSettings.HARD_LOCK_THRESHOLD && !settings.isHardLockedOn(todayKey)) {
      app.prefsManager.activateHardLockForToday()
    }

    val isHardLocked =
      totals.totalCount >= AppSettings.HARD_LOCK_THRESHOLD || settings.isHardLockedOn(todayKey)
    if (isHardLocked != lastNotifiedHardLock) {
      lastNotifiedHardLock = isHardLocked
      val manager = getSystemService(NotificationManager::class.java)
      manager?.notify(NOTIFICATION_ID, buildNotification(isHardLocked))
    }

    val canDraw = PermissionHelper.hasOverlayPermission(this)
    val shouldShowWidget =
      canDraw &&
        settings.floatingWidgetEnabled &&
        runtime.activePlatform != null &&
        runtime.widgetTemporarilyDismissedForApp != runtime.activePlatform &&
        runtime.blockedShieldPlatform == null

    if (shouldShowWidget) {
      floatingWidget?.attach()
      floatingWidget?.render(runtime, totals, settings, todayKey)
    } else {
      floatingWidget?.detach()
    }

    val blockedPlatform = runtime.blockedShieldPlatform
    if (
      canDraw &&
        blockedPlatform != null &&
        (isHardLocked || settings.isBlockingEnabledForDate(blockedPlatform, todayKey))
    ) {
      blockOverlay?.show(blockedPlatform, settings.blockedAttemptsCount, isHardLocked)
    } else {
      blockOverlay?.hide()
    }
  }

  private fun startForegroundAppPolling() {
    monitorJob?.cancel()
    monitorJob =
      serviceScope.launch {
        while (isActive) {
          OpenPalApplication.from(this@OverlayService).refreshCurrentDateKey()
          if (PermissionHelper.hasUsageStatsPermission(this@OverlayService)) {
            val detected = appMonitor.detectForegroundPlatform()
            if (detected != LiveSessionState.state.value.activePlatform) {
              if (detected == null) {
                ScreenReaderService.onTargetAppExited()
              }
              LiveSessionState.setActivePlatform(detected)
            }
          }
          delay(POLL_INTERVAL_MS)
        }
      }
  }

  private fun registerScreenReceiver() {
    val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
    ContextCompat.registerReceiver(
      this,
      screenOffReceiver,
      filter,
      ContextCompat.RECEIVER_NOT_EXPORTED,
    )
  }

  private fun openDashboardActivity() {
    val intent =
      Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      }
    startActivity(intent)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.overlay_notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          setShowBadge(false)
          description = "Keeps OPEN PAL floating counter ready for Instagram & YouTube"
        }
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(isHardLocked: Boolean = false): Notification {
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val builder =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_openpal_shield)
        .setContentTitle(
          if (isHardLocked) "OPEN PAL – 300-Reel Hard Lock Active"
          else getString(R.string.overlay_notification_title),
        )
        .setContentText(
          if (isHardLocked) "Instagram Reels & YouTube Shorts are locked until midnight."
          else getString(R.string.overlay_notification_text),
        )
        .setContentIntent(openPendingIntent)
        .setOngoing(true)
        .setSilent(true)

    if (!isHardLocked) {
      // Stop action — required by Google Unwanted Software Policy (simple removal when not locked)
      val stopPendingIntent =
        PendingIntent.getService(
          this,
          1,
          Intent(this, OverlayService::class.java).apply { action = ACTION_STOP },
          PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
      builder.addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
    }
    return builder.build()
  }

  companion object {
    private const val CHANNEL_ID = "open_pal_overlay_channel"
    private const val NOTIFICATION_ID = 4102
    private const val POLL_INTERVAL_MS = 1000L
    const val ACTION_STOP = "com.openpal.action.STOP_OVERLAY"

    fun ensureStarted(context: Context) {
      if (!PermissionHelper.hasOverlayPermission(context)) return
      val intent = Intent(context.applicationContext, OverlayService::class.java)
      runCatching {
        ContextCompat.startForegroundService(context.applicationContext, intent)
      }
    }

    fun stop(context: Context) {
      val intent =
        Intent(context.applicationContext, OverlayService::class.java).apply {
          action = ACTION_STOP
        }
      context.applicationContext.startService(intent)
    }
  }
}
