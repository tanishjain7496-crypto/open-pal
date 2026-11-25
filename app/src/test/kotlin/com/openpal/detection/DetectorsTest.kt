package com.openpal.detection

import com.openpal.model.Platform
import com.openpal.model.ScreenNode
import com.openpal.model.ScreenSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectorsTest {

  private val reelDetector = ReelDetector()
  private val shortsDetector = ShortsDetector()

  @Test
  fun reelDetector_detectsClipsPlayerAndIgnoresPlaybackTimestampInSignature() {
    val root1 =
      ScreenNode(
        className = "android.widget.FrameLayout",
        children =
          listOf(
            ScreenNode(
              viewIdResourceName = "com.instagram.android:id/clips_viewer_root",
              boundsRight = 1080,
              boundsBottom = 2200,
              children =
                listOf(
                  ScreenNode(
                    viewIdResourceName = "com.instagram.android:id/clips_author_username",
                    text = "@creator_one",
                  ),
                  ScreenNode(text = "0:02"),
                  ScreenNode(contentDescription = "Like"),
                  ScreenNode(contentDescription = "Comment"),
                  ScreenNode(contentDescription = "Share"),
                ),
            ),
          ),
      )

    val root2SameReelLater =
      ScreenNode(
        className = "android.widget.FrameLayout",
        children =
          listOf(
            ScreenNode(
              viewIdResourceName = "com.instagram.android:id/clips_viewer_root",
              boundsRight = 1080,
              boundsBottom = 2200,
              children =
                listOf(
                  ScreenNode(
                    viewIdResourceName = "com.instagram.android:id/clips_author_username",
                    text = "@creator_one",
                  ),
                  ScreenNode(text = "0:05"),
                  ScreenNode(contentDescription = "Like"),
                  ScreenNode(contentDescription = "Comment"),
                  ScreenNode(contentDescription = "Share"),
                ),
            ),
          ),
      )

    val result1 = reelDetector.detect(ScreenSnapshot(Platform.INSTAGRAM.packageName, root = root1))
    val result2 =
      reelDetector.detect(ScreenSnapshot(Platform.INSTAGRAM.packageName, root = root2SameReelLater))

    assertTrue(result1.isShortFormContent)
    assertTrue(result1.isFullPlayer)
    assertEquals(result1.contentSignature, result2.contentSignature)
  }

  @Test
  fun reelDetector_ignoresInstagramStories() {
    val storiesRoot =
      ScreenNode(
        children =
          listOf(
            ScreenNode(viewIdResourceName = "com.instagram.android:id/reel_viewer_progress_bar"),
            ScreenNode(contentDescription = "Story by @friend"),
          ),
      )

    val result =
      reelDetector.detect(ScreenSnapshot(Platform.INSTAGRAM.packageName, root = storiesRoot))
    assertFalse(result.isShortFormContent)
    assertFalse(result.isFullPlayer)
  }

  @Test
  fun shortsDetector_detectsFullPlayerAndIgnoresRegularWatchVideo() {
    val shortsRoot =
      ScreenNode(
        children =
          listOf(
            ScreenNode(
              viewIdResourceName = "com.google.android.youtube:id/reel_watch_fragment_root",
              boundsRight = 1080,
              boundsBottom = 2200,
              children =
                listOf(
                  ScreenNode(text = "@shorts_creator"),
                  ScreenNode(contentDescription = "Subscribe to @shorts_creator"),
                  ScreenNode(contentDescription = "Remix"),
                  ScreenNode(contentDescription = "Like this video"),
                  ScreenNode(contentDescription = "Comments"),
                ),
            ),
          ),
      )

    val shortsResult =
      shortsDetector.detect(ScreenSnapshot(Platform.YOUTUBE.packageName, root = shortsRoot))
    assertTrue(shortsResult.isShortFormContent)
    assertTrue(shortsResult.isFullPlayer)

    val regularWatchRoot =
      ScreenNode(
        children =
          listOf(
            ScreenNode(viewIdResourceName = "com.google.android.youtube:id/next_gen_watch_layout"),
            ScreenNode(viewIdResourceName = "com.google.android.youtube:id/watch_while_time_bar"),
            ScreenNode(text = "Long documentary video"),
          ),
      )

    val watchResult =
      shortsDetector.detect(ScreenSnapshot(Platform.YOUTUBE.packageName, root = regularWatchRoot))
    assertFalse(watchResult.isShortFormContent)
    assertFalse(watchResult.isFullPlayer)
  }
}
