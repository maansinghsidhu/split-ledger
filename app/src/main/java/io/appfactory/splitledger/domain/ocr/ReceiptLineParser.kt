package io.appfactory.splitledger.domain.ocr

import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.model.OcrTextLine
import io.appfactory.splitledger.domain.model.ParsedReceipt
import io.appfactory.splitledger.domain.model.ParsedReceiptLineItem
import io.appfactory.splitledger.domain.model.ReceiptBoundingBox
import kotlin.math.abs
import kotlin.math.roundToLong

private data class MergedRow(
    val text: String,
    val box: ReceiptBoundingBox,
)

private class ParseAccumulator(
    val merchantRaw: String,
    val currencyCode: String,
) {
    val items = mutableListOf<ParsedReceiptLineItem>()
    var subtotalMinor: Long = 0L
    var taxMinor: Long = 0L
    var serviceMinor: Long = 0L
    var tipMinor: Long = 0L
    var totalMinor: Long = 0L
}

/**
 * Structured thermal/printed receipt parser converting raw OCR lines and bounding boxes
 * into merchant, date, currency, itemized dishes/products, tax, service charge, and tip.
 */
object ReceiptLineParser {
    private val trailingAmountRegex =
        Regex(
            """^(.*?)[\s:]+([\$€£¥₹]|CHF|USD|EUR|GBP|CAD|AUD|JPY)?\s*""" +
                """(-?(?:\d{1,3}(?:,\d{3})+|\d{1,6})(?:[.,]\d{2})?)\s*[A-Z]?$""",
        )
    private val standaloneAmountRegex =
        Regex(
            """^\s*([\$€£¥₹]|CHF|USD|EUR|GBP|CAD|AUD|JPY)?\s*""" +
                """(-?(?:\d{1,3}(?:,\d{3})+|\d{1,6})(?:[.,]\d{2})?)\s*[A-Z]?\s*$""",
        )

    fun parse(ocrResult: OcrRecognitionResult): ParsedReceipt {
        val sortedLines =
            ocrResult.lines
                .filter {
                    it.text.isNotBlank() &&
                        it.leftNorm.isFinite() &&
                        it.topNorm.isFinite() &&
                        it.rightNorm.isFinite() &&
                        it.bottomNorm.isFinite()
                }
                .map { line -> line.copy(text = line.text.trim().take(200)) }
                .sortedWith(compareBy<OcrTextLine> { (it.topNorm * 40f).toInt() }.thenBy { it.leftNorm })
        val mergedRows = ReceiptRowHelpers.clusterIntoRows(sortedLines, trailingAmountRegex, standaloneAmountRegex)

        val currency = ReceiptRowHelpers.detectCurrency(ocrResult.rawText, mergedRows.map { it.text })
        val minorUnits = CurrencyCatalog.findByCode(currency).minorUnits
        val merchantRaw = ReceiptRowHelpers.extractMerchant(mergedRows, trailingAmountRegex)
        val dateDisplay = ReceiptRowHelpers.extractDate(mergedRows)

        val acc = ParseAccumulator(merchantRaw = merchantRaw, currencyCode = currency)
        mergedRows.forEach { row -> processReceiptRow(row, minorUnits, acc) }

        val itemsSum = acc.items.sumOf { it.lineTotalMinor }
        val finalSubtotal = if (acc.subtotalMinor == 0L && itemsSum > 0L) itemsSum else acc.subtotalMinor
        val computedTotal = finalSubtotal + acc.taxMinor + acc.serviceMinor + acc.tipMinor
        val finalTotal = if (acc.totalMinor == 0L) computedTotal else acc.totalMinor

        val warning =
            ReceiptRowHelpers.buildReconciliationWarning(
                itemsSum = itemsSum,
                subtotalMinor = finalSubtotal,
                computedTotal = computedTotal,
                totalMinor = finalTotal,
                currencyCode = currency,
            )
        val classification =
            MerchantCategoryCatalog.classify(
                merchantRaw = merchantRaw,
                lineItemNames = acc.items.map { it.name },
            )

        return ParsedReceipt(
            merchantRaw = merchantRaw,
            merchantNormalized = classification.normalizedMerchant,
            dateDisplay = dateDisplay,
            currencyCode = currency,
            lineItems = acc.items,
            subtotalMinor = finalSubtotal,
            taxMinor = acc.taxMinor,
            serviceChargeMinor = acc.serviceMinor,
            tipMinor = acc.tipMinor,
            totalMinor = finalTotal,
            suggestedCategory = classification.category,
            isTaxDeductibleHint = classification.isTaxDeductible,
            reconciliationWarning = warning,
        )
    }

