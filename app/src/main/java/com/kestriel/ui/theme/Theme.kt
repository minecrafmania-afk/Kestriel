package com.kestriel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ember = Color(0xFFC4893A)
private val Bone = Color(0xFFECEAE6)
private val Ink = Color(0xFF0C0D0F)
private val Surface = Color(0xFF16181C)
private val Muted = Color(0xFF8AA0B8)

private val DarkColors = darkColorScheme(
    primary = Ember,
    onPrimary = Ink,
    background = Ink,
    onBackground = Bone,
    surface = Surface,
    onSurface = Bone,
    secondary = Muted,
    onSecondary = Ink,
)

private val LightColors = lightColorScheme(
    primary = Ember,
    onPrimary = Bone,
    background = Bone,
    onBackground = Ink,
    surface = Color(0xFFF6F1E7),
    onSurface = Ink,
    secondary = Muted,
    onSecondary = Bone,
)

@Composable
fun KestrielTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
