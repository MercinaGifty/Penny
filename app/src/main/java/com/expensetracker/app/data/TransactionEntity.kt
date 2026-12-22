package com.expensetracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object TransactionType {
    const val DEBIT = "DEBIT"
    const val CREDIT = "CREDIT"
}

object TransactionCategories {
    val debit = listOf(
        "Food",
        "Dressing",
        "Beauty",
        "Shopping",
        "Groceries",
        "Transport",
        "Bills",
        "Entertainment",
        "Health",
        "Transfer",
        "Other"
    )

    val credit = listOf(
        "Salary",
        "Refund",
        "Cashback",
        "Transfer",
        "Other"
    )

    fun forType(type: String): List<String> =
        if (type == TransactionType.CREDIT) credit else debit

    fun guess(merchant: String, rawText: String, type: String): String {
        val text = "$merchant $rawText".lowercase()
        return if (type == TransactionType.CREDIT) {
            when {
                text.contains("salary") || text.contains("payroll") -> "Salary"
                text.contains("refund") || text.contains("reversal") -> "Refund"
                text.contains("cashback") || text.contains("reward") -> "Cashback"
                text.contains("transfer") || text.contains("upi") -> "Transfer"
                else -> "Other"
            }
        } else {
            when {
                listOf("swiggy", "zomato", "cafe", "coffee", "restaurant", "food", "pizza", "burger").any { text.contains(it) } -> "Food"
                listOf("meesho", "myntra", "ajio", "zudio", "westside", "zara", "h&m", "dress", "shirt", "kurti", "saree", "fashion", "clothes", "clothing").any { text.contains(it) } -> "Dressing"
                listOf("nykaa", "purplle", "purple", "sephora", "makeup", "skincare", "beauty", "cosmetic", "lipstick").any { text.contains(it) } -> "Beauty"
                listOf("uber", "ola", "rapido", "metro", "fuel", "petrol", "diesel", "irctc", "train", "bus").any { text.contains(it) } -> "Transport"
                listOf("blinkit", "zepto", "instamart", "bigbasket", "grocery", "supermarket", "dmart").any { text.contains(it) } -> "Groceries"
                listOf("amazon", "flipkart", "myntra", "ajio", "meesho", "store", "mart").any { text.contains(it) } -> "Shopping"
                listOf("electricity", "bill", "recharge", "airtel", "jio", "vi ", "broadband", "rent", "water", "gas").any { text.contains(it) } -> "Bills"
                listOf("netflix", "spotify", "prime", "movie", "bookmyshow", "hotstar", "youtube").any { text.contains(it) } -> "Entertainment"
                listOf("pharmacy", "apollo", "hospital", "clinic", "doctor", "medical", "1mg").any { text.contains(it) } -> "Health"
                else -> "Other"
            }
        }
    }
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val type: String, // TransactionType.DEBIT or TransactionType.CREDIT
    val merchant: String,
    val sourceApp: String,
    val rawText: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val category: String = "Other",
    val note: String = "",
    val cardId: Long? = null
)
