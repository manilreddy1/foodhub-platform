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
    primary = FoodHubOrange,
    onPrimary = Color.White,
    primaryContainer = FoodHubOrangeDark,
    onPrimaryContainer = Color.White,
    secondary = StatusBlue,
    onSecondary = Color.White,
    background = AdminNavyDark,
    onBackground = Color.White,
    surface = AdminSurfaceDark,
    onSurface = Color.White,
    surfaceVariant = AdminCardDark,
    onSurfaceVariant = Color(0xFFCBD5E1)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = FoodHubOrange,
    onPrimary = Color.White,
    primaryContainer = FoodHubOrangeLight,
    onPrimaryContainer = FoodHubOrangeDark,
    secondary = StatusBlue,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = Color(0xFF0F172A),
    surface = LightSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569)
  )

@Composable
fun FoodHubAdminTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Keep FoodHub branding consistent
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
