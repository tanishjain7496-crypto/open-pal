package com.openpal.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openpal.model.BlockMode
import com.openpal.model.DarkThemeMode
import com.openpal.ui.OpenPalUiState
import com.openpal.ui.theme.SunsetOrange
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
  onClearAllData: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val settings = state.settings
  val dailyLimitChoices = listOf(0, 15, 30, 50, 100)
  val context = LocalContext.current
  var showClearDataDialog by remember { mutableStateOf(false) }
  var showUninstallGuide by remember { mutableStateOf(false) }

  if (showClearDataDialog) {
    AlertDialog(
      onDismissRequest = { showClearDataDialog = false },
      title = { Text("Clear All Data?", fontWeight = FontWeight.Bold) },
      text = {
        Text(
          if (state.isHardLocked) {
            "This will permanently delete all Reels and Shorts view counts stored locally on your device. Settings preferences will be kept.\n\nNote: Today's 300-reel hard lock remains active until midnight even after clearing data."
          } else {
            "This will permanently delete all Reels and Shorts view counts stored locally on your device. Settings preferences will be kept. This action cannot be undone."
          },
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onClearAllData()
            showClearDataDialog = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
          ),
        ) {
          Text("Delete All Data")
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDataDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showUninstallGuide) {
    AlertDialog(
      onDismissRequest = { showUninstallGuide = false },
      title = { Text("How to Remove OPEN PAL", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Follow these steps to fully remove OPEN PAL and revert all system changes:",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            "1. Revoke Accessibility Service\n   Android Settings → Accessibility → Installed Apps → OPEN PAL → toggle OFF",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            "2. Revoke Overlay Permission\n   Android Settings → Apps → OPEN PAL → Display over other apps → toggle OFF",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            "3. Revoke Usage Access\n   Android Settings → Apps → Special App Access → Usage access → OPEN PAL → toggle OFF",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            "4. Uninstall the app\n   Android Settings → Apps → OPEN PAL → Uninstall\n   All local data is automatically deleted by Android on uninstall.",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            "No files or settings persist after uninstallation.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showUninstallGuide = false }) {
          Text("Got It")
        }
      },
    )
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (state.isHardLocked) {
      Card(
        colors = CardDefaults.cardColors(containerColor = SunsetOrange.copy(alpha = 0.14f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = SunsetOrange,
          )
          Text(
            text = "300-Reel Hard Lock Active: Instagram Reels & YouTube Shorts blocking stays locked ON until midnight.",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = SunsetOrange,
          )
        }
      }
    }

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
        // Automated-action disclosure banner shown when an automated mode is selected
        if (settings.blockMode == BlockMode.AUTO_EXIT || settings.blockMode == BlockMode.AUTO_SCROLL) {
          Card(
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
            ),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
              )
              Text(
                text = "⚡ Automated Action Active: OPEN PAL will perform gestures inside Instagram or YouTube on your behalf using the Accessibility Service you granted. This only happens while blocking is enabled.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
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

    // Data & Privacy — Policy-mandated clear data + privacy policy link
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Data & Privacy",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text =
            "OPEN PAL stores your view counts locally on this device only. No data is ever transmitted anywhere. Zero internet permission is held by this app.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = {
            context.startActivity(
              Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/tanishjain7496-crypto/open-pal/blob/main/PRIVACY_POLICY.md"))
            )
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Link, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("View Privacy Policy")
        }
        Button(
          onClick = { showClearDataDialog = true },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
          ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Delete, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Clear All Data")
        }
      }
    }

    // Permissions & Reliability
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
      }
    }

    // Uninstall / Remove App — Policy-mandated
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Remove OPEN PAL",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text =
            "To fully remove OPEN PAL and revert all accessibility, overlay, and usage-access permissions, follow the step-by-step guide.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = { showUninstallGuide = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.RemoveCircle, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("How to Uninstall")
        }
      }
    }

    // About
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "About",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        val appVersion = remember(context) {
          runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
          }.getOrNull() ?: "1.4.0"
        }
        Text(
          text = "OPEN PAL v$appVersion",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
        )
        Text(
          text = "Open Source • MIT License • Zero Internet Permission • All data stored on-device only",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = {
            context.startActivity(
              Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/tanishjain7496-crypto/open-pal"))
            )
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Link, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("View Source Code on GitHub")
        }
      }
    }

    Spacer(Modifier.height(16.dp))
  }
}
