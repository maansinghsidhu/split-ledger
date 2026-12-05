package io.appfactory.splitledger.ui.screens.split

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.data.repository.LedgerSnapshot
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.math.ItemizedSplitBreakdown
import io.appfactory.splitledger.domain.math.LargestRemainderAllocator
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.ReceiptLineItem
import io.appfactory.splitledger.domain.model.SplitMode
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.domain.ocr.MerchantCategoryCatalog
import io.appfactory.splitledger.domain.ocr.ReceiptLineParser
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.EntitlementRepository
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.platform.ReceiptOcrEngine
import io.appfactory.splitledger.platform.SampleReceiptRenderer
import io.appfactory.splitledger.platform.ShareFileHelper
import io.appfactory.splitledger.platform.SplitCardRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class SplitScanUiState(
    val tier: AppTier = AppTier.FREE,
    val activeGroup: LedgerGroup? = null,
    val members: List<LedgerMember> = emptyList(),
    val activeClaimantId: Long? = null,
    val paidByMemberId: Long? = null,
    val splitMode: SplitMode = SplitMode.ITEMIZED,
    val receiptBitmap: Bitmap? = null,
    val savedImagePath: String? = null,
    val selectedDemoId: DemoReceiptId? = null,
    val isScanningOcr: Boolean = false,
    val ocrEngineUsed: String? = null,
    val reconciliationWarning: String? = null,
    val merchantTitle: String = "",
    val category: ExpenseCategory = ExpenseCategory.DINING,
    val isTaxDeductible: Boolean = false,
    val currencyCode: String = "USD",
    val lineItems: List<ReceiptLineItem> = emptyList(),
    val taxMinor: Long = 0L,
    val serviceChargeMinor: Long = 0L,
    val tipMinor: Long = 0L,
    val taxText: String = "0.00",
    val serviceText: String = "0.00",
    val tipText: String = "0.00",
    val tipPercentPreset: Int? = null,
    val breakdown: ItemizedSplitBreakdown =
        LargestRemainderAllocator.calculateItemizedSplit(emptyList(), emptyList(), 0L, 0L, 0L),
    val defaultTipPercent: Int = 0,
    val useVisualOverlay: Boolean = true,
    val statusMessage: String? = null,
)

private data class ReceiptDraft(
    val bitmap: Bitmap? = null,
    val savedPath: String? = null,
    val demoId: DemoReceiptId? = null,
    val isScanning: Boolean = false,
    val ocrEngine: String? = null,
    val warning: String? = null,
    val title: String = "",
    val merchantRaw: String = "",
    val category: ExpenseCategory = ExpenseCategory.DINING,
    val taxDeductible: Boolean = false,
    val currency: String = "USD",
    val items: List<ReceiptLineItem> = emptyList(),
    val taxMinor: Long = 0L,
    val serviceMinor: Long = 0L,
    val tipMinor: Long = 0L,
    val taxText: String = "0.00",
    val serviceText: String = "0.00",
    val tipText: String = "0.00",
    val tipPercent: Int? = null,
    val activeClaimantId: Long? = null,
    val paidById: Long? = null,
    val splitMode: SplitMode = SplitMode.ITEMIZED,
    val useVisualOverlay: Boolean = true,
    val nextLocalItemId: Long = 1L,
)

@Serializable
private data class PersistedSplitDraft(
    val savedPath: String? = null,
    val demoIdName: String? = null,
    val ocrEngine: String? = null,
    val warning: String? = null,
    val title: String = "",
    val merchantRaw: String = "",
    val category: ExpenseCategory = ExpenseCategory.DINING,
    val taxDeductible: Boolean = false,
    val currency: String = "USD",
    val items: List<ReceiptLineItem> = emptyList(),
    val taxMinor: Long = 0L,
    val serviceMinor: Long = 0L,
    val tipMinor: Long = 0L,
    val taxText: String = "0.00",
    val serviceText: String = "0.00",
    val tipText: String = "0.00",
    val tipPercent: Int? = null,
    val activeClaimantId: Long? = null,
    val paidById: Long? = null,
    val splitMode: SplitMode = SplitMode.ITEMIZED,
    val useVisualOverlay: Boolean = true,
    val nextLocalItemId: Long = 1L,
)

