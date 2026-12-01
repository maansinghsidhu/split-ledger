package io.appfactory.splitledger.domain

import io.appfactory.splitledger.domain.export.LedgerBackupPayload
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.model.CategoryBudget
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.ReceiptLineItem
import io.appfactory.splitledger.domain.model.SettlementRecord
import io.appfactory.splitledger.domain.model.SplitMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerExportAndBackupTest {
    private val group =
        LedgerGroup(
            id = 1L,
            name = "Tokyo Trip",
            baseCurrency = "USD",
            createdAtMs = 1_700_000_000_000L,
        )
    private val you = LedgerMember(id = 1L, groupId = 1L, name = "You", colorHex = 0xFF0052FF, isSelf = true)
    private val maya = LedgerMember(id = 2L, groupId = 1L, name = "Maya", colorHex = 0xFF0E7C5B)
    private val membersById = mapOf(1L to you, 2L to maya)

    private val diningExpense =
        ExpenseRecord(
            id = 10L,
            groupId = 1L,
            title = "Ramen Dinner",
            merchantRaw = "YOKOCHO RAMEN",
            merchantNormalized = "Ramen House",
            category = ExpenseCategory.DINING,
            currencyCode = "USD",
            subtotalMinor = 3400L,
            taxMinor = 340L,
            serviceChargeMinor = 100L,
            tipMinor = 600L,
            totalMinor = 4440L,
            paidByMemberId = 1L,
            splitMode = SplitMode.ITEMIZED,
            shares = listOf(ExpenseShare(1L, 2220L), ExpenseShare(2L, 2220L)),
            lineItems =
            listOf(
                ReceiptLineItem(
                    id = 1L,
                    expenseId = 10L,
                    name = "Tonkotsu Ramen",
                    quantity = 2,
                    unitPriceMinor = 1700L,
                    lineTotalMinor = 3400L,
                    claimedByMemberIds = setOf(1L, 2L),
                ),
            ),
            isTaxDeductible = false,
            occurredAtMs = 1_700_000_000_000L,
        )

    private val taxExpense =
        ExpenseRecord(
            id = 11L,
            groupId = 1L,
            title = "Staples Supplies, \"Q4\"",
            merchantRaw = "STAPLES #412",
            merchantNormalized = "Staples",
            category = ExpenseCategory.BUSINESS_TAX,
            currencyCode = "USD",
            subtotalMinor = 5000L,
            taxMinor = 425L,
            totalMinor = 5425L,
            paidByMemberId = 1L,
            splitMode = SplitMode.EQUAL,
            shares = listOf(ExpenseShare(1L, 5425L)),
            isTaxDeductible = true,
            occurredAtMs = 1_700_000_100_000L,
        )

    @Test
    fun exportExpenseMarkdown_includesMerchantItemsFeesAndShares() {
        val md = LedgerExportEngine.exportExpenseMarkdown(diningExpense, membersById)

        assertTrue(md.contains("# Ramen Dinner"))
        assertTrue(md.contains("**Merchant**: Ramen House"))
        assertTrue(md.contains("2x Tonkotsu Ramen: **$34.00** _(You, Maya)_"))
        assertTrue(md.contains("- Tax: $3.40"))
        assertTrue(md.contains("- Service Charge: $1.00"))
        assertTrue(md.contains("- Tip: $6.00"))
        assertTrue(md.contains("**Grand Total**: **$44.40**"))
        assertTrue(md.contains("- Maya: **$22.20**"))
    }

    @Test
    fun exportGroupMarkdown_formatsSettlementsAndExpenses() {
        val md =
            LedgerExportEngine.exportGroupMarkdown(
                group = group,
                members = listOf(you, maya),
                expenses = listOf(diningExpense, taxExpense),
                settlements = emptyList(),
            )

        assertTrue(md.contains("# SplitLedger — Tokyo Trip"))
        assertTrue(md.contains("Maya -> You: **$22.20**"))
        assertTrue(md.contains("## Expenses (2)"))
        assertTrue(md.contains("**Ramen Dinner**"))
    }

    @Test
    fun exportExpensesCsv_supportsAllAndTaxOnlyFilteringWithEscaping() {
        val groupsById = mapOf(1L to group)
        val allCsv =
            LedgerExportEngine.exportExpensesCsv(
                expenses = listOf(diningExpense, taxExpense),
                groupsById = groupsById,
                membersById = membersById,
                taxOnly = false,
            )

        assertTrue(allCsv.contains("Ramen Dinner"))
        assertTrue(allCsv.contains("\"Staples Supplies, \"\"Q4\"\"\""))

        val taxOnlyCsv =
            LedgerExportEngine.exportExpensesCsv(
                expenses = listOf(diningExpense, taxExpense),
                groupsById = groupsById,
                membersById = membersById,
                taxOnly = true,
            )

        assertFalse(taxOnlyCsv.contains("Ramen Dinner"))
        assertTrue(taxOnlyCsv.contains("Staples"))
    }

    @Test
    fun backupJson_roundtripsPayloadAndRejectsEmptyOrCorruptedJson() {
        val payload =
            LedgerBackupPayload(
                schemaVersion = 1,
                exportedAtMs = 1_700_000_200_000L,
                defaultCurrency = "USD",
                groups = listOf(group),
                members = listOf(you, maya),
                expenses = listOf(diningExpense, taxExpense),
                settlements =
                listOf(
                    SettlementRecord(
                        id = 5L,
                        groupId = 1L,
                        fromMemberId = 2L,
                        toMemberId = 1L,
                        amountMinor = 2220L,
                        currencyCode = "USD",
                        settledAtMs = 1_700_000_300_000L,
                    ),
                ),
                budgets = listOf(CategoryBudget(ExpenseCategory.DINING, 45000L, "USD")),
                customRates = mapOf("JPY" to 150.0),
            )

        val encoded = LedgerExportEngine.encodeBackupJson(payload)
        val decoded = LedgerExportEngine.decodeBackupJson(encoded)

        assertTrue(decoded.isSuccess)
        assertEquals(payload, decoded.getOrThrow())

        assertTrue(LedgerExportEngine.decodeBackupJson("").isFailure)
        assertTrue(LedgerExportEngine.decodeBackupJson("   ").isFailure)
        assertTrue(LedgerExportEngine.decodeBackupJson("{not-valid-json").isFailure)

        val badSchemaJson = encoded.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
        assertTrue(LedgerExportEngine.decodeBackupJson(badSchemaJson).isFailure)
    }
}
