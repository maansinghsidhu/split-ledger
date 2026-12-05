package io.appfactory.splitledger.ui.screens.budgets

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.splitledger.R
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.BudgetProgress
import io.appfactory.splitledger.domain.model.CurrencySpec
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.domain.ocr.ReceiptLineParser
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.EntitlementRepository
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.platform.ReceiptOcrEngine
import io.appfactory.splitledger.platform.SampleReceiptRenderer
import io.appfactory.splitledger.platform.ShareFileHelper
import io.appfactory.splitledger.platform.TaxBundlePdfPrinter
import io.appfactory.splitledger.ui.LocalizedText
import io.appfactory.splitledger.ui.TextArg
import io.appfactory.splitledger.ui.localizedText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BudgetsVaultUiState(
    val tier: AppTier = AppTier.FREE,
    val baseCurrency: String = "USD",
    val budgetBars: List<BudgetProgress> = emptyList(),
    val taxDeductibleExpenses: List<ExpenseRecord> = emptyList(),
    val taxTotalMinor: Long = 0L,
    val groups: List<LedgerGroup> = emptyList(),
    val members: List<LedgerMember> = emptyList(),
    val currencies: List<CurrencySpec> = CurrencyCatalog.currencies,
    val customRates: Map<String, Double> = emptyMap(),
    val converterAmountInput: String = "100.00",
    val converterFrom: String = "EUR",
    val converterTo: String = "USD",
    val converterOutputFormatted: String = "$108.70",
    val isBatchScanning: Boolean = false,
    val statusMessage: String? = null,
    val statusText: LocalizedText? = null,
)

private data class BudgetsStatusPayload(
    val fallback: String,
    val text: LocalizedText,
)

private fun MutableStateFlow<BudgetsStatusPayload?>.emitStatus(
    fallback: String,
    resId: Int,
    arg1: TextArg? = null,
    arg2: TextArg? = null,
) {
    value = BudgetsStatusPayload(fallback, localizedText(resId, arg1, arg2))
}

private data class ConverterInputs(
    val amountInput: String = "100.00",
    val fromCode: String = "EUR",
    val toCode: String = "USD",
)