// Cohesive ViewModel handling receipt OCR capture, Tap-to-Claim assignment, and proportional splits.
@Suppress("TooManyFunctions")
class SplitScanViewModel(
    private val repository: LedgerRepository,
    private val entitlementRepository: EntitlementRepository,
    private val ocrEngine: ReceiptOcrEngine,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val draft = MutableStateFlow(SplitDraftPersistence.restore(savedStateHandle))
    private val statusMessage = MutableStateFlow<String?>(null)

    private fun updateDraft(
        persistToState: Boolean = true,
        transform: (ReceiptDraft) -> ReceiptDraft,
    ) {
        val next = transform(draft.value)
        draft.value = next
        if (persistToState) SplitDraftPersistence.persist(savedStateHandle, next)
    }

    val uiState: StateFlow<SplitScanUiState> =
        combine(
            repository.snapshotFlow,
            entitlementRepository.tier,
            draft,
            statusMessage,
        ) { snap, tier, currentDraft, msg ->
            SplitDraftAssembler.assembleUiState(snap, tier, currentDraft, msg)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SplitScanUiState(),
        )

    fun restoreBitmapIfNeeded() {
        val current = draft.value
        val path = current.savedPath ?: return
        if (current.bitmap != null) return
        viewModelScope.launch {
            val loaded = ReceiptBitmapUtils.loadSavedReceiptBitmap(path) ?: return@launch
            updateDraft(persistToState = false) { cur ->
                if (cur.savedPath == path && cur.bitmap == null) cur.copy(bitmap = loaded) else cur
            }
        }
    }

    fun loadDemoReceipt(
        context: Context,
        demoId: DemoReceiptId,
        runOcrNow: Boolean,
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.Default) { SampleReceiptRenderer.renderBitmap(demoId) }
                val savedPath = ReceiptBitmapUtils.saveReceiptBitmap(appContext, bitmap)
                updateDraft {
                    it.copy(
                        bitmap = bitmap,
                        savedPath = savedPath,
                        demoId = demoId,
                        title = demoId.title,
                        currency = demoId.currencyCode,
                    )
                }
                if (runOcrNow || entitlementRepository.tier.value == AppTier.PRO) {
                    runReceiptOcrInternal(bitmap, demoId)
                } else {
                    statusMessage.value =
                        "Loaded ${demoId.title} photo. Enable Pro Preview for 1-tap OCR or add items below."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not load ${demoId.title} sample receipt."
            }
        }
    }

    fun onCapturedBitmap(
        context: Context,
        bitmap: Bitmap,
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val savedPath = ReceiptBitmapUtils.saveReceiptBitmap(appContext, bitmap)
                updateDraft { it.copy(bitmap = bitmap, savedPath = savedPath, demoId = null) }
                if (entitlementRepository.tier.value == AppTier.PRO) {
                    runReceiptOcrInternal(bitmap, null)
                } else {
                    statusMessage.value = "Receipt photo attached. Add items manually or try Pro OCR preview."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not process captured receipt image."
            }
        }
    }

    fun onSharedOrPickedUri(
        context: Context,
        uri: Uri,
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val bitmap = ReceiptBitmapUtils.decodeReceiptOrPdfBitmap(appContext, uri)
                if (bitmap == null) {
                    statusMessage.value = "Could not decode receipt image or PDF."
                } else {
                    onCapturedBitmap(appContext, bitmap)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not read shared receipt file."
            }
        }
    }

    fun runOcrOnCurrentReceipt() {
        val current = draft.value
        val bitmap = current.bitmap ?: return
        viewModelScope.launch { runReceiptOcrInternal(bitmap, current.demoId) }
    }

    private suspend fun runReceiptOcrInternal(
        bitmap: Bitmap,
        demoHint: DemoReceiptId?,
    ) {
        updateDraft(persistToState = false) { it.copy(isScanning = true) }
        try {
            val ocrResult = ocrEngine.recognizeBitmap(bitmap, demoHint)
            val parsed = ReceiptLineParser.parse(ocrResult)
            var nextId = draft.value.nextLocalItemId
            val newItems =
                parsed.lineItems.map { item ->
                    ReceiptLineItem(
                        id = nextId++,
                        name = item.name,
                        quantity = item.quantity,
                        unitPriceMinor = item.unitPriceMinor,
                        lineTotalMinor = item.lineTotalMinor,
                        box = item.box,
                        categoryHint = item.categoryHint,
                    )
                }
            val currency = parsed.currencyCode
            updateDraft {
                it.copy(
                    isScanning = false,
                    ocrEngine = ocrResult.engineName,
                    warning = parsed.reconciliationWarning,
                    title = parsed.merchantNormalized,
                    merchantRaw = parsed.merchantRaw,
                    category = parsed.suggestedCategory,
                    taxDeductible = parsed.isTaxDeductibleHint,
                    currency = currency,
                    items = newItems,
                    taxMinor = parsed.taxMinor,
                    serviceMinor = parsed.serviceChargeMinor,
                    tipMinor = parsed.tipMinor,
                    taxText = MoneyFormatter.formatEditableAmount(parsed.taxMinor, currency),
                    serviceText = MoneyFormatter.formatEditableAmount(parsed.serviceChargeMinor, currency),
                    tipText = MoneyFormatter.formatEditableAmount(parsed.tipMinor, currency),
                    tipPercent = null,
                    splitMode = SplitMode.ITEMIZED,
                    useVisualOverlay = newItems.any { item -> item.box != null },
                    nextLocalItemId = nextId,
                )
            }
            statusMessage.value =
                if (newItems.isEmpty()) {
                    "OCR scanned via ${ocrResult.engineName}. Add any missing rows below."
                } else {
                    "Extracted ${newItems.size} items via ${ocrResult.engineName}. Tap dishes to claim!"
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            statusMessage.value = "OCR scan failed. Edit or add items manually."
        } finally {
            if (draft.value.isScanning) {
                updateDraft(persistToState = false) { it.copy(isScanning = false) }
            }
        }
    }

    fun selectClaimant(memberId: Long) {
        updateDraft { it.copy(activeClaimantId = memberId) }
    }

    fun setSplitMode(mode: SplitMode) {
        updateDraft { it.copy(splitMode = mode) }
    }

    fun toggleVisualMode(visual: Boolean) {
        updateDraft { it.copy(useVisualOverlay = visual) }
    }

    fun toggleItemClaim(itemId: Long) {
        val activeId = uiState.value.activeClaimantId ?: return
        updateDraft { current ->
            current.copy(
                items =
                current.items.map { item ->
                    if (item.id != itemId) {
                        item
                    } else {
                        val next =
                            if (activeId in item.claimedByMemberIds) {
                                item.claimedByMemberIds - activeId
                            } else {
                                item.claimedByMemberIds + activeId
                            }
                        item.copy(claimedByMemberIds = next)
                    }
                },
            )
        }
    }

    fun assignAllUnclaimedEvenly() {
        val memberIds = uiState.value.members.map { it.id }.toSet()
        if (memberIds.isEmpty()) return
        updateDraft { current ->
            current.copy(
                items =
                current.items.map { item ->
                    if (item.claimedByMemberIds.isEmpty()) item.copy(claimedByMemberIds = memberIds) else item
                },
            )
        }
    }

    fun addManualItem(
        name: String,
        priceInput: String,
    ) {
        val minor = MoneyFormatter.parseToMinor(priceInput, uiState.value.currencyCode)
        if (name.isBlank() || minor == null || minor <= 0L) {
            statusMessage.value = "Enter an item name and positive price."
            return
        }
        val activeClaimant = uiState.value.activeClaimantId
        updateDraft { current ->
            val newId = current.nextLocalItemId
            val newItem =
                ReceiptLineItem(
                    id = newId,
                    name = name.trim(),
                    quantity = 1,
                    unitPriceMinor = minor,
                    lineTotalMinor = minor,
                    claimedByMemberIds = activeClaimant?.let { setOf(it) } ?: emptySet(),
                )
            current.copy(items = current.items + newItem, nextLocalItemId = newId + 1L)
        }
    }

    fun removeItem(itemId: Long) {
        updateDraft { current -> current.copy(items = current.items.filterNot { it.id == itemId }) }
    }

    fun updateMetadataAndExtras(
        title: String,
        taxInput: String,
        serviceInput: String,
        tipInput: String,
    ) {
        val currency = uiState.value.currencyCode
        val classified = MerchantCategoryCatalog.classify(title)
        val parsedTax = parseNonNegativeAmount(taxInput, currency, draft.value.taxMinor)
        val parsedSvc = parseNonNegativeAmount(serviceInput, currency, draft.value.serviceMinor)
        val parsedTip = parseNonNegativeAmount(tipInput, currency, draft.value.tipMinor)
        if (parsedTax.wasNegative || parsedSvc.wasNegative || parsedTip.wasNegative) {
            statusMessage.value = "Tax, service, and tip cannot be negative."
        }
        val tipChanged = tipInput != draft.value.tipText
        updateDraft { current ->
            current.copy(
                title = title,
                category = if (title.length >= 3) classified.category else current.category,
                taxDeductible = if (title.length >= 3) classified.isTaxDeductible else current.taxDeductible,
                taxText = if (parsedTax.wasNegative) current.taxText else taxInput,
                serviceText = if (parsedSvc.wasNegative) current.serviceText else serviceInput,
                tipText = if (parsedTip.wasNegative) current.tipText else tipInput,
                taxMinor = parsedTax.value,
                serviceMinor = parsedSvc.value,
                tipMinor = parsedTip.value,
                tipPercent = if (tipChanged) null else current.tipPercent,
            )
        }
    }

    fun applyTipPercent(percent: Int) {
        val safePercent = percent.coerceAtLeast(0)
        val itemsSum = draft.value.items.sumOf { it.lineTotalMinor }
        val tipMinor = ((itemsSum * safePercent) + 50L) / 100L
        val formattedTip = MoneyFormatter.formatEditableAmount(tipMinor, draft.value.currency)
        updateDraft { it.copy(tipMinor = tipMinor, tipText = formattedTip, tipPercent = safePercent) }
    }

    fun clearDraft() {
        updateDraft { ReceiptDraft() }
        statusMessage.value = "Cleared current receipt scan draft."
    }

    fun enableProPreview() {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            val current = draft.value
            if (current.bitmap != null && current.items.isEmpty()) {
                runReceiptOcrInternal(current.bitmap, current.demoId)
            } else {
                statusMessage.value = "Pro Preview enabled — tap OCR or Tap-to-Claim boxes!"
            }
        }
    }

    private var isSavingSplit = false

    fun saveSplitToLedger(onSaved: () -> Unit) {
        if (isSavingSplit) return
        val state = uiState.value
        val subtotal = state.lineItems.sumOf { it.lineTotalMinor }
        val validationError =
            when {
                subtotal <= 0L -> "Add or scan at least one line item before saving."
                state.splitMode == SplitMode.ITEMIZED && state.breakdown.unassignedItemsSubtotalMinor > 0L ->
                    "Assign all unclaimed items (or tap Split Unclaimed) before saving."
                else -> null
            }
        if (validationError != null) {
            statusMessage.value = validationError
            return
        }
        isSavingSplit = true
        val record = SplitDraftAssembler.buildExpenseRecord(state, subtotal)
        viewModelScope.launch {
            try {
                repository.saveExpense(record)
                statusMessage.value = "Saved split \"${record.title}\" to ledger"
                updateDraft { ReceiptDraft() }
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not save split. Please try again."
            } finally {
                isSavingSplit = false
            }
        }
    }

    fun exportPngCard(context: Context) {
        val state = uiState.value
        val subtotal = state.lineItems.sumOf { it.lineTotalMinor }
        if (subtotal <= 0L) {
            statusMessage.value = "Scan or add items first to export a PNG split card."
            return
        }
        val appContext = context.applicationContext
        val record = SplitDraftAssembler.buildExpenseRecord(state, subtotal)
        viewModelScope.launch {
            try {
                val file =
                    SplitCardRenderer.renderExpenseCardPng(
                        context = appContext,
                        expense = record,
                        membersById = state.members.associateBy { it.id },
                        groupName = state.activeGroup?.name ?: "Personal",
                    )
                ShareFileHelper.shareFile(appContext, file, "image/png", "Share Split Summary PNG")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not export PNG split card."
            }
        }
    }

    fun exportMarkdownSummary(context: Context) {
        val state = uiState.value
        val subtotal = state.lineItems.sumOf { it.lineTotalMinor }
        if (subtotal <= 0L) return
        val record = SplitDraftAssembler.buildExpenseRecord(state, subtotal)
        val md = LedgerExportEngine.exportExpenseMarkdown(record, state.members.associateBy { it.id })
        ShareFileHelper.sharePlainText(
            context.applicationContext,
            md,
            "SplitLedger — ${record.title}",
            "Share Markdown Split",
        )
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    class Factory(
        private val repository: LedgerRepository,
        private val entitlementRepository: EntitlementRepository,
        private val ocrEngine: ReceiptOcrEngine,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T = SplitScanViewModel(
            repository,
            entitlementRepository,
            ocrEngine,
            extras.createSavedStateHandle(),
        ) as T
    }
}

