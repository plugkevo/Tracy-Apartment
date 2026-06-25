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
    primary = MintGreen,
    onPrimary = DeepCharcoal,
    primaryContainer = DeepForestGreen,
    onPrimaryContainer = LightMint,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = SageGreenDark,
    onSecondaryContainer = LightMint,
    background = DeepCharcoal,
    onBackground = SoftCream,
    surface = Color(0xFF1E2225),
    onSurface = SoftCream,
    surfaceVariant = Color(0xFF2D3236),
    onSurfaceVariant = SoftCream.copy(alpha = 0.8f),
    error = ErrorRed,
    onError = Color.White
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DeepForestGreen,
    onPrimary = OnPrimary,
    primaryContainer = LightMint,
    onPrimaryContainer = DeepForestGreen,
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = SoftCream,
    onSecondaryContainer = DeepForestGreen,
    background = SoftCream,
    onBackground = DarkCharcoal,
    surface = PureWhite,
    onSurface = DarkCharcoal,
    surfaceVariant = SoftCream,
    onSurfaceVariant = DarkCharcoal.copy(alpha = 0.8f),
    error = ErrorRed,
    onError = Color.White
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Set dynamicColor to false by default to ensure the brand colors are always shown
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
