package com.openpal.util

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.openpal.service.ScreenReaderService

/** Snapshot of all runtime/special permissions required by OPEN PAL. */
data class PermissionStatus(
  val hasOverlayPermission: Boolean = false,
  val hasAccessibilityPermission: Boolean = false,
  val hasUsageStatsPermission: Boolean = false,
  val hasNotificationPermission: Boolean = true,
) {
  val allCoreGranted: Boolean
    get() = hasOverlayPermission && hasAccessibilityPermission

  val allRecommendedGranted: Boolean
    get() = allCoreGranted && hasUsageStatsPermission && hasNotificationPermission
}

object PermissionHelper {
  fun checkAll(context: Context): PermissionStatus =
    PermissionStatus(
      hasOverlayPermission = hasOverlayPermission(context),
      hasAccessibilityPermission = isAccessibilityServiceEnabled(context),
      hasUsageStatsPermission = hasUsageStatsPermission(context),
      hasNotificationPermission = hasNotificationPermission(context),
    )

  fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

  fun hasUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        @Suppress("DEPRECATION")
        appOps.unsafeCheckOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
          AppOpsManager.OPSTR_GET_USAGE_STATS,
          Process.myUid(),
          context.packageName,
        )
      }
    return mode == AppOpsManager.MODE_ALLOWED
  }

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expectedComponent = ComponentName(context, ScreenReaderService::class.java)
    val am =
      context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    if (am != null) {
      val enabledServices =
        am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
      val matched =
        enabledServices.any { info ->
          val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
          serviceInfo.packageName == expectedComponent.packageName &&
            serviceInfo.name == expectedComponent.className
        }
      if (matched) return true
    }

    val settingValue =
      Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false
    val fullName = expectedComponent.flattenToString()
    val shortName = expectedComponent.flattenToShortString()
    return settingValue.split(':').any { entry ->
      entry.equals(fullName, ignoreCase = true) || entry.equals(shortName, ignoreCase = true)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun overlaySettingsIntent(context: Context): Intent =
    Intent(
      Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
      Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun accessibilitySettingsIntent(): Intent =
    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

  fun usageAccessSettingsIntent(context: Context): Intent {
    val packageIntent =
      Intent(
        Settings.ACTION_USAGE_ACCESS_SETTINGS,
        Uri.parse("package:${context.packageName}"),
      ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return if (packageIntent.resolveActivity(context.packageManager) != null) {
      packageIntent
    } else {
      Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }
}
