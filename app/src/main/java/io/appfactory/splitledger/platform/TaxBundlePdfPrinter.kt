package io.appfactory.splitledger.platform

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class TaxPdfPaints {
    val title =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 20, 23)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 18f
        }
    val sub =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(78, 85, 96)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 10f
        }
    val row =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 20, 23)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 11f
        }
    val amount =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 82, 255)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(218, 214, 203)
        strokeWidth = 1f
    }
}

private data class PdfBundleConfig(
    val groupsById: Map<Long, LedgerGroup>,
    val baseCurrency: String,
    val customRates: Map<String, Double>,
    val titleLabel: String,
    val totalCount: Int,
    val totalInBaseFormatted: String,
)

/**
 * Multi-page printable Tax & Travel Bundle PDF generator for Pro batch folder exports.
 */
object TaxBundlePdfPrinter {
    @Suppress("LongParameterList")
    suspend fun writeTaxBundlePdf(
        context: Context,
        expenses: List<ExpenseRecord>,
        groupsById: Map<Long, LedgerGroup>,
        baseCurrency: String,
        customRates: Map<String, Double>,
        titleLabel: String = "Tax & Travel Receipt Bundle",
    ): File = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        try {
            val paints = TaxPdfPaints()
            val sorted = expenses.sortedByDescending { it.occurredAtMs }
            val totalInBase =
                sorted.sumOf { exp ->
                    CurrencyCatalog.convertMinor(exp.totalMinor, exp.currencyCode, baseCurrency, customRates)
                }
            val config =
                PdfBundleConfig(
                    groupsById = groupsById,
                    baseCurrency = baseCurrency,
                    customRates = customRates,
                    titleLabel = titleLabel,
                    totalCount = sorted.size,
                    totalInBaseFormatted = MoneyFormatter.formatMinor(totalInBase, baseCurrency),
                )
            val chunks = if (sorted.isEmpty()) listOf(emptyList()) else sorted.chunked(24)
            chunks.forEachIndexed { pageIdx, chunk ->
                drawPdfPage(doc, pageIdx, chunks.size, chunk, config, paints)
            }

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "splitledger-tax-bundle-${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            outFile
        } finally {
            doc.close()
        }
    }

    @Suppress("LongParameterList")
    private fun drawPdfPage(
        doc: PdfDocument,
        pageIdx: Int,
        totalPages: Int,
        chunk: List<ExpenseRecord>,
        config: PdfBundleConfig,
        paints: TaxPdfPaints,
    ) {
        val pageWidth = 595
        val margin = 40f
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, 842, pageIdx + 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        var y = 52f
        canvas.drawText("SplitLedger — ${config.titleLabel}", margin, y, paints.title)
        y += 18f
        val summary =
            "Page ${pageIdx + 1}/$totalPages  •  Entries: ${config.totalCount}  •  " +
                "Total (${config.baseCurrency}): ${config.totalInBaseFormatted}"
        canvas.drawText(summary, margin, y, paints.sub)
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, paints.line)
        y += 22f

        if (chunk.isEmpty()) {
            canvas.drawText("No receipts matched this filter.", margin, y, paints.row)
        } else {
            chunk.forEach { exp ->
                y = drawExpenseRow(canvas, exp, config, paints, margin, pageWidth - margin, y)
            }
        }
        doc.finishPage(page)
    }

    @Suppress("LongParameterList")
    private fun drawExpenseRow(
        canvas: android.graphics.Canvas,
        exp: ExpenseRecord,
        config: PdfBundleConfig,
        paints: TaxPdfPaints,
        left: Float,
        right: Float,
        y: Float,
    ): Float {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(exp.occurredAtMs))
        val groupTag = exp.groupId?.let { config.groupsById[it]?.name } ?: "Personal"
        val taxTag = if (exp.isTaxDeductible) "[TAX] " else ""
        val label = "$dateStr  $taxTag${exp.title} ($groupTag)".take(54)
        val converted =
            CurrencyCatalog.convertMinor(
                exp.totalMinor,
                exp.currencyCode,
                config.baseCurrency,
                config.customRates,
            )
        val rightText =
            if (exp.currencyCode == config.baseCurrency) {
                MoneyFormatter.formatMinor(exp.totalMinor, exp.currencyCode)
            } else {
                val orig = MoneyFormatter.formatMinor(exp.totalMinor, exp.currencyCode)
                val base = MoneyFormatter.formatMinor(converted, config.baseCurrency)
                "$orig ($base)"
            }
        canvas.drawText(label, left, y, paints.row)
        canvas.drawText(rightText, right, y, paints.amount)
        val nextY = y + 26f
        canvas.drawLine(left, nextY - 10f, right, nextY - 10f, paints.line)
        return nextY
    }
}
