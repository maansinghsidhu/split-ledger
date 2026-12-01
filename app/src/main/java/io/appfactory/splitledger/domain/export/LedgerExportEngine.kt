package io.appfactory.splitledger.domain.export

import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.DebtSimplifier
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.CategoryBudget
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.SettlementRecord
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class LedgerBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val defaultCurrency: String,
    val groups: List<LedgerGroup>,
    val members: List<LedgerMember>,
    val expenses: List<ExpenseRecord>,
    val settlements: List<SettlementRecord>,
    val budgets: List<CategoryBudget>,
    val customRates: Map<String, Double> = emptyMap(),
)

/**
 * Pure Kotlin offline export & validated JSON backup engine producing Markdown,
 * tax/expense CSV tables, single-expense receipt summaries, and full JSON snapshots.
 */
object LedgerExportEngine {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val compactJson =
        Json {
            prettyPrint = false
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun exportExpenseMarkdown(
        expense: ExpenseRecord,
        membersById: Map<Long, LedgerMember>,
    ): String {
        val sb = StringBuilder()
        val merchantDisplay =
            expense.merchantNormalized.ifBlank { expense.merchantRaw.ifBlank { "Manual Entry" } }
        val taxSuffix = if (expense.isTaxDeductible) " (Tax Deductible)" else ""
        sb.appendLine("# ${expense.title}")
        sb.appendLine("- **Merchant**: $merchantDisplay")
        sb.appendLine("- **Date**: ${formatDate(expense.occurredAtMs)}")
        sb.appendLine("- **Category**: ${expense.category.displayName}$taxSuffix")
        sb.appendLine("- **Split Mode**: ${expense.splitMode.label}")
        val payerName = expense.paidByMemberId?.let { membersById[it]?.name } ?: "Self"
        sb.appendLine("- **Paid By**: $payerName")
        sb.appendLine()
        if (expense.lineItems.isNotEmpty()) {
            sb.appendLine("## Line Items")
            for (item in expense.lineItems) {
                val claimants =
                    if (item.claimedByMemberIds.isEmpty()) {
                        "Unclaimed"
                    } else {
                        item.claimedByMemberIds.mapNotNull { membersById[it]?.name }.joinToString(", ")
                    }
                val qtyPrefix = if (item.quantity > 1) "${item.quantity}x " else ""
                val amt = MoneyFormatter.formatMinor(item.lineTotalMinor, expense.currencyCode)
                sb.appendLine("- $qtyPrefix${item.name}: **$amt** _($claimants)_")
            }
            sb.appendLine()
        }
        sb.appendLine("## Totals")
        sb.appendLine("- Subtotal: ${MoneyFormatter.formatMinor(expense.subtotalMinor, expense.currencyCode)}")
        if (expense.taxMinor > 0L) {
            sb.appendLine("- Tax: ${MoneyFormatter.formatMinor(expense.taxMinor, expense.currencyCode)}")
        }
        if (expense.serviceChargeMinor > 0L) {
            val serviceFmt = MoneyFormatter.formatMinor(expense.serviceChargeMinor, expense.currencyCode)
            sb.appendLine("- Service Charge: $serviceFmt")
        }
        if (expense.tipMinor > 0L) {
            sb.appendLine("- Tip: ${MoneyFormatter.formatMinor(expense.tipMinor, expense.currencyCode)}")
        }
        val grandTotalFmt = MoneyFormatter.formatMinor(expense.totalMinor, expense.currencyCode)
        sb.appendLine("- **Grand Total**: **$grandTotalFmt**")
        if (expense.shares.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## Shares")
            for (share in expense.shares) {
                val name = membersById[share.memberId]?.name ?: "Member #${share.memberId}"
                val shareFmt = MoneyFormatter.formatMinor(share.amountMinor, expense.currencyCode)
                sb.appendLine("- $name: **$shareFmt**")
            }
        }
        return sb.toString().trim()
    }

    fun exportGroupMarkdown(
        group: LedgerGroup,
        members: List<LedgerMember>,
        expenses: List<ExpenseRecord>,
        settlements: List<SettlementRecord>,
        customRates: Map<String, Double> = emptyMap(),
    ): String {
        val memberMap = members.associateBy { it.id }
        val summary = DebtSimplifier.summarizeGroup(members, expenses, settlements, group.baseCurrency, customRates)
        val sb = StringBuilder()
        val spendFmt = MoneyFormatter.formatMinor(summary.totalSpendMinor, group.baseCurrency)
        sb.appendLine("# SplitLedger — ${group.name}")
        sb.appendLine("Base currency: `${group.baseCurrency}` • Total Spend: **$spendFmt**")
        sb.appendLine()
        sb.appendLine("## Simplified Settlements")
        if (summary.simplifiedTransfers.isEmpty()) {
            sb.appendLine("- All balances settled.")
        } else {
            for (t in summary.simplifiedTransfers) {
                val from = memberMap[t.fromMemberId]?.name ?: "Member"
                val to = memberMap[t.toMemberId]?.name ?: "Member"
                sb.appendLine("- $from -> $to: **${MoneyFormatter.formatMinor(t.amountMinor, t.currencyCode)}**")
            }
        }
        sb.appendLine()
        sb.appendLine("## Expenses (${expenses.size})")
        for (exp in expenses.sortedByDescending { it.occurredAtMs }) {
            val totalFmt = MoneyFormatter.formatMinor(exp.totalMinor, exp.currencyCode)
            val dateFormatted = formatDate(exp.occurredAtMs)
            sb.appendLine("- $dateFormatted • **${exp.title}** (${exp.category.displayName}): $totalFmt")
        }
        return sb.toString().trim()
    }

    fun exportExpensesCsv(
        expenses: List<ExpenseRecord>,
        groupsById: Map<Long, LedgerGroup>,
        membersById: Map<Long, LedgerMember>,
        taxOnly: Boolean = false,
    ): String {
        val rows =
            if (taxOnly) expenses.filter { it.isTaxDeductible } else expenses
        val sb = StringBuilder()
        sb.appendLine(
            "Date,Group,Title,Merchant,Category,TaxDeductible," +
                "Currency,Subtotal,Tax,ServiceCharge,Tip,Total,PaidBy,SplitMode",
        )
        for (exp in rows.sortedByDescending { it.occurredAtMs }) {
            val groupName = exp.groupId?.let { groupsById[it]?.name } ?: "Personal"
            val payerName = exp.paidByMemberId?.let { membersById[it]?.name } ?: "Self"
            val fields =
                listOf(
                    formatDate(exp.occurredAtMs),
                    groupName,
                    exp.title,
                    exp.merchantNormalized.ifBlank { exp.merchantRaw },
                    exp.category.displayName,
                    exp.isTaxDeductible.toString(),
                    exp.currencyCode,
                    MoneyFormatter.formatEditableAmount(exp.subtotalMinor, exp.currencyCode),
                    MoneyFormatter.formatEditableAmount(exp.taxMinor, exp.currencyCode),
                    MoneyFormatter.formatEditableAmount(exp.serviceChargeMinor, exp.currencyCode),
                    MoneyFormatter.formatEditableAmount(exp.tipMinor, exp.currencyCode),
                    MoneyFormatter.formatEditableAmount(exp.totalMinor, exp.currencyCode),
                    payerName,
                    exp.splitMode.label,
                )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString().trim()
    }

    fun encodeBackupJson(payload: LedgerBackupPayload): String = json.encodeToString(payload)

    fun encodeCompactBackupJson(payload: LedgerBackupPayload): String = compactJson.encodeToString(payload)

    fun decodeBackupJson(rawJson: String): Result<LedgerBackupPayload> = runCatching {
        require(rawJson.isNotBlank()) { "Backup file is empty." }
        require(rawJson.length <= 5 * 1024 * 1024) { "Backup file exceeds 5 MB safety limit." }
        val parsed = json.decodeFromString<LedgerBackupPayload>(rawJson)
        require(parsed.schemaVersion in 1..2) {
            "Unsupported SplitLedger backup version: ${parsed.schemaVersion}"
        }
        BackupIntegrityValidator.validate(parsed)
        parsed
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        val neutralized =
            if (cleaned.firstOrNull() in setOf('=', '+', '-', '@', '\t')) {
                "'$cleaned"
            } else {
                cleaned
            }
        val needsQuotes = neutralized.contains(',') || neutralized.contains('"')
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    private fun formatDate(epochMs: Long): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(epochMs))
    }
}

private object BackupIntegrityValidator {
    fun validate(payload: LedgerBackupPayload) {
        val validCurrencies = CurrencyCatalog.currencies.map { it.code }.toSet()
        require(payload.exportedAtMs >= 0L) { "Backup timestamp is invalid." }
        require(payload.defaultCurrency.uppercase() in validCurrencies) {
            "Backup default currency is invalid."
        }
        val groupIds = payload.groups.map { it.id }.toSet()
        require(payload.groups.all { it.id > 0L && it.baseCurrency.uppercase() in validCurrencies }) {
            "Backup group IDs must be positive with valid currencies."
        }
        require(groupIds.size == payload.groups.size) { "Duplicate group IDs in backup." }
        val memberIds = payload.members.map { it.id }.toSet()
        require(payload.members.all { it.id > 0L && it.groupId in groupIds }) {
            "Backup member must have positive ID and reference an existing group."
        }
        require(memberIds.size == payload.members.size) { "Duplicate member IDs in backup." }
        val membersByGroup = payload.members.groupBy({ it.groupId }, { it.id }).mapValues { it.value.toSet() }
        validateExpenses(payload.expenses, groupIds, memberIds, membersByGroup, validCurrencies)
        validateSettlements(payload.settlements, groupIds, memberIds, membersByGroup, validCurrencies)
        val budgetCategories = payload.budgets.map { it.category }.toSet()
        require(budgetCategories.size == payload.budgets.size) { "Duplicate budget categories in backup." }
        require(payload.budgets.all { it.monthlyLimitMinor >= 0L && it.currencyCode.uppercase() in validCurrencies }) {
            "Backup budget contains invalid limit or currency."
        }
        require(payload.customRates.values.all { it.isFinite() && it > 0.0 }) {
            "Backup contains an invalid currency rate."
        }
    }

