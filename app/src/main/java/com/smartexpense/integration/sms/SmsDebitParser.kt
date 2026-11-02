package com.smartexpense.integration.sms

import java.util.regex.Pattern

data class ParsedDebitInfo(
    val amount: Double,
    val merchant: String?,
    val paymentMethodName: String,
    val accountInfo: String?
)

object SmsDebitParser {

    // Regex to match currency amounts: Rs. 250, INR 1,200.50, Rs 500, Rs.250.00, etc.
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:(?:Rs\.?|INR|₹)\s*([\d,]+(?:\.\d{1,2})?)|([\d,]+(?:\.\d{1,2})?)\s*(?:Rs\.?|INR|₹))""",
        Pattern.CASE_INSENSITIVE
    )

    // Keywords that indicate a debit / expense
    private val DEBIT_KEYWORDS = listOf(
        "debited", "debit", "spent", "paid", "withdrawn", "sent rs", "sent inr",
        "transferred to", "vpa", "upi txn", "purchase of", "charged", "deducted"
    )

    // Keywords that indicate an incoming credit or non-expense
    private val EXCLUDE_KEYWORDS = listOf(
        "credited", "credit", "received", "deposited", "refund",
        "cashback", "reversed", "salary", "otp", "mandate created"
    )

    // Merchant extraction patterns: "to <merchant>", "at <merchant>", "info/ <merchant>"
    private val MERCHANT_PATTERNS = listOf(
        Pattern.compile("""(?:to|at|vpa|info\/|towards)\s+([A-Za-z0-9\s._@]{2,30})(?:\s+on|\s+ref|\s+txn|\s+via|\.|\,|$|\s+dated)""", Pattern.CASE_INSENSITIVE),
        Pattern.compile("""(?:paid to)\s+([A-Za-z0-9\s._@]{2,30})""", Pattern.CASE_INSENSITIVE)
    )

    fun parse(messageBody: String): ParsedDebitInfo? {
        if (messageBody.isBlank()) return null
        val lowerMessage = messageBody.lowercase()

        // 1. Must NOT contain credit / refund keywords
        for (exclude in EXCLUDE_KEYWORDS) {
            if (lowerMessage.contains(exclude) && !lowerMessage.contains("debited")) {
                return null
            }
        }

        // 2. Must contain at least one debit indicator
        val isDebit = DEBIT_KEYWORDS.any { lowerMessage.contains(it) }
        if (!isDebit) return null

        // 3. Extract Amount
        val matcher = AMOUNT_PATTERN.matcher(messageBody)
        var parsedAmount: Double? = null

        while (matcher.find()) {
            val amountStr = (matcher.group(1) ?: matcher.group(2))?.replace(",", "")?.trim()
            val amountVal = amountStr?.toDoubleOrNull()
            if (amountVal != null && amountVal > 0.0) {
                parsedAmount = amountVal
                break
            }
        }

        if (parsedAmount == null) return null

        // 4. Detect Payment Method
        val paymentMethod = when {
            lowerMessage.contains("upi") || lowerMessage.contains("vpa") || lowerMessage.contains("gpay") || lowerMessage.contains("phonepe") || lowerMessage.contains("paytm") -> "UPI"
            lowerMessage.contains("credit card") -> "Credit Card"
            lowerMessage.contains("debit card") || lowerMessage.contains("card") -> "Debit Card"
            lowerMessage.contains("atm") || lowerMessage.contains("cash") -> "Cash"
            lowerMessage.contains("netbanking") || lowerMessage.contains("neft") || lowerMessage.contains("rtgs") || lowerMessage.contains("imps") -> "Bank Transfer"
            else -> "UPI"
        }

        // 5. Extract Merchant or Reason hint if available
        var extractedMerchant: String? = null
        for (pattern in MERCHANT_PATTERNS) {
            val m = pattern.matcher(messageBody)
            if (m.find()) {
                val candidate = m.group(1)?.trim()?.replace(Regex("[,.]+$"), "")
                if (!candidate.isNullOrBlank() && candidate.length in 2..30 && !candidate.equals("your", true) && !candidate.equals("a/c", true)) {
                    extractedMerchant = cleanMerchantName(candidate)
                    break
                }
            }
        }

        // 6. Extract Account suffix (e.g. A/c XX1234)
        val accMatcher = Pattern.compile("""(?:A\/c|Acct|Card)\s*(?:no\.?)?\s*([X\d]{3,8})""", Pattern.CASE_INSENSITIVE).matcher(messageBody)
        val accountInfo = if (accMatcher.find()) accMatcher.group(0) else null

        return ParsedDebitInfo(
            amount = parsedAmount,
            merchant = extractedMerchant,
            paymentMethodName = paymentMethod,
            accountInfo = accountInfo
        )
    }

    private fun cleanMerchantName(raw: String): String {
        return raw
            .replace(Regex("""(?i)\b(upi|vpa|txn|ref|imps|neft)\b.*"""), "")
            .trim()
            .take(25)
            .ifEmpty { "Expense" }
    }
}