    private fun processReceiptRow(
        row: MergedRow,
        minorUnits: Int,
        acc: ParseAccumulator,
    ) {
        val lineText = row.text.trim()
        val match =
            if (lineText.isNotEmpty() && !ReceiptRowHelpers.isNoiseLine(lineText)) {
                trailingAmountRegex.find(lineText)
            } else {
                null
            } ?: return

        val rawLabel = match.groupValues[1].trim().trimEnd('.', '-', ':')
        val amountMinor = ReceiptRowHelpers.parseAmountToken(match.groupValues[3], minorUnits) ?: 0L
        if (rawLabel.isBlank() || amountMinor <= 0L) return

        val lower = rawLabel.lowercase()
        when {
            ReceiptRowHelpers.isSubtotalLabel(lower) -> acc.subtotalMinor = amountMinor
            ReceiptRowHelpers.isTaxLabel(lower) -> acc.taxMinor += amountMinor
            ReceiptRowHelpers.isServiceChargeLabel(lower) -> acc.serviceMinor += amountMinor
            ReceiptRowHelpers.isTipLabel(lower) -> acc.tipMinor += amountMinor
            ReceiptRowHelpers.isGrandTotalLabel(lower) -> acc.totalMinor = amountMinor
            else -> appendLineItem(rawLabel, amountMinor, row.box, acc)
        }
    }

    private fun appendLineItem(
        rawLabel: String,
        amountMinor: Long,
        box: ReceiptBoundingBox,
        acc: ParseAccumulator,
    ) {
        val (cleanName, qty) = ReceiptRowHelpers.extractQuantity(rawLabel)
        if (cleanName.length >= 2 && !ReceiptRowHelpers.looksLikeAddressOrId(cleanName)) {
            val unitMinor = if (qty > 1) (amountMinor.toDouble() / qty).roundToLong() else amountMinor
            acc.items +=
                ParsedReceiptLineItem(
                    name = cleanName,
                    quantity = qty,
                    unitPriceMinor = unitMinor,
                    lineTotalMinor = amountMinor,
                    box = box,
                    categoryHint = MerchantCategoryCatalog.classify(acc.merchantRaw, listOf(cleanName)).category,
                )
        }
    }
}

@Suppress("TooManyFunctions")
private object ReceiptRowHelpers {
    private val qtyPrefixRegex = Regex("""^(\d{1,2})\s*[xX×@]\s+(.+)$""")
    private val qtySuffixRegex = Regex("""^(.+?)\s+[xX×](\d{1,2})$""")
    private val thousandsGroupedRegex = Regex("""^-?\d{1,3}(?:,\d{3})+$""")
    private val euDecimalCommaRegex = Regex("""^-?\d+,\d{1,2}$""")
    private val currencyCodeRegex = Regex("""\b(CHF|EUR|GBP|JPY|INR|CAD|AUD|MXN)\b""")
    private val taxKeywordRegex = Regex("""\b(tax|sales tax|hst|gst|vat|mwst)\b""")
    private val serviceKeywordRegex = Regex("""\b(service\s+(?:charge|fee)|surcharge|admin\s+fee)\b""")
    private val dateRegex =
        Regex(
            """(\d{4}-\d{2}-\d{2}|\d{1,2}[/-]\d{1,2}[/-]\d{2,4}|""" +
                """(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{1,2},?\s+\d{4})""",
            RegexOption.IGNORE_CASE,
        )
    private val ignoredFooterWords =
        listOf(
            "thank you", "thanks for", "visa", "mastercard", "amex", "debit", "credit",
            "auth code", "approval", "terminal", "server:", "cashier", "table ", "guest",
            "order #", "check #", "receipt #", "change due", "cash tendered", "balance due",
            "amount tendered", "customer copy", "merchant copy", "powered by", "www.",
            "http", "tel:", "phone:",
        )
    private val symbolCurrencyTokens =
        listOf(
            "€" to "EUR",
            "£" to "GBP",
            "¥" to "JPY",
            "円" to "JPY",
            "₹" to "INR",
        )

