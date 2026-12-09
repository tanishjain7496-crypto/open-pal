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
  val blockedShieldPlatform: Platform? = null,
  val widgetTemporarilyDismissedForApp: Platform? = null,
  val lastStatusMessage: String = "Waiting for Instagram or YouTube",
)

object LiveSessionState {
  private val _state = MutableStateFlow(LiveRuntimeState())
  val state: StateFlow<LiveRuntimeState> = _state.asStateFlow()

  fun setAccessibilityConnected(connected: Boolean) {
    if (_state.value.isAccessibilityConnected == connected) return
    _state.update {
      it.copy(
        isAccessibilityConnected = connected,
        lastStatusMessage =
          if (connected) "Accessibility service connected" else "Accessibility service paused",
      )
    }
  }

  fun setOverlayRunning(running: Boolean) {
    if (_state.value.isOverlayRunning == running) return
    _state.update { it.copy(isOverlayRunning = running) }
  }

  fun setActivePlatform(platform: Platform?) {
    val current = _state.value
    if (current.activePlatform == platform) return
    _state.update { prev ->
      val changed = prev.activePlatform != platform
      prev.copy(
        activePlatform = platform,
        blockedShieldPlatform = if (platform == null) null else prev.blockedShieldPlatform,
        // Reset temporary swipe-away dismissal when the user leaves or switches target apps
        widgetTemporarilyDismissedForApp =
          if (platform == null || changed) null else prev.widgetTemporarilyDismissedForApp,
        lastStatusMessage =
          when (platform) {
            Platform.INSTAGRAM -> "Monitoring Instagram"
            Platform.YOUTUBE -> "Monitoring YouTube"
            null -> "Waiting for Instagram or YouTube"
          },
      )
    }
  }

  fun setBlockedShieldPlatform(platform: Platform?) {
    if (_state.value.blockedShieldPlatform == platform) return
    _state.update { it.copy(blockedShieldPlatform = platform) }
  }

  fun dismissWidgetUntilNextOpen(platform: Platform?) {
    _state.update { it.copy(widgetTemporarilyDismissedForApp = platform) }
  }
}
