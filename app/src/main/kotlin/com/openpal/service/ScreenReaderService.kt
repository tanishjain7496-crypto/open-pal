package com.openpal.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.openpal.OpenPalApplication
import com.openpal.blocking.BlockDecision
import com.openpal.data.AppSettings
import com.openpal.detection.DetectionResult
import com.openpal.detection.ReelDetector
import com.openpal.detection.ShortsDetector
import com.openpal.detection.ViewTimer
import com.openpal.model.Platform
import com.openpal.state.LiveSessionState
import com.openpal.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Accessibility Service scoped exclusively to Instagram (`com.instagram.android`) and YouTube
 * (`com.google.android.youtube`). Reads the UI tree locally to:
 * 1. Detect when Reels or Shorts are on screen.
 * 2. Track watch duration with a 3-second threshold timer (configurable) before counting.
 * 3. Enforce user-configured Reels/Shorts blocking (Overlay Shield, Auto-Exit, or Auto-Scroll).
 */
class ScreenReaderService : AccessibilityService() {
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val reelDetector = ReelDetector()
  private val shortsDetector = ShortsDetector()
  private lateinit var viewTimer: ViewTimer
  private lateinit var appMonitor: ForegroundAppMonitor

  private var tickJob: Job? = null
  private var lastShieldPlatform: Platform? = null
  private var suppressBlockingUntilMs: Long = 0L
  private var lastContentScanElapsedMs: Long = 0L

