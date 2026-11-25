package com.openpal.detection

import com.openpal.model.Platform
import com.openpal.model.ScreenNode
import com.openpal.model.ScreenSnapshot

/** Result of inspecting a single screen snapshot from Instagram or YouTube. */
data class DetectionResult(
  val isShortFormContent: Boolean,
  val isFullPlayer: Boolean,
  val contentSignature: String = "",
  val matchedSignal: String = "",
) {
  companion object {
    val NONE = DetectionResult(isShortFormContent = false, isFullPlayer = false)
  }
}

interface ShortFormDetector {
  val platform: Platform

  fun detect(snapshot: ScreenSnapshot): DetectionResult
}

internal object DetectionSignatureHelper {
  private val timestampRegex = Regex("""^\d{1,2}:\d{2}(?::\d{2})?$""")
  private val numericCounterRegex = Regex("""^[\d.,]+[KkMmBb]?$""")

  fun isVolatileMetricText(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return true
    return timestampRegex.matches(trimmed) || numericCounterRegex.matches(trimmed)
  }

  fun buildStableSignature(prefix: String, tokens: List<String>): String {
    val cleaned =
      tokens
        .asSequence()
        .map { it.trim() }
        .filter { it.length >= 2 && !isVolatileMetricText(it) }
        .distinct()
        .take(5)
        .joinToString(separator = "|")
    if (cleaned.isEmpty()) return "${prefix}_unknown"
    return "${prefix}_${cleaned.hashCode().toUInt().toString(16)}"
  }

  fun ScreenNode.normalizedId(): String = viewIdResourceName.lowercase()

  fun ScreenNode.normalizedText(): String = text.trim().lowercase()

  fun ScreenNode.normalizedDesc(): String = contentDescription.trim().lowercase()
}
