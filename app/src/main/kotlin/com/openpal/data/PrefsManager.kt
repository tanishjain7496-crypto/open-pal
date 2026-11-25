package com.openpal.data

import android.content.Context
import android.content.SharedPreferences
import com.openpal.model.BlockMode
import com.openpal.model.DarkThemeMode
import com.openpal.model.Platform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** User preferences and runtime toggle settings persisted locally via SharedPreferences. */
data class AppSettings(
  val blockInstagramReels: Boolean = false,
  val blockYouTubeShorts: Boolean = false,
  val blockMode: BlockMode = BlockMode.OVERLAY_SHIELD,
  val viewThresholdSeconds: Int = DEFAULT_THRESHOLD_SECONDS,
  val floatingWidgetEnabled: Boolean = true,
  val dailyLimitPerPlatform: Int = 0,
  val darkThemeMode: DarkThemeMode = DarkThemeMode.LIGHT,
  val onboardingCompleted: Boolean = false,
  val blockedAttemptsCount: Int = 0,
  val instagramSnoozeUntilMs: Long = 0L,
  val youtubeSnoozeUntilMs: Long = 0L,
  val widgetPosX: Int = DEFAULT_WIDGET_X,
  val widgetPosY: Int = DEFAULT_WIDGET_Y,
) {
  fun isBlockingEnabled(platform: Platform): Boolean =
    when (platform) {
      Platform.INSTAGRAM -> blockInstagramReels
      Platform.YOUTUBE -> blockYouTubeShorts
    }

  fun isSnoozed(platform: Platform, nowMs: Long): Boolean {
    val snoozeUntil =
      when (platform) {
        Platform.INSTAGRAM -> instagramSnoozeUntilMs
        Platform.YOUTUBE -> youtubeSnoozeUntilMs
      }
    return nowMs < snoozeUntil
  }

  val thresholdMs: Long
    get() = viewThresholdSeconds.coerceIn(1, 15) * 1000L

  companion object {
    const val DEFAULT_THRESHOLD_SECONDS = 3
    const val DEFAULT_WIDGET_X = 24
    const val DEFAULT_WIDGET_Y = 260
  }
}

