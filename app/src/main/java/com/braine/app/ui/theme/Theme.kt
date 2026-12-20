package com.braine.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Brain colours, drawn from the Sefira palette the app was extracted from. */
object BrainColors {
    val Bg = Color(0xFF0D0E14)
    val Surface = Color(0xFF161821)
    val SurfaceHigh = Color(0xFF20232F)
    val SurfaceHighest = Color(0xFF2A2E3C)
    val Outline = Color(0xFF2F3345)
    val OutlineStrong = Color(0xFF454A60)
    val Text = Color(0xFFECEDF4)
    val TextDim = Color(0xFFA2A6BB)

    val Violet = Color(0xFF8B7CFF)
    val Teal = Color(0xFF4DD7C0)
    val Sky = Color(0xFF5AB4FF)
    val Amber = Color(0xFFFFB84D)
    val Rose = Color(0xFFFF6B8B)
    val Green = Color(0xFF5BE38A)
    val Red = Color(0xFFFF5C6C)
    val Flame = Color(0xFFFF8A3D)
    val Lime = Color(0xFFB5E550)
}

private val scheme = darkColorScheme(
    primary = BrainColors.Violet,
    onPrimary = Color(0xFF14102E),
    secondary = BrainColors.Teal,
    onSecondary = Color(0xFF062520),
    tertiary = BrainColors.Amber,
    background = BrainColors.Bg,
    onBackground = BrainColors.Text,
    surface = BrainColors.Surface,
    onSurface = BrainColors.Text,
    surfaceVariant = BrainColors.SurfaceHigh,
    onSurfaceVariant = BrainColors.TextDim,
    surfaceContainer = BrainColors.Surface,
    surfaceContainerHigh = BrainColors.SurfaceHigh,
    surfaceContainerHighest = BrainColors.SurfaceHighest,
    outline = BrainColors.Outline,
    outlineVariant = BrainColors.OutlineStrong,
    error = BrainColors.Red,
)

private val base = Typography()
private val typography = base.copy(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun BraineTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
