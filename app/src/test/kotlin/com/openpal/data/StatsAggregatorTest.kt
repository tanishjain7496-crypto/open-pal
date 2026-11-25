package com.openpal.data

import com.openpal.model.Platform
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsAggregatorTest {

  @Test
  fun buildDailySeries_fillsMissingDaysAndLabelsToday() {
    val endDate = LocalDate.of(2026, 11, 25)
    val rows =
      listOf(
        DailyPlatformCount("2026-11-23", Platform.INSTAGRAM.name, 4, 20_000L),
        DailyPlatformCount("2026-11-25", Platform.INSTAGRAM.name, 2, 12_000L),
        DailyPlatformCount("2026-11-25", Platform.YOUTUBE.name, 5, 30_000L),
      )

    val series = StatsAggregator.buildDailySeries(rows, endDate = endDate, days = 7)
    assertEquals(7, series.size)
    assertEquals("Today", series.last().label)
    assertEquals(2, series.last().instagramCount)
    assertEquals(5, series.last().youtubeCount)
    assertEquals(7, series.last().totalCount)
    assertEquals(0, series.first().totalCount)
  }

  @Test
  fun exportCsvAndJson_formatEntriesCorrectly() {
    val entries =
      listOf(
        ViewEntry(
          id = 1L,
          platform = Platform.INSTAGRAM.name,
          contentSignature = "ig_\"test\"",
          watchedDurationMs = 3_400L,
          dateKey = "2026-11-25",
          timestampMs = 1_764_000_000_000L,
        ),
      )

    val csv = StatsAggregator.exportToCsv(entries)
    assertTrue(csv.contains("INSTAGRAM,2026-11-25,3400"))
    assertTrue(csv.contains("\"ig_\"\"test\"\"\""))

    val json = StatsAggregator.exportToJson(entries)
    assertTrue(json.contains("\"platform\": \"INSTAGRAM\""))
    assertTrue(json.contains("\"watchedMs\": 3400"))
  }
}
