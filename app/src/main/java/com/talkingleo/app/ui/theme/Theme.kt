package com.talkingleo.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LionOrange = Color(0xFFF57C00)
private val WarmBrown = Color(0xFF8D6E63)
private val Cream = Color(0xFFFFF8E1)
private val LeafGreen = Color(0xFF66BB6A)

private val LightColors = lightColorScheme(
    primary = LionOrange,
    secondary = WarmBrown,
    tertiary = LeafGreen,
    background = Cream,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF4E342E),
    onSurface = Color(0xFF4E342E)
)

@Composable
fun TalkingLeoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
