package com.openpal.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.openpal.ui.theme.MarigoldOrange
import com.openpal.util.PermissionHelper
import com.openpal.util.PermissionStatus

@Composable
fun OnboardingScreen(
  permissions: PermissionStatus,
  onPermissionsChanged: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onPermissionsChanged()
    }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 24.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(12.dp).size(28.dp),
        )
      }
      Spacer(Modifier.width(14.dp))
      Column {
        Text(
          text = "Welcome to OPEN PAL",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Open-source Reels & Shorts counter + blocker",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Prominent Privacy Disclosure Card
    Card(
      colors =
        CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        ),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "100% On-Device & Open Source",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
        Text(
          text =
            "OPEN PAL requests zero internet permissions. Its Accessibility Service is strictly scoped to Instagram and YouTube to detect Reels/Shorts, run the 3-second view timer, and display your optional block shield.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Text(
      text = "Required & Recommended Permissions",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
    )

    PermissionStepCard(
      icon = Icons.Rounded.Layers,
      title = "1. Display Over Other Apps (Required)",
      description =
        "Pops up the floating counter pill over Instagram and YouTube and renders the Reels/Shorts block shield.",
      granted = permissions.hasOverlayPermission,
      actionLabel = "Allow Overlay",
      onGrantClick = { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) },
    )

    PermissionStepCard(
      icon = Icons.Rounded.AccessibilityNew,
      title = "2. Accessibility Service (Required)",
      description =
        "Detects Reels and Shorts on screen so OPEN PAL can count views after 3+ seconds and trigger blocking. Open Installed Services -> OPEN PAL -> Turn On.",
      granted = permissions.hasAccessibilityPermission,
      actionLabel = "Open Accessibility",
      onGrantClick = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) },
    )

    PermissionStepCard(
      icon = Icons.Rounded.QueryStats,
      title = "3. Usage Access (Recommended)",
      description =
        "Automatically hides the floating widget the moment you leave Instagram or YouTube.",
      granted = permissions.hasUsageStatsPermission,
      actionLabel = "Allow Usage Access",
      onGrantClick = { context.startActivity(PermissionHelper.usageAccessSettingsIntent(context)) },
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      PermissionStepCard(
        icon = Icons.Rounded.Notifications,
        title = "4. Service Notification (Recommended)",
        description =
          "Keeps the floating overlay service running reliably in the background on Android 13+.",
        granted = permissions.hasNotificationPermission,
        actionLabel = "Allow Notification",
        onGrantClick = {
          notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        },
      )
    }

    Spacer(Modifier.height(4.dp))

    Button(
      onClick = onContinue,
      enabled = permissions.allCoreGranted,
      modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
      Text(
        text =
          if (permissions.allCoreGranted) "Continue to Dashboard"
          else "Grant Overlay & Accessibility to Start",
        fontWeight = FontWeight.SemiBold,
      )
    }

    // Privacy policy link — required by Google Unwanted Software Policy
    Card(
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
      ),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "By continuing you acknowledge that OPEN PAL:",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "• Stores Reels/Shorts view counts locally on your device only\n• Holds zero internet permission — no data ever leaves your device\n• Uses the Accessibility Service strictly to detect Reels/Shorts on Instagram and YouTube\n• Can be fully removed via Android Settings › Apps › OPEN PAL › Uninstall",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
          onClick = {
            context.startActivity(
              android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse("https://github.com/tanishjain7496-crypto/open-pal/blob/main/PRIVACY_POLICY.md"),
              )
            )
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("Read Full Privacy Policy")
        }
      }
    }

    Spacer(Modifier.height(4.dp))
  }
}

@Composable
private fun PermissionStepCard(
  icon: ImageVector,
  title: String,
  description: String,
  granted: Boolean,
  actionLabel: String,
  onGrantClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
      ),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (granted) MarigoldOrange else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        if (granted) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Granted",
            tint = MarigoldOrange,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (!granted) {
        FilledTonalButton(onClick = onGrantClick, modifier = Modifier.fillMaxWidth()) {
          Text(actionLabel)
        }
      } else {
        OutlinedButton(onClick = onGrantClick, modifier = Modifier.fillMaxWidth()) {
          Text("Granted — Review in Settings")
        }
      }
    }
  }
}