class BudgetsVaultViewModel(
    private val repository: LedgerRepository,
    private val entitlementRepository: EntitlementRepository,
    private val ocrEngine: ReceiptOcrEngine,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val converterInputs: StateFlow<ConverterInputs> =
        combine(
            savedStateHandle.getStateFlow(KEY_CONV_AMOUNT, "100.00"),
            savedStateHandle.getStateFlow(KEY_CONV_FROM, "EUR"),
            savedStateHandle.getStateFlow(KEY_CONV_TO, "USD"),
        ) { amount, from, to ->
            ConverterInputs(amount, from, to)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ConverterInputs(),
        )
    private val isBatchScanning = MutableStateFlow(false)
    private val statusPayload = MutableStateFlow<BudgetsStatusPayload?>(null)

    val uiState: StateFlow<BudgetsVaultUiState> =
        combine(
            repository.snapshotFlow,
            entitlementRepository.tier,
            converterInputs,
            isBatchScanning,
            statusPayload,
        ) { snap, tier, conv, batchBusy, payload ->
            val baseCurrency = snap.settings.defaultCurrency
            val monthStart = LedgerRepository.monthStartMillis()
            val monthExpenses = snap.expenses.filter { it.occurredAtMs >= monthStart }

            val spentByCategory = mutableMapOf<ExpenseCategory, Long>()
            for (exp in monthExpenses) {
                val inBase =
                    CurrencyCatalog.convertMinor(
                        amountMinor = exp.totalMinor,
                        fromCode = exp.currencyCode,
                        toCode = baseCurrency,
                        customRates = snap.customRates,
                    )
                spentByCategory[exp.category] = (spentByCategory[exp.category] ?: 0L) + inBase
            }

            val budgetsMap = snap.budgets.associateBy { it.category }
            val progressList =
                ExpenseCategory.entries.mapNotNull { cat ->
                    val budget = budgetsMap[cat]
                    val spent = spentByCategory[cat] ?: 0L
                    if (budget == null && spent == 0L) {
                        null
                    } else {
                        val limitInBase =
                            if (budget != null) {
                                CurrencyCatalog.convertMinor(
                                    amountMinor = budget.monthlyLimitMinor,
                                    fromCode = budget.currencyCode,
                                    toCode = baseCurrency,
                                    customRates = snap.customRates,
                                )
                            } else {
                                0L
                            }
                        val ratio =
                            if (limitInBase > 0L) {
                                spent.toFloat() / limitInBase.toFloat()
                            } else if (spent > 0L) {
                                1f
                            } else {
                                0f
                            }
                        BudgetProgress(
                            category = cat,
                            spentMinor = spent,
                            limitMinor = limitInBase,
                            currencyCode = baseCurrency,
                            utilizationRatio = ratio,
                        )
                    }
                }

            val taxList = snap.expenses.filter { it.isTaxDeductible }
            val taxSum =
                taxList.sumOf { exp ->
                    CurrencyCatalog.convertMinor(exp.totalMinor, exp.currencyCode, baseCurrency, snap.customRates)
                }

            val inputMinor = (MoneyFormatter.parseToMinor(conv.amountInput, conv.fromCode) ?: 0L).coerceAtLeast(0L)
            val totalMinor =
                CurrencyCatalog.convertMinor(inputMinor, conv.fromCode, conv.toCode, snap.customRates)
            val convertedDisplay =
                MoneyFormatter.formatMinor(totalMinor, conv.toCode, includeCodeWhenAmbiguous = true)

            BudgetsVaultUiState(
                tier = tier,
                baseCurrency = baseCurrency,
                budgetBars = progressList,
                taxDeductibleExpenses = taxList,
                taxTotalMinor = taxSum,
                groups = snap.groups,
                members = snap.members,
                currencies = CurrencyCatalog.currencies,
                customRates = snap.customRates,
                converterAmountInput = conv.amountInput,
                converterFrom = conv.fromCode,
                converterTo = conv.toCode,
                converterOutputFormatted = convertedDisplay,
                isBatchScanning = batchBusy,
                statusMessage = payload?.fallback,
                statusText = payload?.text,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BudgetsVaultUiState(),
        )

    fun updateBudgetLimit(
        category: ExpenseCategory,
        limitInput: String,
    ) {
        val currency = uiState.value.baseCurrency
        val minor = MoneyFormatter.parseToMinor(limitInput, currency)
        if (minor == null || minor < 0L) {
            statusPayload.emitStatus("Budget limit cannot be negative.", R.string.msg_budget_negative)
            return
        }
        viewModelScope.launch {
            try {
                repository.upsertBudget(category, minor, currency)
                statusPayload.emitStatus(
                    "Updated ${category.displayName} budget",
                    R.string.msg_budget_updated,
                    TextArg.Res(category.displayNameRes),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Could not update budget limit.", R.string.msg_budget_update_error)
            }
        }
    }

    fun updateConverter(
        amountInput: String = converterInputs.value.amountInput,
        fromCode: String = converterInputs.value.fromCode,
        toCode: String = converterInputs.value.toCode,
    ) {
        val sanitizedAmount = amountInput.replace("-", "")
        savedStateHandle[KEY_CONV_AMOUNT] = sanitizedAmount
        savedStateHandle[KEY_CONV_FROM] = fromCode
        savedStateHandle[KEY_CONV_TO] = toCode
    }

    fun setCustomRate(
        currencyCode: String,
        rateInput: String,
    ) {
        val rate = rateInput.toDoubleOrNull()
        if (rate == null || !rate.isFinite() || rate <= 0.0) {
            statusPayload.emitStatus("Enter a positive exchange rate.", R.string.msg_rate_positive)
            return
        }
        viewModelScope.launch {
            try {
                repository.updateCurrencyRate(currencyCode, rate)
                statusPayload.emitStatus(
                    "Saved offline $currencyCode rate ($rate / USD)",
                    R.string.msg_rate_saved,
                    TextArg.Raw(currencyCode),
                    TextArg.Raw(rate.toString()),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Could not save custom rate.", R.string.msg_rate_save_error)
            }
        }
    }

    fun resetCustomRate(currencyCode: String) {
        viewModelScope.launch {
            try {
                repository.updateCurrencyRate(currencyCode, null)
                statusPayload.emitStatus(
                    "Reset $currencyCode to offline reference rate",
                    R.string.msg_rate_reset,
                    TextArg.Raw(currencyCode),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Could not reset custom rate.", R.string.msg_rate_reset_error)
            }
        }
    }

    fun runBatchDemoScan(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            isBatchScanning.value = true
            try {
                val targets = listOf(DemoReceiptId.ZURICH_CAFE, DemoReceiptId.OFFICE_HARDWARE)
                var imported = 0
                for (demo in targets) {
                    val bitmap = withContext(Dispatchers.Default) { SampleReceiptRenderer.renderBitmap(demo) }
                    try {
                        val path = ReceiptBitmapUtils.saveReceiptBitmap(appContext, bitmap)
                        val ocr = ocrEngine.recognizeBitmap(bitmap, demo)
                        val parsed = ReceiptLineParser.parse(ocr)
                        repository.saveExpense(
                            ExpenseRecord(
                                groupId = null,
                                title = parsed.merchantNormalized,
                                merchantRaw = parsed.merchantRaw,
                                merchantNormalized = parsed.merchantNormalized,
                                category = parsed.suggestedCategory,
                                currencyCode = parsed.currencyCode,
                                subtotalMinor = parsed.subtotalMinor,
                                taxMinor = parsed.taxMinor,
                                serviceChargeMinor = parsed.serviceChargeMinor,
                                tipMinor = parsed.tipMinor,
                                totalMinor = parsed.totalMinor,
                                receiptImagePath = path,
                                ocrEngineName = ocr.engineName,
                                isTaxDeductible = true,
                                occurredAtMs = System.currentTimeMillis(),
                            ),
                        )
                        imported++
                    } finally {
                        bitmap.recycle()
                    }
                }
                statusPayload.emitStatus(
                    "Batch scanned $imported travel & tax receipts into Vault",
                    R.string.msg_batch_demo_done,
                    TextArg.Raw(imported),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Batch demo scan failed. Please try again.", R.string.msg_batch_demo_error)
            } finally {
                isBatchScanning.value = false
            }
        }
    }

    fun runBatchUriImport(
        context: Context,
        uris: List<Uri>,
    ) {
        if (uris.isEmpty()) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            isBatchScanning.value = true
            try {
                var count = 0
                var skipped = 0
                for (uri in uris.take(10)) {
                    if (BatchReceiptImporter.tryImport(appContext, uri, ocrEngine, repository)) {
                        count++
                    } else {
                        skipped++
                    }
                }
                when {
                    count > 0 && skipped > 0 ->
                        statusPayload.emitStatus(
                            "Batch imported $count receipt(s) ($skipped unreadable skipped)",
                            R.string.msg_batch_import_partial,
                            TextArg.Raw(count),
                            TextArg.Raw(skipped),
                        )
                    count > 0 ->
                        statusPayload.emitStatus(
                            "Batch imported $count receipt(s)",
                            R.string.msg_batch_import_done,
                            TextArg.Raw(count),
                        )
                    else ->
                        statusPayload.emitStatus(
                            "No readable receipt totals found in selected files.",
                            R.string.msg_batch_import_empty,
                        )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Batch receipt import failed.", R.string.msg_batch_import_error)
            } finally {
                isBatchScanning.value = false
            }
        }
    }

    fun exportTaxBundlePdf(context: Context) {
        val state = uiState.value
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val file =
                    TaxBundlePdfPrinter.writeTaxBundlePdf(
                        context = appContext,
                        expenses = state.taxDeductibleExpenses,
                        groupsById = state.groups.associateBy { it.id },
                        baseCurrency = state.baseCurrency,
                        customRates = state.customRates,
                    )
                ShareFileHelper.shareFile(appContext, file, "application/pdf", "Share Tax Bundle PDF")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Could not export Tax PDF.", R.string.msg_tax_pdf_error)
            }
        }
    }

    fun exportTaxBundleCsv(context: Context) {
        val state = uiState.value
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val csv =
                    withContext(Dispatchers.Default) {
                        LedgerExportEngine.exportExpensesCsv(
                            expenses = state.taxDeductibleExpenses,
                            groupsById = state.groups.associateBy { it.id },
                            membersById = state.members.associateBy { it.id },
                            taxOnly = true,
                        )
                    }
                val file = ShareFileHelper.writeExportTextFile(appContext, "splitledger-tax-bundle.csv", csv)
                ShareFileHelper.shareFile(appContext, file, "text/csv", "Share Tax CSV")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusPayload.emitStatus("Could not export Tax CSV.", R.string.msg_tax_csv_error)
            }
        }
    }

    fun enableProPreview() {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            statusPayload.emitStatus(
                "Pro Preview active — Batch Tax Scanner & PDF Bundle unlocked",
                R.string.msg_budgets_pro_enabled,
            )
        }
    }

    fun clearStatusMessage() {
        statusPayload.value = null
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
        ): T = BudgetsVaultViewModel(
            repository,
            entitlementRepository,
            ocrEngine,
            extras.createSavedStateHandle(),
        ) as T
    }

    companion object {
        private const val KEY_CONV_AMOUNT = "budgets_conv_amount"
        private const val KEY_CONV_FROM = "budgets_conv_from"
        private const val KEY_CONV_TO = "budgets_conv_to"
    }
}

