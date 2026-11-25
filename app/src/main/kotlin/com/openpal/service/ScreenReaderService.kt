package com.openpal.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.openpal.OpenPalApplication
import com.openpal.blocking.BlockDecision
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

  override fun onServiceConnected() {
    super.onServiceConnected()
    activeInstance = this
    val app = OpenPalApplication.from(this)
    appMonitor = ForegroundAppMonitor(this)
    viewTimer = ViewTimer(thresholdMs = { app.prefsManager.settings.value.thresholdMs })

    LiveSessionState.setAccessibilityConnected(true)
    if (
      PermissionHelper.hasOverlayPermission(this) &&
        app.prefsManager.settings.value.floatingWidgetEnabled
    ) {
      OverlayService.ensureStarted(this)
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    val pkg = event?.packageName?.toString() ?: rootInActiveWindow?.packageName?.toString()
    val platform = Platform.fromPackageName(pkg) ?: return

    val app = OpenPalApplication.from(this)
    val settings = app.prefsManager.settings.value

    if (::appMonitor.isInitialized) {
      appMonitor.onExternalPackageObserved(pkg)
    }
    LiveSessionState.setActivePlatform(platform)

    if (
      PermissionHelper.hasOverlayPermission(this) &&
        (settings.floatingWidgetEnabled || settings.isBlockingEnabled(platform))
    ) {
      OverlayService.ensureStarted(this)
    }

    ensureTickLoopRunning()

    val metrics = resources.displayMetrics
    val snapshot =
      AccessibilityNodeMapper.toSnapshot(
        packageName = platform.packageName,
        root = rootInActiveWindow,
        screenWidth = metrics.widthPixels,
        screenHeight = metrics.heightPixels,
      )

    val detection =
      when (platform) {
        Platform.INSTAGRAM -> reelDetector.detect(snapshot)
        Platform.YOUTUBE -> shortsDetector.detect(snapshot)
      }

    handleDetection(platform, detection)
  }

  override fun onInterrupt() {
    LiveSessionState.setWatchState(isOnShortForm = false, progress = 0f)
  }

  override fun onDestroy() {
    tickJob?.cancel()
    if (activeInstance === this) activeInstance = null
    LiveSessionState.setAccessibilityConnected(false)
    LiveSessionState.setActivePlatform(null)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun handleDetection(platform: Platform, detection: DetectionResult) {
    val app = OpenPalApplication.from(this)
    val settings = app.prefsManager.settings.value
    val now = System.currentTimeMillis()

    if (now < suppressBlockingUntilMs) {
      LiveSessionState.setBlockedShieldPlatform(null)
      lastShieldPlatform = null
      return
    }

    when (val decision = app.blockingCoordinator.evaluate(platform, detection, settings)) {
      is BlockDecision.ShowShieldOverlay -> {
        if (lastShieldPlatform != decision.platform) {
          lastShieldPlatform = decision.platform
          app.prefsManager.incrementBlockedAttempts()
        }
        LiveSessionState.setBlockedShieldPlatform(decision.platform)
        persistEvents(viewTimer.onLeftTargetApp())
        LiveSessionState.setWatchState(isOnShortForm = false, progress = 0f)
        return
      }
      is BlockDecision.PerformBackAction -> {
        lastShieldPlatform = null
        LiveSessionState.setBlockedShieldPlatform(null)
        if (decision.countNewBlock) app.prefsManager.incrementBlockedAttempts()
        persistEvents(viewTimer.onLeftTargetApp())
        LiveSessionState.setWatchState(isOnShortForm = false, progress = 0f)
        performGlobalAction(GLOBAL_ACTION_BACK)
        return
      }
      is BlockDecision.PerformScrollPast -> {
        lastShieldPlatform = null
        LiveSessionState.setBlockedShieldPlatform(null)
        if (decision.countNewBlock) app.prefsManager.incrementBlockedAttempts()
        persistEvents(viewTimer.onLeftTargetApp())
        LiveSessionState.setWatchState(isOnShortForm = false, progress = 0f)
        performSwipeUpGesture()
        return
      }
      BlockDecision.None -> {
        lastShieldPlatform = null
        LiveSessionState.setBlockedShieldPlatform(null)
      }
    }

    val events = viewTimer.onScreenUpdate(platform, detection)
    persistEvents(events)
    val snap = viewTimer.snapshot()
    LiveSessionState.setWatchState(isOnShortForm = snap.isTracking, progress = snap.progress)
  }

  private fun ensureTickLoopRunning() {
    if (tickJob?.isActive == true) return
    tickJob =
      serviceScope.launch {
        while (isActive) {
          delay(TIMER_TICK_MS)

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

          val events = viewTimer.tick()
          persistEvents(events)
          val snap = viewTimer.snapshot()
          LiveSessionState.setWatchState(isOnShortForm = snap.isTracking, progress = snap.progress)
        }
      }
  }

  private fun onLeftAppInternal() {
    tickJob?.cancel()
    lastShieldPlatform = null
    if (::viewTimer.isInitialized) {
      persistEvents(viewTimer.onLeftTargetApp())
    }
    LiveSessionState.setWatchState(isOnShortForm = false, progress = 0f)
    LiveSessionState.setBlockedShieldPlatform(null)
    LiveSessionState.setActivePlatform(null)
  }

  private fun persistEvents(events: List<com.openpal.detection.CountedViewEvent>) {
    if (events.isEmpty()) return
    val repo = OpenPalApplication.from(this).viewRepository
    serviceScope.launch(Dispatchers.IO) {
      for (event in events) {
        repo.recordView(
          platform = event.platform,
          contentSignature = event.contentSignature,
          watchedDurationMs = event.watchedDurationMs,
          timestampMs = event.countedAtMs,
        )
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
