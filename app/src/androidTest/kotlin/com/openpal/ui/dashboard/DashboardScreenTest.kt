package com.openpal.ui.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.openpal.data.DashboardStatsBundle
import com.openpal.data.PlatformTotals
import com.openpal.ui.OpenPalUiState
import com.openpal.ui.theme.OPENPALTheme
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun dashboard_displaysTodayCountsAndPlatformCards() {
    val state =
      OpenPalUiState(
        stats =
          DashboardStatsBundle(
            today = PlatformTotals(instagramCount = 12, youtubeCount = 5),
          ),
      )

    composeTestRule.setContent {
      OPENPALTheme {
        DashboardScreen(
          state = state,
          onSelectRange = {},
          onToggleBlock = { _, _ -> },
          onClearSnooze = {},
          onOpenSetup = {},
          onResetToday = {},
          onResetAll = {},
        )
      }
    }

    composeTestRule.onNodeWithText("17").assertExists()
    composeTestRule.onNodeWithText("Instagram Reels").assertExists()
    composeTestRule.onNodeWithText("YouTube Shorts").assertExists()
  }
}