class PrefsManager(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readSettings())
  val settings: StateFlow<AppSettings> = _settings.asStateFlow()

  private fun readSettings(): AppSettings {
    val blockModeName = prefs.getString(KEY_BLOCK_MODE, BlockMode.OVERLAY_SHIELD.name)
    val themeName = prefs.getString(KEY_DARK_THEME_MODE, DarkThemeMode.LIGHT.name)
    return AppSettings(
      blockInstagramReels = prefs.getBoolean(KEY_BLOCK_IG_REELS, false),
      blockYouTubeShorts = prefs.getBoolean(KEY_BLOCK_YT_SHORTS, false),
      blockMode =
        BlockMode.entries.firstOrNull { it.name == blockModeName } ?: BlockMode.OVERLAY_SHIELD,
      viewThresholdSeconds =
        prefs.getInt(KEY_VIEW_THRESHOLD_SEC, AppSettings.DEFAULT_THRESHOLD_SECONDS).coerceIn(1, 15),
      floatingWidgetEnabled = prefs.getBoolean(KEY_FLOATING_WIDGET_ENABLED, true),
      dailyLimitPerPlatform = prefs.getInt(KEY_DAILY_LIMIT, 0).coerceAtLeast(0),
      darkThemeMode =
        DarkThemeMode.entries.firstOrNull { it.name == themeName } ?: DarkThemeMode.LIGHT,
      onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false),
      blockedAttemptsCount = prefs.getInt(KEY_BLOCKED_ATTEMPTS, 0).coerceAtLeast(0),
      instagramSnoozeUntilMs = prefs.getLong(KEY_IG_SNOOZE_UNTIL, 0L),
      youtubeSnoozeUntilMs = prefs.getLong(KEY_YT_SNOOZE_UNTIL, 0L),
      widgetPosX = prefs.getInt(KEY_WIDGET_X, AppSettings.DEFAULT_WIDGET_X),
      widgetPosY = prefs.getInt(KEY_WIDGET_Y, AppSettings.DEFAULT_WIDGET_Y),
    )
  }

  fun setBlocking(platform: Platform, enabled: Boolean) {
    val key =
      when (platform) {
        Platform.INSTAGRAM -> KEY_BLOCK_IG_REELS
        Platform.YOUTUBE -> KEY_BLOCK_YT_SHORTS
      }
    prefs.edit().putBoolean(key, enabled).apply()
    _settings.update { current ->
      when (platform) {
        Platform.INSTAGRAM -> current.copy(blockInstagramReels = enabled)
        Platform.YOUTUBE -> current.copy(blockYouTubeShorts = enabled)
      }
    }
  }

  fun setBlockMode(mode: BlockMode) {
    prefs.edit().putString(KEY_BLOCK_MODE, mode.name).apply()
    _settings.update { it.copy(blockMode = mode) }
  }

  fun setViewThresholdSeconds(seconds: Int) {
    val clamped = seconds.coerceIn(1, 15)
    prefs.edit().putInt(KEY_VIEW_THRESHOLD_SEC, clamped).apply()
    _settings.update { it.copy(viewThresholdSeconds = clamped) }
  }

  fun setFloatingWidgetEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_FLOATING_WIDGET_ENABLED, enabled).apply()
    _settings.update { it.copy(floatingWidgetEnabled = enabled) }
  }

  fun setDailyLimitPerPlatform(limit: Int) {
    val sanitized = limit.coerceAtLeast(0)
    prefs.edit().putInt(KEY_DAILY_LIMIT, sanitized).apply()
    _settings.update { it.copy(dailyLimitPerPlatform = sanitized) }
  }

  fun setDarkThemeMode(mode: DarkThemeMode) {
    prefs.edit().putString(KEY_DARK_THEME_MODE, mode.name).apply()
    _settings.update { it.copy(darkThemeMode = mode) }
  }

  fun setOnboardingCompleted(completed: Boolean) {
    prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply()
    _settings.update { it.copy(onboardingCompleted = completed) }
  }

  fun incrementBlockedAttempts() {
    val next = (_settings.value.blockedAttemptsCount + 1).coerceAtLeast(1)
    prefs.edit().putInt(KEY_BLOCKED_ATTEMPTS, next).apply()
    _settings.update { it.copy(blockedAttemptsCount = next) }
  }

  fun resetBlockedAttempts() {
    prefs.edit().putInt(KEY_BLOCKED_ATTEMPTS, 0).apply()
    _settings.update { it.copy(blockedAttemptsCount = 0) }
  }

  fun snoozeBlocking(platform: Platform, untilEpochMs: Long) {
    val key =
      when (platform) {
        Platform.INSTAGRAM -> KEY_IG_SNOOZE_UNTIL
        Platform.YOUTUBE -> KEY_YT_SNOOZE_UNTIL
      }
    prefs.edit().putLong(key, untilEpochMs).apply()
    _settings.update { current ->
      when (platform) {
        Platform.INSTAGRAM -> current.copy(instagramSnoozeUntilMs = untilEpochMs)
        Platform.YOUTUBE -> current.copy(youtubeSnoozeUntilMs = untilEpochMs)
      }
    }
  }

  fun saveWidgetPosition(x: Int, y: Int) {
    prefs.edit().putInt(KEY_WIDGET_X, x).putInt(KEY_WIDGET_Y, y).apply()
    _settings.update { it.copy(widgetPosX = x, widgetPosY = y) }
  }

  private companion object {
    const val PREFS_NAME = "open_pal_prefs"
    const val KEY_BLOCK_IG_REELS = "block_ig_reels"
    const val KEY_BLOCK_YT_SHORTS = "block_yt_shorts"
    const val KEY_BLOCK_MODE = "block_mode"
    const val KEY_VIEW_THRESHOLD_SEC = "view_threshold_sec"
    const val KEY_FLOATING_WIDGET_ENABLED = "floating_widget_enabled"
    const val KEY_DAILY_LIMIT = "daily_limit"
    const val KEY_DARK_THEME_MODE = "dark_theme_mode"
    const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    const val KEY_BLOCKED_ATTEMPTS = "blocked_attempts"
    const val KEY_IG_SNOOZE_UNTIL = "ig_snooze_until"
    const val KEY_YT_SNOOZE_UNTIL = "yt_snooze_until"
    const val KEY_WIDGET_X = "widget_x"
    const val KEY_WIDGET_Y = "widget_y"
  }
}
