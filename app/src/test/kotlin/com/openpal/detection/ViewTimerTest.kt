package com.openpal.detection

import com.openpal.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewTimerTest {

  @Test
  fun quickScrollBeforeThreeSeconds_doesNotCount() {
    var nowMs = 1_000L
    val timer = ViewTimer(thresholdMs = { 3_000L }, clockMs = { nowMs })

    val reel1 = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "ig_reel_1")
    val reel2 = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "ig_reel_2")

    assertTrue(timer.onScreenUpdate(Platform.INSTAGRAM, reel1).isEmpty())

    nowMs += 2_200L // Scrolled after 2.2s (< 3s)
    val events = timer.onScreenUpdate(Platform.INSTAGRAM, reel2)
    assertTrue(events.isEmpty())
    assertEquals(0L, timer.snapshot().elapsedMs)
  }

  @Test
  fun watchAtLeastThreeSeconds_countsOnceViaLiveTickAndNeverDuplicates() {
    var nowMs = 10_000L
    val timer = ViewTimer(thresholdMs = { 3_000L }, clockMs = { nowMs })
    val reel1 = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "ig_reel_abc")

    assertTrue(timer.onScreenUpdate(Platform.INSTAGRAM, reel1).isEmpty())

    nowMs += 2_900L
    assertTrue(timer.tick().isEmpty())
    assertFalse(timer.snapshot().alreadyCountedCurrent)

    nowMs += 150L // Total 3050ms
    val counted = timer.tick()
    assertEquals(1, counted.size)
    assertEquals(Platform.INSTAGRAM, counted[0].platform)
    assertEquals("ig_reel_abc", counted[0].contentSignature)
    assertTrue(timer.snapshot().alreadyCountedCurrent)

    // Continuing to watch or ticking again must not double-count
    nowMs += 5_000L
    assertTrue(timer.tick().isEmpty())
    assertTrue(timer.onScreenUpdate(Platform.INSTAGRAM, reel1).isEmpty())
  }

  @Test
  fun watchOverThreeSecondsAndScrollToNext_countsPreviousOnScrollIfTickMissed() {
    var nowMs = 5_000L
    val timer = ViewTimer(thresholdMs = { 3_000L }, clockMs = { nowMs })
    val short1 = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "yt_short_1")
    val short2 = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "yt_short_2")

    timer.onScreenUpdate(Platform.YOUTUBE, short1)
    nowMs += 3_400L

    val events = timer.onScreenUpdate(Platform.YOUTUBE, short2)
    assertEquals(1, events.size)
    assertEquals(Platform.YOUTUBE, events[0].platform)
    assertEquals("yt_short_1", events[0].contentSignature)
    assertEquals(3_400L, events[0].watchedDurationMs)
    assertFalse(timer.snapshot().alreadyCountedCurrent)
  }

  @Test
  fun momentaryUiOverlayWithinGracePeriod_doesNotResetTimer() {
    var nowMs = 1_000L
    val timer = ViewTimer(thresholdMs = { 3_000L }, clockMs = { nowMs }, offScreenGraceMs = 750L)
    val reel = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "ig_reel_grace")

    timer.onScreenUpdate(Platform.INSTAGRAM, reel)
    nowMs += 1_500L

    // Momentary UI transition / overlay flicker
    assertTrue(timer.onScreenUpdate(Platform.INSTAGRAM, DetectionResult.NONE).isEmpty())
    nowMs += 400L

    // Reel returns before 750ms grace expires
    assertTrue(timer.onScreenUpdate(Platform.INSTAGRAM, reel).isEmpty())
    nowMs += 1_200L // Total 3100ms since start

    val events = timer.tick()
    assertEquals(1, events.size)
  }

  @Test
  fun scrollingBackToRecentlyCountedSignature_isDeduplicated() {
    var nowMs = 1_000L
    val timer = ViewTimer(thresholdMs = { 3_000L }, clockMs = { nowMs })
    val reelA = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "ig_reel_A")
    val reelB = DetectionResult(isShortFormContent = true, isFullPlayer = true, contentSignature = "ig_reel_B")

    timer.onScreenUpdate(Platform.INSTAGRAM, reelA)
    nowMs += 3_200L
    assertEquals(1, timer.tick().size)

    // Swipe to B briefly then back to A
    timer.onScreenUpdate(Platform.INSTAGRAM, reelB)
    nowMs += 1_000L
    timer.onScreenUpdate(Platform.INSTAGRAM, reelA)
    nowMs += 4_000L
    assertTrue(timer.tick().isEmpty())
  }
}
