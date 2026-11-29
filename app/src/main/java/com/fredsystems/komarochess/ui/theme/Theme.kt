package com.fredsystems.komarochess.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KomaroPurple = Color(0xFF9C7CFF)

private val DarkColors = darkColorScheme(
    primary = KomaroPurple,
    onPrimary = Color(0xFF140B2E),
    primaryContainer = Color(0xFF3B2A72),
    onPrimaryContainer = Color(0xFFE9E2FF),
    secondary = Color(0xFF7DE2D1),
    onSecondary = Color(0xFF00382F),
    background = Color(0xFF0E0C14),
    onBackground = Color(0xFFF2EEFF),
    surface = Color(0xFF1A1626),
    onSurface = Color(0xFFF2EEFF),
    surfaceVariant = Color(0xFF262136),
    onSurfaceVariant = Color(0xFFC4BCD9),
    outline = Color(0xFF4A4263),
    error = Color(0xFFFF6B6B)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B36C4),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DDFF),
    onPrimaryContainer = Color(0xFF200A4B),
    secondary = Color(0xFF00806E),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFFBF9FF),
    onBackground = Color(0xFF1D1830),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1830),
    surfaceVariant = Color(0xFFEFEAFB),
    onSurfaceVariant = Color(0xFF554D70),
    outline = Color(0xFFC7BEE0),
    error = Color(0xFFC62828)
)

private val KomaroShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KomaroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = KomaroShapes,
        typography = Typography,
        content = content
    )
}
