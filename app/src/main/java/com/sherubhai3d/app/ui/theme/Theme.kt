package com.sherubhai3d.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SheruGold = Color(0xFFB8860B)
private val WarmBrown = Color(0xFF6D4C41)
private val Cream = Color(0xFFFFF8E1)
private val CashGreen = Color(0xFF2E7D32)

private val LightColors = lightColorScheme(
    primary = SheruGold,
    secondary = WarmBrown,
    tertiary = CashGreen,
    background = Cream,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF4E342E),
    onSurface = Color(0xFF4E342E)
)

@Composable
fun SheruBhai3DTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
