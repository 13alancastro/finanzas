package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode {
  LIGHT,
  DARK,
  SYSTEM
}

private val DarkColorScheme = darkColorScheme(
  primary = CocaColaRedDark,
  onPrimary = CocaColaOnPrimaryDark,
  primaryContainer = CocaColaPrimaryContainerDark,
  onPrimaryContainer = CocaColaOnPrimaryContainerDark,
  secondary = CocaColaSecondaryDark,
  onSecondary = CocaColaOnSecondaryDark,
  secondaryContainer = CocaColaSecondaryContainerDark,
  onSecondaryContainer = CocaColaOnSecondaryContainerDark,
  tertiary = CocaColaGoldDark,
  onTertiary = CocaColaOnTertiaryDark,
  background = BackgroundDark,
  surface = SurfaceDark,
  surfaceVariant = SurfaceVariantDark,
  outline = OutlineDark
)

private val LightColorScheme = lightColorScheme(
  primary = CocaColaRedPrimary,
  onPrimary = CocaColaOnPrimary,
  primaryContainer = CocaColaPrimaryContainer,
  onPrimaryContainer = CocaColaOnPrimaryContainer,
  secondary = CocaColaSecondary,
  onSecondary = CocaColaOnSecondary,
  secondaryContainer = CocaColaSecondaryContainer,
  onSecondaryContainer = CocaColaOnSecondaryContainer,
  tertiary = CocaColaGoldTertiary,
  onTertiary = CocaColaOnTertiary,
  background = BackgroundLight,
  surface = SurfaceLight,
  surfaceVariant = SurfaceVariantLight,
  outline = OutlineLight
)

@Composable
fun MyApplicationTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit
) {
  val isDark = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val context = LocalContext.current
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> DarkColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
