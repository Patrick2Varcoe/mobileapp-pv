package com.example.applicationproject.ui

import java.util.*

data class ReceiptItem(
    val code: String = "",
    val name: String = "",
    val price: String = "",
    val quantity: Int = 1,
    val unitPrice: String = "",
    val isOnWatchList: Boolean = false
)

object ReceiptExtractor {
    private val PROVIDER_KEYWORDS = mapOf(
        "Tesco" to "Tesco",
        "Sainsbury" to "Sainsbury's",
        "Asda" to "Asda",
        "Morrisons" to "Morrisons",
        "Waitrose" to "Waitrose",
        "Aldi" to "Aldi",
        "Lidl" to "Lidl",
        "Marks & Spencer" to "M&S",
        "M&S" to "M&S"
    )

    // Public list for UI
    val ALL_PROVIDERS: List<String> = PROVIDER_KEYWORDS.values.distinct().sorted() + "Unknown"

    fun detectProvider(text: String?): String {
        if (text.isNullOrBlank()) return "Unknown"
        for ((keyword, provider) in PROVIDER_KEYWORDS) {
            if (text.contains(keyword, ignoreCase = true)) {
                return provider
            }
        }
        return "Unknown"
    }

    fun extractItems(text: String?): List<ReceiptItem> {
        if (text.isNullOrBlank()) return emptyList()

        val items = mutableListOf<ReceiptItem>()
        val lines = text.split("\n")

        val codeRegex = Regex("""\b\d{5,13}\b""")
        val priceRegex = Regex("""\d+\.\d{2}""")
        val multiplierRegex = Regex("""\b(\d+)\s*[xX]\b""")

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val codeMatch = codeRegex.find(line)
            val priceMatch = priceRegex.find(line)

            if (codeMatch != null && priceMatch != null) {
                val code = codeMatch.value
                val rawPriceStr = priceMatch.value
                val totalLinePrice = rawPriceStr.toDoubleOrNull() ?: 0.0
                
                var quantity = 1
                var unitPriceValue = totalLinePrice
                
                if (i > 0) {
                    val prevLine = lines[i - 1]
                    val multMatch = multiplierRegex.find(prevLine)
                    if (multMatch != null) {
                        quantity = multMatch.groupValues[1].toIntOrNull() ?: 1
                        if (quantity > 1) {
                            unitPriceValue = totalLinePrice / quantity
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
                        price = String.format(Locale.UK, "%.2f", totalLinePrice),
                        quantity = quantity,
                        unitPrice = String.format(Locale.UK, "%.2f", unitPriceValue),
                        isOnWatchList = false
                    )
                )
            }
            i++
        }

        return items
    }
}
