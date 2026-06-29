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

private val DarkColorScheme =
  darkColorScheme(
    primary = EmeraldMint,
    secondary = EmeraldLight,
    tertiary = PointsAmber,
    background = DeepSlate,
    surface = CardSlate,
    onPrimary = DeepSlate,
    onSecondary = DeepSlate,
    onBackground = SoftWhite,
    onSurface = SoftWhite
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DarkGreen40,
    secondary = EmeraldMint,
    tertiary = PointsAmber,
    background = DarkBackgroundLight,
    surface = SoftWhite,
    onPrimary = SoftWhite,
    onSecondary = SoftWhite,
    onBackground = DeepSlate,
    onSurface = DeepSlate
  )

@Composable
fun TrashMasterTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  TrashMasterTheme(darkTheme = darkTheme, content = content)
}
