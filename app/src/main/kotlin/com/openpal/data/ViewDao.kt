package com.openpal.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ViewDao {
  @Insert
  suspend fun insert(entry: ViewEntry): Long

  @Query(
    """
    SELECT platform, COUNT(*) AS count, COALESCE(SUM(watchedDurationMs), 0) AS totalDurationMs
    FROM view_entries
    WHERE dateKey = :dateKey
    GROUP BY platform
    """
  )
  fun observeCountsForDate(dateKey: String): Flow<List<PlatformCountSummary>>

  @Query(
    """
    SELECT platform, COUNT(*) AS count, COALESCE(SUM(watchedDurationMs), 0) AS totalDurationMs
    FROM view_entries
    WHERE dateKey >= :startDateKey
    GROUP BY platform
    """
  )
  fun observeCountsSinceDate(startDateKey: String): Flow<List<PlatformCountSummary>>

  @Query(
    """
    SELECT platform, COUNT(*) AS count, COALESCE(SUM(watchedDurationMs), 0) AS totalDurationMs
    FROM view_entries
    GROUP BY platform
    """
  )
  fun observeAllTimeCounts(): Flow<List<PlatformCountSummary>>

  @Query(
    """
    SELECT dateKey, platform, COUNT(*) AS count, COALESCE(SUM(watchedDurationMs), 0) AS totalDurationMs
    FROM view_entries
    WHERE dateKey >= :startDateKey
    GROUP BY dateKey, platform
    ORDER BY dateKey ASC
    """
  )
  fun observeDailyBreakdownSince(startDateKey: String): Flow<List<DailyPlatformCount>>

  @Query("SELECT * FROM view_entries ORDER BY timestampMs DESC LIMIT :limit")
  fun observeRecentEntries(limit: Int): Flow<List<ViewEntry>>

  @Query("SELECT * FROM view_entries ORDER BY timestampMs DESC")
  suspend fun getAllEntriesOnce(): List<ViewEntry>

  @Query("SELECT COUNT(*) FROM view_entries WHERE dateKey = :dateKey")
  suspend fun getTotalCountForDate(dateKey: String): Int

  @Query("DELETE FROM view_entries WHERE dateKey = :dateKey")
  suspend fun deleteByDate(dateKey: String)

  @Query("DELETE FROM view_entries WHERE platform = :platform")
  suspend fun deleteByPlatform(platform: String)

  @Query("DELETE FROM view_entries")
  suspend fun deleteAll()
}
