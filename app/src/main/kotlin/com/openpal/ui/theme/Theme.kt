package com.openpal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.openpal.model.DarkThemeMode

private val WarmLightColors =
  lightColorScheme(
    primary = MarigoldOrange,
    onPrimary = Color.White,
    primaryContainer = WarmIvoryContainer,
    onPrimaryContainer = PrimaryInkText,
    secondary = SunsetOrange,
    onSecondary = Color.White,
    secondaryContainer = ApricotGold.copy(alpha = 0.25f),
    onSecondaryContainer = PrimaryInkText,
    tertiary = HoneyAmber,
    onTertiary = PrimaryInkText,
    background = WarmIvoryBackground,
    onBackground = PrimaryInkText,
    surface = WarmIvoryBackground,
    onSurface = PrimaryInkText,
    surfaceVariant = WarmIvoryContainer,
    onSurfaceVariant = SecondaryTaupeText,
    surfaceContainer = PureWhiteSurface,
    surfaceContainerLow = PureWhiteSurface,
    surfaceContainerHigh = WarmIvoryContainer,
    outline = SoftHairlineBorder,
    outlineVariant = SoftHairlineBorder,
  )

private val WarmDarkColors =
  darkColorScheme(
    primary = HoneyAmber,
    onPrimary = PrimaryInkText,
    primaryContainer = WarmEspressoContainer,
    onPrimaryContainer = WarmIvoryOnDark,
    secondary = SunsetOrange,
    onSecondary = Color.White,
    tertiary = ApricotGold,
    background = WarmEspressoBackground,
    onBackground = WarmIvoryOnDark,
    surface = WarmEspressoBackground,
    onSurface = WarmIvoryOnDark,
    surfaceVariant = WarmEspressoContainer,
    onSurfaceVariant = WarmTaupeOnDark,
    surfaceContainer = WarmEspressoSurface,
    outline = Color(0x26FFFCF5),
    outlineVariant = Color(0x1AFFFCF5),
  )

@Composable
fun OPENPALTheme(
  themeMode: DarkThemeMode = DarkThemeMode.LIGHT,
  content: @Composable () -> Unit,
) {
  val useDarkTheme =
    when (themeMode) {
      DarkThemeMode.SYSTEM -> isSystemInDarkTheme()
      DarkThemeMode.LIGHT -> false
      DarkThemeMode.DARK -> true
    }

  MaterialTheme(
    colorScheme = if (useDarkTheme) WarmDarkColors else WarmLightColors,
    typography = Typography,
    content = content,
  )
}
