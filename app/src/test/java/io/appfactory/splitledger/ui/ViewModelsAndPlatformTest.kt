package io.appfactory.splitledger.ui

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.data.local.SplitLedgerDatabase
import io.appfactory.splitledger.data.preferences.UserPreferencesRepository
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.OcrRecognitionResult
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.LocalPreviewEntitlementRepository
import io.appfactory.splitledger.platform.PlatformProviders
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.platform.ReceiptOcrEngine
import io.appfactory.splitledger.platform.SplitCardRenderer
import io.appfactory.splitledger.platform.TaxBundlePdfPrinter
import io.appfactory.splitledger.ui.screens.budgets.BudgetsVaultViewModel
import io.appfactory.splitledger.ui.screens.split.SplitScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.FileNotFoundException
import java.io.OutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewModelsAndPlatformTest {
    private lateinit var context: Context
    private lateinit var database: SplitLedgerDatabase
    private lateinit var preferences: UserPreferencesRepository
    private lateinit var repository: LedgerRepository
    private lateinit var entitlementRepository: LocalPreviewEntitlementRepository
    private lateinit var ocrEngine: ReceiptOcrEngine

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = ApplicationProvider.getApplicationContext()
        database = SplitLedgerDatabase.createInMemory(context)
        preferences = UserPreferencesRepository(context)
        repository = LedgerRepository(context, database.dao(), preferences)
        entitlementRepository = LocalPreviewEntitlementRepository(context)
        ocrEngine = PlatformProviders.createReceiptOcrEngine()
        runBlocking {
            entitlementRepository.setPreviewTier(AppTier.FREE)
            repository.ensureDefaultSpace()
        }
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun splitScanViewModel_preservesDecimalDraftTextAndRejectsNegativeFees() = runBlocking {
        val vm = SplitScanViewModel(repository, entitlementRepository, ocrEngine, SavedStateHandle())
        val collector = launch { vm.uiState.collect {} }
        awaitUntil { vm.uiState.value.members.isNotEmpty() }

        vm.updateMetadataAndExtras("Cafe", "1.", "0.00", "0.00")
        assertEquals("1.", vm.uiState.value.taxText)
        assertEquals(100L, vm.uiState.value.taxMinor)

        vm.updateMetadataAndExtras("Cafe", "-5.00", "0.00", "0.00")
        assertTrue(vm.uiState.value.taxMinor >= 0L)
        assertEquals(100L, vm.uiState.value.taxMinor)
        assertEquals("1.", vm.uiState.value.taxText)
        assertEquals("Tax, service, and tip cannot be negative.", vm.uiState.value.statusMessage)
        collector.cancel()
    }

    @Test
    fun splitScanViewModel_restoresDraftAcrossSavedStateHandleRecreation() = runBlocking {
        val handle = SavedStateHandle()
        val vm1 = SplitScanViewModel(repository, entitlementRepository, ocrEngine, handle)
        val collector1 = launch { vm1.uiState.collect {} }
        awaitUntil { vm1.uiState.value.members.isNotEmpty() }

        vm1.addManualItem("Matcha Latte", "6.50")
        vm1.updateMetadataAndExtras("Kyoto Cafe", "1.25", "0.50", "2.00")
        assertEquals(1, vm1.uiState.value.lineItems.size)
        collector1.cancel()

        val vm2 = SplitScanViewModel(repository, entitlementRepository, ocrEngine, handle)
        val collector2 = launch { vm2.uiState.collect {} }
        awaitUntil { vm2.uiState.value.lineItems.isNotEmpty() }

        val restored = vm2.uiState.value
        assertEquals("Kyoto Cafe", restored.merchantTitle)
        assertEquals(1, restored.lineItems.size)
        assertEquals("Matcha Latte", restored.lineItems.first().name)
        assertEquals(650L, restored.lineItems.first().lineTotalMinor)
        assertEquals(125L, restored.taxMinor)
        assertEquals("1.25", restored.taxText)
        collector2.cancel()
    }

    @Test
    fun splitScanViewModel_recoversCleanlyWhenOcrEngineThrows() = runBlocking {
        val failingEngine =
            object : ReceiptOcrEngine {
                override val engineDisplayName: String = "Failing OCR"

                override suspend fun recognizeBitmap(
                    bitmap: Bitmap,
                    demoHint: DemoReceiptId?,
                ): OcrRecognitionResult = error("Simulated OCR crash")
            }
        val vm = SplitScanViewModel(repository, entitlementRepository, failingEngine, SavedStateHandle())
        val collector = launch { vm.uiState.collect {} }
        awaitUntil { vm.uiState.value.members.isNotEmpty() }

        vm.loadDemoReceipt(context, DemoReceiptId.BISTRO_RAMEN, runOcrNow = true)
        awaitUntil { vm.uiState.value.statusMessage == "OCR scan failed. Edit or add items manually." }

        assertFalse(vm.uiState.value.isScanningOcr)
        assertEquals("OCR scan failed. Edit or add items manually.", vm.uiState.value.statusMessage)
        collector.cancel()
    }

    @Test
    fun budgetsVaultViewModel_validatesNegativeBudgetPersistsConverterAndRunsBatchDemo() = runBlocking {
        val handle = SavedStateHandle()
        val vm1 = BudgetsVaultViewModel(repository, entitlementRepository, ocrEngine, handle)
        val collector1 = launch { vm1.uiState.collect {} }
        awaitUntil { vm1.uiState.value.budgetBars.isNotEmpty() }

        val initialLimit = vm1.uiState.value.budgetBars.first { it.category == ExpenseCategory.DINING }.limitMinor
        vm1.updateBudgetLimit(ExpenseCategory.DINING, "-10.00")
        assertEquals("Budget limit cannot be negative.", vm1.uiState.value.statusMessage)
        assertEquals(
            initialLimit,
            vm1.uiState.value.budgetBars.first { it.category == ExpenseCategory.DINING }.limitMinor,
        )

        vm1.updateConverter("-250.00", "USD", "JPY")
        assertEquals("250.00", vm1.uiState.value.converterAmountInput)
        vm1.setCustomRate("JPY", "160.0")
        awaitUntil { vm1.uiState.value.customRates["JPY"] == 160.0 }
        assertEquals("¥40,000", vm1.uiState.value.converterOutputFormatted)
        collector1.cancel()

        val vm2 = BudgetsVaultViewModel(repository, entitlementRepository, ocrEngine, handle)
        val collector2 = launch { vm2.uiState.collect {} }
        awaitUntil { vm2.uiState.value.customRates["JPY"] == 160.0 }
        assertEquals("250.00", vm2.uiState.value.converterAmountInput)
        assertEquals("USD", vm2.uiState.value.converterFrom)
        assertEquals("JPY", vm2.uiState.value.converterTo)
        assertEquals("¥40,000", vm2.uiState.value.converterOutputFormatted)

        vm2.runBatchDemoScan(context)
        awaitUntil {
            !vm2.uiState.value.isBatchScanning && vm2.uiState.value.taxDeductibleExpenses.size >= 2
        }
        assertFalse(vm2.uiState.value.isBatchScanning)
        assertTrue(vm2.uiState.value.taxDeductibleExpenses.size >= 2)
        collector2.cancel()
    }

    @Config(shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun platformRenderAndDecodeUtilities_handleInvalidUriAndCreateNonEmptyOutputs() = runBlocking {
        Robolectric.buildContentProvider(MissingContentProvider::class.java).create("invalid.test")
        val missingBitmap =
            ReceiptBitmapUtils.decodeReceiptOrPdfBitmap(
                context,
                Uri.parse("content://invalid.test/missing.png"),
            )
        assertNull(missingBitmap)

        val member = LedgerMember(id = 1L, groupId = 1L, name = "You", colorHex = 0xFF0052FF, isSelf = true)
        val group = LedgerGroup(id = 1L, name = "Weekend Crew", baseCurrency = "USD", createdAtMs = 1_700_000_000_000L)
        val expense =
            ExpenseRecord(
                id = 1L,
                groupId = 1L,
                title = "Team Coffee",
                currencyCode = "USD",
                subtotalMinor = 1500L,
                taxMinor = 150L,
                totalMinor = 1650L,
                paidByMemberId = 1L,
                shares = listOf(ExpenseShare(1L, 1650L)),
                isTaxDeductible = true,
                occurredAtMs = 1_700_000_000_000L,
            )

        val pngFile =
            SplitCardRenderer.renderExpenseCardPng(
                context = context,
                expense = expense,
                membersById = mapOf(1L to member),
                groupName = group.name,
            )
        assertTrue(pngFile.exists())
        assertTrue(pngFile.length() > 0L)

        val pdfFile =
            TaxBundlePdfPrinter.writeTaxBundlePdf(
                context = context,
                expenses = listOf(expense),
                groupsById = mapOf(1L to group),
                baseCurrency = "USD",
                customRates = emptyMap(),
            )
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 0L)
    }

    @Config(shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun taxBundlePdfPrinter_handlesEmptyExpenseListCleanly() = runBlocking {
        val emptyPdfFile =
            TaxBundlePdfPrinter.writeTaxBundlePdf(
                context = context,
                expenses = emptyList(),
                groupsById = emptyMap(),
                baseCurrency = "USD",
                customRates = emptyMap(),
            )
        assertTrue(emptyPdfFile.exists())
        assertTrue(emptyPdfFile.length() > 0L)
    }

    private suspend fun awaitUntil(predicate: () -> Boolean) {
        withTimeout(5_000) {
            while (!predicate()) {
                delay(20)
            }
        }
    }
}

private class MissingContentProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String = "image/png"

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor? = throw FileNotFoundException("Missing file: $uri")
}

@Implements(PdfDocument::class)
class ShadowPdfDocumentStub {
    private val bitmaps = mutableListOf<Bitmap>()

    // Robolectric shadow constructor interception strictly requires the '__constructor__' name.
    @Suppress("ktlint:standard:function-naming", "FunctionNaming")
    @Implementation
    fun __constructor__() = Unit

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        val bitmap = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        bitmaps += bitmap
        val canvas = Canvas(bitmap)
        return ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ClassParameter.from(Canvas::class.java, canvas),
            ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo),
        )
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        check(page.info.pageWidth > 0)
    }

    @Implementation
    fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n%%SplitLedgerTest\n".toByteArray())
    }

    @Implementation
    fun close() {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        bitmaps.clear()
    }
}
