package com.openpal.state

import com.openpal.model.Platform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Live state shared across ScreenReaderService, ForegroundAppMonitor, OverlayService, and the UI.
 * Pure in-memory observable state; persisted counts live in Room DB.
 */
data class LiveRuntimeState(
  val activePlatform: Platform? = null,
  val isAccessibilityConnected: Boolean = false,
  val isOverlayRunning: Boolean = false,
  val isOnShortFormContent: Boolean = false,
  val activeWatchProgress: Float = 0f,
  val blockedShieldPlatform: Platform? = null,
  val widgetTemporarilyDismissedForApp: Platform? = null,
  val lastStatusMessage: String = "Waiting for Instagram or YouTube",
)

object LiveSessionState {
  private val _state = MutableStateFlow(LiveRuntimeState())
  val state: StateFlow<LiveRuntimeState> = _state.asStateFlow()

  fun setAccessibilityConnected(connected: Boolean) {
    _state.update {
      it.copy(
        isAccessibilityConnected = connected,
        lastStatusMessage =
          if (connected) "Accessibility service connected" else "Accessibility service paused",
      )
    }
  }

  fun setOverlayRunning(running: Boolean) {
    _state.update { it.copy(isOverlayRunning = running) }
  }

  fun setActivePlatform(platform: Platform?) {
    _state.update { current ->
      val changed = current.activePlatform != platform
      current.copy(
        activePlatform = platform,
        isOnShortFormContent = if (platform == null) false else current.isOnShortFormContent,
        activeWatchProgress = if (platform == null) 0f else current.activeWatchProgress,
        blockedShieldPlatform = if (platform == null) null else current.blockedShieldPlatform,
        // Reset temporary swipe-away dismissal when the user leaves the app
        widgetTemporarilyDismissedForApp =
          if (platform == null) null
          else if (changed) null
          else current.widgetTemporarilyDismissedForApp,
        lastStatusMessage =
          when (platform) {
            Platform.INSTAGRAM -> "Monitoring Instagram"
            Platform.YOUTUBE -> "Monitoring YouTube"
            null -> "Waiting for Instagram or YouTube"
          },
      )
    }
  }

  fun setWatchState(isOnShortForm: Boolean, progress: Float) {
    _state.update {
      it.copy(
        isOnShortFormContent = isOnShortForm,
        activeWatchProgress = progress.coerceIn(0f, 1f),
      )
    }
  }

  fun setBlockedShieldPlatform(platform: Platform?) {
    _state.update { it.copy(blockedShieldPlatform = platform) }
  }

  fun dismissWidgetUntilNextOpen(platform: Platform?) {
    _state.update { it.copy(widgetTemporarilyDismissedForApp = platform) }
  }
}
