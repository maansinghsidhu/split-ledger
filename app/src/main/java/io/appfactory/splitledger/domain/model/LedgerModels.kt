package io.appfactory.splitledger.domain.model

import androidx.annotation.StringRes
import io.appfactory.splitledger.R
import kotlinx.serialization.Serializable

@Serializable
enum class SplitMode(val label: String, val badgeCode: String) {
    EQUAL("Equal", "EQ"),
    UNEQUAL("Exact", "EX"),
    PERCENTAGE("Percent", "%"),
    SHARES("Shares", "SH"),
    ITEMIZED("Itemized", "IT"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                EQUAL -> R.string.split_mode_equal
                UNEQUAL -> R.string.split_mode_unequal
                PERCENTAGE -> R.string.split_mode_percentage
                SHARES -> R.string.split_mode_shares
                ITEMIZED -> R.string.split_mode_itemized
            }
}

@Serializable
enum class ExpenseCategory(
    val displayName: String,
    val shortCode: String,
    val defaultTaxDeductible: Boolean,
) {
    DINING("Dining & Coffee", "DIN", false),
    GROCERIES("Groceries", "GRO", false),
    TRANSIT("Transit & Fuel", "TRN", true),
    TRAVEL_LODGING("Travel & Lodging", "TRV", true),
    UTILITIES("Utilities & Home", "UTL", false),
    ENTERTAINMENT("Entertainment", "ENT", false),
    HEALTH("Health & Pharmacy", "HLT", false),
    SHOPPING("Shopping", "SHP", false),
    BUSINESS_TAX("Business & Tax", "TAX", true),
    OTHER("Other", "OTH", false),
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                DINING -> R.string.category_dining
                GROCERIES -> R.string.category_groceries
                TRANSIT -> R.string.category_transit
                TRAVEL_LODGING -> R.string.category_travel_lodging
                UTILITIES -> R.string.category_utilities
                ENTERTAINMENT -> R.string.category_entertainment
                HEALTH -> R.string.category_health
                SHOPPING -> R.string.category_shopping
                BUSINESS_TAX -> R.string.category_business_tax
                OTHER -> R.string.category_other
            }
}

@Serializable
data class CurrencySpec(
    val code: String,
    val symbol: String,
    val name: String,
    val region: String,
    val minorUnits: Int,
    val ratePerUsd: Double,
)

@Serializable
data class LedgerGroup(
    val id: Long,
    val name: String,
    val baseCurrency: String,
    val createdAtMs: Long,
    val isArchived: Boolean = false,
)

@Serializable
data class LedgerMember(
    val id: Long,
    val groupId: Long,
    val name: String,
    val colorHex: Long,
    val isSelf: Boolean = false,
)

@Serializable
data class ReceiptBoundingBox(
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
)

@Serializable
data class ReceiptLineItem(
    val id: Long = 0L,
    val expenseId: Long = 0L,
    val name: String,
    val quantity: Int = 1,
    val unitPriceMinor: Long,
    val lineTotalMinor: Long,
    val claimedByMemberIds: Set<Long> = emptySet(),
    val box: ReceiptBoundingBox? = null,
    val categoryHint: ExpenseCategory? = null,
)

@Serializable
data class ExpenseShare(
    val memberId: Long,
    val amountMinor: Long,
    val percentageBps: Int = 0,
    val shareWeightTimes100: Int = 100,
)

@Serializable
data class ExpenseRecord(
    val id: Long = 0L,
    val groupId: Long? = null,
    val title: String,
    val merchantRaw: String = "",
    val merchantNormalized: String = "",
    val category: ExpenseCategory = ExpenseCategory.DINING,
    val currencyCode: String = "USD",
    val subtotalMinor: Long,
    val taxMinor: Long = 0L,
    val serviceChargeMinor: Long = 0L,
    val tipMinor: Long = 0L,
    val totalMinor: Long,
    val paidByMemberId: Long? = null,
    val splitMode: SplitMode = SplitMode.EQUAL,
    val shares: List<ExpenseShare> = emptyList(),
    val lineItems: List<ReceiptLineItem> = emptyList(),
    val receiptImagePath: String? = null,
    val ocrEngineName: String? = null,
    val isTaxDeductible: Boolean = false,
    val notes: String = "",
    val occurredAtMs: Long,
    val createdAtMs: Long = occurredAtMs,
)

@Serializable
data class SettlementRecord(
    val id: Long = 0L,
    val groupId: Long,
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val currencyCode: String,
    val note: String = "",
    val settledAtMs: Long,
)

@Serializable
data class CategoryBudget(
    val category: ExpenseCategory,
    val monthlyLimitMinor: Long,
    val currencyCode: String = "USD",
)

data class SuggestedTransfer(
    val fromMemberId: Long,
    val toMemberId: Long,
    val amountMinor: Long,
    val currencyCode: String,
)

data class MemberBalance(
    val memberId: Long,
    val paidMinor: Long,
    val owedShareMinor: Long,
    val netMinor: Long,
)

data class BudgetProgress(
    val category: ExpenseCategory,
    val spentMinor: Long,
    val limitMinor: Long,
    val currencyCode: String,
    val utilizationRatio: Float,
)

data class OcrTextLine(
    val text: String,
    val leftNorm: Float,
    val topNorm: Float,
    val rightNorm: Float,
    val bottomNorm: Float,
)

data class OcrRecognitionResult(
    val rawText: String,
    val lines: List<OcrTextLine>,
    val engineName: String,
    val confidence: Float,
)

data class ParsedReceiptLineItem(
    val name: String,
    val quantity: Int,
    val unitPriceMinor: Long,
    val lineTotalMinor: Long,
    val box: ReceiptBoundingBox? = null,
    val categoryHint: ExpenseCategory? = null,
)

data class ParsedReceipt(
    val merchantRaw: String,
    val merchantNormalized: String,
    val dateDisplay: String?,
    val currencyCode: String,
    val lineItems: List<ParsedReceiptLineItem>,
    val subtotalMinor: Long,
    val taxMinor: Long,
    val serviceChargeMinor: Long,
    val tipMinor: Long,
    val totalMinor: Long,
    val suggestedCategory: ExpenseCategory,
    val isTaxDeductibleHint: Boolean,
    val reconciliationWarning: String? = null,
)
