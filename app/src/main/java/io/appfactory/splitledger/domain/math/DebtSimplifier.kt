package io.appfactory.splitledger.domain.math

import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.MemberBalance
import io.appfactory.splitledger.domain.model.SettlementRecord
import io.appfactory.splitledger.domain.model.SuggestedTransfer
import kotlin.math.min

data class GroupLedgerSummary(
    val balances: List<MemberBalance>,
    val simplifiedTransfers: List<SuggestedTransfer>,
    val totalSpendMinor: Long,
    val baseCurrency: String,
)

/**
 * Computes exact member net balances in the group's base currency (including recorded settlements)
 * and simplifies debts into the minimum set of peer-to-peer transfers (<= N - 1).
 */
object DebtSimplifier {
    fun summarizeGroup(
        members: List<LedgerMember>,
        expenses: List<ExpenseRecord>,
        settlements: List<SettlementRecord>,
        baseCurrency: String,
        customRates: Map<String, Double> = emptyMap(),
    ): GroupLedgerSummary {
        if (members.isEmpty()) {
            return GroupLedgerSummary(emptyList(), emptyList(), 0L, baseCurrency)
        }

        val memberIds = members.map { it.id }.toSet()
        val paidMap = members.associate { it.id to 0L }.toMutableMap()
        val owedMap = members.associate { it.id to 0L }.toMutableMap()
        val netAdjustment = members.associate { it.id to 0L }.toMutableMap()

        val totalSpend =
            accumulateExpenses(expenses, memberIds, baseCurrency, customRates, paidMap, owedMap)
        accumulateSettlements(settlements, memberIds, baseCurrency, customRates, netAdjustment)

        val balances =
            members.map { member ->
                val paid = paidMap[member.id] ?: 0L
                val owed = owedMap[member.id] ?: 0L
                val settledOffset = netAdjustment[member.id] ?: 0L
                MemberBalance(member.id, paid, owed, paid - owed + settledOffset)
            }

        val transfers = simplifyBalances(balances = balances, currencyCode = baseCurrency)
        return GroupLedgerSummary(balances, transfers, totalSpend, baseCurrency)
    }

    fun simplifyBalances(
        balances: List<MemberBalance>,
        currencyCode: String,
    ): List<SuggestedTransfer> {
        val creditors = balances.filter { it.netMinor > 0L }.associate { it.memberId to it.netMinor }.toMutableMap()
        val debtors = balances.filter { it.netMinor < 0L }.associate { it.memberId to -it.netMinor }.toMutableMap()
        val transfers = mutableListOf<SuggestedTransfer>()

        matchExactOppositePairs(debtors, creditors, currencyCode, transfers)
        matchGreedyRemaining(debtors, creditors, currencyCode, transfers)
        return transfers
    }

    @Suppress("LongParameterList")
    private fun accumulateExpenses(
        expenses: List<ExpenseRecord>,
        memberIds: Set<Long>,
        baseCurrency: String,
        customRates: Map<String, Double>,
        paidMap: MutableMap<Long, Long>,
        owedMap: MutableMap<Long, Long>,
    ): Long {
        var totalSpend = 0L
        for (expense in expenses) {
            val totalBase =
                CurrencyCatalog.convertMinor(expense.totalMinor, expense.currencyCode, baseCurrency, customRates)
            totalSpend += totalBase
            val payerId = expense.paidByMemberId
            if (payerId != null && payerId in memberIds) {
                paidMap[payerId] = (paidMap[payerId] ?: 0L) + totalBase
            }
            val convertedShares =
                if (expense.currencyCode.equals(baseCurrency, ignoreCase = true)) {
                    expense.shares.associate { it.memberId to it.amountMinor }
                } else {
                    val weights = expense.shares.associate { it.memberId to it.amountMinor.coerceAtLeast(0L) }
                    LargestRemainderAllocator.allocateByWeights(totalBase, weights)
                }
            convertedShares.forEach { (memberId, shareMinor) ->
                if (memberId in memberIds) {
                    owedMap[memberId] = (owedMap[memberId] ?: 0L) + shareMinor
                }
            }
        }
        return totalSpend
    }

    private fun accumulateSettlements(
        settlements: List<SettlementRecord>,
        memberIds: Set<Long>,
        baseCurrency: String,
        customRates: Map<String, Double>,
        netAdjustment: MutableMap<Long, Long>,
    ) {
        for (settlement in settlements) {
            val validMembers = settlement.fromMemberId in memberIds && settlement.toMemberId in memberIds
            if (validMembers) {
                val amountBase =
                    CurrencyCatalog.convertMinor(
                        settlement.amountMinor,
                        settlement.currencyCode,
                        baseCurrency,
                        customRates,
                    )
                netAdjustment[settlement.fromMemberId] =
                    (netAdjustment[settlement.fromMemberId] ?: 0L) + amountBase
                netAdjustment[settlement.toMemberId] =
                    (netAdjustment[settlement.toMemberId] ?: 0L) - amountBase
            }
        }
    }

    private fun matchExactOppositePairs(
        debtors: MutableMap<Long, Long>,
        creditors: MutableMap<Long, Long>,
        currencyCode: String,
        transfers: MutableList<SuggestedTransfer>,
    ) {
        for (debtorId in debtors.keys.sorted()) {
            val debtAmount = debtors[debtorId] ?: 0L
            val exactCreditor =
                if (debtAmount > 0L) {
                    creditors.entries.filter { it.value == debtAmount }.minByOrNull { it.key }?.key
                } else {
                    null
                }
            if (exactCreditor != null) {
                transfers += SuggestedTransfer(debtorId, exactCreditor, debtAmount, currencyCode)
                debtors.remove(debtorId)
                creditors.remove(exactCreditor)
            }
        }
    }

    private fun matchGreedyRemaining(
        debtors: MutableMap<Long, Long>,
        creditors: MutableMap<Long, Long>,
        currencyCode: String,
        transfers: MutableList<SuggestedTransfer>,
    ) {
        var guard = debtors.size + creditors.size + 4
        while (debtors.isNotEmpty() && creditors.isNotEmpty() && guard > 0) {
            guard--
            val topDebtor =
                debtors.entries.maxWithOrNull(
                    compareBy<Map.Entry<Long, Long>> { it.value }.thenByDescending { -it.key },
                )
            val topCreditor =
                creditors.entries.maxWithOrNull(
                    compareBy<Map.Entry<Long, Long>> { it.value }.thenByDescending { -it.key },
                )
            val amount =
                if (topDebtor != null && topCreditor != null) min(topDebtor.value, topCreditor.value) else 0L
            if (topDebtor == null || topCreditor == null || amount <= 0L) {
                debtors.clear()
            } else {
                transfers += SuggestedTransfer(topDebtor.key, topCreditor.key, amount, currencyCode)
                val remDebt = topDebtor.value - amount
                val remCredit = topCreditor.value - amount
                if (remDebt <= 0L) debtors.remove(topDebtor.key) else debtors[topDebtor.key] = remDebt
                if (remCredit <= 0L) creditors.remove(topCreditor.key) else creditors[topCreditor.key] = remCredit
            }
        }
    }
}
