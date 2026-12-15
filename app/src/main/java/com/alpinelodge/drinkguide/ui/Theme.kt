package com.alpinelodge.drinkguide.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colors from the Figma file "Alpine Drink Guide — App Design" (Alpine colors collection). */
object Alpine {
    val Pine = Color(0xFF1E3A2B)
    val Pine2 = Color(0xFF2F5D44)
    val Snow = Color(0xFFF6F3EC)
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF18201B)
    val Muted = Color(0xFF66706A)
    val Line = Color(0xFFE4DFD3)
    val Amber = Color(0xFFC47F2C)
    val AmberSoft = Color(0xFFF6E7D2)
    val Verify = Color(0xFFB54A2A)
    val VerifySoft = Color(0xFFF9E1D8)
    val Mint = Color(0xFFDDEBE1)
}

@Composable
fun AlpineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Alpine.Pine, onPrimary = Alpine.Card,
            secondary = Alpine.Amber, onSecondary = Alpine.Card,
            background = Alpine.Snow, onBackground = Alpine.Ink,
            surface = Alpine.Card, onSurface = Alpine.Ink,
            surfaceVariant = Alpine.Snow, onSurfaceVariant = Alpine.Muted,
            outline = Alpine.Line, error = Alpine.Verify,
        ),
        content = content,
    )
}
