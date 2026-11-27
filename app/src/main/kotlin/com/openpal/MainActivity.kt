package com.openpal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openpal.ui.OpenPalViewModel
import com.openpal.ui.dashboard.DashboardScreen
import com.openpal.ui.onboarding.OnboardingScreen
import com.openpal.ui.settings.SettingsScreen
import com.openpal.ui.theme.OPENPALTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val app = OpenPalApplication.from(this)
    setContent {
      val viewModel: OpenPalViewModel =
        viewModel(
          factory = OpenPalViewModel.Factory(app.viewRepository, app.prefsManager, app.currentDateKey),
        )
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      val context = LocalContext.current
      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            app.refreshCurrentDateKey()
            viewModel.refreshPermissions(context)
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      OPENPALTheme(themeMode = uiState.settings.darkThemeMode) {
        OpenPalRoot(viewModel = viewModel)
      }
    }
  }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
  DASHBOARD("Dashboard", Icons.Rounded.Dashboard),
  SETTINGS("Settings", Icons.Rounded.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpenPalRoot(viewModel: OpenPalViewModel) {
  val context = LocalContext.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }

  if (!state.settings.onboardingCompleted) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
      OnboardingScreen(
        permissions = state.permissions,
        onPermissionsChanged = { viewModel.refreshPermissions(context) },
        onContinue = {
          viewModel.completeOnboarding()
          viewModel.refreshPermissions(context)
        },
        modifier = Modifier.padding(innerPadding),
      )
    }
    return
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      CenterAlignedTopAppBar(
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
        title = {
          Text(
            text = if (currentTab == AppTab.DASHBOARD) "OPEN PAL" else "Settings",
            fontWeight = FontWeight.Bold,
          )
        },
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
      ) {
        AppTab.entries.forEach { tab ->
          NavigationBarItem(
            selected = currentTab == tab,
            onClick = { currentTab = tab },
            icon = { Icon(tab.icon, contentDescription = tab.label) },
            label = { Text(tab.label) },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
              ),
          )
        }
      }
    },
  ) { innerPadding ->
    when (currentTab) {
      AppTab.DASHBOARD ->
        DashboardScreen(
          state = state,
          onSelectRange = viewModel::selectRange,
          onToggleBlock = viewModel::setBlocking,
          onClearSnooze = viewModel::clearSnooze,
          onOpenSetup = viewModel::reopenOnboarding,
          onResetToday = viewModel::resetToday,
          onResetAll = viewModel::resetAllData,
          modifier = Modifier.padding(innerPadding),
        )
      AppTab.SETTINGS ->
        SettingsScreen(
          state = state,
          onToggleFloatingWidget = { enabled ->
            viewModel.setFloatingWidgetEnabled(context, enabled)
          },
          onThresholdChanged = viewModel::setThresholdSeconds,
          onBlockModeSelected = viewModel::setBlockMode,
          onDailyLimitSelected = viewModel::setDailyLimit,
          onThemeSelected = viewModel::setDarkThemeMode,
          onOpenPermissionsSetup = viewModel::reopenOnboarding,
          onClearAllData = viewModel::resetAllData,
          modifier = Modifier.padding(innerPadding),
        )
    }
  }
}
