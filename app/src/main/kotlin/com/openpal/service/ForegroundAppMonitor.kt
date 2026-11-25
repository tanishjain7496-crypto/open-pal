package com.openpal.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.PowerManager
import com.openpal.model.Platform
import com.openpal.util.PermissionHelper

/**
 * Determines whether Instagram or YouTube is currently the active foreground app using
 * [UsageStatsManager]. Ignores transient system overlays (SystemUI / keyboards) so the floating
 * widget does not flicker when notifications or keyboards appear.
 */
class ForegroundAppMonitor(private val context: Context) {
  private var lastKnownPackage: String? = null

  fun detectForegroundPlatform(): Platform? {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (powerManager != null && !powerManager.isInteractive) {
      lastKnownPackage = null
      return null
    }

    if (!PermissionHelper.hasUsageStatsPermission(context)) {
      return Platform.fromPackageName(lastKnownPackage)
    }

    val usageStatsManager =
      context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        ?: return Platform.fromPackageName(lastKnownPackage)

    val now = System.currentTimeMillis()
    val windowStart = now - EVENT_LOOKBACK_MS
    val events = usageStatsManager.queryEvents(windowStart, now)
    val event = UsageEvents.Event()

    var latestPackage: String? = null
    var latestTimestamp = 0L

    while (events.hasNextEvent()) {
      events.getNextEvent(event)
      @Suppress("DEPRECATION")
      val legacyForeground = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
      val isForegroundTransition =
        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED || legacyForeground
      if (isForegroundTransition && event.timeStamp >= latestTimestamp) {
        val pkg = event.packageName
        if (!pkg.isNullOrBlank() && !isTransientSystemPackage(pkg)) {
          latestPackage = pkg
          latestTimestamp = event.timeStamp
        }
      }
    }

    if (latestPackage != null) {
      lastKnownPackage = latestPackage
      return Platform.fromPackageName(latestPackage)
    }

    // Fallback: inspect lastTimeUsed in recent usage stats if no transition occurred recently
    if (lastKnownPackage == null) {
      val stats =
        usageStatsManager.queryUsageStats(
          UsageStatsManager.INTERVAL_DAILY,
          now - STATS_FALLBACK_MS,
          now,
        )
      val topPkg =
        stats
          ?.asSequence()
          ?.filter { !isTransientSystemPackage(it.packageName) }
          ?.maxByOrNull { it.lastTimeUsed }
          ?.packageName
      if (topPkg != null) {
        lastKnownPackage = topPkg
      }
    }

    return Platform.fromPackageName(lastKnownPackage)
  }

  fun onExternalPackageObserved(packageName: String?) {
    if (!packageName.isNullOrBlank() && !isTransientSystemPackage(packageName)) {
      lastKnownPackage = packageName
    }
  }

  private fun isTransientSystemPackage(packageName: String): Boolean {
    return packageName == "com.android.systemui" ||
      packageName.contains("inputmethod", ignoreCase = true) ||
      packageName.contains("keyboard", ignoreCase = true)
  }

  private companion object {
    const val EVENT_LOOKBACK_MS = 10_000L
    const val STATS_FALLBACK_MS = 60_000L
  }
}