private data class FeeParseResult(
    val value: Long,
    val wasNegative: Boolean,
)

private fun parseNonNegativeAmount(
    input: String,
    currency: String,
    fallback: Long,
): FeeParseResult {
    if (input.isBlank()) return FeeParseResult(value = 0L, wasNegative = false)
    val parsed = MoneyFormatter.parseToMinor(input, currency)
    return when {
        parsed == null -> FeeParseResult(value = fallback.coerceAtLeast(0L), wasNegative = false)
        parsed < 0L -> FeeParseResult(value = fallback.coerceAtLeast(0L), wasNegative = true)
        else -> FeeParseResult(value = parsed, wasNegative = false)
    }
}

private object SplitDraftPersistence {
    private const val KEY_SPLIT_DRAFT = "split_draft_v1"
    private const val MAX_DRAFT_CHARS = 150_000
    private val json = Json { ignoreUnknownKeys = true }

    fun persist(
        handle: SavedStateHandle,
        draft: ReceiptDraft,
    ) {
        val payload =
            PersistedSplitDraft(
                savedPath = draft.savedPath,
                demoIdName = draft.demoId?.name,
                ocrEngine = draft.ocrEngine,
                warning = draft.warning,
                title = draft.title,
                merchantRaw = draft.merchantRaw,
                category = draft.category,
                taxDeductible = draft.taxDeductible,
                currency = draft.currency,
                items = draft.items.take(120),
                taxMinor = draft.taxMinor,
                serviceMinor = draft.serviceMinor,
                tipMinor = draft.tipMinor,
                taxText = draft.taxText,
                serviceText = draft.serviceText,
                tipText = draft.tipText,
                tipPercent = draft.tipPercent,
                activeClaimantId = draft.activeClaimantId,
                paidById = draft.paidById,
                splitMode = draft.splitMode,
                useVisualOverlay = draft.useVisualOverlay,
                nextLocalItemId = draft.nextLocalItemId,
            )
        runCatching {
            val encoded = json.encodeToString(payload)
            if (encoded.length <= MAX_DRAFT_CHARS) {
                handle[KEY_SPLIT_DRAFT] = encoded
            }
        }
    }

