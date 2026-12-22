package com.expensetracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ExpenseBrandStyle(
    val displayName: String,
    val monogram: String,
    val accentColor: Color,
    val badgeBg: Color
)

/**
 * Single source of truth for:
 * - Distinct category colors (harmonized with the Pale Brown dark UI)
 * - Shopping/payment app brand badges + colors (Meesho, Myntra, Nykaa, Purplle, etc.)
 */
object ExpenseVisuals {

    fun categoryColor(category: String): Color {
        return when (category.trim().lowercase()) {
            "food" -> Color(0xFF6EE7B7)          // Green for Food (matches user preference)
            "dressing", "fashion", "clothes" -> Color(0xFFF4A6C1) // Soft dusty pink
            "beauty", "skincare", "makeup" -> Color(0xFFDDA0DD)   // Soft blush mauve
            "shopping" -> Color(0xFFE6CFA8)      // Pale sandal champagne
            "groceries" -> Color(0xFFA3D18E)     // Soft olive sage
            "transport", "travel" -> Color(0xFF8AB4D6) // Dusty sky blue
            "bills" -> Color(0xFFE4B363)         // Warm ochre amber
            "entertainment" -> Color(0xFFC9A0DC) // Muted lavender-rose
            "health" -> Color(0xFF8FD3C1)        // Soft mint
            "transfer" -> Color(0xFFC2A990)      // Sand taupe
            "salary" -> Color(0xFF86EFAC)        // Soft emerald
            "refund" -> Color(0xFF7DD3C8)        // Soft teal
            "cashback" -> Color(0xFFFDE68A)      // Pale gold
            else -> Color(0xFFD4C3B1)            // Light linen
        }
    }

    /**
     * Soft dark-tinted card background matching each expense category so every
     * transaction type stands out distinctly against the dark brown screen.
     */
    fun categorySurfaceColor(category: String): Color {
        return when (category.trim().lowercase()) {
            "food" -> Color(0xFF1E3A2F)          // Deep forest green
            "dressing", "fashion", "clothes" -> Color(0xFF472536) // Deep dusty rose
            "beauty", "skincare", "makeup" -> Color(0xFF3C2346)   // Deep plum mauve
            "shopping" -> Color(0xFF44321D)      // Deep warm sandal
            "groceries" -> Color(0xFF293823)     // Deep olive sage
            "transport", "travel" -> Color(0xFF1F3447) // Deep slate blue
            "bills" -> Color(0xFF43331A)         // Deep ochre amber
            "entertainment" -> Color(0xFF372642) // Deep berry lavender
            "health" -> Color(0xFF1C3B38)        // Deep teal mint
            "transfer" -> Color(0xFF3E3126)      // Deep taupe
            "salary" -> Color(0xFF1B3A2C)        // Deep emerald
            "refund" -> Color(0xFF1A3A3A)        // Deep teal
            "cashback" -> Color(0xFF453B19)      // Deep warm gold
            else -> Color(0xFF473728)            // Default Pale Brown card
        }
    }

