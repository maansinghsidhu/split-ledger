package io.appfactory.splitledger.domain

import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.model.OcrTextLine
import io.appfactory.splitledger.domain.ocr.DemoReceiptBench
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.domain.ocr.ReceiptLineParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptLineParserAndCatalogTest {
    @Test
    fun parseAllFourDemoTemplates_extractsMerchantsBoxesFeesAndTaxHints() {
        assertEquals(4, DemoReceiptBench.templates.size)

        val ramen = ReceiptLineParser.parse(DemoReceiptBench.findTemplate(DemoReceiptId.BISTRO_RAMEN).ocrResult)
        assertEquals("Ramen House", ramen.merchantNormalized)
        assertEquals("USD", ramen.currencyCode)
        assertEquals(6, ramen.lineItems.size)
        assertTrue(ramen.lineItems.all { it.box != null })
        assertEquals(9500L, ramen.subtotalMinor)
        assertEquals(974L, ramen.taxMinor)
        assertEquals(380L, ramen.serviceChargeMinor)
        assertEquals(1710L, ramen.tipMinor)
        assertEquals(12564L, ramen.totalMinor)
        assertFalse(ramen.isTaxDeductibleHint)
        assertNull(ramen.reconciliationWarning)

        val groceries = ReceiptLineParser.parse(DemoReceiptBench.findTemplate(DemoReceiptId.TRADER_JOES).ocrResult)
        assertEquals("Trader Joe's", groceries.merchantNormalized)
        assertEquals(ExpenseCategory.GROCERIES, groceries.suggestedCategory)
        assertEquals(7, groceries.lineItems.size)
        assertTrue(groceries.lineItems.all { it.box != null })
        assertEquals(4318L, groceries.totalMinor)

        val zurich = ReceiptLineParser.parse(DemoReceiptBench.findTemplate(DemoReceiptId.ZURICH_CAFE).ocrResult)
        assertEquals("CAFE Odeon Zurich", zurich.merchantNormalized)
        assertEquals("CHF", zurich.currencyCode)
        assertEquals(5, zurich.lineItems.size)
        assertTrue(zurich.lineItems.all { it.box != null })
        assertEquals(547L, zurich.taxMinor)
        assertEquals(400L, zurich.serviceChargeMinor)
        assertEquals(753L, zurich.tipMinor)
        assertEquals(8800L, zurich.totalMinor)

        val staples = ReceiptLineParser.parse(DemoReceiptBench.findTemplate(DemoReceiptId.OFFICE_HARDWARE).ocrResult)
        assertEquals("Staples", staples.merchantNormalized)
        assertEquals(ExpenseCategory.BUSINESS_TAX, staples.suggestedCategory)
        assertTrue(staples.isTaxDeductibleHint)
        assertEquals(4, staples.lineItems.size)
        assertTrue(staples.lineItems.all { it.box != null })
        assertEquals(12962L, staples.totalMinor)
    }

    @Test
    fun parseNoisyReceipt_mergesSplitLinePrice_ignoresFooterNoise_andWarnsOnMismatch() {
        val lines =
            listOf(
                OcrTextLine("BLUE BOTTLE COFFEE #12", 0.10f, 0.05f, 0.85f, 0.09f),
                OcrTextLine("Pour Over Blend", 0.08f, 0.14f, 0.55f, 0.18f),
                OcrTextLine("6.50", 0.72f, 0.16f, 0.92f, 0.19f),
                OcrTextLine("Subtotal    12.00", 0.08f, 0.28f, 0.92f, 0.32f),
                OcrTextLine("VISA **** 4242    12.00", 0.08f, 0.38f, 0.92f, 0.42f),
                OcrTextLine("THANK YOU    12.00", 0.08f, 0.46f, 0.92f, 0.50f),
                OcrTextLine("TOTAL    12.00", 0.08f, 0.54f, 0.92f, 0.58f),
            )
        val ocr =
            OcrRecognitionResult(
                rawText = lines.joinToString("\n") { it.text },
                lines = lines,
                engineName = "Test OCR",
                confidence = 0.9f,
            )

        val parsed = ReceiptLineParser.parse(ocr)

        assertEquals("Blue Bottle Coffee", parsed.merchantNormalized)
        assertEquals(1, parsed.lineItems.size)
        assertEquals("Pour Over Blend", parsed.lineItems.first().name)
        assertEquals(650L, parsed.lineItems.first().lineTotalMinor)
        assertNotNull(parsed.reconciliationWarning)
    }

    @Test
    fun currencyCatalogAndMoneyFormatter_handleZeroDecimalCustomRatesAndEdgeInputs() {
        val jpy = CurrencyCatalog.convertMinor(10_00L, "USD", "JPY")
        assertEquals(1520L, jpy)

        val backToUsd = CurrencyCatalog.convertMinor(1520L, "JPY", "USD")
        assertEquals(10_00L, backToUsd)

        val chf = CurrencyCatalog.convertMinor(10_000L, "USD", "CHF")
        assertEquals(8800L, chf)

        val customJpy =
            CurrencyCatalog.convertMinor(
                amountMinor = 10_00L,
                fromCode = "USD",
                toCode = "JPY",
                customRates = mapOf("JPY" to 150.0),
            )
        assertEquals(1500L, customJpy)

        assertEquals("$12.50", MoneyFormatter.formatMinor(1250L, "USD"))
        assertEquals("+$12.50", MoneyFormatter.formatMinor(1250L, "USD", showPlusSign = true))
        assertEquals("-$12.50", MoneyFormatter.formatMinor(-1250L, "USD"))
        assertEquals("CAD 12.50", MoneyFormatter.formatMinor(1250L, "CAD", includeCodeWhenAmbiguous = true))
        assertEquals("¥1,520", MoneyFormatter.formatMinor(1520L, "JPY"))

        assertNull(MoneyFormatter.parseToMinor("", "USD"))
        assertNull(MoneyFormatter.parseToMinor("abc", "USD"))
        assertEquals(-1250L, MoneyFormatter.parseToMinor("-12.50", "USD"))
        assertEquals(1520L, MoneyFormatter.parseToMinor("1,520", "JPY"))
    }

    @Test
    fun parseWordBoundaries_doesNotMisclassifyCurrencySubstringsOrCavatappiAsTax() {
        val lines =
            listOf(
                OcrTextLine("SUNNY BISTRO", 0.10f, 0.05f, 0.80f, 0.09f),
                OcrTextLine("AVOCADO TOAST 12.50", 0.08f, 0.15f, 0.92f, 0.19f),
                OcrTextLine("AUDIO CABLE 19.99", 0.08f, 0.22f, 0.92f, 0.26f),
                OcrTextLine("CAVATAPPI PASTA 16.00", 0.08f, 0.29f, 0.92f, 0.33f),
                OcrTextLine("TOTAL 48.49", 0.08f, 0.40f, 0.92f, 0.44f),
            )
        val parsed =
            ReceiptLineParser.parse(
                OcrRecognitionResult(
                    rawText = lines.joinToString("\n") { it.text },
                    lines = lines,
                    engineName = "Test OCR",
                    confidence = 0.95f,
                ),
            )

        assertEquals("USD", parsed.currencyCode)
        assertEquals(0L, parsed.taxMinor)
        assertEquals(3, parsed.lineItems.size)
        assertEquals("AVOCADO TOAST", parsed.lineItems[0].name)
        assertEquals(1250L, parsed.lineItems[0].lineTotalMinor)
        assertEquals("AUDIO CABLE", parsed.lineItems[1].name)
        assertEquals(1999L, parsed.lineItems[1].lineTotalMinor)
        assertEquals("CAVATAPPI PASTA", parsed.lineItems[2].name)
        assertEquals(1600L, parsed.lineItems[2].lineTotalMinor)
    }

    @Test
    fun parseThousandsSeparators_scalesProperlyForUsdAndZeroDecimalJpy() {
        val usdLines =
            listOf(
                OcrTextLine("OMAKASE HOUSE", 0.10f, 0.05f, 0.80f, 0.09f),
                OcrTextLine("OMAKASE 12,800", 0.08f, 0.15f, 0.92f, 0.19f),
                OcrTextLine("TAX 1,280", 0.08f, 0.22f, 0.92f, 0.26f),
            )
        val usdParsed =
            ReceiptLineParser.parse(
                OcrRecognitionResult(
                    rawText = usdLines.joinToString("\n") { it.text },
                    lines = usdLines,
                    engineName = "Test OCR",
                    confidence = 0.95f,
                ),
            )
        assertEquals("USD", usdParsed.currencyCode)
        assertEquals(1280000L, usdParsed.lineItems.single().lineTotalMinor)
        assertEquals(128000L, usdParsed.taxMinor)
        assertEquals(1408000L, usdParsed.totalMinor)

        val jpyLines =
            listOf(
                OcrTextLine("TOKYO SUSHI JPY", 0.10f, 0.05f, 0.80f, 0.09f),
                OcrTextLine("OMAKASE 12,800", 0.08f, 0.15f, 0.92f, 0.19f),
                OcrTextLine("TAX 1,280", 0.08f, 0.22f, 0.92f, 0.26f),
            )
        val jpyParsed =
            ReceiptLineParser.parse(
                OcrRecognitionResult(
                    rawText = jpyLines.joinToString("\n") { it.text },
                    lines = jpyLines,
                    engineName = "Test OCR",
                    confidence = 0.95f,
                ),
            )
        assertEquals("JPY", jpyParsed.currencyCode)
        assertEquals(12800L, jpyParsed.lineItems.single().lineTotalMinor)
        assertEquals(1280L, jpyParsed.taxMinor)
        assertEquals(14080L, jpyParsed.totalMinor)
    }
}
