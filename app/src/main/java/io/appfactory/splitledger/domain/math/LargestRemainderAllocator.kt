package io.appfactory.splitledger.domain.math

import io.appfactory.splitledger.domain.model.ReceiptLineItem
import java.math.BigInteger
import kotlin.math.abs

data class ItemizedSplitBreakdown(
    val perMemberSubtotal: Map<Long, Long>,
    val perMemberTax: Map<Long, Long>,
    val perMemberService: Map<Long, Long>,
    val perMemberTip: Map<Long, Long>,
    val perMemberTotal: Map<Long, Long>,
    val assignedSubtotalMinor: Long,
    val unassignedItemsSubtotalMinor: Long,
    val unassignedItemIds: Set<Long>,
    val grandTotalMinor: Long,
    val reconciledTotalMinor: Long,
)

/**
 * Deterministic Hamilton / Largest-Remainder allocator using arbitrary-precision BigInteger
 * intermediate products so large amounts or weights never overflow 64-bit Long math.
 */
object LargestRemainderAllocator {
    private const val MAX_SAFE_MINOR = 1_000_000_000_000L

    fun allocateEqual(
        totalMinor: Long,
        memberIds: List<Long>,
    ): Map<Long, Long> {
        val unique = memberIds.distinct().sorted()
        if (unique.isEmpty()) return emptyMap()
        return allocateByWeights(
            totalMinor = totalMinor,
            weightsByMember = unique.associateWith { 1L },
        )
    }

    fun allocatePercentages(
        totalMinor: Long,
        bpsByMember: Map<Long, Int>,
    ): Map<Long, Long> {
        val weights = bpsByMember.mapValues { (_, bps) -> bps.coerceAtLeast(0).toLong() }
        return allocateByWeights(totalMinor = totalMinor, weightsByMember = weights)
    }

    fun allocateByWeights(
        totalMinor: Long,
        weightsByMember: Map<Long, Long>,
    ): Map<Long, Long> {
        val orderedIds = weightsByMember.keys.sorted()
        val sanitized =
            orderedIds.associateWith { id ->
                (weightsByMember[id] ?: 0L).coerceIn(0L, MAX_SAFE_MINOR)
            }
        val totalWeight =
            sanitized.values.fold(BigInteger.ZERO) { acc, w -> acc.add(BigInteger.valueOf(w)) }

        return if (weightsByMember.isEmpty()) {
            emptyMap()
        } else if (totalWeight <= BigInteger.ZERO || totalMinor == 0L) {
            orderedIds.associateWith { 0L }
        } else {
            val sign = if (totalMinor < 0L) -1L else 1L
            val absTotal =
                if (totalMinor == Long.MIN_VALUE) MAX_SAFE_MINOR else abs(totalMinor)
            val absTotalBig = BigInteger.valueOf(absTotal)

            val floors = mutableMapOf<Long, Long>()
            val remainders = mutableMapOf<Long, BigInteger>()
            var allocated = 0L

            for (id in orderedIds) {
                val numerator = absTotalBig.multiply(BigInteger.valueOf(sanitized[id] ?: 0L))
                val divRem = numerator.divideAndRemainder(totalWeight)
                val floorVal = divRem[0].toLong()
                floors[id] = floorVal
                remainders[id] = divRem[1]
                allocated += floorVal
            }

            distributeLeftoverPennies(orderedIds, floors, remainders, absTotal - allocated)
            orderedIds.associateWith { id -> (floors[id] ?: 0L) * sign }
        }
    }

    private fun distributeLeftoverPennies(
        orderedIds: List<Long>,
        floors: MutableMap<Long, Long>,
        remainders: Map<Long, BigInteger>,
        initialLeftover: Long,
    ) {
        var leftover = initialLeftover.coerceIn(0L, orderedIds.size.toLong())
        val priorityOrder =
            orderedIds.sortedWith(
                compareByDescending<Long> { remainders[it] ?: BigInteger.ZERO }.thenBy { it },
            )
        var idx = 0
        while (leftover > 0L && idx < priorityOrder.size) {
            val targetId = priorityOrder[idx]
            floors[targetId] = (floors[targetId] ?: 0L) + 1L
            leftover--
            idx++
        }
    }

    fun calculateItemizedSplit(
        lineItems: List<ReceiptLineItem>,
        participantIds: List<Long>,
        taxMinor: Long,
        serviceChargeMinor: Long,
        tipMinor: Long,
    ): ItemizedSplitBreakdown {
        val participants = participantIds.distinct().sorted()
        val participantSet = participants.toSet()
        val subtotals = participants.associateWith { 0L }.toMutableMap()
        var assignedSubtotal = 0L
        var unassignedSubtotal = 0L
        val unassignedIds = mutableSetOf<Long>()

        for (item in lineItems) {
            val validClaimants = item.claimedByMemberIds.filter { it in participantSet }.sorted()
            if (validClaimants.isEmpty()) {
                unassignedSubtotal += item.lineTotalMinor
                unassignedIds.add(item.id)
            } else {
                assignedSubtotal += item.lineTotalMinor
                val itemShares = allocateEqual(item.lineTotalMinor, validClaimants)
                for ((memberId, share) in itemShares) {
                    subtotals[memberId] = (subtotals[memberId] ?: 0L) + share
                }
            }
        }

        val effectiveWeights =
            if (assignedSubtotal > 0L) subtotals else participants.associateWith { 1L }

        val safeTax = taxMinor.coerceAtLeast(0L)
        val safeService = serviceChargeMinor.coerceAtLeast(0L)
        val safeTip = tipMinor.coerceAtLeast(0L)

        val taxShares = allocateByWeights(safeTax, effectiveWeights)
        val serviceShares = allocateByWeights(safeService, effectiveWeights)
        val tipShares = allocateByWeights(safeTip, effectiveWeights)

        val totals =
            participants.associateWith { id ->
                (subtotals[id] ?: 0L) +
                    (taxShares[id] ?: 0L) +
                    (serviceShares[id] ?: 0L) +
                    (tipShares[id] ?: 0L)
            }

        val grandTotal = assignedSubtotal + unassignedSubtotal + safeTax + safeService + safeTip
        return ItemizedSplitBreakdown(
            perMemberSubtotal = subtotals,
            perMemberTax = taxShares,
            perMemberService = serviceShares,
            perMemberTip = tipShares,
            perMemberTotal = totals,
            assignedSubtotalMinor = assignedSubtotal,
            unassignedItemsSubtotalMinor = unassignedSubtotal,
            unassignedItemIds = unassignedIds,
            grandTotalMinor = grandTotal,
            reconciledTotalMinor = totals.values.sum(),
        )
    }
}
