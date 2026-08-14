package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = MadhiraOrangePrimary,
    onPrimary = Color.White,
    primaryContainer = MadhiraOrangeDark,
    onPrimaryContainer = MadhiraOrangeLight,
    secondary = MadhiraTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = MadhiraTealLight,
    tertiary = MadhiraIndigo,
    background = Slate900,
    surface = Slate800,
    surfaceVariant = Slate700,
    onBackground = Slate50,
    onSurface = Slate50,
    outline = Slate600
  )

private val LightColorScheme =
  lightColorScheme(
    primary = MadhiraOrangePrimary,
    onPrimary = Color.White,
    primaryContainer = MadhiraOrangeLight,
    onPrimaryContainer = MadhiraOrangeDark,
    secondary = MadhiraTeal,
    onSecondary = Color.White,
    secondaryContainer = MadhiraTealLight,
    onSecondaryContainer = Color(0xFF115E59),
    tertiary = MadhiraIndigo,
    background = Slate50,
    surface = Color.White,
    surfaceVariant = Slate100,
    onBackground = Slate900,
    onSurface = Slate900,
    onSurfaceVariant = Slate700,
    outline = Slate200
  )

@Composable
fun MadhiraOneTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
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

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  MadhiraOneTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
}