  override fun onServiceConnected() {
    super.onServiceConnected()
    activeInstance = this
    val app = OpenPalApplication.from(this)
    appMonitor = ForegroundAppMonitor(this)
    viewTimer = ViewTimer(thresholdMs = { app.prefsManager.settings.value.thresholdMs })

    LiveSessionState.setAccessibilityConnected(true)
    if (
      PermissionHelper.hasOverlayPermission(this) &&
        (app.prefsManager.settings.value.floatingWidgetEnabled || app.prefsManager.isHardLockedToday())
    ) {
      OverlayService.ensureStarted(this)
    }

    serviceScope.launch(Dispatchers.IO) {
      val todayTotal = app.viewRepository.getTodayTotalCount()
      if (todayTotal >= AppSettings.HARD_LOCK_THRESHOLD) {
        app.prefsManager.activateHardLockForToday()
      }
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    val pkg = event?.packageName?.toString() ?: rootInActiveWindow?.packageName?.toString()
    val platform = Platform.fromPackageName(pkg) ?: return

    val app = OpenPalApplication.from(this)
    val todayKey = app.refreshCurrentDateKey()
    val settings = app.prefsManager.settings.value
    val platformChanged = LiveSessionState.state.value.activePlatform != platform

    if (::appMonitor.isInitialized) {
      appMonitor.onExternalPackageObserved(pkg)
    }
    LiveSessionState.setActivePlatform(platform)

    if (
      !LiveSessionState.state.value.isOverlayRunning &&
        PermissionHelper.hasOverlayPermission(this) &&
        (settings.floatingWidgetEnabled || settings.isBlockingEnabledForDate(platform, todayKey))
    ) {
      OverlayService.ensureStarted(this)
    }

    ensureTickLoopRunning()

    val eventType = event?.eventType
    val nowElapsed = SystemClock.elapsedRealtime()
    val isHighPriority =
      platformChanged ||
        eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
        eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED
    if (!isHighPriority && nowElapsed - lastContentScanElapsedMs < CONTENT_SCAN_THROTTLE_MS) {
      return
    }
    lastContentScanElapsedMs = nowElapsed

    val detection = detectCurrentWindow(platform)
    handleDetection(platform, detection)
  }

  private fun detectCurrentWindow(platform: Platform): DetectionResult {
    val metrics = resources.displayMetrics
    val snapshot =
      AccessibilityNodeMapper.toSnapshot(
        packageName = platform.packageName,
        root = rootInActiveWindow,
        screenWidth = metrics.widthPixels,
        screenHeight = metrics.heightPixels,
      )
    return when (platform) {
      Platform.INSTAGRAM -> reelDetector.detect(snapshot)
      Platform.YOUTUBE -> shortsDetector.detect(snapshot)
    }
  }

  override fun onInterrupt() {
    // Nothing to update on overlay while interrupted
  }

  override fun onDestroy() {
    tickJob?.cancel()
    if (activeInstance === this) activeInstance = null
    LiveSessionState.setAccessibilityConnected(false)
    LiveSessionState.setActivePlatform(null)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun handleDetection(
    platform: Platform,
    detection: DetectionResult,
    updateTimer: Boolean = true,
  ) {
    val app = OpenPalApplication.from(this)
    val todayKey = app.refreshCurrentDateKey()
    val settings = app.prefsManager.settings.value
    val now = System.currentTimeMillis()

    if (now < suppressBlockingUntilMs) {
      LiveSessionState.setBlockedShieldPlatform(null)
      lastShieldPlatform = null
      return
    }

    val decision =
      app.blockingCoordinator.evaluate(
        platform = platform,
        detection = detection,
        settings = settings,
        todayDateKey = todayKey,
        canDrawOverlay = PermissionHelper.hasOverlayPermission(this),
      )

    when (decision) {
      is BlockDecision.ShowShieldOverlay -> {
        if (lastShieldPlatform != decision.platform) {
          lastShieldPlatform = decision.platform
          app.prefsManager.incrementBlockedAttempts()
        }
        if (PermissionHelper.hasOverlayPermission(this) && !LiveSessionState.state.value.isOverlayRunning) {
          OverlayService.ensureStarted(this)
        }
        LiveSessionState.setBlockedShieldPlatform(decision.platform)
        persistEvents(viewTimer.onLeftTargetApp())
        return
      }
      is BlockDecision.PerformBackAction -> {
        lastShieldPlatform = null
        LiveSessionState.setBlockedShieldPlatform(null)
        if (decision.countNewBlock) app.prefsManager.incrementBlockedAttempts()
        persistEvents(viewTimer.onLeftTargetApp())
        performGlobalAction(GLOBAL_ACTION_BACK)
        return
      }
      is BlockDecision.PerformScrollPast -> {
        lastShieldPlatform = null
        LiveSessionState.setBlockedShieldPlatform(null)
        if (decision.countNewBlock) app.prefsManager.incrementBlockedAttempts()
        persistEvents(viewTimer.onLeftTargetApp())
        performSwipeUpGesture()
        return
      }
      BlockDecision.None -> {
        lastShieldPlatform = null
        LiveSessionState.setBlockedShieldPlatform(null)
      }
    }

    if (updateTimer) {
      // Run the 3-second watch rule silently; UI refreshes only when a view event is committed.
      persistEvents(viewTimer.onScreenUpdate(platform, detection))
    }
  }

  private fun reEvaluateActiveWindowBlocking() {
    val pkg = rootInActiveWindow?.packageName?.toString()
    val platform =
      Platform.fromPackageName(pkg) ?: LiveSessionState.state.value.activePlatform ?: return
    val detection = detectCurrentWindow(platform)
    handleDetection(platform = platform, detection = detection, updateTimer = false)
  }

  private fun ensureTickLoopRunning() {
    if (tickJob?.isActive == true) return
    tickJob =
      serviceScope.launch {
        while (isActive) {
          delay(TIMER_TICK_MS)

          val app = OpenPalApplication.from(this@ScreenReaderService)
          app.refreshCurrentDateKey()

          // Verify target app is still active so exiting resets timer & hides widget promptly
          val stillInTargetApp =
            if (PermissionHelper.hasUsageStatsPermission(this@ScreenReaderService)) {
              appMonitor.detectForegroundPlatform() != null
            } else {
              Platform.fromPackageName(rootInActiveWindow?.packageName?.toString()) != null
            }

          if (!stillInTargetApp) {
            onLeftAppInternal()
            break
          }

          if (
            app.prefsManager.isHardLockedToday() &&
              LiveSessionState.state.value.blockedShieldPlatform == null &&
              System.currentTimeMillis() >= suppressBlockingUntilMs
          ) {
            reEvaluateActiveWindowBlocking()
          }

          persistEvents(viewTimer.tick())
        }
      }
  }

  private fun onLeftAppInternal() {
    tickJob?.cancel()
    lastShieldPlatform = null
    if (::viewTimer.isInitialized) {
      persistEvents(viewTimer.onLeftTargetApp())
    }
    LiveSessionState.setBlockedShieldPlatform(null)
    LiveSessionState.setActivePlatform(null)
  }

  private fun persistEvents(events: List<com.openpal.detection.CountedViewEvent>) {
    if (events.isEmpty()) return
    val app = OpenPalApplication.from(this)
    serviceScope.launch(Dispatchers.IO) {
      for (event in events) {
        app.viewRepository.recordView(
          platform = event.platform,
          contentSignature = event.contentSignature,
          watchedDurationMs = event.watchedDurationMs,
          timestampMs = event.countedAtMs,
        )
      }
      val todayTotal = app.viewRepository.getTodayTotalCount()
      if (todayTotal >= AppSettings.HARD_LOCK_THRESHOLD) {
        app.prefsManager.activateHardLockForToday()
        withContext(Dispatchers.Main) { reEvaluateActiveWindowBlocking() }
      }
    }
  }

  private fun performSwipeUpGesture() {
    val metrics = resources.displayMetrics
    val centerX = metrics.widthPixels * 0.5f
    val startY = metrics.heightPixels * 0.76f
    val endY = metrics.heightPixels * 0.24f

    val path =
      Path().apply {
        moveTo(centerX, startY)
        lineTo(centerX, endY)
      }
    val stroke = GestureDescription.StrokeDescription(path, 0L, 260L)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()
    dispatchGesture(gesture, null, null)
  }

  companion object {
    private const val TIMER_TICK_MS = 250L
    private const val CONTENT_SCAN_THROTTLE_MS = 200L
    private const val LEAVE_SUPPRESSION_MS = 1600L

    @Volatile private var activeInstance: ScreenReaderService? = null

    fun requestBackFromShield() {
      val service = activeInstance ?: return
      service.suppressBlockingUntilMs = System.currentTimeMillis() + LEAVE_SUPPRESSION_MS
      service.lastShieldPlatform = null
      OpenPalApplication.from(service).blockingCoordinator.onShieldCleared()
      LiveSessionState.setBlockedShieldPlatform(null)
      service.performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun notifySnoozed() {
      activeInstance?.lastShieldPlatform = null
    }

    fun onTargetAppExited() {
      activeInstance?.onLeftAppInternal()
    }

    fun onScreenTurnedOff() {
      activeInstance?.onLeftAppInternal()
    }
  }
}