private object BatchReceiptImporter {
    suspend fun tryImport(
        appContext: Context,
        uri: Uri,
        ocrEngine: ReceiptOcrEngine,
        repository: LedgerRepository,
    ): Boolean {
        val bitmap = ReceiptBitmapUtils.decodeReceiptOrPdfBitmap(appContext, uri) ?: return false
        return try {
            val ocr = ocrEngine.recognizeBitmap(bitmap, null)
            val parsed = ReceiptLineParser.parse(ocr)
            if (parsed.totalMinor <= 0L) {
                false
            } else {
                val path = ReceiptBitmapUtils.saveReceiptBitmap(appContext, bitmap)
                repository.saveExpense(
                    ExpenseRecord(
                        groupId = null,
                        title = parsed.merchantNormalized,
                        merchantRaw = parsed.merchantRaw,
                        merchantNormalized = parsed.merchantNormalized,
                        category = parsed.suggestedCategory,
                        currencyCode = parsed.currencyCode,
                        subtotalMinor = parsed.subtotalMinor,
                        taxMinor = parsed.taxMinor,
                        serviceChargeMinor = parsed.serviceChargeMinor,
                        tipMinor = parsed.tipMinor,
                        totalMinor = parsed.totalMinor,
                        receiptImagePath = path,
                        ocrEngineName = ocr.engineName,
                        isTaxDeductible = true,
                        occurredAtMs = System.currentTimeMillis(),
                    ),
                )
                true
            }
        } finally {
            bitmap.recycle()
        }
    }
}
