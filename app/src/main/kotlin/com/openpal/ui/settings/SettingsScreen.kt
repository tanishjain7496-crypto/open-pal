package com.openpal.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openpal.model.BlockMode
import com.openpal.model.DarkThemeMode
import com.openpal.ui.OpenPalUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  state: OpenPalUiState,
  onToggleFloatingWidget: (Boolean) -> Unit,
  onThresholdChanged: (Int) -> Unit,
  onBlockModeSelected: (BlockMode) -> Unit,
  onDailyLimitSelected: (Int) -> Unit,
  onThemeSelected: (DarkThemeMode) -> Unit,
  onOpenPermissionsSetup: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val settings = state.settings
  val dailyLimitChoices = listOf(0, 15, 30, 50, 100)

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Floating Widget Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Floating Counter Widget",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Pop up a draggable counter pill whenever Instagram or YouTube opens",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
          checked = settings.floatingWidgetEnabled,
          onCheckedChange = onToggleFloatingWidget,
        )
      }
    }

    // 3-Second Rule Threshold
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "View Count Threshold",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${settings.viewThresholdSeconds} seconds",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text =
            "A Reel or Short counts as 1 view once watched for at least ${settings.viewThresholdSeconds}s. Quick scrolls under ${settings.viewThresholdSeconds}s are ignored.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
          value = settings.viewThresholdSeconds.toFloat(),
          onValueChange = { onThresholdChanged(it.roundToInt()) },
          valueRange = 1f..10f,
          steps = 8,
        )
      }
    }

    // Blocking Mode
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Blocking Behavior",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        BlockMode.entries.forEach { mode ->
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clickable { onBlockModeSelected(mode) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = settings.blockMode == mode,
              onClick = { onBlockModeSelected(mode) },
            )
            Spacer(Modifier.width(8.dp))
            Column {
              Text(
                text = mode.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = mode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Daily Limit
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Daily Goal per Platform",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          dailyLimitChoices.forEach { limit ->
            FilterChip(
              selected = settings.dailyLimitPerPlatform == limit,
              onClick = { onDailyLimitSelected(limit) },
              label = { Text(if (limit == 0) "Off" else "$limit") },
            )
          }
        }
      }
    }

    // Theme
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Appearance",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          DarkThemeMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.darkThemeMode == mode,
              onClick = { onThemeSelected(mode) },
              label = { Text(mode.title) },
            )
          }
        }
      }
    }

    // Permissions & Open Source Info
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Permissions & Reliability",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text =
            "Tip: On Xiaomi, Samsung, OnePlus, or Oppo devices, set Battery optimization for OPEN PAL to Unrestricted so Android doesn't pause the Accessibility Service.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onOpenPermissionsSetup, modifier = Modifier.fillMaxWidth()) {
          Text("Review Permissions Setup")
        }
        Text(
          text = "OPEN PAL v1.0.0 • Open Source (MIT License) • Zero Internet Permission",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
