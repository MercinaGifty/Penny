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

    // Curated distinct fintech card gradients so every bank/account stands out clearly.
    val CardGradients: List<List<Color>> = listOf(
        listOf(Color(0xFF7C3AED), Color(0xFF4C1D95), Color(0xFF1E1B4B)), // 0: Violet (PhonePe)
        listOf(Color(0xFFE11D48), Color(0xFF9F1239), Color(0xFF4C0519)), // 1: Ruby (Axis / Kotak)
        listOf(Color(0xFF10B981), Color(0xFF047857), Color(0xFF064E3B)), // 2: Emerald (Google Pay)
        listOf(Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFF451A03)), // 3: Gold (IndusInd / PNB)
        listOf(Color(0xFF06B6D4), Color(0xFF0369A1), Color(0xFF0C4A6E)), // 4: Cyan (SBI / Paytm)
        listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8), Color(0xFF0F172A)), // 5: Royal Blue (HDFC / Amex)
        listOf(Color(0xFF52525B), Color(0xFF27272A), Color(0xFF09090B)), // 6: Charcoal (CRED / Metal)
        listOf(Color(0xFFF97316), Color(0xFFC2410C), Color(0xFF431407))  // 7: Coral Orange (ICICI / BoB)
    )

    val CardGradientNames: List<String> = listOf(
        "Violet",
        "Ruby",
        "Emerald",
        "Gold",
        "Cyan",
        "Blue",
        "Charcoal",
        "Orange"
    )

    /**
     * Suggests a distinct card color index based on bank/app name.
     * Falls back to a deterministic hash so different banks get different colors automatically.
     */
    fun suggestedColorForBank(bankName: String): Int {
        val text = bankName.trim().lowercase()
        if (text.isEmpty()) return 0
        return when {
            text.contains("phonepe") || text.contains("phone pe") -> 0
            text.contains("axis") || text.contains("kotak") || text.contains("airtel") || text.contains("idfc") -> 1
            text.contains("google pay") || text.contains("gpay") || text.contains("googlepay") || text.contains("bhim") || text.contains("yes") -> 2
            text.contains("pnb") || text.contains("punjab") || text.contains("indusind") || text.contains("gold") -> 3
            text.contains("sbi") || text.contains("state bank") || text.contains("paytm") || text.contains("canara") || text.contains("union") -> 4
            text.contains("hdfc") || text.contains("amex") || text.contains("american express") || text.contains("federal") -> 5
            text.contains("cred") || text.contains("onecard") || text.contains("metal") || text.contains("black") -> 6
            text.contains("icici") || text.contains("amazon") || text.contains("bob") || text.contains("baroda") || text.contains("rbl") -> 7
            else -> text.hashCode().mod(CardGradients.size)
        }
    }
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
