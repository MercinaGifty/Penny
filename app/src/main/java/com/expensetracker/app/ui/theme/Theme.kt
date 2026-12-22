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

/**
 * Monochromatic Pale Brown layered dark theme:
 * - Outer background: #35291E (deep espresso)
 * - Box surface:      #4A3929 / #564330 (walnut) with #775D42 / #987654 outlines
 * - Inner surface:    #775D42 -> #B0906F -> #C2A990
 * - Lightest accent:  #D4C3B1 (secondary highlights & icon badge backgrounds)
 * - Icons on light:   #14100C (crisp black)
 */
object FintechColors {
    val BackgroundTop = Color(0xFF35291E)
    val BackgroundBottom = Color(0xFF261D15)
    val SurfaceCard = Color(0xFF473728)
    val SurfaceElevated = Color(0xFF564330)
    val SurfaceInner = Color(0xFF775D42)
    val SurfaceInnerLight = Color(0xFFC2A990)
    val SurfaceLightest = Color(0xFFD4C3B1)
    val SurfaceNav = Color(0xFF2C2218)

    val BorderSubtle = Color(0xFF775D42)
    val BorderAccent = Color(0xFFB0906F)

    // Mapped accent tokens so every screen shares the Pale Brown theme consistently.
    val VioletPrimary = Color(0xFF987654)   // Pale Brown primary action
    val VioletBright = Color(0xFFD4C3B1)    // Light Linen secondary/highlight
    val PurpleDeep = Color(0xFF564330)      // Dark Walnut container
    val IndigoAccent = Color(0xFF775D42)    // Warm Umber secondary gradient

    val IconOnLight = Color(0xFF14100C)     // Crisp black icon on light inner boxes
    val PalePeach = Color(0xFFE8C5B5)       // Google Pay light peach box color
    val PalePeachBorder = Color(0xFFD6B5A4) // Subtle deeper peach border
    val PalePeachTrack = Color(0xFFC49E8E)  // Progress track inside Pale Peach boxes
    val TextOnPeach = Color(0xFF1E1610)     // High-contrast dark espresso text on peach
    val TextOnPeachMuted = Color(0xFF4F3B2C)// Warm muted walnut text on peach
    val TxGreenSurface = Color(0xFF1E3A2F)  // Soft forest green card surface for Transactions
    val TxGreenBorder = Color(0xFF4D8A70)   // Crisp green outline for Transactions
    val TxGreenAccent = Color(0xFF6EE7B7)   // Bright sage-emerald accent for Transactions

    val TextPrimary = Color(0xFFF6F1EB)     // Warm off-white for readability on dark brown
    val TextSecondary = Color(0xFFD4C3B1)   // Exact lightest palette swatch (#D4C3B1)
    val TextMuted = Color(0xFFB0906F)       // Soft caramel muted text

    val Positive = Color(0xFF6EE7B7)
    val PositiveBg = Color(0xFF1B3A2C)
    val Negative = Color(0xFFFCA5A5)
    val NegativeBg = Color(0xFF4A201E)
    val Warning = Color(0xFFFCD34D)

    // Distinct warm fintech card gradients tuned to harmonize with the Pale Brown theme.
    // Slot 0 uses Pale Sandal/Chameleon instead of bright purple so default cards blend gracefully.
    val CardGradients: List<List<Color>> = listOf(
        listOf(Color(0xFFD6B5A4), Color(0xFF9C7262), Color(0xFF4F382F)), // 0: Pale Sandal Chameleon
        listOf(Color(0xFFD68C9E), Color(0xFF944F63), Color(0xFF4A222E)), // 1: Dusty Pale Pink (Axis / Kotak)
        listOf(Color(0xFF6DA68C), Color(0xFF3F735D), Color(0xFF1E3B2F)), // 2: Soft Sage Emerald (Google Pay)
        listOf(Color(0xFFD9A95E), Color(0xFF9E7030), Color(0xFF4A3314)), // 3: Warm Gold (IndusInd / PNB)
        listOf(Color(0xFF6AA4B8), Color(0xFF3E6F82), Color(0xFF1E3842)), // 4: Dusty Cyan (SBI / Paytm)
        listOf(Color(0xFF6A8BB8), Color(0xFF3D5A82), Color(0xFF1D2C42)), // 5: Muted Slate Blue (HDFC / Amex)
        listOf(Color(0xFF6E655E), Color(0xFF403934), Color(0xFF1C1815)), // 6: Warm Charcoal (CRED / Metal)
        listOf(Color(0xFFD9956A), Color(0xFF9E5F39), Color(0xFF4A2A17))  // 7: Soft Terracotta (ICICI / BoB)
    )

    val CardGradientNames: List<String> = listOf(
        "Pale Sandal",
        "Pale Pink",
        "Sage Green",
        "Warm Gold",
        "Dusty Cyan",
        "Slate Blue",
        "Charcoal",
        "Terracotta"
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

private val PaleBrownColorScheme = darkColorScheme(
    primary = FintechColors.SurfaceLightest,       // #D4C3B1 highlights & chips
    onPrimary = FintechColors.IconOnLight,         // Crisp dark text/icon on light buttons
    primaryContainer = FintechColors.SurfaceInner, // #775D42
    onPrimaryContainer = FintechColors.TextPrimary,
    secondary = FintechColors.VioletPrimary,       // #987654
    onSecondary = FintechColors.TextPrimary,
    secondaryContainer = FintechColors.SurfaceLightest,
    onSecondaryContainer = FintechColors.IconOnLight,
    background = FintechColors.BackgroundTop,
    onBackground = FintechColors.TextPrimary,
    surface = FintechColors.SurfaceCard,
    onSurface = FintechColors.TextPrimary,
    surfaceVariant = FintechColors.SurfaceElevated,
    onSurfaceVariant = FintechColors.TextSecondary,
    outline = FintechColors.BorderSubtle,
    error = FintechColors.Negative,
    onError = Color(0xFF2B0A09)
)

private val PaleBrownTypography = Typography(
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
        colorScheme = PaleBrownColorScheme,
        typography = PaleBrownTypography,
        content = content
    )
}
