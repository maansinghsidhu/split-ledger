package io.appfactory.splitledger.domain.ocr

import androidx.annotation.StringRes
import io.appfactory.splitledger.R
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.model.OcrTextLine

enum class DemoReceiptId(
    val title: String,
    val subtitle: String,
    val currencyCode: String,
) {
    BISTRO_RAMEN("Bistro Ramen & Izakaya", "Dinner for 4 • Tax + 18% Tip", "USD"),
    TRADER_JOES("Trader Joe's #104", "Shared Groceries • 7 Items", "USD"),
    ZURICH_CAFE("Cafe Odeon Zurich", "Travel Lunch • CHF + 7.7% MwSt", "CHF"),
    OFFICE_HARDWARE("Staples Business #412", "Tax-Deductible Supplies", "USD"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                BISTRO_RAMEN -> R.string.demo_bistro_ramen_title
                TRADER_JOES -> R.string.demo_trader_joes_title
                ZURICH_CAFE -> R.string.demo_zurich_cafe_title
                OFFICE_HARDWARE -> R.string.demo_office_hardware_title
            }

    @get:StringRes
    val subtitleRes: Int
        get() =
            when (this) {
                BISTRO_RAMEN -> R.string.demo_bistro_ramen_subtitle
                TRADER_JOES -> R.string.demo_trader_joes_subtitle
                ZURICH_CAFE -> R.string.demo_zurich_cafe_subtitle
                OFFICE_HARDWARE -> R.string.demo_office_hardware_subtitle
            }
}

data class DemoReceiptTemplate(
    val id: DemoReceiptId,
    val headerLines: List<String>,
    val itemRows: List<Pair<String, String>>,
    val footerRows: List<Pair<String, String>>,
    val ocrResult: OcrRecognitionResult,
)

/**
 * Interactive offline Demo/Sample Receipt Bench so users, testers, and devices without
 * a physical camera can explore itemized receipt OCR and Tap-to-Claim immediately.
 */
object DemoReceiptBench {
    val templates: List<DemoReceiptTemplate> = listOf(
        buildTemplate(
            id = DemoReceiptId.BISTRO_RAMEN,
            headerLines = listOf(
                "YOKOCHO RAMEN HOUSE",
                "418 Pine St, Seattle WA",
                "Date: 2026-11-28  Table 12",
            ),
            itemRows = listOf(
                "2x Tonkotsu Ramen" to "34.00",
                "Spicy Miso Ramen" to "17.50",
                "Crispy Pork Gyoza" to "11.00",
                "Matcha Highball" to "14.00",
                "Yuzu Soda" to "5.50",
                "Karaage Chicken" to "13.00",
            ),
            footerRows = listOf(
                "Subtotal" to "95.00",
                "Sales Tax 10.25%" to "9.74",
                "Service Charge 4%" to "3.80",
                "Tip 18%" to "17.10",
                "TOTAL" to "125.64",
            ),
        ),
        buildTemplate(
            id = DemoReceiptId.TRADER_JOES,
            headerLines = listOf(
                "TRADER JOE'S #104",
                "1210 Broadway Ave",
                "11/27/2026  06:42 PM",
            ),
            itemRows = listOf(
                "Organic Honeycrisp Apples" to "6.49",
                "2x Chili Onion Crunch" to "8.98",
                "Mandarin Orange Chicken" to "5.49",
                "Oat Beverage Barista" to "3.99",
                "Triple Cream Brie" to "7.29",
                "Sourdough Boule" to "4.49",
                "Sparkling Yuzu Water" to "4.99",
            ),
            footerRows = listOf(
                "Subtotal" to "41.72",
                "Tax" to "1.46",
                "TOTAL" to "43.18",
            ),
        ),
        buildTemplate(
            id = DemoReceiptId.ZURICH_CAFE,
            headerLines = listOf(
                "CAFE ODEON ZURICH",
                "Limmatquai 2, 8001 Zurich",
                "2026-11-26  CHF",
            ),
            itemRows = listOf(
                "2x Birchermuesli Bowl" to "CHF 23.00",
                "Rosti & Gruyere" to "CHF 26.50",
                "Flat White" to "CHF 6.20",
                "Espresso Doppio" to "CHF 5.80",
                "Alpine Tart" to "CHF 9.50",
            ),
            footerRows = listOf(
                "Subtotal" to "CHF 71.00",
                "MwSt VAT 7.7%" to "CHF 5.47",
                "Service Fee" to "CHF 4.00",
                "Tip" to "CHF 7.53",
                "TOTAL" to "CHF 88.00",
            ),
        ),
        buildTemplate(
            id = DemoReceiptId.OFFICE_HARDWARE,
            headerLines = listOf(
                "STAPLES STORE #0412",
                "Business Receipts Folder",
                "2026-11-25  Order #8841",
            ),
            itemRows = listOf(
                "USB-C GaN 65W Charger" to "44.99",
                "A4 Graph Ledger Pad x2" to "19.98",
                "Thermal Paper Rolls 6pk" to "16.50",
                "Ergonomic Desk Stand" to "38.00",
            ),
            footerRows = listOf(
                "Subtotal" to "119.47",
                "Sales Tax 8.5%" to "10.15",
                "TOTAL" to "129.62",
            ),
        ),
    )

    fun findTemplate(id: DemoReceiptId): DemoReceiptTemplate {
        val found = templates.firstOrNull { it.id == id }
        return found ?: templates.first()
    }

    private fun buildTemplate(
        id: DemoReceiptId,
        headerLines: List<String>,
        itemRows: List<Pair<String, String>>,
        footerRows: List<Pair<String, String>>,
    ): DemoReceiptTemplate {
        val totalRows = headerLines.size + 1 + itemRows.size + 1 + footerRows.size
        val step = 0.82f / totalRows.coerceAtLeast(1)
        val lines = mutableListOf<OcrTextLine>()
        val rawBuilder = StringBuilder()

        var y = 0.08f
        for (h in headerLines) {
            lines += OcrTextLine(h, 0.10f, y, 0.90f, y + step * 0.72f)
            rawBuilder.appendLine(h)
            y += step
        }
        y += step * 0.5f

        for ((label, price) in itemRows) {
            val rowText = "$label    $price"
            lines += OcrTextLine(rowText, 0.08f, y, 0.92f, y + step * 0.78f)
            rawBuilder.appendLine(rowText)
            y += step
        }
        y += step * 0.5f

        for ((label, price) in footerRows) {
            val rowText = "$label    $price"
            lines += OcrTextLine(rowText, 0.08f, y, 0.92f, y + step * 0.76f)
            rawBuilder.appendLine(rowText)
            y += step
        }

        return DemoReceiptTemplate(
            id = id,
            headerLines = headerLines,
            itemRows = itemRows,
            footerRows = footerRows,
            ocrResult =
            OcrRecognitionResult(
                rawText = rawBuilder.toString().trim(),
                lines = lines,
                engineName = "Interactive Sample Receipt Bench",
                confidence = 0.99f,
            ),
        )
    }
}
