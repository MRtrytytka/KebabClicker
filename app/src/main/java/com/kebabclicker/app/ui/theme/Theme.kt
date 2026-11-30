package com.kebabclicker.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object KColors {
    val Bg = Color(0xFF140C08)
    val BgDeep = Color(0xFF0B0604)
    val Surface = Color(0xFF241610)
    val SurfaceHi = Color(0xFF33201A)
    val Orange = Color(0xFFFF8A2B)
    val Yellow = Color(0xFFFFC93C)
    val Red = Color(0xFFE5483A)
    val Brown = Color(0xFF6B3F2A)
    val Cream = Color(0xFFFFF1DC)
    val Muted = Color(0xFFB79C86)
    val Green = Color(0xFF7BC67B)
    val Purple = Color(0xFFB06BFF)

    // Christmas Festive Palette (December 1–31)
    val XmasBgTop = Color(0xFF112A1E)
    val XmasBgMid = Color(0xFF0A1912)
    val XmasBgDeep = Color(0xFF060F0B)
    val XmasRed = Color(0xFFE53935)
    val XmasGreen = Color(0xFF2ECC71)
    val XmasGold = Color(0xFFFBBF24)
    val XmasIce = Color(0xFF93C5FD)
    val XmasSnow = Color(0xFFF8FAFC)
}

private val scheme = darkColorScheme(
    primary = KColors.Orange, onPrimary = Color(0xFF2A1100),
    secondary = KColors.Yellow, onSecondary = Color(0xFF2A1F00),
    tertiary = KColors.Red,
    background = KColors.Bg, onBackground = KColors.Cream,
    surface = KColors.Surface, onSurface = KColors.Cream,
    surfaceVariant = KColors.SurfaceHi, onSurfaceVariant = KColors.Muted,
    outline = KColors.Brown, error = KColors.Red,
)

private val typography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp),
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun KebabTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
