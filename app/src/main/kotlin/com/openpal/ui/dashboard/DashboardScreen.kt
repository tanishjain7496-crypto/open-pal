package com.openpal.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openpal.data.DailyBreakdownItem
import com.openpal.model.BrainMood
import com.openpal.model.Platform
import com.openpal.ui.OpenPalUiState
import com.openpal.ui.TimeRange
import com.openpal.ui.components.BrainPalMascot
import com.openpal.ui.theme.ApricotGold
import com.openpal.ui.theme.HoneyAmber
import com.openpal.ui.theme.MarigoldOrange
import com.openpal.ui.theme.PrimaryInkText
import com.openpal.ui.theme.SecondaryTaupeText
import com.openpal.ui.theme.SoftHairlineBorder
import com.openpal.ui.theme.SunsetOrange
import com.openpal.ui.theme.WarmYellow

@Composable
fun DashboardScreen(
  state: OpenPalUiState,
  onSelectRange: (TimeRange) -> Unit,
  onToggleBlock: (Platform, Boolean) -> Unit,
  onClearSnooze: (Platform) -> Unit,
  onOpenSetup: () -> Unit,
  onResetToday: () -> Unit,
  onResetAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showResetDialog by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    StatusBanner(
      state = state,
      onOpenSetup = onOpenSetup,
    )

    // Range Selector
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TimeRange.entries.forEach { range ->
        FilterChip(
          selected = state.selectedRange == range,
          onClick = { onSelectRange(range) },
          label = { Text(range.label, fontWeight = FontWeight.Medium) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MarigoldOrange,
              selectedLabelColor = Color.White,
            ),
        )
      }
    }

    // Hero Summary Card (controlled Warm & Bright amber-to-sunset gradient highlight)
    val totals = state.selectedTotals
    val approxSeconds =
      (totals.totalDurationMs / 1000L).coerceAtLeast(totals.totalCount * 15L)
    val approxText =
      if (approxSeconds < 60) "${approxSeconds}s"
      else "${approxSeconds / 60}m ${approxSeconds % 60}s"

    Surface(
      shape = RoundedCornerShape(24.dp),
      shadowElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier =
          Modifier
            .background(
              Brush.linearGradient(
                colors = listOf(WarmYellow.copy(alpha = 0.25f), ApricotGold.copy(alpha = 0.28f), SunsetOrange.copy(alpha = 0.16f)),
              ),
            )
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
            .padding(20.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          val mood = BrainMood.fromCount(totals.totalCount)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${state.selectedRange.label} • Brain Pal: ${mood.label}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "${totals.totalCount}",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = mood.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(12.dp))
            BrainPalMascot(mood = mood, size = 78.dp)
          }
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${state.settings.viewThresholdSeconds}s+ rule • ~$approxText",
              style = MaterialTheme.typography.labelMedium,
              color = SunsetOrange,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Blocked ${state.settings.blockedAttemptsCount}x",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Platform Control Cards
    val nowMs = System.currentTimeMillis()

    // ── Hard Lock Banner ─────────────────────────────────────────────────────
    if (state.isHardLocked) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = SunsetOrange.copy(alpha = 0.14f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = SunsetOrange,
            modifier = Modifier.size(26.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "🔒 Daily Limit Reached — Hard Locked",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = SunsetOrange,
            )
            Text(
              text = "You've watched ${state.stats.today.totalCount} Reels & Shorts today (limit: ${OpenPalUiState.HARD_LOCK_THRESHOLD}). Blocking is permanently ON until midnight. Take a break — your Brain Pal needs it! 🧠",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
    // ─────────────────────────────────────────────────────────────────────────

    PlatformCard(
      platform = Platform.INSTAGRAM,
      accentColor = MarigoldOrange,
      selectedCount = totals.instagramCount,
      todayCount = state.stats.today.instagramCount,
      dailyLimit = state.settings.dailyLimitPerPlatform,
      blockingEnabled = state.settings.blockInstagramReels,
      isSnoozed = state.settings.isSnoozed(Platform.INSTAGRAM, nowMs),
      isHardLocked = state.isHardLocked,
      onToggleBlock = { enabled -> onToggleBlock(Platform.INSTAGRAM, enabled) },
      onClearSnooze = { onClearSnooze(Platform.INSTAGRAM) },
    )

    PlatformCard(
      platform = Platform.YOUTUBE,
      accentColor = SunsetOrange,
      selectedCount = totals.youtubeCount,
      todayCount = state.stats.today.youtubeCount,
      dailyLimit = state.settings.dailyLimitPerPlatform,
      blockingEnabled = state.settings.blockYouTubeShorts,
      isSnoozed = state.settings.isSnoozed(Platform.YOUTUBE, nowMs),
      isHardLocked = state.isHardLocked,
      onToggleBlock = { enabled -> onToggleBlock(Platform.YOUTUBE, enabled) },
      onClearSnooze = { onClearSnooze(Platform.YOUTUBE) },
    )

    // 7-Day Activity Bar Chart
    WeeklyUsageChartCard(series = state.stats.weeklySeries)

    // Reset Action
    OutlinedButton(
      onClick = { showResetDialog = true },
      border = BorderStroke(1.dp, SoftHairlineBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Icon(
        imageVector = Icons.Rounded.DeleteOutline,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text("Reset Counters")
    }
  }

  if (showResetDialog) {
    AlertDialog(
      onDismissRequest = { showResetDialog = false },
      title = { Text("Reset Counters") },
      text = {
        Text(
          if (state.isHardLocked) {
            "Do you want to clear only today's counts or reset all recorded counts?\n\nNote: Today's 300-reel hard lock will stay active until midnight even after resetting counters."
          } else {
            "Do you want to clear only today's counts or reset all recorded counts?"
          },
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onResetToday()
            showResetDialog = false
          },
        ) {
          Text("Reset Today")
        }
      },
      dismissButton = {
        Row {
          TextButton(
            onClick = {
              onResetAll()
              showResetDialog = false
            },
            colors = ButtonDefaults.textButtonColors(contentColor = SunsetOrange),
          ) {
            Text("Reset All")
          }
          TextButton(onClick = { showResetDialog = false }) {
            Text("Cancel")
          }
        }
      },
    )
  }
}

@Composable
private fun StatusBanner(
  state: OpenPalUiState,
  onOpenSetup: () -> Unit,
) {
  val ready = state.permissions.allCoreGranted && state.runtime.isAccessibilityConnected
  val bgColor =
    when {
      !ready -> ApricotGold.copy(alpha = 0.18f)
      state.isHardLocked -> SunsetOrange.copy(alpha = 0.14f)
      else -> HoneyAmber.copy(alpha = 0.14f)
    }
  val iconTint = if (ready && !state.isHardLocked) MarigoldOrange else SunsetOrange

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = bgColor,
    modifier = Modifier.fillMaxWidth().clickable(enabled = !ready, onClick = onOpenSetup),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector =
          when {
            !ready -> Icons.Rounded.WarningAmber
            state.isHardLocked -> Icons.Rounded.Lock
            else -> Icons.Rounded.CheckCircle
          },
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text =
            when {
              !ready && !state.permissions.hasOverlayPermission ->
                "Overlay permission needed for floating widget"
              !ready -> "Enable Accessibility Service to read Reels/Shorts"
              state.isHardLocked -> "300-Reel Hard Lock Active • Unblock disabled today"
              state.settings.floatingWidgetEnabled ->
                "Ready • Widget pops up on Instagram & YouTube"
              else -> "Monitoring Active (Floating widget hidden)"
            },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            when {
              !ready -> "Tap Setup to finish permissions"
              state.isHardLocked -> "Instagram Reels & YouTube Shorts stay locked until midnight"
              else -> "Counting after ${state.settings.viewThresholdSeconds}s • 100% local"
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!ready) {
        TextButton(onClick = onOpenSetup) { Text("Setup") }
      }
    }
  }
}

