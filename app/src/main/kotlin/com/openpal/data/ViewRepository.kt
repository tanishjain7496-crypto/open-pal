package com.openpal.data

import com.openpal.model.Platform
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Totals across both platforms for a time range. */
data class PlatformTotals(
  val instagramCount: Int = 0,
  val youtubeCount: Int = 0,
  val instagramDurationMs: Long = 0L,
  val youtubeDurationMs: Long = 0L,
) {
  val totalCount: Int
    get() = instagramCount + youtubeCount

  val totalDurationMs: Long
    get() = instagramDurationMs + youtubeDurationMs

  fun countFor(platform: Platform): Int =
    when (platform) {
      Platform.INSTAGRAM -> instagramCount
      Platform.YOUTUBE -> youtubeCount
    }
}

/** One calendar day of usage across Instagram and YouTube for chart & history rendering. */
data class DailyBreakdownItem(
  val dateKey: String,
  val label: String,
  val instagramCount: Int,
  val youtubeCount: Int,
  val totalDurationMs: Long,
) {
  val totalCount: Int
    get() = instagramCount + youtubeCount
}

/** Pure helper for date key formatting and aggregation math (unit-testable on JVM). */
object StatsAggregator {
  private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

  fun formatDateKey(date: LocalDate): String = date.format(dateFormatter)

  fun dateKeyFromEpoch(timestampMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(timestampMs).atZone(zoneId).toLocalDate()
    return formatDateKey(date)
  }

  fun toPlatformTotals(rows: List<PlatformCountSummary>): PlatformTotals {
    var igCount = 0
    var ytCount = 0
    var igDuration = 0L
    var ytDuration = 0L
    for (row in rows) {
      when (row.platform) {
        Platform.INSTAGRAM.name -> {
          igCount += row.count
          igDuration += row.totalDurationMs
        }
        Platform.YOUTUBE.name -> {
          ytCount += row.count
          ytDuration += row.totalDurationMs
        }
      }
    }
    return PlatformTotals(
      instagramCount = igCount,
      youtubeCount = ytCount,
      instagramDurationMs = igDuration,
      youtubeDurationMs = ytDuration,
    )
  }

  fun buildDailySeries(
    rows: List<DailyPlatformCount>,
    endDate: LocalDate,
    days: Int,
  ): List<DailyBreakdownItem> {
    val grouped = rows.groupBy { it.dateKey }
    val shortFormatter = DateTimeFormatter.ofPattern("EEE")
    return (days - 1 downTo 0).map { offset ->
      val date = endDate.minusDays(offset.toLong())
      val key = formatDateKey(date)
      val dayRows = grouped[key].orEmpty()
      val ig = dayRows.filter { it.platform == Platform.INSTAGRAM.name }.sumOf { it.count }
      val yt = dayRows.filter { it.platform == Platform.YOUTUBE.name }.sumOf { it.count }
      val duration = dayRows.sumOf { it.totalDurationMs }
      DailyBreakdownItem(
        dateKey = key,
        label = if (offset == 0) "Today" else date.format(shortFormatter),
        instagramCount = ig,
        youtubeCount = yt,
        totalDurationMs = duration,
      )
    }
  }

  fun exportToCsv(entries: List<ViewEntry>): String {
    val sb = StringBuilder("id,platform,date,watched_ms,timestamp_ms,signature\n")
    for (e in entries) {
      val safeSig = e.contentSignature.replace("\"", "\"\"")
      sb.append("${e.id},${e.platform},${e.dateKey},${e.watchedDurationMs},${e.timestampMs},\"$safeSig\"\n")
    }
    return sb.toString()
  }

  fun exportToJson(entries: List<ViewEntry>): String {
    val sb = StringBuilder("[\n")
    entries.forEachIndexed { idx, e ->
      val safeSig = e.contentSignature.replace("\\", "\\\\").replace("\"", "\\\"")
      sb.append(
        """  {"id": ${e.id}, "platform": "${e.platform}", "date": "${e.dateKey}", "watchedMs": ${e.watchedDurationMs}, "timestampMs": ${e.timestampMs}, "signature": "$safeSig"}"""
      )
      if (idx < entries.lastIndex) sb.append(",")
      sb.append("\n")
    }
    sb.append("]")
    return sb.toString()
  }
}

interface ViewRepository {
  fun observeTodayTotals(): Flow<PlatformTotals>

  fun observeWeekTotals(): Flow<PlatformTotals>

  fun observeMonthTotals(): Flow<PlatformTotals>

  fun observeAllTimeTotals(): Flow<PlatformTotals>

  fun observeWeeklyDailySeries(): Flow<List<DailyBreakdownItem>>

  fun observeMonthlyDailySeries(): Flow<List<DailyBreakdownItem>>

  fun observeRecentEntries(limit: Int = 50): Flow<List<ViewEntry>>

  suspend fun recordView(
    platform: Platform,
    contentSignature: String,
    watchedDurationMs: Long,
    timestampMs: Long = System.currentTimeMillis(),
  )

  suspend fun getTodayTotalCount(): Int

  suspend fun resetToday()

