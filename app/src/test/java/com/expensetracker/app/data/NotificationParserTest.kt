package com.expensetracker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationParserTest {

    @Test
    fun parsesHdfcCreditCardSpend() {
        val result = NotificationParser.parse(
            title = "HDFC Bank Alert",
            body = "Rs. 1,299.00 spent on HDFC Bank Card XX4321 at SWIGGY on 22-12-2026. Avl Lmt: Rs. 88,700",
            fallbackSource = "hdfc"
        )
        assertNotNull(result)
        assertEquals(1299.0, result!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals("SWIGGY", result.merchant)
        assertEquals("4321", result.cardLastFour)
    }

    @Test
    fun parsesIciciDebitAndIgnoresBalanceAmount() {
        val result = NotificationParser.parse(
            title = "ICICI Bank",
            body = "Avl Bal Rs. 45,200. Acct XX9876 debited with INR 450.50 on 22-Dec. Info: UPI/99887766/ZOMATO.",
            fallbackSource = "icici"
        )
        assertNotNull(result)
        assertEquals(450.50, result!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals("ZOMATO", result.merchant)
        assertEquals("9876", result.cardLastFour)
    }

    @Test
    fun parsesIndianLakhFormattingAndSalaryCredit() {
        val result = NotificationParser.parse(
            title = "Axis Bank",
            body = "INR 1,25,000.00 credited to A/c XX5566 by ACME PAYROLL on 22-Dec.",
            fallbackSource = "axis"
        )
        assertNotNull(result)
        assertEquals(125000.0, result!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, result.type)
        assertEquals("ACME PAYROLL", result.merchant)
        assertEquals("5566", result.cardLastFour)
    }

    @Test
    fun parsesUpiPaymentTitleAndBody() {
        val result = NotificationParser.parse(
            title = "Paid ₹250 to Chai Point",
            body = "UPI payment completed via GPay",
            fallbackSource = "gpay"
        )
        assertNotNull(result)
        assertEquals(250.0, result!!.amount, 0.001)
        assertEquals(TransactionType.DEBIT, result.type)
        assertEquals("Chai Point", result.merchant)
        assertNull(result.cardLastFour)
    }

    @Test
    fun parsesRefundWithMixedKeywordsAsCredit() {
        val result = NotificationParser.parse(
            title = "Refund update",
            body = "Your purchase was cancelled. Refund of Rs. 499 credited back to card *1122.",
            fallbackSource = "amazon"
        )
        assertNotNull(result)
        assertEquals(499.0, result!!.amount, 0.001)
        assertEquals(TransactionType.CREDIT, result.type)
        assertEquals("1122", result.cardLastFour)
    }

    @Test
    fun rejectsOtpEvenWhenAmountPresent() {
        val result = NotificationParser.parse(
            title = "Bank Alert",
            body = "123456 is your OTP to pay Rs. 500 at Amazon. Do not share with anyone.",
            fallbackSource = "sms"
        )
        assertNull(result)
    }

    @Test
    fun rejectsUpiPinAndCvvAlerts() {
        val pinAlert = NotificationParser.parse(
            title = "Security Alert",
            body = "Your UPI PIN was used to pay Rs. 200 to Cafe",
            fallbackSource = "phonepe"
        )
        val cvvAlert = NotificationParser.parse(
            title = "Card Notice",
            body = "Never share your CVV for Rs. 1,000 purchase",
            fallbackSource = "bank"
        )
        assertNull(pinAlert)
        assertNull(cvvAlert)
    }

    @Test
    fun rejectsFailedPaymentAndCollectRequest() {
        val failed = NotificationParser.parse(
            title = "Payment Failed",
            body = "Your payment of Rs. 750 at Uber failed.",
            fallbackSource = "paytm"
        )
        val collect = NotificationParser.parse(
            title = "UPI Request",
            body = "Rahul has requested Rs. 500 via UPI",
            fallbackSource = "gpay"
        )
        assertNull(failed)
        assertNull(collect)
    }

    @Test
    fun usesFallbackWhenNoMerchantMatched() {
        val result = NotificationParser.parse(
            title = "Debit",
            body = "Rs. 99 debited.",
            fallbackSource = "mybank"
        )
        assertNotNull(result)
        assertEquals(99.0, result!!.amount, 0.001)
        assertEquals("mybank", result.merchant)
    }

    @Test
    fun ignoresEmptyOrAmbiguousMessages() {
        assertNull(NotificationParser.parse("", "", "app"))
        assertNull(NotificationParser.parse("Hello", "See you at 5pm", "whatsapp"))
    }
}
