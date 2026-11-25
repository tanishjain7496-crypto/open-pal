package com.openpal.blocking

import com.openpal.data.AppSettings
import com.openpal.detection.DetectionResult
import com.openpal.model.BlockMode
import com.openpal.model.Platform

sealed interface BlockDecision {
  data object None : BlockDecision

  data class ShowShieldOverlay(val platform: Platform) : BlockDecision

  data class PerformBackAction(val platform: Platform, val countNewBlock: Boolean) : BlockDecision

  data class PerformScrollPast(val platform: Platform, val countNewBlock: Boolean) : BlockDecision
}

/**
 * Evaluates whether Reels/Shorts blocking should trigger for the current screen state while
 * respecting user snooze windows and action debounce cooldowns.
 */
class BlockingCoordinator(
  private val clockMs: () -> Long = { System.currentTimeMillis() },
  private val actionCooldownMs: Long = DEFAULT_ACTION_COOLDOWN_MS,
) {
  private var lastAutomatedActionMs: Long? = null
  private var lastShieldPlatform: Platform? = null

  fun evaluate(
    platform: Platform,
    detection: DetectionResult,
    settings: AppSettings,
  ): BlockDecision {
    if (!detection.isShortFormContent || !detection.isFullPlayer) {
      lastShieldPlatform = null
      return BlockDecision.None
    }

    val now = clockMs()
    if (!settings.isBlockingEnabled(platform) || settings.isSnoozed(platform, now)) {
      lastShieldPlatform = null
      return BlockDecision.None
    }

    return when (settings.blockMode) {
      BlockMode.OVERLAY_SHIELD -> {
        lastShieldPlatform = platform
        BlockDecision.ShowShieldOverlay(platform)
      }
      BlockMode.AUTO_EXIT -> {
        val last = lastAutomatedActionMs
        val canAct = last == null || now - last >= actionCooldownMs
        if (canAct) {
          lastAutomatedActionMs = now
          BlockDecision.PerformBackAction(platform = platform, countNewBlock = true)
        } else {
          BlockDecision.None
        }
      }
      BlockMode.AUTO_SCROLL -> {
        val last = lastAutomatedActionMs
        val canAct = last == null || now - last >= actionCooldownMs
        if (canAct) {
          lastAutomatedActionMs = now
          BlockDecision.PerformScrollPast(platform = platform, countNewBlock = true)
        } else {
          BlockDecision.None
        }
      }
    }
  }

  fun onShieldCleared() {
    lastShieldPlatform = null
  }

  companion object {
    const val DEFAULT_ACTION_COOLDOWN_MS = 1400L
    const val SNOOZE_DURATION_MS = 5 * 60 * 1000L
  }
}
