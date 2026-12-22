package com.expensetracker.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object FintechColors {
    val BackgroundTop = Color(0xFF0B1024)
    val BackgroundBottom = Color(0xFF060913)
    val SurfaceCard = Color(0xFF121A33)
    val SurfaceElevated = Color(0xFF182242)
    val SurfaceNav = Color(0xFF0B1124)
    val BorderSubtle = Color(0xFF25325B)
    val BorderAccent = Color(0xFF5B3FA8)

    val VioletPrimary = Color(0xFF8B5CF6)
    val VioletBright = Color(0xFFA78BFA)
    val PurpleDeep = Color(0xFF5B21B6)
    val IndigoAccent = Color(0xFF6366F1)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val Positive = Color(0xFF34D399)
    val PositiveBg = Color(0xFF064E3B)
    val Negative = Color(0xFFF87171)
    val NegativeBg = Color(0xFF450A0A)
    val Warning = Color(0xFFFBBF24)

    // Curated purple/violet payment card gradients (selectable per card).
    val CardGradients: List<List<Color>> = listOf(
        listOf(Color(0xFF7C3AED), Color(0xFF4C1D95), Color(0xFF1E1B4B)), // Violet Dusk
        listOf(Color(0xFFA855F7), Color(0xFF6D28D9), Color(0xFF2E1065)), // Royal Orchid
        listOf(Color(0xFF6366F1), Color(0xFF4338CA), Color(0xFF1E1B4B)), // Electric Indigo
        listOf(Color(0xFF8B5CF6), Color(0xFF5B21B6), Color(0xFF0F172A))  // Midnight Plum
    )
}

private val FintechDarkColorScheme = darkColorScheme(
    primary = FintechColors.VioletBright,
    onPrimary = Color(0xFF130829),
    primaryContainer = FintechColors.PurpleDeep,
    onPrimaryContainer = FintechColors.TextPrimary,
    secondary = FintechColors.IndigoAccent,
    onSecondary = Color.White,
    background = FintechColors.BackgroundBottom,
    onBackground = FintechColors.TextPrimary,
    surface = FintechColors.SurfaceCard,
    onSurface = FintechColors.TextPrimary,
    surfaceVariant = FintechColors.SurfaceElevated,
    onSurfaceVariant = FintechColors.TextSecondary,
    outline = FintechColors.BorderSubtle,
    error = FintechColors.Negative,
    onError = Color.White
)

private val FintechTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun ExpenseTrackerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FintechDarkColorScheme,
        typography = FintechTypography,
        content = content
    )
}
