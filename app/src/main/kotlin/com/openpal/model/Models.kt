package com.openpal.model

/** Supported short-form video platforms monitored by OPEN PAL. */
enum class Platform(
  val packageName: String,
  val displayName: String,
  val contentNounPlural: String,
  val contentNounSingular: String,
) {
  INSTAGRAM(
    packageName = "com.instagram.android",
    displayName = "Instagram",
    contentNounPlural = "Reels",
    contentNounSingular = "Reel",
  ),
  YOUTUBE(
    packageName = "com.google.android.youtube",
    displayName = "YouTube",
    contentNounPlural = "Shorts",
    contentNounSingular = "Short",
  );

  companion object {
    fun fromPackageName(packageName: String?): Platform? {
      if (packageName.isNullOrBlank()) return null
      return entries.firstOrNull { it.packageName == packageName }
    }
  }
}

/** How OPEN PAL blocks Reels/Shorts when blocking is enabled for a platform. */
enum class BlockMode(val title: String, val description: String) {
  OVERLAY_SHIELD(
    title = "Overlay Shield",
    description = "Shows a full-screen block card when you open Reels or Shorts. You must tap 'Go Back' yourself — OPEN PAL performs no automated gestures.",
  ),
  AUTO_EXIT(
    title = "Auto-Exit (Back) ⚡ Automated",
    description = "OPEN PAL will automatically perform a Back button press on your behalf when it detects Reels or Shorts. This gesture is performed by the Accessibility Service you granted.",
  ),
  AUTO_SCROLL(
    title = "Auto-Scroll Past ⚡ Automated",
    description = "OPEN PAL will automatically perform a swipe-up gesture on your behalf to skip past Reels or Shorts. This gesture is performed by the Accessibility Service you granted.",
  ),
}

/** App UI theme preference. */
enum class DarkThemeMode(val title: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

/**
 * Pure-Kotlin snapshot of an accessibility node tree so screen detection and blocking logic stay
 * deterministic and unit-testable on the JVM without Android framework dependencies.
 */
data class ScreenNode(
  val className: String = "",
  val viewIdResourceName: String = "",
  val text: String = "",
  val contentDescription: String = "",
  val isVisibleToUser: Boolean = true,
  val isScrollable: Boolean = false,
  val isSelected: Boolean = false,
  val boundsLeft: Int = 0,
  val boundsTop: Int = 0,
  val boundsRight: Int = 0,
  val boundsBottom: Int = 0,
  val children: List<ScreenNode> = emptyList(),
) {
  val width: Int
    get() = (boundsRight - boundsLeft).coerceAtLeast(0)

  val height: Int
    get() = (boundsBottom - boundsTop).coerceAtLeast(0)
}

/** Snapshot of the currently visible window for a target app. */
data class ScreenSnapshot(
  val packageName: String,
  val screenWidth: Int = 1080,
  val screenHeight: Int = 2400,
  val root: ScreenNode? = null,
) {
  /** Flattens visible nodes in breadth-first order up to [maxNodes] for fast heuristic scanning. */
  fun flattenNodes(maxNodes: Int = 250): List<ScreenNode> {
    val rootNode = root ?: return emptyList()
    val result = ArrayList<ScreenNode>(64)
    val queue = ArrayDeque<ScreenNode>()
    queue.add(rootNode)
    while (queue.isNotEmpty() && result.size < maxNodes) {
      val current = queue.removeFirst()
      result.add(current)
      for (child in current.children) {
        if (result.size + queue.size >= maxNodes) break
        queue.add(child)
      }
    }
    return result
  }
}
