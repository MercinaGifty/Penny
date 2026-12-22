package com.expensetracker.app.data

data class ParsedTransaction(
    val amount: Double,
    val type: String,
    val merchant: String,
    val cardLastFour: String? = null
)

/**
 * Privacy-first rule-based parser for common bank and UPI debit/credit alerts.
 *
 * Security rules:
 * - Drops any alert containing OTP / PIN / CVV / password / verification indicators.
 * - Drops failed/declined transactions and UPI collect requests (no money moved).
 * - Extracts only minimal structured fields (amount, type, merchant, optional card last 4).
 * - Callers must never persist raw notification messages.
 */
object NotificationParser {
    private val sensitivePhrases = listOf(
        "one time password",
        "one-time password",
        "verification code",
        "security code",
        "login code",
        "auth code",
        "upi pin",
        "do not share",
        "never share",
        "secret code",
        "reset code"
    )

    private val sensitiveWordRegex = Regex(
        pattern = """(?i)\b(?:otp|cvv|cvc|pin|mpin|passcode|password)\b"""
    )

    private val nonCompletedRegex = Regex(
        pattern = """(?i)\b(?:failed|declined|unsuccessful|could not|unable to|pending request|has requested|requested you|collect request|mandate created)\b"""
    )

    private val debitWordRegex = Regex(
        pattern = """(?i)\b(?:debited|spent|paid|sent|withdrawn|purchase|deducted|charged|auto-debited|autopay)\b"""
    )

    private val creditWordRegex = Regex(
        pattern = """(?i)\b(?:credited|received|deposited|refund|refunded|cashback|reversed|reversal)\b"""
    )

    // Matches examples like: "Rs. 450", "INR 1,25,000.50", "₹250", "Re. 99", "$12.99"
    private val amountRegex = Regex(
        pattern = """(?i)(?:₹|rs\.?|re\.?|inr|\$|usd)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
    )

    // Ignore amounts tied directly to balance statements (e.g., "Avl Bal Rs. 45,200").
    private val balancePrefixRegex = Regex(
        pattern = """(?i)(?:avl\.?\s*bal(?:ance)?|available\s+bal(?:ance)?|avail\s+limit|avl\s+lmt|bal(?:ance)?|lmt|limit)\s*(?:is|:|-)?\s*$"""
    )

    // Extract ONLY last 4 digits from masked card/account references.
    private val cardLastFourPatterns = listOf(
        Regex("""(?i)(?:card|a/c|acct|account)\s*(?:no\.?|number|ending|with|is|\s)*?(?:[xX*•]{1,12}|ending\s+(?:in|with)\s*)?(\d{4})\b"""),
        Regex("""(?i)(?:[xX*•]{2,12})(\d{4})\b"""),
        Regex("""(?i)\b[xX](\d{4})\b""")
    )

    private val merchantPatterns = listOf(
        // "Info: UPI/123456/SWIGGY" or "Info: POS/ZOMATO"
        Regex("""(?i)\binfo\s*[:\-]\s*(?:upi|pos|imps|neft|rtgs)?/?(?:\d{4,}/)?([A-Za-z][A-Za-z0-9 &._'\-]{1,35})"""),
        // "VPA swiggy@icici"
        Regex("""(?i)\bvpa\s+([A-Za-z0-9._\-]+)@[A-Za-z0-9.\-]+"""),
        // "at AMAZON INDIA", "to Chai Point", "from Rahul", "by ACME PAYROLL"
        Regex("""(?i)\b(?:at|to|from|by)\s+([A-Za-z][A-Za-z0-9 &._'\-]{1,35})""")
    )

    private val merchantStopRegex = Regex(
        pattern = """(?i)\b(?:on|using|via|ref|utr|avl|bal|a/c|acct|account|not you|if not|call|sms|info|upi|payment|completed|successfully|for)\b"""
    )

    fun containsSensitiveData(text: String): Boolean {
        val lower = text.lowercase()
        return sensitiveWordRegex.containsMatchIn(lower) ||
            sensitivePhrases.any { lower.contains(it) }
    }

    fun parse(title: String, body: String, fallbackSource: String): ParsedTransaction? {
        val combined = "$title $body".trim()
        if (combined.isBlank()) return null

        // Immediately reject messages containing OTPs, PINs, CVVs, or passwords.
        if (containsSensitiveData(combined)) return null

        // Ignore failed/declined attempts and collect requests where no money moved.
        if (nonCompletedRegex.containsMatchIn(combined)) return null

        val hasDebit = debitWordRegex.containsMatchIn(combined)
        val hasCredit = creditWordRegex.containsMatchIn(combined)

        val type = when {
            hasDebit && !hasCredit -> TransactionType.DEBIT
            hasCredit && !hasDebit -> TransactionType.CREDIT
            hasCredit && hasDebit -> resolveMixedKeywords(combined) ?: return null
            else -> return null
        }

        val amount = extractTransactionAmount(combined) ?: return null
        val cardLastFour = extractCardLastFour(combined)
        val merchant = extractMerchant(combined) ?: fallbackSource

        return ParsedTransaction(
            amount = amount,
            type = type,
            merchant = merchant,
            cardLastFour = cardLastFour
        )
    }

    private fun resolveMixedKeywords(text: String): String? {
        val lower = text.lowercase()
        // Refund / cashback / reversal alerts often also mention "paid" or "purchase".
        if (Regex("""\b(?:refund|refunded|cashback|reversed|reversal|credited back)\b""").containsMatchIn(lower)) {
            return TransactionType.CREDIT
        }
        return null
    }

    private fun extractTransactionAmount(text: String): Double? {
        val matches = amountRegex.findAll(text).toList()
        if (matches.isEmpty()) return null

        // Prefer the first amount NOT preceded by a balance/limit label.
        val nonBalanceMatch = matches.firstOrNull { match ->
            val prefixStart = (match.range.first - 30).coerceAtLeast(0)
            val prefix = text.substring(prefixStart, match.range.first)
            !balancePrefixRegex.containsMatchIn(prefix)
        } ?: matches.first()

        val cleaned = nonBalanceMatch.groupValues[1].replace(",", "")
        return cleaned.toDoubleOrNull()?.takeIf { it > 0.0 }
    }

    private fun extractCardLastFour(text: String): String? {
        for (pattern in cardLastFourPatterns) {
            val found = pattern.find(text)?.groupValues?.get(1)
            if (found != null && found.length == 4 && found.all { it.isDigit() }) {
                return found
            }
        }
        return null
    }

    private fun extractMerchant(text: String): String? {
        for (pattern in merchantPatterns) {
            val raw = pattern.find(text)?.groupValues?.get(1) ?: continue
            val cleaned = raw
                .split(merchantStopRegex)
                .firstOrNull()
                ?.replace(Regex("""\d{6,}"""), "")
                ?.trim(' ', '.', ',', '-', ':', ';', '/')
                ?.take(40)
                .orEmpty()

            // Skip generic tokens like "A" (from "credited to A/c") or "Card".
            if (cleaned.length >= 2 &&
                !cleaned.equals("card", ignoreCase = true) &&
                !cleaned.equals("your", ignoreCase = true) &&
                !cleaned.equals("a/c", ignoreCase = true) &&
                !cleaned.equals("ac", ignoreCase = true) &&
                !cleaned.equals("acct", ignoreCase = true) &&
                !cleaned.equals("account", ignoreCase = true)
            ) {
                return cleaned
            }
        }
        return null
    }
}
