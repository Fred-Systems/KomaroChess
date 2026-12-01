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

data class KomaroPalette(
    val id: String,
    val label: String,
    val dark: Color,
    val light: Color,
    val secondaryDark: Color,
    val secondaryLight: Color
)

object KomaroPalettes {
    val all = listOf(
        KomaroPalette("violet", "Violet", Color(0xFF9C7CFF), Color(0xFF5B36C4), Color(0xFF7DE2D1), Color(0xFF00806E)),
        KomaroPalette("emerald", "Emerald", Color(0xFF4ADE80), Color(0xFF12864C), Color(0xFF93C5FD), Color(0xFF2563EB)),
        KomaroPalette("rose", "Rose", Color(0xFFFB7185), Color(0xFFBE123C), Color(0xFFFDBA74), Color(0xFFC2410C)),
        KomaroPalette("amber", "Amber", Color(0xFFFBBF24), Color(0xFFB45309), Color(0xFF67E8F9), Color(0xFF0E7490)),
        KomaroPalette("sky", "Sky", Color(0xFF38BDF8), Color(0xFF0369A1), Color(0xFFC4B5FD), Color(0xFF6D28D9)),
        KomaroPalette("crimson", "Crimson", Color(0xFFF87171), Color(0xFFB91C1C), Color(0xFFFCD34D), Color(0xFFA16207)),
        KomaroPalette("teal", "Teal", Color(0xFF2DD4BF), Color(0xFF0F766E), Color(0xFFA78BFA), Color(0xFF7C3AED)),
        KomaroPalette("orange", "Orange", Color(0xFFFB923C), Color(0xFFC2410C), Color(0xFFA3E635), Color(0xFF4D7C0F)),
        KomaroPalette("indigo", "Indigo", Color(0xFF818CF8), Color(0xFF4338CA), Color(0xFFF472B6), Color(0xFFBE185D)),
        KomaroPalette("mono", "Mono", Color(0xFFD4D4D8), Color(0xFF3F3F46), Color(0xFFA1A1AA), Color(0xFF52525B))
    )

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()
}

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
    paletteId: String = "violet",
    content: @Composable () -> Unit
) {
    val p = KomaroPalettes.byId(paletteId)
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = p.dark,
            onPrimary = Color(0xFF130D1C),
            primaryContainer = p.dark.copy(alpha = 0.25f),
            onPrimaryContainer = Color(0xFFF4F0FF),
            secondary = p.secondaryDark,
            onSecondary = Color(0xFF06120F),
            background = Color(0xFF0E0C14),
            onBackground = Color(0xFFF2EEFF),
            surface = Color(0xFF1A1626),
            onSurface = Color(0xFFF2EEFF),
            surfaceVariant = Color(0xFF262136),
            onSurfaceVariant = Color(0xFFC4BCD9),
            outline = Color(0xFF4A4263),
            error = Color(0xFFFF6B6B)
        )
    } else {
        lightColorScheme(
            primary = p.light,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = p.light.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF20162E),
            secondary = p.secondaryLight,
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
    }
    MaterialTheme(colorScheme = colors, shapes = KomaroShapes, typography = Typography, content = content)
}
