package io.appfactory.splitledger.domain

import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.DebtSimplifier
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.MemberBalance
import io.appfactory.splitledger.domain.model.SettlementRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtSimplifierTest {
    private val members =
        listOf(
            LedgerMember(id = 1L, groupId = 1L, name = "You", colorHex = 0xFF0052FF, isSelf = true),
            LedgerMember(id = 2L, groupId = 1L, name = "Maya", colorHex = 0xFF0E7C5B),
            LedgerMember(id = 3L, groupId = 1L, name = "Sam", colorHex = 0xFFD97706),
            LedgerMember(id = 4L, groupId = 1L, name = "Ken", colorHex = 0xFF9333EA),
        )

    @Test
    fun summarizeGroup_multiCurrencyAndSettlements_conservesNetAndMinimizesTransfers() {
        val usdExpense =
            ExpenseRecord(
                id = 1L,
                groupId = 1L,
                title = "Dinner",
                currencyCode = "USD",
                subtotalMinor = 12000L,
                totalMinor = 12000L,
                paidByMemberId = 1L,
                shares =
                listOf(
                    ExpenseShare(1L, 3000L),
                    ExpenseShare(2L, 3000L),
                    ExpenseShare(3L, 3000L),
                    ExpenseShare(4L, 3000L),
                ),
                occurredAtMs = 1_700_000_000_000L,
            )
        val jpyExpense =
            ExpenseRecord(
                id = 2L,
                groupId = 1L,
                title = "JR Express",
                currencyCode = "JPY",
                subtotalMinor = 15200L,
                totalMinor = 15200L,
                paidByMemberId = 2L,
                shares =
                listOf(
                    ExpenseShare(1L, 3800L),
                    ExpenseShare(2L, 3800L),
                    ExpenseShare(3L, 3800L),
                    ExpenseShare(4L, 3800L),
                ),
                occurredAtMs = 1_700_000_100_000L,
            )
        val settlement =
            SettlementRecord(
                id = 1L,
                groupId = 1L,
                fromMemberId = 3L,
                toMemberId = 1L,
                amountMinor = 2500L,
                currencyCode = "USD",
                settledAtMs = 1_700_000_200_000L,
            )

        val summary =
            DebtSimplifier.summarizeGroup(
                members = members,
                expenses = listOf(usdExpense, jpyExpense),
                settlements = listOf(settlement),
                baseCurrency = "USD",
            )

        val expectedJpyInUsd = CurrencyCatalog.convertMinor(15200L, "JPY", "USD")
        assertEquals(12000L + expectedJpyInUsd, summary.totalSpendMinor)
        assertEquals(0L, summary.balances.sumOf { it.netMinor })
        assertTrue(summary.simplifiedTransfers.size <= members.size - 1)

        val samBalance = summary.balances.first { it.memberId == 3L }
        assertEquals(-(3000L + expectedJpyInUsd / 4L) + 2500L, samBalance.netMinor)

        val transferPairs =
            summary.simplifiedTransfers.map { it.fromMemberId to (it.toMemberId to it.amountMinor) }
        assertTransfersSettleBalances(summary.balances, transferPairs)
    }

    @Test
    fun simplifyBalances_decouplesExactOppositePairsFirst() {
        val balances =
            listOf(
                MemberBalance(memberId = 1L, paidMinor = 5000L, owedShareMinor = 3000L, netMinor = 2000L),
                MemberBalance(memberId = 2L, paidMinor = 0L, owedShareMinor = 2000L, netMinor = -2000L),
                MemberBalance(memberId = 3L, paidMinor = 4500L, owedShareMinor = 3000L, netMinor = 1500L),
                MemberBalance(memberId = 4L, paidMinor = 0L, owedShareMinor = 1500L, netMinor = -1500L),
            )

        val transfers = DebtSimplifier.simplifyBalances(balances, "USD")

        assertEquals(2, transfers.size)
        assertTrue(transfers.any { it.fromMemberId == 2L && it.toMemberId == 1L && it.amountMinor == 2000L })
        assertTrue(transfers.any { it.fromMemberId == 4L && it.toMemberId == 3L && it.amountMinor == 1500L })
    }

    @Test
    fun summarizeGroup_emptyMembers_returnsEmptySummary() {
        val summary =
            DebtSimplifier.summarizeGroup(
                members = emptyList(),
                expenses = emptyList(),
                settlements = emptyList(),
                baseCurrency = "USD",
            )

        assertTrue(summary.balances.isEmpty())
        assertTrue(summary.simplifiedTransfers.isEmpty())
        assertEquals(0L, summary.totalSpendMinor)
    }

    private fun assertTransfersSettleBalances(
        balances: List<MemberBalance>,
        transfers: List<Pair<Long, Pair<Long, Long>>>,
    ) {
        val residual = balances.associate { it.memberId to it.netMinor }.toMutableMap()
        for ((fromId, toAndAmount) in transfers) {
            val (toId, amount) = toAndAmount
            residual[fromId] = (residual[fromId] ?: 0L) + amount
            residual[toId] = (residual[toId] ?: 0L) - amount
        }
        assertTrue(residual.values.all { it == 0L })
    }
}
