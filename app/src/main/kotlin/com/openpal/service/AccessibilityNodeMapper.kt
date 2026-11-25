package com.openpal.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.openpal.model.ScreenNode
import com.openpal.model.ScreenSnapshot

/** Converts live Android [AccessibilityNodeInfo] trees into bounded immutable [ScreenSnapshot]s. */
object AccessibilityNodeMapper {
  private const val MAX_DEPTH = 14
  private const val MAX_NODES = 240

  fun toSnapshot(
    packageName: String,
    root: AccessibilityNodeInfo?,
    screenWidth: Int,
    screenHeight: Int,
  ): ScreenSnapshot {
    if (root == null) {
      return ScreenSnapshot(
        packageName = packageName,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        root = null,
      )
    }
    var count = 0
    val mappedRoot = mapNode(root, depth = 0, counter = { count++ < MAX_NODES })
    return ScreenSnapshot(
      packageName = packageName,
      screenWidth = screenWidth,
      screenHeight = screenHeight,
      root = mappedRoot,
    )
  }

  private fun mapNode(
    node: AccessibilityNodeInfo,
    depth: Int,
    counter: () -> Boolean,
  ): ScreenNode? {
    if (depth > MAX_DEPTH || !counter()) return null

    val rect = Rect()
    node.getBoundsInScreen(rect)

    val childCount = node.childCount
    val mappedChildren =
      if (depth < MAX_DEPTH && childCount > 0) {
        val list = ArrayList<ScreenNode>(childCount.coerceAtMost(24))
        for (i in 0 until childCount) {
          val child = node.getChild(i) ?: continue
          val mapped = mapNode(child, depth + 1, counter)
          if (mapped != null) list.add(mapped)
        }
        list
      } else {
        emptyList()
      }

    return ScreenNode(
      className = node.className?.toString().orEmpty(),
      viewIdResourceName = node.viewIdResourceName.orEmpty(),
      text = node.text?.toString().orEmpty(),
      contentDescription = node.contentDescription?.toString().orEmpty(),
      isVisibleToUser = node.isVisibleToUser,
      isScrollable = node.isScrollable,
      isSelected = node.isSelected,
      boundsLeft = rect.left,
      boundsTop = rect.top,
      boundsRight = rect.right,
      boundsBottom = rect.bottom,
      children = mappedChildren,
    )
  }
}
