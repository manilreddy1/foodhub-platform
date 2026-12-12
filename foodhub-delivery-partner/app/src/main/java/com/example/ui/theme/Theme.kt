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

private val DarkColorScheme = darkColorScheme(
    primary = BentoPurpleAccent,
    onPrimary = BentoPurpleDark,
    primaryContainer = BentoPurpleDark,
    onPrimaryContainer = BentoPurpleLight,
    secondary = BentoGreen,
    onSecondary = BentoBgDark,
    secondaryContainer = BentoPurpleDark,
    tertiary = BentoYellow,
    background = BentoBgDark,
    onBackground = BentoTextWhite,
    surface = BentoCardDark,
    onSurface = BentoTextWhite,
    surfaceVariant = BentoCardAlt,
    onSurfaceVariant = BentoTextMuted,
    outline = BentoBorder,
    error = BentoSosRed,
    onError = BentoTextWhite
)

private val LightColorScheme = darkColorScheme(
    primary = BentoPurpleAccent,
    onPrimary = BentoPurpleDark,
    primaryContainer = BentoPurpleDark,
    onPrimaryContainer = BentoPurpleLight,
    secondary = BentoGreen,
    onSecondary = BentoBgDark,
    secondaryContainer = BentoPurpleDark,
    tertiary = BentoYellow,
    background = BentoBgDark,
    onBackground = BentoTextWhite,
    surface = BentoCardDark,
    onSurface = BentoTextWhite,
    surfaceVariant = BentoCardAlt,
    onSurfaceVariant = BentoTextMuted,
    outline = BentoBorder,
    error = BentoSosRed,
    onError = BentoTextWhite
)

@Composable
fun FoodHubPartnerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

