package com.openpal.detection

import com.openpal.detection.DetectionSignatureHelper.buildStableSignature
import com.openpal.detection.DetectionSignatureHelper.normalizedDesc
import com.openpal.detection.DetectionSignatureHelper.normalizedId
import com.openpal.detection.DetectionSignatureHelper.normalizedText
import com.openpal.model.Platform
import com.openpal.model.ScreenNode
import com.openpal.model.ScreenSnapshot

/**
 * Multi-heuristic detector for Instagram Reels (`com.instagram.android`).
 *
 * Explicitly differentiates Instagram Reels (`clips_*` player / Reels UFI) from Instagram Stories
 * (`story_*` / `reel_viewer_progress_bar`) and normal photo feed posts.
 */
class ReelDetector : ShortFormDetector {
  override val platform: Platform = Platform.INSTAGRAM

  override fun detect(snapshot: ScreenSnapshot): DetectionResult {
    if (snapshot.packageName != Platform.INSTAGRAM.packageName) return DetectionResult.NONE
    val nodes = snapshot.flattenNodes()
    if (nodes.isEmpty()) return DetectionResult.NONE

    var hasClipsPlayerId = false
    var hasStoriesIndicator = false
    var hasReelsTabSelected = false
    var hasFullScreenVideoContainer = false
    var hasLikeDesc = false
    var hasCommentDesc = false
    var hasShareDesc = false
    var hasReelLabel = false
    var hasSuggestedReelsShelf = false

    val signatureTokens = ArrayList<String>(8)

    for (node in nodes) {
      if (!node.isVisibleToUser) continue
      val id = node.normalizedId()
      val desc = node.normalizedDesc()
      val text = node.normalizedText()

      // Exclude Instagram Stories viewer so Stories are never miscounted as Reels
      if (STORY_IDS.any { id.contains(it) } || desc.contains("story by") || text == "your story") {
        hasStoriesIndicator = true
      }

      if (CLIPS_PLAYER_IDS.any { id.contains(it) }) {
        hasClipsPlayerId = true
      }

      if (
        (id.contains("clips_tab") || desc == "reels" || text == "reels") && node.isSelected
      ) {
        hasReelsTabSelected = true
      }

      if (
        desc.contains("reel by") ||
          desc.contains("original audio") ||
          desc.contains("remix this reel") ||
          text.contains("original audio")
      ) {
        hasReelLabel = true
      }

      if (text == "suggested reels" || desc.contains("suggested reels")) {
        hasSuggestedReelsShelf = true
      }

      if (desc == "like" || desc.startsWith("like ") || id.contains("like_button")) {
        hasLikeDesc = true
      }
      if (desc == "comment" || desc.startsWith("comment") || id.contains("comment_button")) {
        hasCommentDesc = true
      }
      if (
        desc == "share" ||
          desc.startsWith("share") ||
          desc.startsWith("send") ||
          id.contains("direct_share")
      ) {
        hasShareDesc = true
      }

      if (
        (node.className.contains("ViewPager", ignoreCase = true) ||
          node.className.contains("Video", ignoreCase = true) ||
          id.contains("video_container") ||
          id.contains("clips_media")) &&
          node.height >= (snapshot.screenHeight * 0.62f) &&
          node.width >= (snapshot.screenWidth * 0.75f)
      ) {
        hasFullScreenVideoContainer = true
      }

      collectInstagramSignatureToken(node, id, desc, text, signatureTokens)
    }

    val hasActionColumn = hasLikeDesc && hasCommentDesc && hasShareDesc
    val isClipsPlayer =
      when {
        hasClipsPlayerId && !hasStoriesIndicator -> true
        hasReelsTabSelected && hasFullScreenVideoContainer -> true
        hasReelLabel && hasActionColumn && !hasStoriesIndicator -> true
        hasFullScreenVideoContainer && hasActionColumn && !hasStoriesIndicator -> true
        else -> false
      }

    if (isClipsPlayer) {
      val signal =
        when {
          hasClipsPlayerId -> "ig_clips_id"
          hasReelsTabSelected -> "ig_reels_tab_player"
          hasReelLabel -> "ig_reel_label_ufi"
          else -> "ig_fullscreen_ufi"
        }
      return DetectionResult(
        isShortFormContent = true,
        isFullPlayer = true,
        contentSignature = buildStableSignature("ig_reel", signatureTokens),
        matchedSignal = signal,
      )
    }

    if (hasSuggestedReelsShelf && !hasStoriesIndicator) {
      return DetectionResult(
        isShortFormContent = true,
        isFullPlayer = false,
        contentSignature = "ig_feed_reels_shelf",
        matchedSignal = "ig_suggested_reels",
      )
    }

    return DetectionResult.NONE
  }

  private fun collectInstagramSignatureToken(
    node: ScreenNode,
    id: String,
    desc: String,
    text: String,
    out: MutableList<String>,
  ) {
    if (desc.contains("reel by")) {
      out.add(node.contentDescription)
    } else if (
      id.contains("clips_author") ||
        id.contains("username") ||
        id.contains("caption") ||
        id.contains("audio")
    ) {
      if (node.text.isNotBlank()) out.add(node.text)
      else if (node.contentDescription.isNotBlank()) out.add(node.contentDescription)
    } else if (text.startsWith("@") && text.length > 2) {
      out.add(node.text)
    }
  }

  private companion object {
    val CLIPS_PLAYER_IDS =
      listOf(
        "clips_viewer",
        "clips_video_container",
        "clips_media_container",
        "clips_author",
        "clips_caption",
        "clips_ufi",
        "clips_pager",
        "clips_swipe_refresh",
      )

    val STORY_IDS =
      listOf(
        "reel_viewer_progress",
        "stories_tray",
        "story_player",
        "segmented_progress_bar",
      )
  }
}