  suspend fun resetPlatform(platform: Platform)

  suspend fun resetAll()

  suspend fun exportCsv(): String

  suspend fun exportJson(): String
}

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultViewRepository(
  private val dao: ViewDao,
  private val zoneProvider: () -> ZoneId = { ZoneId.systemDefault() },
  private val todayProvider: () -> LocalDate = { LocalDate.now(zoneProvider()) },
  private val dateKeyFlow: Flow<String>? = null,
) : ViewRepository {

  private fun activeDateKeyFlow(): Flow<String> =
    dateKeyFlow ?: flowOf(StatsAggregator.formatDateKey(todayProvider()))

  override fun observeTodayTotals(): Flow<PlatformTotals> =
    activeDateKeyFlow().flatMapLatest { todayKey ->
      dao.observeCountsForDate(todayKey).map(StatsAggregator::toPlatformTotals)
    }

  override fun observeWeekTotals(): Flow<PlatformTotals> =
    activeDateKeyFlow().flatMapLatest { todayKey ->
      val today = LocalDate.parse(todayKey)
      val startKey = StatsAggregator.formatDateKey(today.minusDays(6))
      dao.observeCountsSinceDate(startKey).map(StatsAggregator::toPlatformTotals)
    }

  override fun observeMonthTotals(): Flow<PlatformTotals> =
    activeDateKeyFlow().flatMapLatest { todayKey ->
      val today = LocalDate.parse(todayKey)
      val startKey = StatsAggregator.formatDateKey(today.minusDays(29))
      dao.observeCountsSinceDate(startKey).map(StatsAggregator::toPlatformTotals)
    }

  override fun observeAllTimeTotals(): Flow<PlatformTotals> {
    return dao.observeAllTimeCounts().map(StatsAggregator::toPlatformTotals)
  }

  override fun observeWeeklyDailySeries(): Flow<List<DailyBreakdownItem>> =
    activeDateKeyFlow().flatMapLatest { todayKey ->
      val today = LocalDate.parse(todayKey)
      val startKey = StatsAggregator.formatDateKey(today.minusDays(6))
      dao.observeDailyBreakdownSince(startKey).map { rows ->
        StatsAggregator.buildDailySeries(rows = rows, endDate = today, days = 7)
      }
    }

  override fun observeMonthlyDailySeries(): Flow<List<DailyBreakdownItem>> =
    activeDateKeyFlow().flatMapLatest { todayKey ->
      val today = LocalDate.parse(todayKey)
      val startKey = StatsAggregator.formatDateKey(today.minusDays(29))
      dao.observeDailyBreakdownSince(startKey).map { rows ->
        StatsAggregator.buildDailySeries(rows = rows, endDate = today, days = 30)
      }
    }

  override fun observeRecentEntries(limit: Int): Flow<List<ViewEntry>> =
    dao.observeRecentEntries(limit)

  override suspend fun recordView(
    platform: Platform,
    contentSignature: String,
    watchedDurationMs: Long,
    timestampMs: Long,
  ) {
    val dateKey = StatsAggregator.dateKeyFromEpoch(timestampMs, zoneProvider())
    dao.insert(
      ViewEntry(
        platform = platform.name,
        contentSignature = contentSignature,
        watchedDurationMs = watchedDurationMs,
        dateKey = dateKey,
        timestampMs = timestampMs,
      )
    )
  }

  override suspend fun getTodayTotalCount(): Int =
    dao.getTotalCountForDate(StatsAggregator.formatDateKey(todayProvider()))

  override suspend fun resetToday() {
    dao.deleteByDate(StatsAggregator.formatDateKey(todayProvider()))
  }

  override suspend fun resetPlatform(platform: Platform) {
    dao.deleteByPlatform(platform.name)
  }

  override suspend fun resetAll() {
    dao.deleteAll()
  }

  override suspend fun exportCsv(): String = StatsAggregator.exportToCsv(dao.getAllEntriesOnce())

  override suspend fun exportJson(): String = StatsAggregator.exportToJson(dao.getAllEntriesOnce())
}

/** Combined dashboard snapshot emitted to UI screens. */
data class DashboardStatsBundle(
  val today: PlatformTotals = PlatformTotals(),
  val week: PlatformTotals = PlatformTotals(),
  val month: PlatformTotals = PlatformTotals(),
  val allTime: PlatformTotals = PlatformTotals(),
  val weeklySeries: List<DailyBreakdownItem> = emptyList(),
)

fun combineStats(
  todayFlow: Flow<PlatformTotals>,
  weekFlow: Flow<PlatformTotals>,
  monthFlow: Flow<PlatformTotals>,
  allTimeFlow: Flow<PlatformTotals>,
  weeklySeriesFlow: Flow<List<DailyBreakdownItem>>,
): Flow<DashboardStatsBundle> =
  combine(todayFlow, weekFlow, monthFlow, allTimeFlow, weeklySeriesFlow) {
    today,
    week,
    month,
    allTime,
    weeklySeries ->
    DashboardStatsBundle(
      today = today,
      week = week,
      month = month,
      allTime = allTime,
      weeklySeries = weeklySeries,
    )
  }