@Composable
private fun PlatformCard(
  platform: Platform,
  accentColor: Color,
  selectedCount: Int,
  todayCount: Int,
  dailyLimit: Int,
  blockingEnabled: Boolean,
  isSnoozed: Boolean,
  isHardLocked: Boolean,
  onToggleBlock: (Boolean) -> Unit,
  onClearSnooze: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.PlayCircle,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${platform.displayName} ${platform.contentNounPlural}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "$selectedCount seen ($todayCount today)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (isHardLocked) Icons.Rounded.Lock
                          else if (blockingEnabled) Icons.Rounded.Block
                          else Icons.Rounded.Shield,
            contentDescription = if (isHardLocked) "Hard locked" else null,
            tint =
              if (isHardLocked) SunsetOrange
              else if (blockingEnabled) accentColor
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isHardLocked) "Locked" else "Block",
            style = MaterialTheme.typography.labelMedium,
            color = if (isHardLocked) SunsetOrange else MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.width(6.dp))
          Switch(
            checked = if (isHardLocked) true else blockingEnabled,
            onCheckedChange = if (isHardLocked) null else onToggleBlock,
            enabled = !isHardLocked,
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (isHardLocked) SunsetOrange else accentColor,
                disabledCheckedThumbColor = Color.White,
                disabledCheckedTrackColor = SunsetOrange.copy(alpha = 0.8f),
              ),
          )
        }
      }

      if (dailyLimit > 0) {
        val ratio = (todayCount.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Daily limit progress",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "$todayCount / $dailyLimit",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (todayCount >= dailyLimit) accentColor else PrimaryInkText,
            )
          }
          LinearProgressIndicator(
            progress = { ratio },
            color = accentColor,
            trackColor = accentColor.copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          )
        }
      }

      if (!isHardLocked && blockingEnabled && isSnoozed) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = HoneyAmber.copy(alpha = 0.16f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Snoozed temporarily",
              style = MaterialTheme.typography.labelMedium,
              color = MarigoldOrange,
            )
            TextButton(onClick = onClearSnooze) { Text("Resume Now") }
          }
        }
      }
    }
  }
}

