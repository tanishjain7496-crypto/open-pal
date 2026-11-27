package com.openpal.ui

import com.openpal.data.AppSettings
import com.openpal.data.DashboardStatsBundle
import com.openpal.data.PlatformTotals
import com.openpal.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardLockPolicyTest {

  @Test
  fun hardLock_triggersAt300AndPersistsAfterCounterResetUntilMidnight() {
    val today = "2026-11-27"
    val tomorrow = "2026-11-28"

    val underLimit =
      OpenPalUiState(
        stats = DashboardStatsBundle(today = PlatformTotals(instagramCount = 200, youtubeCount = 99)),
        currentDateKey = today,
      )
    assertEquals(299, underLimit.stats.today.totalCount)
    assertFalse(underLimit.isHardLocked)

    val atLimit =
      OpenPalUiState(
        stats = DashboardStatsBundle(today = PlatformTotals(instagramCount = 200, youtubeCount = 100)),
        currentDateKey = today,
      )
    assertTrue(atLimit.isHardLocked)

    // After pressing Reset Counters / Clear All Data on the same day, todayTotal is 0,
    // but hardLockedDateKey remains stamped for today so unblocking stays impossible.
    val afterResetSameDay =
      OpenPalUiState(
        settings = AppSettings(hardLockedDateKey = today),
        stats = DashboardStatsBundle(today = PlatformTotals(instagramCount = 0, youtubeCount = 0)),
        currentDateKey = today,
      )
    assertTrue(afterResetSameDay.isHardLocked)
    assertTrue(afterResetSameDay.settings.isBlockingEnabledForDate(Platform.INSTAGRAM, today))
    assertTrue(afterResetSameDay.settings.isBlockingEnabledForDate(Platform.YOUTUBE, today))
    assertFalse(
      afterResetSameDay.settings
        .copy(instagramSnoozeUntilMs = 999_999L)
        .isSnoozedForDate(Platform.INSTAGRAM, 10_000L, today),
    )

    // At midnight, currentDateKey rolls over and unlocks automatically.
    val nextDay = afterResetSameDay.copy(currentDateKey = tomorrow)
    assertFalse(nextDay.isHardLocked)
    assertFalse(nextDay.settings.isHardLockedOn(tomorrow))
  }
}
