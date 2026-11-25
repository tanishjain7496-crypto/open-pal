package com.openpal.detection

import com.openpal.detection.DetectionSignatureHelper.buildStableSignature
import com.openpal.detection.DetectionSignatureHelper.normalizedDesc
import com.openpal.detection.DetectionSignatureHelper.normalizedId
import com.openpal.detection.DetectionSignatureHelper.normalizedText
import com.openpal.model.Platform
import com.openpal.model.ScreenNode
import com.openpal.model.ScreenSnapshot

/**
 * Multi-heuristic detector for YouTube Shorts (`com.google.android.youtube`).
 *
 * Distinguishes the full-screen Shorts player from regular Watch videos and homepage/search Shorts
 * shelves.
 */
class ShortsDetector : ShortFormDetector {
  override val platform: Platform = Platform.YOUTUBE

  override fun detect(snapshot: ScreenSnapshot): DetectionResult {
    if (snapshot.packageName != Platform.YOUTUBE.packageName) return DetectionResult.NONE
    val nodes = snapshot.flattenNodes()
    if (nodes.isEmpty()) return DetectionResult.NONE

    var hasShortsPlayerId = false
    var hasRegularWatchPlayerId = false
    var hasShortsTabSelected = false
    var hasShortsShelfId = false
    var hasRemixControl = false
    var hasLikeControl = false
    var hasDislikeControl = false
    var hasCommentsControl = false
    var hasSubscribeControl = false
    var hasFullScreenVerticalContainer = false

    val signatureTokens = ArrayList<String>(8)

    for (node in nodes) {
      if (!node.isVisibleToUser) continue
      val id = node.normalizedId()
      val desc = node.normalizedDesc()
      val text = node.normalizedText()

      if (SHORTS_PLAYER_IDS.any { id.contains(it) }) {
        hasShortsPlayerId = true
      }

      if (REGULAR_WATCH_IDS.any { id.contains(it) }) {
        hasRegularWatchPlayerId = true
      }

      if (SHORTS_SHELF_IDS.any { id.contains(it) }) {
        hasShortsShelfId = true
      }

      if ((desc == "shorts" || text == "shorts") && node.isSelected) {
        hasShortsTabSelected = true
      }

      if (desc.contains("remix") || text == "remix" || id.contains("reel_pivot")) {
        hasRemixControl = true
      }
      if (desc.startsWith("like this video") || desc == "like" || id.contains("reel_like")) {
        hasLikeControl = true
      }
      if (desc.startsWith("dislike this video") || desc == "dislike") {
        hasDislikeControl = true
      }
      if (desc.contains("comments") || desc.startsWith("view comments") || id.contains("reel_comment")) {
        hasCommentsControl = true
      }
      if (desc.startsWith("subscribe to") || text == "subscribe") {
        hasSubscribeControl = true
      }

      if (
        (node.className.contains("RecyclerView", ignoreCase = true) ||
          node.className.contains("ViewPager", ignoreCase = true) ||
          id.contains("player_view")) &&
          node.height >= (snapshot.screenHeight * 0.65f) &&
          node.width >= (snapshot.screenWidth * 0.75f)
      ) {
        hasFullScreenVerticalContainer = true
      }

      collectShortsSignatureToken(node, id, desc, text, signatureTokens)
    }

    val hasShortsActionStack =
      hasRemixControl && (hasLikeControl || hasDislikeControl) && hasCommentsControl
    val isShortsPlayer =
      when {
        hasShortsPlayerId -> true
        hasShortsTabSelected && hasFullScreenVerticalContainer -> true
        hasShortsActionStack && hasFullScreenVerticalContainer && !hasRegularWatchPlayerId -> true
        hasShortsActionStack && hasSubscribeControl && !hasRegularWatchPlayerId -> true
        else -> false
      }

    if (isShortsPlayer) {
      val signal =
        when {
          hasShortsPlayerId -> "yt_shorts_id"
          hasShortsTabSelected -> "yt_shorts_tab_player"
          else -> "yt_shorts_action_stack"
        }
      return DetectionResult(
        isShortFormContent = true,
        isFullPlayer = true,
        contentSignature = buildStableSignature("yt_short", signatureTokens),
        matchedSignal = signal,
      )
    }

    if (hasShortsShelfId && !hasRegularWatchPlayerId) {
      return DetectionResult(
        isShortFormContent = true,
        isFullPlayer = false,
        contentSignature = "yt_feed_shorts_shelf",
        matchedSignal = "yt_shorts_shelf",
      )
    }

    return DetectionResult.NONE
  }

  private fun collectShortsSignatureToken(
    node: ScreenNode,
    id: String,
    desc: String,
    text: String,
    out: MutableList<String>,
  ) {
    if (desc.startsWith("subscribe to ")) {
      out.add(node.contentDescription)
    } else if (
      id.contains("reel_player_title") ||
        id.contains("reel_channel") ||
        id.contains("shorts_title") ||
        id.contains("reel_sound") ||
        id.contains("reel_multi_format")
    ) {
      if (node.text.isNotBlank()) out.add(node.text)
      else if (node.contentDescription.isNotBlank()) out.add(node.contentDescription)
    } else if (text.startsWith("@") && text.length > 2) {
      out.add(node.text)
    }
  }

  private companion object {
    val SHORTS_PLAYER_IDS =
      listOf(
        "reel_watch_fragment",
        "reel_player_page_container",
        "reel_recycler",
        "shorts_player",
        "shorts_video",
        "reel_player_underlay",
        "reel_pivot_button",
        "shorts_pivot_button",
      )

    val REGULAR_WATCH_IDS =
      listOf(
        "watch_while_time_bar",
        "next_gen_watch_layout",
        "watch_player",
        "watch_panel",
      )

    val SHORTS_SHELF_IDS = listOf("reel_shelf", "shorts_shelf")
  }
}
