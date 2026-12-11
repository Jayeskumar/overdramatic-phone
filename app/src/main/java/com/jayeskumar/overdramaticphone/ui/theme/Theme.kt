package com.jayeskumar.overdramaticphone.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DramaPink = Color(0xFFFF3D81)
val DramaPurple = Color(0xFF9C27B0)
val DramaYellow = Color(0xFFFFD54F)
val DramaBg = Color(0xFF140A1F)
val DramaSurface = Color(0xFF221333)
val DramaCyan = Color(0xFF26C6DA)

private val Scheme = darkColorScheme(
    primary = DramaPink,
    onPrimary = Color.White,
    secondary = DramaYellow,
    onSecondary = Color(0xFF2B1A00),
    tertiary = DramaCyan,
    background = DramaBg,
    onBackground = Color(0xFFF5E9FF),
    surface = DramaSurface,
    onSurface = Color(0xFFF5E9FF),
    surfaceVariant = Color(0xFF33204A),
    onSurfaceVariant = Color(0xFFD9C7EA),
)

@Composable
fun OverdramaticPhoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