    fun restore(handle: SavedStateHandle): ReceiptDraft {
        val raw = handle.get<String>(KEY_SPLIT_DRAFT) ?: return ReceiptDraft()
        return runCatching {
            val p = json.decodeFromString<PersistedSplitDraft>(raw)
            val demo = p.demoIdName?.let { name -> DemoReceiptId.entries.firstOrNull { it.name == name } }
            val nextId = maxOf(p.nextLocalItemId, (p.items.maxOfOrNull { it.id } ?: 0L) + 1L)
            ReceiptDraft(
                savedPath = p.savedPath,
                demoId = demo,
                ocrEngine = p.ocrEngine,
                warning = p.warning,
                title = p.title,
                merchantRaw = p.merchantRaw,
                category = p.category,
                taxDeductible = p.taxDeductible,
                currency = p.currency,
                items = p.items,
                taxMinor = p.taxMinor.coerceAtLeast(0L),
                serviceMinor = p.serviceMinor.coerceAtLeast(0L),
                tipMinor = p.tipMinor.coerceAtLeast(0L),
                taxText = p.taxText,
                serviceText = p.serviceText,
                tipText = p.tipText,
                tipPercent = p.tipPercent,
                activeClaimantId = p.activeClaimantId,
                paidById = p.paidById,
                splitMode = p.splitMode,
                useVisualOverlay = p.useVisualOverlay,
                nextLocalItemId = nextId,
            )
        }.getOrDefault(ReceiptDraft())
    }
}

