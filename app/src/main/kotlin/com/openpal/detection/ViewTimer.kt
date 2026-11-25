package com.openpal.detection

import com.openpal.model.Platform

/** Event emitted when a Reel or Short satisfies the watch-duration threshold. */
data class CountedViewEvent(
  val platform: Platform,
  val contentSignature: String,
  val watchedDurationMs: Long,
  val countedAtMs: Long,
)

/** Snapshot of timer progress used to render live feedback in the floating widget. */
data class TimerSnapshot(
  val activePlatform: Platform?,
  val isTracking: Boolean,
  val progress: Float,
  val elapsedMs: Long,
  val alreadyCountedCurrent: Boolean,
)

/**
 * Deterministic state machine enforcing the 3-second watch rule:
 * - Starts timing when a unique Reel/Short enters the viewport.
 * - Ignores short UI flickers/dialogs within [offScreenGraceMs] so comments/likes don't reset.
 * - Resets without counting if the user scrolls to a different Reel/Short or exits before
 *   [thresholdMs].
 * - Counts exactly once per item when elapsed >= [thresholdMs] (live via [tick] OR right on
 *   scroll/leave if [thresholdMs] has already been met).
 * - Deduplicates recently counted signatures in an LRU ring so minor back-and-forth scrolls don't
 *   double-count.
 */
class ViewTimer(
  private val thresholdMs: () -> Long = { DEFAULT_THRESHOLD_MS },
  private val clockMs: () -> Long = { System.currentTimeMillis() },
  private val offScreenGraceMs: Long = DEFAULT_GRACE_MS,
  private val recentDedupeCapacity: Int = 200,
) {
  private var activePlatform: Platform? = null
  private var activeSignature: String? = null
  private var startedAtMs: Long = 0L
  private var offScreenSinceMs: Long = 0L
  private var countedCurrent: Boolean = false

  private val recentCountedKeys = LinkedHashSet<String>()

  fun onScreenUpdate(platform: Platform, detection: DetectionResult): List<CountedViewEvent> {
    val now = clockMs()
    val requiredMs = thresholdMs().coerceAtLeast(500L)
    val emitted = mutableListOf<CountedViewEvent>()

    if (!detection.isShortFormContent || !detection.isFullPlayer) {
      // If user already watched past threshold before leaving player, commit once
      maybeCommitActive(now, requiredMs, emitted)
      if (activeSignature != null) {
        if (offScreenSinceMs == 0L) {
          offScreenSinceMs = now
        } else if (now - offScreenSinceMs >= offScreenGraceMs) {
          clearActive()
        }
      }
      return emitted
    }

    offScreenSinceMs = 0L
    val incomingSig = detection.contentSignature

    if (activePlatform == platform && activeSignature == incomingSig) {
      maybeCommitActive(now, requiredMs, emitted)
      return emitted
    }

    // User scrolled to a new Reel/Short (or switched platform): commit previous if >= threshold
    maybeCommitActive(now, requiredMs, emitted)

    // Start fresh timer for the newly detected item
    activePlatform = platform
    activeSignature = incomingSig
    startedAtMs = now
    countedCurrent = isRecentlyCounted(platform, incomingSig)
    return emitted
  }

  /** Periodic tick called while user remains inside Instagram/YouTube so widget updates live. */
  fun tick(): List<CountedViewEvent> {
    val now = clockMs()
    val requiredMs = thresholdMs().coerceAtLeast(500L)
    val emitted = mutableListOf<CountedViewEvent>()

    if (offScreenSinceMs > 0L) {
      maybeCommitActive(now, requiredMs, emitted)
      if (now - offScreenSinceMs >= offScreenGraceMs) {
        clearActive()
      }
      return emitted
    }

    maybeCommitActive(now, requiredMs, emitted)
    return emitted
  }

  /** Called when the user switches away from Instagram/YouTube or turns the screen off. */
  fun onLeftTargetApp(): List<CountedViewEvent> {
    val now = clockMs()
    val requiredMs = thresholdMs().coerceAtLeast(500L)
    val emitted = mutableListOf<CountedViewEvent>()
    maybeCommitActive(now, requiredMs, emitted)
    clearActive()
    return emitted
  }

  fun snapshot(): TimerSnapshot {
    val sig = activeSignature
    val platform = activePlatform
    if (sig == null || platform == null) {
      return TimerSnapshot(
        activePlatform = null,
        isTracking = false,
        progress = 0f,
        elapsedMs = 0L,
        alreadyCountedCurrent = false,
      )
    }
    val requiredMs = thresholdMs().coerceAtLeast(500L)
    val elapsed = (clockMs() - startedAtMs).coerceAtLeast(0L)
    val progress = if (countedCurrent) 1f else (elapsed.toFloat() / requiredMs.toFloat()).coerceIn(0f, 1f)
    return TimerSnapshot(
      activePlatform = platform,
      isTracking = offScreenSinceMs == 0L,
      progress = progress,
      elapsedMs = elapsed,
      alreadyCountedCurrent = countedCurrent,
    )
  }

  private fun maybeCommitActive(
    now: Long,
    requiredMs: Long,
    out: MutableList<CountedViewEvent>,
  ) {
    val platform = activePlatform ?: return
    val sig = activeSignature ?: return
    if (countedCurrent) return
    val elapsed = now - startedAtMs
    if (elapsed >= requiredMs) {
      countedCurrent = true
      recordRecentSignature(platform, sig)
      out.add(
        CountedViewEvent(
          platform = platform,
          contentSignature = sig,
          watchedDurationMs = elapsed,
          countedAtMs = now,
        )
      )
    }
  }

  private fun clearActive() {
    activePlatform = null
    activeSignature = null
    startedAtMs = 0L
    offScreenSinceMs = 0L
    countedCurrent = false
  }

  private fun dedupeKey(platform: Platform, signature: String): String = "${platform.name}:$signature"

  private fun isRecentlyCounted(platform: Platform, signature: String): Boolean {
    // Never suppress fallback "unknown" signatures because distinct clips may lack readable text
    if (signature.endsWith("_unknown")) return false
    return recentCountedKeys.contains(dedupeKey(platform, signature))
  }

  private fun recordRecentSignature(platform: Platform, signature: String) {
    if (signature.endsWith("_unknown")) return
    val key = dedupeKey(platform, signature)
    recentCountedKeys.remove(key)
    recentCountedKeys.add(key)
    while (recentCountedKeys.size > recentDedupeCapacity) {
      val oldest = recentCountedKeys.iterator().next()
      recentCountedKeys.remove(oldest)
    }
  }

  companion object {
    const val DEFAULT_THRESHOLD_MS = 3000L
    const val DEFAULT_GRACE_MS = 750L
  }
}
