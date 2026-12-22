package com.expensetracker.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a safe, plaintext CSV representation of local transactions.
 *
 * Security notes:
 * - Never includes `rawText`.
 * - Neutralizes CSV formula injection (`=`, `+`, `-`, `@`, tab, CR) by prefixing `'`.
 */
object CsvExporter {
    const val HEADER = "Date,Time,Type,Amount,Category,Merchant,Card,Source,Note"

    fun buildCsv(
        transactions: List<TransactionEntity>,
        cardsById: Map<Long, CardEntity>
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

        val sb = StringBuilder()
        sb.append(HEADER).append('\n')

        transactions.forEach { tx ->
            val date = Date(tx.timestampMillis)
            val cardLabel = tx.cardId?.let { id ->
                cardsById[id]?.let { card ->
                    if (card.lastFour.isNotBlank()) "${card.bankName} **${card.lastFour}"
                    else card.bankName
                }
            }.orEmpty()
            val sourceLabel = if (tx.sourceApp.startsWith("manual")) "Manual" else "Notification"
            val formattedAmount = String.format(Locale.US, "%.2f", tx.amount)

            val columns = listOf(
                dateFormat.format(date),
                timeFormat.format(date),
                tx.type,
                formattedAmount,
                tx.category,
                tx.merchant,
                cardLabel,
                sourceLabel,
                tx.note
            )
            sb.append(columns.joinToString(",") { escapeCsvField(it) }).append('\n')
        }

        return sb.toString()
    }

    internal fun escapeCsvField(raw: String): String {
        val sanitized = if (raw.isNotEmpty() && raw[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$raw"
        } else {
            raw
        }
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