    fun clusterIntoRows(
        lines: List<OcrTextLine>,
        trailingAmountRegex: Regex,
        standaloneAmountRegex: Regex,
    ): List<MergedRow> {
        if (lines.isEmpty()) return emptyList()
        val rows = mutableListOf<MutableList<OcrTextLine>>()
        for (line in lines) {
            if (!hasFiniteBox(line)) continue
            val midY = (line.topNorm + line.bottomNorm) * 0.5f
            val targetRow =
                rows.firstOrNull { existing ->
                    val ref = existing.first()
                    val refMidY = (ref.topNorm + ref.bottomNorm) * 0.5f
                    val rowHeight = (ref.bottomNorm - ref.topNorm).coerceAtLeast(0.015f)
                    abs(midY - refMidY) <= rowHeight * 0.68f
                }
            if (targetRow != null) targetRow += line else rows += mutableListOf(line)
        }
        val merged =
            rows.map { rowLines ->
                val ordered = rowLines.sortedBy { it.leftNorm }
                val text =
                    ordered
                        .joinToString(" ") { it.text.trim() }
                        .replace(Regex("""\s+"""), " ")
                        .trim()
                        .take(200)
                val box =
                    ReceiptBoundingBox(
                        leftNorm = ordered.minOf { it.leftNorm }.coerceIn(0f, 1f),
                        topNorm = ordered.minOf { it.topNorm }.coerceIn(0f, 1f),
                        rightNorm = ordered.maxOf { it.rightNorm }.coerceIn(0f, 1f),
                        bottomNorm = ordered.maxOf { it.bottomNorm }.coerceIn(0f, 1f),
                    )
                MergedRow(text = text, box = box)
            }
        return pairSplitPriceRows(merged, trailingAmountRegex, standaloneAmountRegex)
    }

    private fun hasFiniteBox(line: OcrTextLine): Boolean = line.leftNorm.isFinite() &&
        line.topNorm.isFinite() &&
        line.rightNorm.isFinite() &&
        line.bottomNorm.isFinite()

    private fun pairSplitPriceRows(
        rows: List<MergedRow>,
        trailingAmountRegex: Regex,
        standaloneAmountRegex: Regex,
    ): List<MergedRow> {
        val result = mutableListOf<MergedRow>()
        var idx = 0
        while (idx < rows.size) {
            val current = rows[idx]
            val next = rows.getOrNull(idx + 1)
            val shouldMerge =
                next != null &&
                    !trailingAmountRegex.matches(current.text) &&
                    standaloneAmountRegex.matches(next.text) &&
                    abs(next.box.topNorm - current.box.topNorm) < 0.06f
            if (shouldMerge) {
                val nextRow = requireNotNull(next)
                val combinedBox =
                    ReceiptBoundingBox(
                        leftNorm = minOf(current.box.leftNorm, nextRow.box.leftNorm),
                        topNorm = minOf(current.box.topNorm, nextRow.box.topNorm),
                        rightNorm = maxOf(current.box.rightNorm, nextRow.box.rightNorm),
                        bottomNorm = maxOf(current.box.bottomNorm, nextRow.box.bottomNorm),
                    )
                result += MergedRow("${current.text} ${nextRow.text.trim()}", combinedBox)
                idx += 2
            } else {
                result += current
                idx++
            }
        }
        return result
    }

    fun extractMerchant(
        rows: List<MergedRow>,
        trailingAmountRegex: Regex,
    ): String {
        val candidate =
            rows.take(5).firstOrNull { row ->
                val t = row.text.trim()
                t.length >= 3 &&
                    !trailingAmountRegex.matches(t) &&
                    !dateRegex.containsMatchIn(t) &&
                    !looksLikeAddressOrId(t) &&
                    t.any { it.isLetter() }
            }
        return candidate?.text?.trim() ?: "Receipt"
    }

