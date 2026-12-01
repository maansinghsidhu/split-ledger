package io.appfactory.splitledger.domain

import io.appfactory.splitledger.domain.math.LargestRemainderAllocator
import io.appfactory.splitledger.domain.model.ReceiptLineItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LargestRemainderAllocatorTest {
    @Test
    fun allocateEqual_splitsOddCentsDeterministicallyAndConservesSum() {
        val result = LargestRemainderAllocator.allocateEqual(1000L, listOf(3L, 1L, 2L))

        assertEquals(mapOf(1L to 334L, 2L to 333L, 3L to 333L), result)
        assertEquals(1000L, result.values.sum())
    }

    @Test
    fun allocateEqual_handlesZeroSingleAndEmptyMembers() {
        val zeroResult = LargestRemainderAllocator.allocateEqual(0L, listOf(1L, 2L, 3L))
        assertEquals(mapOf(1L to 0L, 2L to 0L, 3L to 0L), zeroResult)

        val singleResult = LargestRemainderAllocator.allocateEqual(2599L, listOf(42L))
        assertEquals(mapOf(42L to 2599L), singleResult)

        val emptyResult = LargestRemainderAllocator.allocateEqual(500L, emptyList())
        assertTrue(emptyResult.isEmpty())
    }

    @Test
    fun allocateEqual_deduplicatesDuplicateMemberIds() {
        val result = LargestRemainderAllocator.allocateEqual(100L, listOf(1L, 1L, 2L))

        assertEquals(mapOf(1L to 50L, 2L to 50L), result)
    }

    @Test
    fun allocateByWeights_handlesZeroWeightsAndUnevenRatios() {
        val weights = mapOf(1L to 0L, 2L to 1L, 3L to 2L)
        val result = LargestRemainderAllocator.allocateByWeights(1000L, weights)

        assertEquals(0L, result[1L])
        assertEquals(333L, result[2L])
        assertEquals(667L, result[3L])
        assertEquals(1000L, result.values.sum())

        val allZero = LargestRemainderAllocator.allocateByWeights(500L, mapOf(1L to 0L, 2L to 0L))
        assertEquals(mapOf(1L to 0L, 2L to 0L), allZero)
    }

    @Test
    fun allocatePercentages_conservesExactMinorSumAcrossUnevenBps() {
        val bps = mapOf(10L to 3333, 20L to 3333, 30L to 3334)
        val result = LargestRemainderAllocator.allocatePercentages(10001L, bps)

        assertEquals(10001L, result.values.sum())
        assertTrue((result[30L] ?: 0L) >= (result[10L] ?: 0L))
    }

    @Test
    fun calculateItemizedSplit_allItemsClaimed_reconcilesToExactPenny() {
        val items =
            listOf(
                ReceiptLineItem(
                    id = 1L,
                    name = "Shared Ramen",
                    unitPriceMinor = 3401L,
                    lineTotalMinor = 3401L,
                    claimedByMemberIds = setOf(1L, 2L, 3L),
                ),
                ReceiptLineItem(
                    id = 2L,
                    name = "Solo Matcha",
                    unitPriceMinor = 750L,
                    lineTotalMinor = 750L,
                    claimedByMemberIds = setOf(2L),
                ),
                ReceiptLineItem(
                    id = 3L,
                    name = "Solo Gyoza",
                    unitPriceMinor = 1199L,
                    lineTotalMinor = 1199L,
                    claimedByMemberIds = setOf(1L),
                ),
            )

        val breakdown =
            LargestRemainderAllocator.calculateItemizedSplit(
                lineItems = items,
                participantIds = listOf(1L, 2L, 3L),
                taxMinor = 537L,
                serviceChargeMinor = 213L,
                tipMinor = 961L,
            )

        assertEquals(0L, breakdown.unassignedItemsSubtotalMinor)
        assertTrue(breakdown.unassignedItemIds.isEmpty())
        assertEquals(breakdown.grandTotalMinor, breakdown.reconciledTotalMinor)
        assertEquals(breakdown.grandTotalMinor, breakdown.perMemberTotal.values.sum())
        assertEquals(537L, breakdown.perMemberTax.values.sum())
        assertEquals(213L, breakdown.perMemberService.values.sum())
        assertEquals(961L, breakdown.perMemberTip.values.sum())
        assertEquals(5350L, breakdown.perMemberSubtotal.values.sum())
    }

    @Test
    fun calculateItemizedSplit_withUnclaimedItems_tracksUnassignedSubtotalSeparately() {
        val items =
            listOf(
                ReceiptLineItem(
                    id = 1L,
                    name = "Claimed Dish",
                    unitPriceMinor = 2000L,
                    lineTotalMinor = 2000L,
                    claimedByMemberIds = setOf(1L, 2L),
                ),
                ReceiptLineItem(
                    id = 2L,
                    name = "Unclaimed Dessert",
                    unitPriceMinor = 1150L,
                    lineTotalMinor = 1150L,
                    claimedByMemberIds = emptySet(),
                ),
            )

        val breakdown =
            LargestRemainderAllocator.calculateItemizedSplit(
                lineItems = items,
                participantIds = listOf(1L, 2L),
                taxMinor = 315L,
                serviceChargeMinor = 101L,
                tipMinor = 499L,
            )

        assertEquals(1150L, breakdown.unassignedItemsSubtotalMinor)
        assertEquals(setOf(2L), breakdown.unassignedItemIds)
        assertEquals(2000L, breakdown.assignedSubtotalMinor)
        assertEquals(
            breakdown.grandTotalMinor,
            breakdown.perMemberTotal.values.sum() + breakdown.unassignedItemsSubtotalMinor,
        )
    }
}
