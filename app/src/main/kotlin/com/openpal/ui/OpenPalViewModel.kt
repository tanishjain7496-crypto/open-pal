package com.openpal.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.openpal.data.AppSettings
import com.openpal.data.DashboardStatsBundle
import com.openpal.data.PlatformTotals
import com.openpal.data.PrefsManager
import com.openpal.data.ViewRepository
import com.openpal.data.combineStats
import com.openpal.model.BlockMode
import com.openpal.model.DarkThemeMode
import com.openpal.model.Platform
import com.openpal.service.OverlayService
import com.openpal.state.LiveRuntimeState
import com.openpal.state.LiveSessionState
import com.openpal.util.PermissionHelper
import com.openpal.util.PermissionStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimeRange(val label: String) {
  TODAY("Today"),
  WEEK("7 Days"),
  MONTH("30 Days"),
  ALL_TIME("All Time"),
}

data class OpenPalUiState(
  val settings: AppSettings = AppSettings(),
  val runtime: LiveRuntimeState = LiveRuntimeState(),
  val stats: DashboardStatsBundle = DashboardStatsBundle(),
  val permissions: PermissionStatus = PermissionStatus(),
  val selectedRange: TimeRange = TimeRange.TODAY,
  val currentDateKey: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
) {
  val selectedTotals: PlatformTotals
    get() =
      when (selectedRange) {
        TimeRange.TODAY -> stats.today
        TimeRange.WEEK -> stats.week
        TimeRange.MONTH -> stats.month
        TimeRange.ALL_TIME -> stats.allTime
      }

  /**
   * Hard lock fires once today's combined Reels + Shorts count reaches [HARD_LOCK_THRESHOLD]
   * and remains persisted for [currentDateKey] even if counters are reset.
   * Unlocks automatically at midnight when [currentDateKey] advances.
   */
  val isHardLocked: Boolean
    get() =
      stats.today.totalCount >= HARD_LOCK_THRESHOLD || settings.isHardLockedOn(currentDateKey)

  companion object {
    const val HARD_LOCK_THRESHOLD = AppSettings.HARD_LOCK_THRESHOLD
  }
}

class OpenPalViewModel(
  private val repository: ViewRepository,
  private val prefsManager: PrefsManager,
  runtimeStateFlow: StateFlow<LiveRuntimeState> = LiveSessionState.state,
  private val dateKeyFlow: StateFlow<String> = MutableStateFlow(AppSettings.currentLocalDateKey()),
) : ViewModel() {

  private val selectedRange = MutableStateFlow(TimeRange.TODAY)
  private val permissions = MutableStateFlow(PermissionStatus())

  private val statsFlow =
    combineStats(
      todayFlow = repository.observeTodayTotals(),
      weekFlow = repository.observeWeekTotals(),
      monthFlow = repository.observeMonthTotals(),
      allTimeFlow = repository.observeAllTimeTotals(),
      weeklySeriesFlow = repository.observeWeeklyDailySeries(),
    ).onEach { stats ->
      if (stats.today.totalCount >= OpenPalUiState.HARD_LOCK_THRESHOLD) {
        prefsManager.activateHardLockForToday()
      }
    }

  private val settingsAndDateFlow =
    combine(prefsManager.settings, dateKeyFlow) { settings, dateKey -> settings to dateKey }

  val uiState: StateFlow<OpenPalUiState> =
    combine(
      settingsAndDateFlow,
      runtimeStateFlow,
      permissions,
      selectedRange,
      statsFlow,
    ) { (settings, dateKey), runtime, perms, range, stats ->
      OpenPalUiState(
        settings = settings,
        runtime = runtime,
        stats = stats,
        permissions = perms,
        selectedRange = range,
        currentDateKey = dateKey,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue =
        OpenPalUiState(
          settings = prefsManager.settings.value,
          currentDateKey = dateKeyFlow.value,
        ),
    )

  fun refreshPermissions(context: Context) {
    val status = PermissionHelper.checkAll(context)
    permissions.value = status
    val settings = prefsManager.settings.value
    if (
      status.hasOverlayPermission &&
        (settings.floatingWidgetEnabled || uiState.value.isHardLocked)
    ) {
      OverlayService.ensureStarted(context)
    }
  }

  fun selectRange(range: TimeRange) {
    selectedRange.value = range
  }

  fun setBlocking(platform: Platform, enabled: Boolean) {
    // Hard lock: if locked today, blocking stays ON and cannot be disabled on any surface.
    val effectiveEnabled = if (uiState.value.isHardLocked) true else enabled
    prefsManager.setBlocking(platform, effectiveEnabled)
    if (effectiveEnabled) {
      prefsManager.snoozeBlocking(platform, 0L)
    }
  }

  fun clearSnooze(platform: Platform) {
    prefsManager.snoozeBlocking(platform, 0L)
  }

  fun setBlockMode(mode: BlockMode) {
    prefsManager.setBlockMode(mode)
  }

  fun setThresholdSeconds(seconds: Int) {
    prefsManager.setViewThresholdSeconds(seconds)
  }

  fun setFloatingWidgetEnabled(context: Context, enabled: Boolean) {
    prefsManager.setFloatingWidgetEnabled(enabled)
    if (enabled && PermissionHelper.hasOverlayPermission(context)) {
      OverlayService.ensureStarted(context)
    } else if (
      !enabled &&
        !uiState.value.isHardLocked &&
        !prefsManager.settings.value.blockInstagramReels &&
        !prefsManager.settings.value.blockYouTubeShorts
    ) {
      OverlayService.stop(context)
    }
  }

  fun setDailyLimit(limit: Int) {
    prefsManager.setDailyLimitPerPlatform(limit)
  }

  fun setDarkThemeMode(mode: DarkThemeMode) {
    prefsManager.setDarkThemeMode(mode)
  }

  fun completeOnboarding() {
    prefsManager.setOnboardingCompleted(true)
  }

  fun reopenOnboarding() {
    prefsManager.setOnboardingCompleted(false)
  }

  fun resetToday() {
    viewModelScope.launch { repository.resetToday() }
  }

  fun resetAllData() {
    viewModelScope.launch {
      repository.resetAll()
      prefsManager.resetBlockedAttempts()
    }
  }

  class Factory(
    private val repository: ViewRepository,
    private val prefsManager: PrefsManager,
    private val dateKeyFlow: StateFlow<String> = MutableStateFlow(AppSettings.currentLocalDateKey()),
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return OpenPalViewModel(
        repository = repository,
        prefsManager = prefsManager,
        dateKeyFlow = dateKeyFlow,
      ) as T
    }
  }
}