    fun extractDate(rows: List<MergedRow>): String? {
        val match = rows.firstNotNullOfOrNull { row -> dateRegex.find(row.text) }
        return match?.value
    }

    fun detectCurrency(
        rawText: String,
        lines: List<String>,
    ): String {
        val text = "$rawText ${lines.joinToString(" ")}".uppercase()
        val codeMatch = currencyCodeRegex.find(text)?.groupValues?.get(1)
        return codeMatch
            ?: symbolCurrencyTokens.firstOrNull { (symbol, _) -> symbol in text }?.second
            ?: "USD"
    }

    fun parseAmountToken(
        token: String,
        minorUnits: Int,
    ): Long? {
        val trimmed = token.trim()
        val normalized =
            when {
                thousandsGroupedRegex.matches(trimmed) -> trimmed.replace(",", "")
                euDecimalCommaRegex.matches(trimmed) -> trimmed.replace(',', '.')
                else -> trimmed.replace(",", "")
            }
        return normalized.toDoubleOrNull()?.let { parsed ->
            var factor = 1.0
            repeat(minorUnits.coerceIn(0, 4)) { factor *= 10.0 }
            (parsed * factor).roundToLong()
        }
    }

    fun extractQuantity(label: String): Pair<String, Int> {
        val prefix = qtyPrefixRegex.find(label)
        val suffix = qtySuffixRegex.find(label)
        return when {
            prefix != null -> {
                val qty = prefix.groupValues[1].toIntOrNull()?.coerceIn(1, 99) ?: 1
                prefix.groupValues[2].trim() to qty
            }
            suffix != null -> {
                val qty = suffix.groupValues[2].toIntOrNull()?.coerceIn(1, 99) ?: 1
                suffix.groupValues[1].trim() to qty
            }
            else -> label.trim() to 1
        }
    }

    fun isSubtotalLabel(lower: String): Boolean = lower == "subtotal" ||
        lower.startsWith("sub total") ||
        lower.startsWith("sub-total") ||
        lower.startsWith("items total") ||
        lower.startsWith("merchandise")

    fun isTaxLabel(lower: String): Boolean = taxKeywordRegex.containsMatchIn(lower)

    fun isServiceChargeLabel(lower: String): Boolean = serviceKeywordRegex.containsMatchIn(lower)

    fun isTipLabel(lower: String): Boolean = lower == "tip" ||
        lower.startsWith("tip ") ||
        lower.contains("gratuity") ||
        lower.contains("suggested tip")

    fun isGrandTotalLabel(lower: String): Boolean = lower == "total" ||
        lower == "grand total" ||
        lower == "amount due" ||
        lower == "total due" ||
        lower.startsWith("total ") ||
        lower.endsWith(" total")

    fun isNoiseLine(line: String): Boolean = ignoredFooterWords.any { it in line.lowercase() }

    fun looksLikeAddressOrId(text: String): Boolean {
        val lower = text.lowercase()
        val hasStreetHint =
            listOf("ave", "street", "st ", "blvd", "road", "rd ", "suite", "zip", "phone").any { it in lower }
        val digits = text.count { it.isDigit() }
        return hasStreetHint || (digits > text.count { it.isLetter() } && text.length >= 6)
    }

    fun buildReconciliationWarning(
        itemsSum: Long,
        subtotalMinor: Long,
        computedTotal: Long,
        totalMinor: Long,
        currencyCode: String,
    ): String? {
        val subDiff = abs(itemsSum - subtotalMinor)
        val totalDiff = abs(computedTotal - totalMinor)
        return when {
            itemsSum > 0L && subtotalMinor > 0L && subDiff > 5L ->
                "Line items sum differs from parsed subtotal in $currencyCode — tap any row to adjust."
            totalMinor > 0L && totalDiff > 5L ->
                "Receipt total differs slightly from subtotal + tax + tip — verify fees before saving."
            else -> null
        }
    }
}
