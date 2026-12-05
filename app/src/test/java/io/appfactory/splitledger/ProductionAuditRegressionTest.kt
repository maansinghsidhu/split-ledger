package io.appfactory.splitledger

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.domain.export.LedgerBackupPayload
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.math.LargestRemainderAllocator
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.model.OcrTextLine
import io.appfactory.splitledger.domain.model.SplitMode
import io.appfactory.splitledger.domain.ocr.ReceiptLineParser
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.ui.screens.ledger.LedgerViewModel
import io.appfactory.splitledger.ui.screens.ledger.restoreLastDeletedExpense
import io.appfactory.splitledger.ui.screens.split.SplitScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ProductionAuditRegressionTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
    }

    @After
    fun tearDown() {
        container.database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun receiptLineParser_avoidsCurrencyAndTaxFalsePositivesAndScalesThousands() {
        val cafeLines =
            listOf(
                OcrTextLine("MORNING CAFE", 0.1f, 0.05f, 0.8f, 0.09f),
                OcrTextLine("AVOCADO TOAST 12.50", 0.1f, 0.15f, 0.9f, 0.19f),
                OcrTextLine("AUDIO CABLE 19.99", 0.1f, 0.22f, 0.9f, 0.26f),
                OcrTextLine("CAVATAPPI PASTA 16.00", 0.1f, 0.29f, 0.9f, 0.33f),
            )
        val cafeParsed =
            ReceiptLineParser.parse(
                OcrRecognitionResult(
                    rawText = cafeLines.joinToString("\n") { it.text },
                    lines = cafeLines,
                    engineName = "Audit OCR",
                    confidence = 0.95f,
                ),
            )
        assertEquals("USD", cafeParsed.currencyCode)
        assertEquals(0L, cafeParsed.taxMinor)
        assertEquals(listOf(1250L, 1999L, 1600L), cafeParsed.lineItems.map { it.lineTotalMinor })

        val omakaseJpyLines =
            listOf(
                OcrTextLine("GINZA OMAKASE JPY", 0.1f, 0.05f, 0.8f, 0.09f),
                OcrTextLine("OMAKASE 12,800", 0.1f, 0.15f, 0.9f, 0.19f),
                OcrTextLine("TAX 1,280", 0.1f, 0.22f, 0.9f, 0.26f),
            )
        val omakaseJpy =
            ReceiptLineParser.parse(
                OcrRecognitionResult(
                    rawText = omakaseJpyLines.joinToString("\n") { it.text },
                    lines = omakaseJpyLines,
                    engineName = "Audit OCR",
                    confidence = 0.95f,
                ),
            )
        assertEquals("JPY", omakaseJpy.currencyCode)
        assertEquals(12800L, omakaseJpy.lineItems.single().lineTotalMinor)
        assertEquals(1280L, omakaseJpy.taxMinor)
    }

    @Test
    fun ledgerExportEngine_rejectsDuplicateExpenseIdsAndNegativeTimestamps_andEncodesCompactJson() {
        val group = LedgerGroup(id = 1L, name = "Trip", baseCurrency = "USD", createdAtMs = 1_700_000_000_000L)
        val member = LedgerMember(id = 1L, groupId = 1L, name = "You", colorHex = 0xFF0052FF, isSelf = true)
        val expense =
            ExpenseRecord(
                id = 10L,
                groupId = 1L,
                title = "Dinner",
                category = ExpenseCategory.DINING,
                currencyCode = "USD",
                subtotalMinor = 2000L,
                totalMinor = 2000L,
                paidByMemberId = 1L,
                shares = listOf(ExpenseShare(1L, 2000L)),
                occurredAtMs = 1_700_000_000_000L,
            )
        val validPayload =
            LedgerBackupPayload(
                schemaVersion = 1,
                exportedAtMs = 1_700_000_050_000L,
                defaultCurrency = "USD",
                groups = listOf(group),
                members = listOf(member),
                expenses = listOf(expense),
                settlements = emptyList(),
                budgets = emptyList(),
            )

        val compact = LedgerExportEngine.encodeCompactBackupJson(validPayload)
        assertFalse(compact.contains('\n'))
        assertFalse(compact.contains('\r'))
        assertEquals(validPayload, LedgerExportEngine.decodeBackupJson(compact).getOrThrow())

        val duplicateExpensePayload = validPayload.copy(expenses = listOf(expense, expense.copy(title = "Dup")))
        assertTrue(
            LedgerExportEngine.decodeBackupJson(
                LedgerExportEngine.encodeBackupJson(duplicateExpensePayload),
            ).isFailure,
        )

        val negativeExportTime = validPayload.copy(exportedAtMs = -1L)
        assertTrue(
            LedgerExportEngine.decodeBackupJson(
                LedgerExportEngine.encodeBackupJson(negativeExportTime),
            ).isFailure,
        )

        val negativeOccurredTime = validPayload.copy(expenses = listOf(expense.copy(occurredAtMs = -10L)))
        assertTrue(
            LedgerExportEngine.decodeBackupJson(
                LedgerExportEngine.encodeBackupJson(negativeOccurredTime),
            ).isFailure,
        )
    }

    @Test
    fun splitScanViewModel_rejectsItemizedSaveWhenUnclaimedItemsRemain() = runBlocking {
        container.ledgerRepository.ensureDefaultSpace()
        val vm =
            SplitScanViewModel(
                repository = container.ledgerRepository,
                entitlementRepository = container.entitlementRepository,
                ocrEngine = container.receiptOcrEngine,
                savedStateHandle = SavedStateHandle(),
            )
        val collector = launch { vm.uiState.collect {} }
        awaitUntil { vm.uiState.value.members.isNotEmpty() }

        vm.addManualItem("Shared Sashimi", "24.00")
        val itemId = vm.uiState.value.lineItems.single().id
        vm.toggleItemClaim(itemId)

        assertEquals(SplitMode.ITEMIZED, vm.uiState.value.splitMode)
        assertEquals(2400L, vm.uiState.value.breakdown.unassignedItemsSubtotalMinor)

        var savedCallbackInvoked = false
        vm.saveSplitToLedger { savedCallbackInvoked = true }

        assertFalse(savedCallbackInvoked)
        assertEquals(
            "Assign all unclaimed items (or tap Split Unclaimed) before saving.",
            vm.uiState.value.statusMessage,
        )
        assertTrue(container.ledgerRepository.snapshotFlow.first().expenses.isEmpty())
        collector.cancel()
    }

    @Test
    fun splitScanViewModel_exportMarkdownOnEmptyDraft_emitsClearStatusInsteadOfSilentNoOp() = runBlocking {
        container.ledgerRepository.ensureDefaultSpace()
        val vm =
            SplitScanViewModel(
                repository = container.ledgerRepository,
                entitlementRepository = container.entitlementRepository,
                ocrEngine = container.receiptOcrEngine,
                savedStateHandle = SavedStateHandle(),
            )
        val collector = launch { vm.uiState.collect {} }
        awaitUntil { vm.uiState.value.members.isNotEmpty() }

        vm.exportMarkdownSummary(context)
        assertEquals(
            "Scan or add items first to share a Markdown split.",
            vm.uiState.value.statusMessage,
        )
        assertEquals(R.string.msg_split_md_empty, vm.uiState.value.statusText?.resId)
        collector.cancel()
    }

    @Test
    fun ledgerViewModel_deleteExpenseFollowedByRestore_restoresDeletedExpense() = runBlocking {
        container.ledgerRepository.ensureDefaultSpace()
        val vm =
            LedgerViewModel(
                repository = container.ledgerRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                savedStateHandle = SavedStateHandle(),
            )
        val collector = launch { vm.uiState.collect {} }
        awaitUntil { !vm.uiState.value.isLoading && vm.uiState.value.activeGroup != null }

        val group = requireNotNull(vm.uiState.value.activeGroup)
        val selfMember = vm.uiState.value.activeMembers.first()
        vm.saveExpense(
            ExpenseRecord(
                groupId = group.id,
                title = "Train Pass",
                category = ExpenseCategory.TRANSIT,
                currencyCode = group.baseCurrency,
                subtotalMinor = 4200L,
                totalMinor = 4200L,
                paidByMemberId = selfMember.id,
                splitMode = SplitMode.EQUAL,
                shares = listOf(ExpenseShare(selfMember.id, 4200L)),
                occurredAtMs = 1_700_000_000_000L,
            ),
        )
        awaitUntil { vm.uiState.value.visibleExpenses.size == 1 }

        val savedExpense = vm.uiState.value.visibleExpenses.single()
        vm.deleteExpense(savedExpense.id)
        awaitUntil { vm.uiState.value.visibleExpenses.isEmpty() && vm.uiState.value.canUndoDelete }

        vm.restoreLastDeletedExpense()
        awaitUntil { vm.uiState.value.visibleExpenses.size == 1 }

        val restored = vm.uiState.value.visibleExpenses.single()
        assertFalse(vm.uiState.value.canUndoDelete)
        assertEquals("Train Pass", restored.title)
        assertEquals(4200L, restored.totalMinor)
        collector.cancel()
    }

    @Test
    fun largestRemainderAllocator_threeMember34_33_33PercentageSplit_sumsTo100Percent() {
        val percentBps = mapOf(1L to 3400, 2L to 3300, 3L to 3300)
        assertEquals(10_000, percentBps.values.sum())

        val exact = LargestRemainderAllocator.allocatePercentages(10_000L, percentBps)
        assertEquals(mapOf(1L to 3400L, 2L to 3300L, 3L to 3300L), exact)
        assertEquals(10_000L, exact.values.sum())

        val oddTotal = LargestRemainderAllocator.allocatePercentages(10_001L, percentBps)
        assertEquals(mapOf(1L to 3401L, 2L to 3300L, 3L to 3300L), oddTotal)
        assertEquals(10_001L, oddTotal.values.sum())

        val autoSplitPercents = LargestRemainderAllocator.allocateEqual(100L, listOf(1L, 2L, 3L))
        assertEquals(mapOf(1L to 34L, 2L to 33L, 3L to 33L), autoSplitPercents)
        assertEquals(100L, autoSplitPercents.values.sum())
    }

    @Test
    fun receiptBitmapUtils_saveReceiptBitmap_generatesUniqueFilesInSameMillisecond() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val p1 = ReceiptBitmapUtils.saveReceiptBitmap(ctx, bmp)
        val p2 = ReceiptBitmapUtils.saveReceiptBitmap(ctx, bmp)
        assertTrue(!p1.isNullOrBlank() && !p2.isNullOrBlank() && p1 != p2)
    }

    private suspend fun awaitUntil(predicate: () -> Boolean) {
        withTimeout(5_000) {
            while (!predicate()) {
                delay(20)
            }
        }
    }
}