    /**
     * Detects known shopping, food, travel, or payment apps from merchant name or source package.
     * Returns null if no specific app brand matches.
     */
    fun detectBrand(merchant: String, sourceApp: String = ""): ExpenseBrandStyle? {
        val text = "$merchant $sourceApp".lowercase()
        return when {
            text.contains("meesho") -> ExpenseBrandStyle(
                displayName = "Meesho",
                monogram = "M",
                accentColor = Color(0xFFF4A6C1), // Pale rose pink
                badgeBg = Color(0xFF522337)
            )
            text.contains("myntra") -> ExpenseBrandStyle(
                displayName = "Myntra",
                monogram = "My",
                accentColor = Color(0xFFFF8FAB), // Coral blush pink
                badgeBg = Color(0xFF542031)
            )
            text.contains("nykaa") -> ExpenseBrandStyle(
                displayName = "Nykaa",
                monogram = "N",
                accentColor = Color(0xFFFF99C8), // Bright pale pink
                badgeBg = Color(0xFF571E3A)
            )
            text.contains("purplle") || text.contains("purple") -> ExpenseBrandStyle(
                displayName = "Purplle",
                monogram = "P",
                accentColor = Color(0xFFD8B4E2), // Soft lilac mauve
                badgeBg = Color(0xFF3E2647)
            )
            text.contains("ajio") -> ExpenseBrandStyle(
                displayName = "Ajio",
                monogram = "Aj",
                accentColor = Color(0xFFE6D5B8), // Pale sandal
                badgeBg = Color(0xFF423829)
            )
            text.contains("amazon") -> ExpenseBrandStyle(
                displayName = "Amazon",
                monogram = "a",
                accentColor = Color(0xFFF6C177), // Warm amber sandal
                badgeBg = Color(0xFF4A3418)
            )
            text.contains("flipkart") -> ExpenseBrandStyle(
                displayName = "Flipkart",
                monogram = "F",
                accentColor = Color(0xFF93C5FD), // Soft sky blue
                badgeBg = Color(0xFF1F3654)
            )
            text.contains("swiggy") -> ExpenseBrandStyle(
                displayName = "Swiggy",
                monogram = "S",
                accentColor = Color(0xFFFDBA74), // Warm peach
                badgeBg = Color(0xFF4D2B15)
            )
            text.contains("zomato") -> ExpenseBrandStyle(
                displayName = "Zomato",
                monogram = "Z",
                accentColor = Color(0xFFFCA5A5), // Soft tomato coral
                badgeBg = Color(0xFF4E1F23)
            )
            text.contains("blinkit") -> ExpenseBrandStyle(
                displayName = "Blinkit",
                monogram = "B",
                accentColor = Color(0xFFFDE047), // Soft yellow
                badgeBg = Color(0xFF453F14)
            )
            text.contains("zepto") -> ExpenseBrandStyle(
                displayName = "Zepto",
                monogram = "Zp",
                accentColor = Color(0xFFE0BBE4), // Pale orchid
                badgeBg = Color(0xFF3B2440)
            )
            text.contains("uber") -> ExpenseBrandStyle(
                displayName = "Uber",
                monogram = "U",
                accentColor = Color(0xFFE2E8F0), // Cool chalk
                badgeBg = Color(0xFF2B2F33)
            )
            text.contains("ola") -> ExpenseBrandStyle(
                displayName = "Ola",
                monogram = "O",
                accentColor = Color(0xFFC5E1A5), // Soft lime sage
                badgeBg = Color(0xFF2C3A1F)
            )
            text.contains("gpay") || text.contains("google pay") || text.contains("paisa") -> ExpenseBrandStyle(
                displayName = "GPay",
                monogram = "G",
                accentColor = Color(0xFFE8C5B5), // Pale sandal chameleon
                badgeBg = Color(0xFF3E2E26)
            )
            text.contains("phonepe") || text.contains("phone pe") -> ExpenseBrandStyle(
                displayName = "PhonePe",
                monogram = "Pe",
                accentColor = Color(0xFFD9B8C4), // Dusty pale pink-sand
                badgeBg = Color(0xFF3E2B33)
            )
            text.contains("paytm") -> ExpenseBrandStyle(
                displayName = "Paytm",
                monogram = "Pt",
                accentColor = Color(0xFF9BD0E8), // Soft sky
                badgeBg = Color(0xFF1F3845)
            )
            else -> null
        }
    }
}

@Composable
fun BrandLogoBadge(
    brand: ExpenseBrandStyle,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(brand.badgeBg)
            .border(0.8.dp, brand.accentColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(brand.accentColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = brand.monogram,
                color = Color(0xFF14100C),
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 8.sp
            )
        }
        Text(
            text = brand.displayName,
            color = brand.accentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 10.sp
        )
    }
}
