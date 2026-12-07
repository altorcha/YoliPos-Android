package com.example.yolipos.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColoresClaros = lightColorScheme(
    primary = Color(0xFFB3261E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD4),
    onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF8A5100),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDDB3),
    onSecondaryContainer = Color(0xFF2C1600),
    background = Color(0xFFFFF8F2),
    surface = Color(0xFFFFF8F2),
    surfaceVariant = Color(0xFFF5E5D8),
    surfaceContainerLow = Color(0xFFFCF0E6),
    surfaceContainer = Color(0xFFF9EBDF),
    surfaceContainerHigh = Color(0xFFF5E5D8),
    surfaceContainerHighest = Color(0xFFEFDFD1)
)

private val ColoresOscuros = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    onPrimary = Color(0xFF690002),
    primaryContainer = Color(0xFF8C1D18),
    onPrimaryContainer = Color(0xFFFFDAD4),
    secondary = Color(0xFFFFB95C),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF693C00),
    onSecondaryContainer = Color(0xFFFFDDB3),
    background = Color(0xFF1A1210),
    surface = Color(0xFF1A1210),
    surfaceVariant = Color(0xFF3D302B),
    surfaceContainerLow = Color(0xFF231A17),
    surfaceContainer = Color(0xFF281E1B),
    surfaceContainerHigh = Color(0xFF332824),
    surfaceContainerHighest = Color(0xFF3E322E)
)

@Composable
fun YoliPOSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ColoresOscuros else ColoresClaros,
        typography = Typography,
        content = content
    )
}