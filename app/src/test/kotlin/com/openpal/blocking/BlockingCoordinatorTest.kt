package com.openpal.blocking

import com.openpal.data.AppSettings
import com.openpal.detection.DetectionResult
import com.openpal.model.BlockMode
import com.openpal.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockingCoordinatorTest {

  private val activePlayerDetection =
    DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "sig_1")

  @Test
  fun disabledOrSnoozed_returnsNone() {
    var nowMs = 10_000L
    val coordinator = BlockingCoordinator(clockMs = { nowMs })

    val disabledSettings = AppSettings(blockInstagramReels = false)
    assertEquals(
      BlockDecision.None,
      coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, disabledSettings),
    )

    val snoozedSettings =
      AppSettings(blockInstagramReels = true, instagramSnoozeUntilMs = nowMs + 60_000L)
    assertEquals(
      BlockDecision.None,
      coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, snoozedSettings),
    )
  }

  @Test
  fun overlayShieldMode_returnsShowShieldOverlay() {
    val coordinator = BlockingCoordinator(clockMs = { 5_000L })
    val settings =
      AppSettings(blockYouTubeShorts = true, blockMode = BlockMode.OVERLAY_SHIELD)

    val decision = coordinator.evaluate(Platform.YOUTUBE, activePlayerDetection, settings)
    assertEquals(BlockDecision.ShowShieldOverlay(Platform.YOUTUBE), decision)
  }

  @Test
  fun autoExitMode_enforcesCooldownBetweenBackActions() {
    var nowMs = 1_000L
    val coordinator = BlockingCoordinator(clockMs = { nowMs }, actionCooldownMs = 1_400L)
    val settings = AppSettings(blockInstagramReels = true, blockMode = BlockMode.AUTO_EXIT)

    val first = coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, settings)
    assertTrue(first is BlockDecision.PerformBackAction)

    nowMs += 500L
    val throttled = coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, settings)
    assertEquals(BlockDecision.None, throttled)

    nowMs += 1_000L
    val second = coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, settings)
    assertTrue(second is BlockDecision.PerformBackAction)
  }

  @Test
  fun hardLockedDate_forcesBlockingEvenWhenPlatformTogglesOffAndSnoozed() {
    val nowMs = 50_000L
    val coordinator = BlockingCoordinator(clockMs = { nowMs })
    val lockedDate = "2026-11-27"
    val settings =
      AppSettings(
        blockInstagramReels = false,
        blockYouTubeShorts = false,
        instagramSnoozeUntilMs = nowMs + 120_000L,
        youtubeSnoozeUntilMs = nowMs + 120_000L,
        blockMode = BlockMode.OVERLAY_SHIELD,
        hardLockedDateKey = lockedDate,
      )

    assertEquals(
      BlockDecision.ShowShieldOverlay(Platform.INSTAGRAM),
      coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, settings, todayDateKey = lockedDate),
    )
    assertEquals(
      BlockDecision.ShowShieldOverlay(Platform.YOUTUBE),
      coordinator.evaluate(Platform.YOUTUBE, activePlayerDetection, settings, todayDateKey = lockedDate),
    )

    // Unlocks once the calendar day rolls over
    assertEquals(
      BlockDecision.None,
      coordinator.evaluate(Platform.INSTAGRAM, activePlayerDetection, settings, todayDateKey = "2026-11-28"),
    )
  }

  @Test
  fun overlayShieldWithoutOverlayPermission_fallsBackToPerformBackAction() {
    val coordinator = BlockingCoordinator(clockMs = { 5_000L })
    val settings = AppSettings(blockMode = BlockMode.OVERLAY_SHIELD, hardLockedDateKey = "2026-11-27")

    val decision =
      coordinator.evaluate(
        platform = Platform.YOUTUBE,
        detection = activePlayerDetection,
        settings = settings,
        todayDateKey = "2026-11-27",
        canDrawOverlay = false,
      )
    assertTrue(decision is BlockDecision.PerformBackAction)
  }
}