private object SplitDraftAssembler {
    fun assembleUiState(
        snap: LedgerSnapshot,
        tier: AppTier,
        currentDraft: ReceiptDraft,
        msg: String?,
    ): SplitScanUiState {
        val group = snap.groups.firstOrNull { it.id == snap.settings.activeGroupId } ?: snap.groups.firstOrNull()
        val members = if (group != null) snap.members.filter { it.groupId == group.id } else snap.members
        val effectiveClaimant =
            currentDraft.activeClaimantId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull { it.isSelf }?.id
                ?: members.firstOrNull()?.id
        val effectivePayer =
            currentDraft.paidById?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull { it.isSelf }?.id
                ?: members.firstOrNull()?.id
        val participantIds = members.map { it.id }

        val breakdown =
            if (currentDraft.splitMode == SplitMode.EQUAL) {
                computeEqualWithExtras(currentDraft, participantIds)
            } else {
                LargestRemainderAllocator.calculateItemizedSplit(
                    lineItems = currentDraft.items,
                    participantIds = participantIds,
                    taxMinor = currentDraft.taxMinor,
                    serviceChargeMinor = currentDraft.serviceMinor,
                    tipMinor = currentDraft.tipMinor,
                )
            }

        return SplitScanUiState(
            tier = tier,
            activeGroup = group,
            members = members,
            activeClaimantId = effectiveClaimant,
            paidByMemberId = effectivePayer,
            splitMode = currentDraft.splitMode,
            receiptBitmap = currentDraft.bitmap,
            savedImagePath = currentDraft.savedPath,
            selectedDemoId = currentDraft.demoId,
            isScanningOcr = currentDraft.isScanning,
            ocrEngineUsed = currentDraft.ocrEngine,
            reconciliationWarning = currentDraft.warning,
            merchantTitle = currentDraft.title,
            category = currentDraft.category,
            isTaxDeductible = currentDraft.taxDeductible,
            currencyCode = currentDraft.currency.ifBlank { group?.baseCurrency ?: snap.settings.defaultCurrency },
            lineItems = currentDraft.items,
            taxMinor = currentDraft.taxMinor,
            serviceChargeMinor = currentDraft.serviceMinor,
            tipMinor = currentDraft.tipMinor,
            taxText = currentDraft.taxText,
            serviceText = currentDraft.serviceText,
            tipText = currentDraft.tipText,
            tipPercentPreset = currentDraft.tipPercent,
            breakdown = breakdown,
            defaultTipPercent = snap.settings.defaultTipPercent,
            useVisualOverlay = currentDraft.useVisualOverlay,
            statusMessage = msg,
        )
    }

