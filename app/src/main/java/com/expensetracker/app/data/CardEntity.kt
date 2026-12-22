package com.expensetracker.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object CardNetworks {
    val all = listOf("VISA", "Mastercard", "RuPay", "Amex")
}

object CardTypes {
    const val DEBIT = TransactionType.DEBIT
    const val CREDIT = TransactionType.CREDIT
    const val UPI = "UPI"
}

@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val bankName: String,
    val cardType: String, // CardTypes.DEBIT, CardTypes.CREDIT, or CardTypes.UPI
    val network: String,  // VISA, Mastercard, RuPay, Amex, or UPI
    val lastFour: String, // Exactly 4 digits for cards; optional for UPI accounts
    val holderName: String = "",
    val monthlyLimit: Double? = null,
    val colorStyle: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val statementDay: Int? = null,
    val billDueDay: Int? = null
)

fun CardEntity.shortLabel(): String {
    return if (lastFour.isNotBlank()) "$bankName ••$lastFour" else bankName
}
