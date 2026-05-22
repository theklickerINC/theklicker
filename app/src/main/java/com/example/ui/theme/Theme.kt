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

import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = LavenderPrimary,
    onPrimary = DeepVioletOnPrimary,
    primaryContainer = SoftVioletContainer,
    onPrimaryContainer = LightVioletOnContainer,
    secondary = SoftRoseTertiary,
    onSecondary = DeepPlumOnTertiary,
    secondaryContainer = DarkPlumContainer,
    onSecondaryContainer = SoftRoseOnContainer,
    tertiary = SoftRoseTertiary,
    onTertiary = DeepPlumOnTertiary,
    background = DarkBg,
    onBackground = TextMain,
    surface = DarkSurface,
    onSurface = TextMain,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextMuted,
    outline = TextBorder
  )

private val LightColorScheme = DarkColorScheme // Elegant unified dark branding for theklicker

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // We want the Sophisticated Dark theme as default always!
  dynamicColor: Boolean = false, // Set false to ensure branding is consistent
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