    fun buildExpenseRecord(
        state: SplitScanUiState,
        subtotal: Long,
    ): ExpenseRecord {
        val shares =
            state.members.map { member ->
                ExpenseShare(memberId = member.id, amountMinor = state.breakdown.perMemberTotal[member.id] ?: 0L)
            }
        val title = state.merchantTitle.trim().ifBlank { "Split Receipt" }
        return ExpenseRecord(
            groupId = state.activeGroup?.id,
            title = title,
            merchantRaw = title,
            merchantNormalized = MerchantCategoryCatalog.normalizeMerchant(title),
            category = state.category,
            currencyCode = state.currencyCode,
            subtotalMinor = subtotal,
            taxMinor = state.taxMinor,
            serviceChargeMinor = state.serviceChargeMinor,
            tipMinor = state.tipMinor,
            totalMinor = state.breakdown.grandTotalMinor,
            paidByMemberId = state.paidByMemberId,
            splitMode = state.splitMode,
            shares = shares,
            lineItems = state.lineItems,
            receiptImagePath = state.savedImagePath,
            ocrEngineName = state.ocrEngineUsed,
            isTaxDeductible = state.isTaxDeductible,
            occurredAtMs = System.currentTimeMillis(),
        )
    }

    private fun computeEqualWithExtras(
        currentDraft: ReceiptDraft,
        participantIds: List<Long>,
    ): ItemizedSplitBreakdown {
        val subtotal = currentDraft.items.sumOf { it.lineTotalMinor }
        val subShares = LargestRemainderAllocator.allocateEqual(subtotal, participantIds)
        val taxShares = LargestRemainderAllocator.allocateEqual(currentDraft.taxMinor, participantIds)
        val svcShares = LargestRemainderAllocator.allocateEqual(currentDraft.serviceMinor, participantIds)
        val tipShares = LargestRemainderAllocator.allocateEqual(currentDraft.tipMinor, participantIds)
        val totals =
            participantIds.associateWith { id ->
                (subShares[id] ?: 0L) + (taxShares[id] ?: 0L) + (svcShares[id] ?: 0L) + (tipShares[id] ?: 0L)
            }
        val grand = subtotal + currentDraft.taxMinor + currentDraft.serviceMinor + currentDraft.tipMinor
        return ItemizedSplitBreakdown(
            perMemberSubtotal = subShares,
            perMemberTax = taxShares,
            perMemberService = svcShares,
            perMemberTip = tipShares,
            perMemberTotal = totals,
            assignedSubtotalMinor = subtotal,
            unassignedItemsSubtotalMinor = 0L,
            unassignedItemIds = emptySet(),
            grandTotalMinor = grand,
            reconciledTotalMinor = totals.values.sum(),
        )
    }
}
