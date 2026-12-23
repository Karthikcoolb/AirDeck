package com.airdeck.remote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AirDeckColors {
    val Background = Color(0xFF0B0F17)
    val Surface = Color(0xFF131926)
    val SurfaceElevated = Color(0xFF1B2435)
    val SurfaceHighlight = Color(0xFF243047)
    val Border = Color(0xFF26334D)
    val Primary = Color(0xFF38BDF8)
    val PrimaryContainer = Color(0xFF0C3A52)
    val OnPrimary = Color(0xFF041A26)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val DarkColorScheme = darkColorScheme(
    primary = AirDeckColors.Primary,
    onPrimary = AirDeckColors.OnPrimary,
    primaryContainer = AirDeckColors.PrimaryContainer,
    onPrimaryContainer = AirDeckColors.TextPrimary,
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF0E1333),
    background = AirDeckColors.Background,
    onBackground = AirDeckColors.TextPrimary,
    surface = AirDeckColors.Surface,
    onSurface = AirDeckColors.TextPrimary,
    surfaceVariant = AirDeckColors.SurfaceElevated,
    onSurfaceVariant = AirDeckColors.TextSecondary,
    outline = AirDeckColors.Border,
    error = AirDeckColors.Danger,
    onError = Color.White
)

private val AirDeckTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
        color = AirDeckColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = AirDeckColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = AirDeckColors.TextSecondary
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun AirDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AirDeckTypography,
        content = content
    )
}