    private fun validateExpenses(
        expenses: List<ExpenseRecord>,
        groupIds: Set<Long>,
        memberIds: Set<Long>,
        membersByGroup: Map<Long, Set<Long>>,
        validCurrencies: Set<String>,
    ) {
        val expenseIds = expenses.map { it.id }.toSet()
        require(expenseIds.size == expenses.size) { "Duplicate expense IDs in backup." }
        expenses.forEach { exp ->
            validateSingleExpenseCore(exp, groupIds, validCurrencies)
            val allowedMemberIds = exp.groupId?.let { membersByGroup[it].orEmpty() } ?: memberIds
            validateSingleExpenseSplits(exp, allowedMemberIds)
        }
    }

    private fun validateSingleExpenseCore(
        exp: ExpenseRecord,
        groupIds: Set<Long>,
        validCurrencies: Set<String>,
    ) {
        require(exp.id > 0L) { "Backup expense ID must be positive." }
        require(exp.occurredAtMs >= 0L && exp.createdAtMs >= 0L) { "Backup expense timestamps must be valid." }
        require(exp.currencyCode.uppercase() in validCurrencies) { "Backup expense currency is invalid." }
        val nonNegative =
            exp.totalMinor >= 0L &&
                exp.subtotalMinor >= 0L &&
                exp.taxMinor >= 0L &&
                exp.serviceChargeMinor >= 0L &&
                exp.tipMinor >= 0L
        require(nonNegative) { "Backup expense amounts must be non-negative." }
        require(exp.groupId == null || exp.groupId in groupIds) {
            "Backup expense references a missing group."
        }
    }

