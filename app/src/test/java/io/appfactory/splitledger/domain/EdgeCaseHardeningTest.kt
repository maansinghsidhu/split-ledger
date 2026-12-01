package io.appfactory.splitledger.domain

import io.appfactory.splitledger.domain.export.LedgerBackupPayload
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.math.LargestRemainderAllocator
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.model.OcrTextLine
import io.appfactory.splitledger.domain.model.SettlementRecord
import io.appfactory.splitledger.domain.ocr.ReceiptLineParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EdgeCaseHardeningTest {
    private val group =
        LedgerGroup(
            id = 1L,
            name = "Audit Group",
            baseCurrency = "USD",
            createdAtMs = 1_700_000_000_000L,
        )
    private val memberOne = LedgerMember(id = 1L, groupId = 1L, name = "You", colorHex = 0xFF0052FF, isSelf = true)
    private val memberTwo = LedgerMember(id = 2L, groupId = 1L, name = "Maya", colorHex = 0xFF0E7C5B)

    @Test
    fun largestRemainderAllocator_extreme64BitWeights_doesNotOverflowAndReconciles() {
        val total = 1_000_000_000_000L
        val weights =
            mapOf(
                1L to 1_000_000_000_000L,
                2L to 1_000_000_000_000L,
                3L to Long.MAX_VALUE / 2L,
            )

        val shares = LargestRemainderAllocator.allocateByWeights(total, weights)

        assertEquals(total, shares.values.sum())
        assertEquals(shares[2L], shares[3L])
        assertTrue(abs((shares[1L] ?: 0L) - (shares[3L] ?: 0L)) <= 1L)
        assertTrue(shares.values.all { it in 333_333_333_333L..333_333_333_334L })
    }

    @Test
    fun largestRemainderAllocator_extremeEqualTotal_reconcilesWithoutOverflow() {
        val total = 999_999_999_999L
        val shares = LargestRemainderAllocator.allocateEqual(total, listOf(1L, 2L, 3L, 4L))

        assertEquals(total, shares.values.sum())
        assertTrue(shares.values.all { it > 0L })
    }

    @Test
    fun moneyFormatter_parseToMinor_clampsExtremeAmountsAndRejectsNonFinite() {
        assertEquals(1_000_000_000_000L, MoneyFormatter.parseToMinor("99999999999999.99", "USD"))
        assertEquals(-1_000_000_000_000L, MoneyFormatter.parseToMinor("-99999999999999.99", "USD"))
        assertEquals(1_000_000_000_000L, MoneyFormatter.parseToMinor("99999999999999", "JPY"))
        assertEquals(-1_000_000_000_000L, MoneyFormatter.parseToMinor("-99999999999999", "JPY"))
        assertNull(MoneyFormatter.parseToMinor("NaN", "USD"))
        assertNull(MoneyFormatter.parseToMinor("Infinity", "USD"))
    }

    @Test
    fun decodeBackupJson_rejectsOversizedPayloadAndBrokenReferences() {
        val oversized = " ".repeat(5 * 1024 * 1024) + "{"
        assertTrue(LedgerExportEngine.decodeBackupJson(oversized).isFailure)

        val missingGroupMemberPayload =
            basePayload(
                members = listOf(memberOne.copy(groupId = 999L)),
            )
        assertTrue(decode(missingGroupMemberPayload).isFailure)

        val missingGroupExpensePayload =
            basePayload(
                expenses = listOf(sampleExpense(groupId = 999L)),
            )
        assertTrue(decode(missingGroupExpensePayload).isFailure)

        val missingPayerPayload =
            basePayload(
                expenses = listOf(sampleExpense(paidByMemberId = 888L)),
            )
        assertTrue(decode(missingPayerPayload).isFailure)

        val missingShareMemberPayload =
            basePayload(
                expenses = listOf(sampleExpense(shares = listOf(ExpenseShare(777L, 1000L)))),
            )
        assertTrue(decode(missingShareMemberPayload).isFailure)

        val missingSettlementRefPayload =
            basePayload(
                settlements =
                listOf(
                    SettlementRecord(
                        id = 1L,
                        groupId = 1L,
                        fromMemberId = 1L,
                        toMemberId = 999L,
                        amountMinor = 500L,
                        currencyCode = "USD",
                        settledAtMs = 1_700_000_100_000L,
                    ),
                ),
            )
        assertTrue(decode(missingSettlementRefPayload).isFailure)
        assertTrue(decode(basePayload(expenses = listOf(sampleExpense().copy(id = 0L)))).isFailure)
        assertTrue(decode(basePayload(expenses = listOf(sampleExpense().copy(taxMinor = -10L)))).isFailure)
        assertTrue(decode(basePayload(expenses = listOf(sampleExpense().copy(currencyCode = "ZZZ")))).isFailure)
    }

    @Test
    fun moneyFormatter_supportsLocaleDecimalCommasAndLongMinValueSafely() {
        assertEquals(1250L, MoneyFormatter.parseToMinor("12,50", "USD"))
        assertEquals(123456L, MoneyFormatter.parseToMinor("1.234,56", "EUR"))
        assertEquals(123456L, MoneyFormatter.parseToMinor("1,234.56", "USD"))
        assertNull(MoneyFormatter.parseToMinor("1.2.3", "USD"))
        val minFormatted = MoneyFormatter.formatMinor(Long.MIN_VALUE, "USD")
        assertFalse(minFormatted.contains("--"))
        assertFalse(minFormatted.contains(".-"))
    }

    @Test
    fun receiptLineParser_ignoresNonFiniteCoordinatesWithoutCrashing() {
        val result =
            ReceiptLineParser.parse(
                OcrRecognitionResult(
                    rawText = "Cafe\nEspresso 4.50",
                    lines =
                    listOf(
                        OcrTextLine("NaN Box", Float.NaN, 0.1f, 0.9f, 0.2f),
                        OcrTextLine("Espresso 4.50", 0.1f, 0.3f, 0.9f, 0.4f),
                    ),
                    engineName = "test",
                    confidence = 1f,
                ),
            )
        assertEquals(1, result.lineItems.size)
        val box = result.lineItems.first().box
        assertTrue(box != null && box.topNorm.isFinite() && box.leftNorm.isFinite())
    }

    @Test
    fun exportExpensesCsv_neutralizesSpreadsheetFormulaInjectionPrefixes() {
        val trickyPrefixes = listOf("=cmd", "+1", "-2", "@SUM", "\t=1", "\r=1")
        val expenses =
            trickyPrefixes.mapIndexed { idx, prefix ->
                ExpenseRecord(
                    id = idx + 1L,
                    groupId = 1L,
                    title = prefix,
                    merchantRaw = prefix,
                    merchantNormalized = prefix,
                    category = ExpenseCategory.DINING,
                    currencyCode = "USD",
                    subtotalMinor = 1000L,
                    totalMinor = 1000L,
                    paidByMemberId = 1L,
                    shares = listOf(ExpenseShare(1L, 1000L)),
                    occurredAtMs = 1_700_000_000_000L + idx,
                )
            }

        val csv =
            LedgerExportEngine.exportExpensesCsv(
                expenses = expenses,
                groupsById = mapOf(1L to group),
                membersById = mapOf(1L to memberOne, 2L to memberTwo),
            )
        val dataLines = csv.lines().drop(1)
        assertEquals(trickyPrefixes.size, dataLines.size)

        assertTrue(dataLines.any { it.contains("'=cmd") })
        assertTrue(dataLines.any { it.contains("'+1") })
        assertTrue(dataLines.any { it.contains("'-2") })
        assertTrue(dataLines.any { it.contains("'@SUM") })
        assertTrue(dataLines.any { it.contains("'\t=1") })
        assertTrue(dataLines.any { it.contains(", =1,") })
        assertFalse(dataLines.any { line -> line.split(",").any { it.startsWith("=") || it.startsWith("@") } })
    }

    private fun decode(payload: LedgerBackupPayload): Result<LedgerBackupPayload> {
        val encoded = LedgerExportEngine.encodeBackupJson(payload)
        return LedgerExportEngine.decodeBackupJson(encoded)
    }

    private fun basePayload(
        members: List<LedgerMember> = listOf(memberOne, memberTwo),
        expenses: List<ExpenseRecord> = emptyList(),
        settlements: List<SettlementRecord> = emptyList(),
    ) = LedgerBackupPayload(
        schemaVersion = 1,
        exportedAtMs = 1_700_000_000_000L,
        defaultCurrency = "USD",
        groups = listOf(group),
        members = members,
        expenses = expenses,
        settlements = settlements,
        budgets = emptyList(),
    )

    private fun sampleExpense(
        groupId: Long? = 1L,
        paidByMemberId: Long? = 1L,
        shares: List<ExpenseShare> = listOf(ExpenseShare(1L, 500L), ExpenseShare(2L, 500L)),
    ) = ExpenseRecord(
        id = 10L,
        groupId = groupId,
        title = "Coffee",
        currencyCode = "USD",
        subtotalMinor = 1000L,
        totalMinor = 1000L,
        paidByMemberId = paidByMemberId,
        shares = shares,
        occurredAtMs = 1_700_000_000_000L,
    )
}
