package io.appfactory.splitledger.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.data.local.SplitLedgerDatabase
import io.appfactory.splitledger.data.preferences.UserPreferencesRepository
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.data.repository.SettlementInput
import io.appfactory.splitledger.data.repository.buildBackupJson
import io.appfactory.splitledger.data.repository.loadSampleTripDemo
import io.appfactory.splitledger.data.repository.restoreFromBackupJson
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.ReceiptLineItem
import io.appfactory.splitledger.domain.model.SplitMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LedgerRepositoryTest {
    private lateinit var context: Context
    private lateinit var database: SplitLedgerDatabase
    private lateinit var preferences: UserPreferencesRepository
    private lateinit var repository: LedgerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = SplitLedgerDatabase.createInMemory(context)
        preferences = UserPreferencesRepository(context)
        repository = LedgerRepository(context, database.dao(), preferences)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun ensureDefaultSpace_createsWeekendCrewAndIsIdempotent() = runBlocking {
        repository.ensureDefaultSpace()
        val firstSnap = repository.snapshotFlow.first()

        assertEquals(1, firstSnap.groups.size)
        assertEquals("Weekend Crew", firstSnap.groups.first().name)
        assertEquals(3, firstSnap.members.size)
        assertTrue(firstSnap.budgets.isNotEmpty())

        repository.ensureDefaultSpace()
        val secondSnap = repository.snapshotFlow.first()
        assertEquals(1, secondSnap.groups.size)
    }

    @Test
    fun createGroupSaveExpenseAndRecordSettlement_persistsAndUpdatesSnapshot() = runBlocking {
        val groupId = repository.createGroup("Alpine Hike", "CHF", listOf("You", "Lukas"))
        val snapAfterGroup = repository.snapshotFlow.first()
        val group = snapAfterGroup.groups.first { it.id == groupId }
        val members = snapAfterGroup.members.filter { it.groupId == groupId }
        assertEquals("CHF", group.baseCurrency)
        assertEquals(2, members.size)

        val you = members.first { it.isSelf }
        val lukas = members.first { !it.isSelf }
        val expenseId =
            repository.saveExpense(
                ExpenseRecord(
                    groupId = groupId,
                    title = "Mountain Hut Lunch",
                    category = ExpenseCategory.DINING,
                    currencyCode = "CHF",
                    subtotalMinor = 5000L,
                    totalMinor = 5000L,
                    paidByMemberId = you.id,
                    splitMode = SplitMode.ITEMIZED,
                    shares = listOf(ExpenseShare(you.id, 2500L), ExpenseShare(lukas.id, 2500L)),
                    lineItems =
                    listOf(
                        ReceiptLineItem(
                            name = "Rosti",
                            unitPriceMinor = 5000L,
                            lineTotalMinor = 5000L,
                            claimedByMemberIds = setOf(you.id, lukas.id),
                        ),
                    ),
                    occurredAtMs = System.currentTimeMillis(),
                ),
            )

        assertTrue(expenseId > 0L)
        repository.recordSettlement(
            SettlementInput(
                groupId = groupId,
                fromMemberId = lukas.id,
                toMemberId = you.id,
                amountMinor = 2500L,
                currencyCode = "CHF",
            ),
        )

        val finalSnap = repository.snapshotFlow.first()
        assertEquals(1, finalSnap.expenses.size)
        assertEquals(1, finalSnap.expenses.first().lineItems.size)
        assertEquals(1, finalSnap.settlements.size)
        assertEquals(2500L, finalSnap.settlements.first().amountMinor)
    }

    @Test
    fun loadSampleTripDemoUpsertBudgetAndCurrencyRate_workOffline() = runBlocking {
        repository.loadSampleTripDemo()
        repository.upsertBudget(ExpenseCategory.DINING, 75000L, "USD")
        repository.updateCurrencyRate("JPY", 149.5)

        val snap = repository.snapshotFlow.first()
        assertTrue(snap.groups.any { it.name == "Tokyo Autumn Trip" })
        assertTrue(snap.expenses.any { it.title == "Yokocho Ramen House" })
        assertEquals(75000L, snap.budgets.first { it.category == ExpenseCategory.DINING }.monthlyLimitMinor)
        assertEquals(149.5, snap.customRates["JPY"])

        repository.updateCurrencyRate("JPY", null)
        val updatedRates = repository.snapshotFlow.first().customRates
        assertNull(updatedRates["JPY"])
    }

    @Test
    fun buildBackupJsonAndRestoreFromBackupJson_roundtripsAndRejectsMalformedJson() = runBlocking {
        repository.loadSampleTripDemo()
        val backupJson = repository.buildBackupJson()

        val badResult = repository.restoreFromBackupJson("{invalid-json")
        assertTrue(badResult.isFailure)

        val emptyResult = repository.restoreFromBackupJson("  ")
        assertTrue(emptyResult.isFailure)

        val restoreResult = repository.restoreFromBackupJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(2, restoreResult.getOrThrow())

        val restoredSnap = repository.snapshotFlow.first()
        assertTrue(restoredSnap.groups.any { it.name == "Tokyo Autumn Trip" })
        assertEquals(2, restoredSnap.expenses.size)
    }
}
