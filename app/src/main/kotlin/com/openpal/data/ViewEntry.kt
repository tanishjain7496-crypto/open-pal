package com.openpal.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Persisted record of a single Reel or Short view that met the watch-duration threshold. */
@Entity(
  tableName = "view_entries",
  indices = [Index(value = ["dateKey", "platform"]), Index(value = ["timestampMs"])],
)
data class ViewEntry(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val platform: String,
  val contentSignature: String,
  val watchedDurationMs: Long,
  val dateKey: String,
  val timestampMs: Long,
)

/** Aggregate counts per platform returned by Room queries. */
data class PlatformCountSummary(
  val platform: String,
  val count: Int,
  val totalDurationMs: Long,
)

/** Daily breakdown row per platform returned by Room queries. */
data class DailyPlatformCount(
  val dateKey: String,
  val platform: String,
  val count: Int,
  val totalDurationMs: Long,
)