@Composable
private fun WeeklyUsageChartCard(series: List<DailyBreakdownItem>) {
  var selectedIndex by remember(series) { mutableStateOf(series.lastIndex.coerceAtLeast(0)) }

  Card(
    shape = RoundedCornerShape(20.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Last 7 Days",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          LegendDot("Reels", MarigoldOrange)
          LegendDot("Shorts", SunsetOrange)
        }
      }

      if (series.isEmpty()) {
        Text(
          text = "No activity recorded yet.",
          style = MaterialTheme.typography.bodySmall,
          color = SecondaryTaupeText,
        )
      } else {
        val maxTotal = series.maxOfOrNull { it.totalCount }?.coerceAtLeast(1) ?: 1
        val gridLineColor = SecondaryTaupeText.copy(alpha = 0.2f)

        Canvas(
          modifier = Modifier.fillMaxWidth().height(130.dp),
        ) {
          val barSlot = size.width / series.size.toFloat()
          val barWidth = (barSlot * 0.44f).coerceAtMost(38f)

          drawLine(
            color = gridLineColor,
            start = Offset(0f, size.height - 2f),
            end = Offset(size.width, size.height - 2f),
            strokeWidth = 2f,
          )

          series.forEachIndexed { index, item ->
            val x = index * barSlot + (barSlot - barWidth) / 2f
            val totalHeight = (item.totalCount.toFloat() / maxTotal.toFloat()) * (size.height - 14f)
            if (totalHeight > 0f) {
              val igHeight =
                (item.instagramCount.toFloat() / item.totalCount.coerceAtLeast(1).toFloat()) *
                  totalHeight
              val ytHeight = totalHeight - igHeight

              if (ytHeight > 0f) {
                drawRoundRect(
                  color = SunsetOrange,
                  topLeft = Offset(x, size.height - ytHeight - 2f),
                  size = Size(barWidth, ytHeight),
                  cornerRadius = CornerRadius(6f, 6f),
                )
              }
              if (igHeight > 0f) {
                drawRoundRect(
                  color = MarigoldOrange,
                  topLeft = Offset(x, size.height - ytHeight - igHeight - 2f),
                  size = Size(barWidth, igHeight),
                  cornerRadius = CornerRadius(6f, 6f),
                )
              }
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
          series.forEachIndexed { index, item ->
            Box(
              modifier = Modifier.weight(1f).clickable { selectedIndex = index },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (index == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                color =
                  if (index == selectedIndex) MarigoldOrange
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        series.getOrNull(selectedIndex)?.let { chosen ->
          Text(
            text =
              "${chosen.dateKey}: ${chosen.instagramCount} Reels • ${chosen.youtubeCount} Shorts",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Spacer(Modifier.width(5.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall)
  }
}
