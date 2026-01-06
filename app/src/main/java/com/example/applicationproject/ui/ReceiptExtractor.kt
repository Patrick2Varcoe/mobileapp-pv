package com.example.applicationproject.ui

import java.util.*

data class ReceiptItem(
    val code: String = "",
    val name: String = "",
    val price: String = "",
    val isOnWatchList: Boolean = false
)

object ReceiptExtractor {
    /**
     * Attempts to extract items from receipt text.
     * Handles standard format and multi-item multipliers (e.g., "2 x").
     */
    fun extractItems(text: String?): List<ReceiptItem> {
        if (text.isNullOrBlank()) return emptyList()

        val items = mutableListOf<ReceiptItem>()
        val lines = text.split("\n")

        val codeRegex = Regex("""\b\d{5,13}\b""")
        val priceRegex = Regex("""\d+\.\d{2}""")
        val multiplierRegex = Regex("""\b(\d+)\s*[xX]\b""") // Matches "2 x" or "2x"

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val codeMatch = codeRegex.find(line)
            val priceMatch = priceRegex.find(line)

            if (codeMatch != null && priceMatch != null) {
                val code = codeMatch.value
                val rawPriceStr = priceMatch.value
                var finalPrice = rawPriceStr.toDoubleOrNull() ?: 0.0
                
                // Look back to the previous line for a multiplier
                if (i > 0) {
                    val prevLine = lines[i - 1]
                    val multMatch = multiplierRegex.find(prevLine)
                    if (multMatch != null) {
                        val multiplier = multMatch.groupValues[1].toDoubleOrNull() ?: 1.0
                        if (multiplier > 1.0) {
                            finalPrice /= multiplier
                        }
                    }
                }

                val startIndex = codeMatch.range.last + 1
                val endIndex = priceMatch.range.first
                val name = if (startIndex < endIndex) {
                    line.substring(startIndex, endIndex).trim()
                } else {
                    "Unknown Item"
                }

                items.add(
                    ReceiptItem(
                        code = code,
                        name = name,
                        price = String.format(Locale.UK, "%.2f", finalPrice),
                        isOnWatchList = false
                    )
                )
            }
            i++
        }

        return items
    }
}
