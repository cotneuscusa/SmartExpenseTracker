

package com.example.smartexpensetracker

import java.util.Locale

data class ReceiptItem(
    val name: String,
    val amount: Double
)

data class ReceiptData(
    val merchant: String,
    val total: Double?,
    val date: String?,
    val rawText: String,
    val items: List<ReceiptItem> = emptyList()
)

object ReceiptParser {

    private val amountRegex = Regex(
        """(?:€\s*)?(\d{1,6}[.,]\d{2})(?:\s*€)?"""
    )

    private val datePatterns = listOf(
        Regex("""\b(\d{2}[./-]\d{2}[./-]\d{4})\b"""),
        Regex("""\b(\d{4}-\d{2}-\d{2})\b""")
    )

    private val excludedKeywords = listOf(
        "TOTAL",
        "SUBTOTAL",
        "GRAND TOTAL",
        "AMOUNT DUE",
        "TO PAY",
        "TAX",
        "VAT",
        "CHANGE",
        "CASH",
        "CARD",
        "DISCOUNT",
        "SAVINGS",
        "BALANCE",
        "RECEIVED",
        "PAYMENT",
        "THANK YOU"
    )

    fun parse(text: String): ReceiptData {

        val lines = text.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val merchant = lines.firstOrNull() ?: "Unknown Merchant"

        // Extract total amount.
        var total: Double? = null

        for (keyword in listOf(
            "GRAND TOTAL",
            "AMOUNT DUE",
            "TOTAL",
            "TO PAY"
        )) {
            val matchingLine = lines.lastOrNull {
                it.uppercase(Locale.ROOT).contains(keyword)
            }

            if (matchingLine != null) {
                val amount = amountRegex.findAll(matchingLine).lastOrNull()

                if (amount != null) {
                    total = amount.groupValues[1]
                        .replace(',', '.')
                        .toDoubleOrNull()
                    break
                }
            }
        }

        if (total == null) {
            total = amountRegex.findAll(text)
                .mapNotNull {
                    it.groupValues[1]
                        .replace(',', '.')
                        .toDoubleOrNull()
                }
                .maxOrNull()
        }

        // Extract receipt date.
        var detectedDate: String? = null

        for (pattern in datePatterns) {
            val match = pattern.find(text)

            if (match != null) {
                detectedDate = match.value
                break
            }
        }

        // Extract individual purchased items.
        val items = extractItems(lines)

        return ReceiptData(
            merchant = merchant,
            total = total,
            date = detectedDate,
            rawText = text,
            items = items
        )
    }

    private fun extractItems(lines: List<String>): List<ReceiptItem> {

        val items = mutableListOf<ReceiptItem>()

        for (line in lines) {

            val upperLine = line.uppercase(Locale.ROOT)

            // Ignore totals, taxes, payment information, etc.
            if (excludedKeywords.any { upperLine.contains(it) }) {
                continue
            }

            // Ignore dates.
            if (datePatterns.any { it.containsMatchIn(line) }) {
                continue
            }

            val amountMatch = amountRegex.find(line) ?: continue

            val amount = amountMatch.groupValues[1]
                .replace(',', '.')
                .toDoubleOrNull() ?: continue

            // Remove the price from the line to get the item name.
            val itemName = line
                .removeRange(amountMatch.range)
                .replace(Regex("""[€$£]"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim()
                .trim('-', ':', '.', '*')

            // Ignore lines that contain only a price.
            if (itemName.length < 2) {
                continue
            }

            items.add(
                ReceiptItem(
                    name = itemName,
                    amount = amount
                )
            )
        }

        return items
    }
}
