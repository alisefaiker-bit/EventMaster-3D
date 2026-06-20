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
    primary = ProfessionalViolet,
    onPrimary = Color.White,
    secondary = ProfessionalVioletDark,
    background = ProfessionalBackground,
    surface = ProfessionalSurface,
    onBackground = ProfessionalOnBackground,
    onSurface = ProfessionalOnBackground
  )

private val LightColorScheme =
  lightColorScheme(
    primary = ProfessionalViolet,
    secondary = ProfessionalVioletDark,
    tertiary = Pink40,
    background = ProfessionalBackground,
    surface = ProfessionalSurface,
    onBackground = ProfessionalOnBackground,
    onSurface = ProfessionalOnBackground
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force dark-themed immersive event master look
  dynamicColor: Boolean = false, // Force custom highly-polished branding palette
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