    private fun validateSingleExpenseSplits(
        exp: ExpenseRecord,
        allowedMemberIds: Set<Long>,
    ) {
        require(exp.paidByMemberId == null || exp.paidByMemberId in allowedMemberIds) {
            "Backup expense payer references an invalid member."
        }
        require(exp.shares.all { it.amountMinor >= 0L && it.memberId in allowedMemberIds }) {
            "Backup expense share must be non-negative and reference a valid member."
        }
        val itemsValid =
            exp.lineItems.all { item ->
                item.quantity >= 1 &&
                    item.unitPriceMinor >= 0L &&
                    item.lineTotalMinor >= 0L &&
                    item.claimedByMemberIds.all { it in allowedMemberIds }
            }
        require(itemsValid) {
            "Backup receipt line item contains invalid quantity, amount, or member reference."
        }
    }

    private fun validateSettlements(
        settlements: List<SettlementRecord>,
        groupIds: Set<Long>,
        memberIds: Set<Long>,
        membersByGroup: Map<Long, Set<Long>>,
        validCurrencies: Set<String>,
    ) {
        val settlementIds = settlements.map { it.id }.toSet()
        require(settlementIds.size == settlements.size) { "Duplicate settlement IDs in backup." }
        settlements.forEach { s ->
            require(s.id > 0L) { "Backup settlement ID must be positive." }
            require(s.settledAtMs >= 0L) { "Backup settlement timestamp must be valid." }
            require(s.currencyCode.uppercase() in validCurrencies) { "Backup settlement currency is invalid." }
            require(s.amountMinor >= 0L) { "Backup settlement amount must be non-negative." }
            require(s.groupId in groupIds) { "Backup settlement references a missing group." }
            val allowedMembers = membersByGroup[s.groupId].orEmpty()
            require(
                s.fromMemberId != s.toMemberId &&
                    s.fromMemberId in memberIds &&
                    s.toMemberId in memberIds &&
                    s.fromMemberId in allowedMembers &&
                    s.toMemberId in allowedMembers,
            ) {
                "Backup settlement references invalid group members."
            }
        }
    }
}
