package com.openpal.data

import com.openpal.model.Platform
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ViewRepositoryTest {

  @Test
  fun recordView_updatesTodayTotalsAndWeeklySeries() = runTest {
    val fakeDao = FakeViewDao()
    val fixedDate = LocalDate.of(2026, 11, 25)
    val repo =
      DefaultViewRepository(
        dao = fakeDao,
        zoneProvider = { ZoneOffset.UTC },
        todayProvider = { fixedDate },
      )

    val timestamp = fixedDate.atTime(10, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    repo.recordView(Platform.INSTAGRAM, "ig_1", 3_500L, timestamp)
    repo.recordView(Platform.YOUTUBE, "yt_1", 4_200L, timestamp)

    val todayTotals = repo.observeTodayTotals().first()
    assertEquals(1, todayTotals.instagramCount)
    assertEquals(1, todayTotals.youtubeCount)
    assertEquals(2, todayTotals.totalCount)
    assertEquals(7_700L, todayTotals.totalDurationMs)
    assertEquals(2, repo.getTodayTotalCount())

    val weekly = repo.observeWeeklyDailySeries().first()
    assertEquals(7, weekly.size)
    assertEquals(2, weekly.last().totalCount)

    repo.resetToday()
    val afterReset = repo.observeTodayTotals().first()
    assertEquals(0, afterReset.totalCount)
    assertEquals(0, repo.getTodayTotalCount())
  }
}

private class FakeViewDao : ViewDao {
  private val rows = MutableStateFlow<List<ViewEntry>>(emptyList())
  private var nextId = 1L

  override suspend fun insert(entry: ViewEntry): Long {
    val assigned = entry.copy(id = nextId++)
    rows.value = rows.value + assigned
    return assigned.id
  }

  override fun observeCountsForDate(dateKey: String): Flow<List<PlatformCountSummary>> =
    rows.map { list ->
      list
        .filter { it.dateKey == dateKey }
        .groupBy { it.platform }
        .map { (platform, group) ->
          PlatformCountSummary(
            platform = platform,
            count = group.size,
            totalDurationMs = group.sumOf { it.watchedDurationMs },
          )
        }
    }

  override fun observeCountsSinceDate(startDateKey: String): Flow<List<PlatformCountSummary>> =
    rows.map { list ->
      list
        .filter { it.dateKey >= startDateKey }
        .groupBy { it.platform }
        .map { (platform, group) ->
          PlatformCountSummary(
            platform = platform,
            count = group.size,
            totalDurationMs = group.sumOf { it.watchedDurationMs },
          )
        }
    }

  override fun observeAllTimeCounts(): Flow<List<PlatformCountSummary>> =
    rows.map { list ->
      list.groupBy { it.platform }.map { (platform, group) ->
        PlatformCountSummary(
          platform = platform,
          count = group.size,
          totalDurationMs = group.sumOf { it.watchedDurationMs },
        )
      }
    }

  override fun observeDailyBreakdownSince(startDateKey: String): Flow<List<DailyPlatformCount>> =
    rows.map { list ->
      list
        .filter { it.dateKey >= startDateKey }
        .groupBy { it.dateKey to it.platform }
        .map { (key, group) ->
          DailyPlatformCount(
            dateKey = key.first,
            platform = key.second,
            count = group.size,
            totalDurationMs = group.sumOf { it.watchedDurationMs },
          )
        }
    }

  override fun observeRecentEntries(limit: Int): Flow<List<ViewEntry>> =
    rows.map { it.sortedByDescending { e -> e.timestampMs }.take(limit) }

  override suspend fun getAllEntriesOnce(): List<ViewEntry> = rows.value

  override suspend fun getTotalCountForDate(dateKey: String): Int =
    rows.value.count { it.dateKey == dateKey }

  override suspend fun deleteByDate(dateKey: String) {
    rows.value = rows.value.filterNot { it.dateKey == dateKey }
  }

  override suspend fun deleteByPlatform(platform: String) {
    rows.value = rows.value.filterNot { it.platform == platform }
  }

  override suspend fun deleteAll() {
    rows.value = emptyList()
  }
}
