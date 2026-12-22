package com.expensetracker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun exportsHeaderAndEscapesCommasAndQuotes() {
        val card = CardEntity(
            id = 7L,
            bankName = "HDFC Bank",
            cardType = TransactionType.CREDIT,
            network = "VISA",
            lastFour = "4321"
        )
        val tx = TransactionEntity(
            id = 1L,
            amount = 250.5,
            type = TransactionType.DEBIT,
            merchant = "Coffee, \"Roast\"",
            sourceApp = "manual",
            rawText = "SECRET_RAW_SHOULD_NOT_EXPORT",
            timestampMillis = 1734864000000L,
            category = "Food",
            note = "Morning latte",
            cardId = 7L
        )

        val csv = CsvExporter.buildCsv(listOf(tx), mapOf(7L to card))
        assertTrue(csv.startsWith(CsvExporter.HEADER))
        assertTrue(csv.contains("\"Coffee, \"\"Roast\"\"\""))
        assertTrue(csv.contains("\"HDFC Bank **4321\""))
        assertTrue(csv.contains("\"250.50\""))
        assertFalse(csv.contains("SECRET_RAW_SHOULD_NOT_EXPORT"))
    }

    @Test
    fun neutralizesFormulaInjectionPrefixes() {
        assertEquals("\"'=SUM(A1:A2)\"", CsvExporter.escapeCsvField("=SUM(A1:A2)"))
        assertEquals("\"'+123\"", CsvExporter.escapeCsvField("+123"))
        assertEquals("\"'-cmd\"", CsvExporter.escapeCsvField("-cmd"))
        assertEquals("\"'@evil\"", CsvExporter.escapeCsvField("@evil"))
    }
}
