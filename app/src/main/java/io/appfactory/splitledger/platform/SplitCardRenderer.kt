package io.appfactory.splitledger.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerMember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class CardPaints {
    val cobalt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(0, 82, 255) }
    val ink =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 20, 23)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 42f
        }
    val totalInk = Paint(ink).apply { textSize = 36f }
    val body =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(38, 43, 50)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 28f
        }
    val muted =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 99, 110)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 23f
        }
    val mono =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 20, 23)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 28f
            textAlign = Paint.Align.RIGHT
        }
    val totalMono = Paint(mono).apply {
        textSize = 38f
        color = Color.rgb(0, 82, 255)
    }
    val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(218, 214, 203)
        strokeWidth = 2f
    }
}

private data class CardBounds(
    val width: Float = 1080f,
    val pad: Float = 72f,
    val sheetBottom: Float,
)

/**
 * Renders a crisp, high-resolution Swiss thermal-receipt PNG summary card for sharing
 * itemized or proportional splits with friends without requiring them to install the app.
 */
object SplitCardRenderer {
    suspend fun renderExpenseCardPng(
        context: Context,
        expense: ExpenseRecord,
        membersById: Map<Long, LedgerMember>,
        groupName: String?,
    ): File = withContext(Dispatchers.IO) {
        val bitmap = createExpenseCardBitmap(expense, membersById, groupName)
        try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName =
                expense.title
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "-")
                    .trim('-')
                    .ifBlank { "receipt" }
                    .take(28)
            val file = File(exportDir, "splitledger-$safeName-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file
        } finally {
            bitmap.recycle()
        }
    }

    fun createExpenseCardBitmap(
        expense: ExpenseRecord,
        membersById: Map<Long, LedgerMember>,
        groupName: String?,
    ): Bitmap {
        val width = 1080
        val lineItemsCount = expense.lineItems.size.coerceAtMost(18)
        val sharesCount = expense.shares.size.coerceAtMost(12)
        val height = (640 + (lineItemsCount * 54) + (sharesCount * 58)).coerceIn(760, 2600)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(229, 226, 217))

        val bounds = CardBounds(sheetBottom = height - 40f)
        drawSerratedReceiptPaper(canvas, 40f, 40f, width - 40f, bounds.sheetBottom)

        val paints = CardPaints()
        var y = drawHeader(canvas, expense, membersById, groupName, paints, bounds)
        y = drawLineItems(canvas, expense, membersById, paints, bounds, y)
        y = drawTotals(canvas, expense, paints, bounds, y)
        drawShares(canvas, expense, membersById, paints, bounds, y)

        canvas.drawText(
            "100% OFFLINE SPLIT  •  LARGEST-REMAINDER EXACT MATH",
            bounds.pad,
            bounds.sheetBottom - 44f,
            paints.muted,
        )
        return bitmap
    }

    @Suppress("LongParameterList")
    private fun drawHeader(
        canvas: Canvas,
        expense: ExpenseRecord,
        membersById: Map<Long, LedgerMember>,
        groupName: String?,
        paints: CardPaints,
        bounds: CardBounds,
    ): Float {
        var y = 108f
        canvas.drawRect(bounds.pad, y - 34f, bounds.pad + 14f, y - 4f, paints.cobalt)
        canvas.drawText("SPLITLEDGER // RECEIPT CARD", bounds.pad + 26f, y - 8f, paints.muted)
        y += 42f

        val merchantHeading = expense.merchantNormalized.ifBlank { expense.title }.take(34)
        canvas.drawText(merchantHeading, bounds.pad, y, paints.ink)
        y += 40f

        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(expense.occurredAtMs))
        val payerName = expense.paidByMemberId?.let { membersById[it]?.name } ?: "Self"
        val metaLine =
            listOfNotNull(groupName?.take(20), dateStr, "${expense.splitMode.label} Split", "Paid: $payerName")
                .joinToString("  •  ")
        canvas.drawText(metaLine, bounds.pad, y, paints.muted)
        y += 28f
        canvas.drawLine(bounds.pad, y, bounds.width - bounds.pad, y, paints.rule)
        return y + 42f
    }

    @Suppress("LongParameterList")
    private fun drawLineItems(
        canvas: Canvas,
        expense: ExpenseRecord,
        membersById: Map<Long, LedgerMember>,
        paints: CardPaints,
        bounds: CardBounds,
        startY: Float,
    ): Float {
        if (expense.lineItems.isEmpty()) return startY
        var y = startY
        canvas.drawText("ITEMIZED RECEIPT", bounds.pad, y, paints.muted)
        y += 38f
        for (item in expense.lineItems.take(18)) {
            val claimants =
                if (item.claimedByMemberIds.isEmpty()) {
                    "Unclaimed"
                } else {
                    item.claimedByMemberIds.mapNotNull { membersById[it]?.name?.take(8) }.joinToString(",")
                }
            val qtyStr = if (item.quantity > 1) "${item.quantity}x " else ""
            val title = "$qtyStr${item.name} [$claimants]".take(38)
            val price = MoneyFormatter.formatMinor(item.lineTotalMinor, expense.currencyCode)
            drawKeyValRow(canvas, title, price, bounds, y, paints.body, paints.mono)
            y += 48f
        }
        canvas.drawLine(bounds.pad, y - 10f, bounds.width - bounds.pad, y - 10f, paints.rule)
        return y + 30f
    }

    private fun drawTotals(
        canvas: Canvas,
        expense: ExpenseRecord,
        paints: CardPaints,
        bounds: CardBounds,
        startY: Float,
    ): Float {
        var y = startY
        val rows =
            buildList {
                add("Subtotal" to expense.subtotalMinor)
                if (expense.taxMinor > 0L) add("Tax" to expense.taxMinor)
                if (expense.serviceChargeMinor > 0L) add("Service Charge" to expense.serviceChargeMinor)
                if (expense.tipMinor > 0L) add("Tip" to expense.tipMinor)
            }
        rows.forEach { (label, minor) ->
            drawKeyValRow(
                canvas,
                label,
                MoneyFormatter.formatMinor(minor, expense.currencyCode),
                bounds,
                y,
                paints.body,
                paints.mono,
            )
            y += 42f
        }
        drawKeyValRow(
            canvas,
            "TOTAL",
            MoneyFormatter.formatMinor(expense.totalMinor, expense.currencyCode),
            bounds,
            y + 8f,
            paints.totalInk,
            paints.totalMono,
        )
        y += 38f
        canvas.drawLine(bounds.pad, y, bounds.width - bounds.pad, y, paints.rule)
        return y + 42f
    }

    @Suppress("LongParameterList")
    private fun drawShares(
        canvas: Canvas,
        expense: ExpenseRecord,
        membersById: Map<Long, LedgerMember>,
        paints: CardPaints,
        bounds: CardBounds,
        startY: Float,
    ) {
        if (expense.shares.isEmpty()) return
        var y = startY
        val payerName = expense.paidByMemberId?.let { membersById[it]?.name } ?: "Self"
        canvas.drawText("PER-PERSON SPLIT (EXACT RECONCILIATION)", bounds.pad, y, paints.muted)
        y += 40f
        for (share in expense.shares.take(12)) {
            val memberName = membersById[share.memberId]?.name ?: "Member"
            val suffix = if (share.memberId == expense.paidByMemberId) " (Payer)" else " owes $payerName"
            val label = "$memberName$suffix".take(36)
            val amt = MoneyFormatter.formatMinor(share.amountMinor, expense.currencyCode)
            drawKeyValRow(canvas, label, amt, bounds, y, paints.body, paints.mono)
            y += 48f
        }
    }

    @Suppress("LongParameterList")
    private fun drawKeyValRow(
        canvas: Canvas,
        label: String,
        value: String,
        bounds: CardBounds,
        y: Float,
        labelPaint: Paint,
        valPaint: Paint,
    ) {
        canvas.drawText(label, bounds.pad, y, labelPaint)
        canvas.drawText(value, bounds.width - bounds.pad, y, valPaint)
    }

    private fun drawSerratedReceiptPaper(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
    ) {
        val toothW = 20f
        val toothH = 12f
        val path = Path().apply { moveTo(left, top + toothH) }
        var x = left
        while (x < right) {
            val mid = (x + toothW * 0.5f).coerceAtMost(right)
            val next = (x + toothW).coerceAtMost(right)
            path.lineTo(mid, top)
            path.lineTo(next, top + toothH)
            x = next
        }
        path.lineTo(right, bottom - toothH)
        while (x > left) {
            val mid = (x - toothW * 0.5f).coerceAtLeast(left)
            val prev = (x - toothW).coerceAtLeast(left)
            path.lineTo(mid, bottom)
            path.lineTo(prev, bottom - toothH)
            x = prev
        }
        path.close()
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(250, 249, 245) })
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(209, 204, 192)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            },
        )
    }
}
