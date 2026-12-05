package io.appfactory.splitledger.ui.screens.budgets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.splitledger.R
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.BudgetProgress
import io.appfactory.splitledger.domain.model.CurrencySpec
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.components.SwissLedgerSectionHeader
import io.appfactory.splitledger.ui.components.TabularAmountText
import io.appfactory.splitledger.ui.components.TierBadgePill
import io.appfactory.splitledger.ui.resolveLocalizedText
import io.appfactory.splitledger.ui.screens.settings.CurrencyPickerDialog
import java.util.Locale

@Composable
fun BudgetsVaultScreen(
    viewModel: BudgetsVaultViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenProPreviewSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContext = context.applicationContext
    var editingBudgetCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    var editingRateCode by rememberSaveable { mutableStateOf<String?>(null) }
    var showFromCurrencyPicker by rememberSaveable { mutableStateOf(false) }
    var showToCurrencyPicker by rememberSaveable { mutableStateOf(false) }
    val editingBudget =
        editingBudgetCategoryName?.let { catName -> state.budgetBars.firstOrNull { it.category.name == catName } }
    val editingRateCurrency =
        editingRateCode?.let { code -> state.currencies.firstOrNull { it.code == code } }

    val batchPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) viewModel.runBatchUriImport(appContext, uris)
        }

    LaunchedEffect(state.statusMessage, state.statusText) {
        val msg = context.resolveLocalizedText(state.statusText, state.statusMessage) ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    if (showFromCurrencyPicker) {
        CurrencyPickerDialog(
            selectedCode = state.converterFrom,
            title = stringResource(R.string.budgets_convert_from_title),
            onSelect = { code ->
                viewModel.updateConverter(state.converterAmountInput, code, state.converterTo)
            },
            onDismiss = { showFromCurrencyPicker = false },
        )
    }
    if (showToCurrencyPicker) {
        CurrencyPickerDialog(
            selectedCode = state.converterTo,
            title = stringResource(R.string.budgets_convert_to_title),
            onSelect = { code ->
                viewModel.updateConverter(state.converterAmountInput, state.converterFrom, code)
            },
            onDismiss = { showToCurrencyPicker = false },
        )
    }

    BudgetsDialogs(
        editingBudget = editingBudget,
        editingRateCurrency = editingRateCurrency,
        customRates = state.customRates,
        onDismissBudget = { editingBudgetCategoryName = null },
        onSaveBudget = { item, limit ->
            viewModel.updateBudgetLimit(item.category, limit)
            editingBudgetCategoryName = null
        },
        onDismissRate = { editingRateCode = null },
        onSaveRate = { code, rate ->
            viewModel.setCustomRate(code, rate)
            editingRateCode = null
        },
        onResetRate = { code ->
            viewModel.resetCustomRate(code)
            editingRateCode = null
        },
    )

    BudgetsVaultList(
        state = state,
        onEditBudget = { editingBudgetCategoryName = it.category.name },
        onEditRate = { editingRateCode = it.code },
        onPickBatchFiles = { batchPicker.launch(arrayOf("image/*", "application/pdf")) },
        onRunBatchDemo = { viewModel.runBatchDemoScan(appContext) },
        onExportPdf = { viewModel.exportTaxBundlePdf(appContext) },
        onExportCsv = { viewModel.exportTaxBundleCsv(appContext) },
        onOpenProSheet = onOpenProPreviewSheet,
        onOpenFromPicker = { showFromCurrencyPicker = true },
        onOpenToPicker = { showToCurrencyPicker = true },
        onUpdateConverter = viewModel::updateConverter,
        modifier = modifier,
    )
}

@Composable
private fun BudgetsVaultList(
    state: BudgetsVaultUiState,
    onEditBudget: (BudgetProgress) -> Unit,
    onEditRate: (CurrencySpec) -> Unit,
    onPickBatchFiles: () -> Unit,
    onRunBatchDemo: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenProSheet: () -> Unit,
    onOpenFromPicker: () -> Unit,
    onOpenToPicker: () -> Unit,
    onUpdateConverter: (String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SwissLedgerSectionHeader(
                eyebrow = stringResource(R.string.budgets_eyebrow),
                title = stringResource(R.string.budgets_title),
                trailing = { TierBadgePill(tier = state.tier) },
            )
        }
        item {
            Text(
                text = stringResource(R.string.budgets_category_header),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(state.budgetBars, key = { it.category.name }) { bar ->
            BudgetBarCard(bar = bar, onClick = { onEditBudget(bar) })
        }
        item {
            TaxTravelBatchCard(
                state = state,
                onPickBatchFiles = onPickBatchFiles,
                onRunBatchDemo = onRunBatchDemo,
                onExportPdf = onExportPdf,
                onExportCsv = onExportCsv,
                onOpenProSheet = onOpenProSheet,
            )
        }
        item {
            OfflineCurrencyConverterCard(
                state = state,
                onOpenFromPicker = onOpenFromPicker,
                onOpenToPicker = onOpenToPicker,
                onUpdateConverter = onUpdateConverter,
            )
        }
        item {
            Text(
                text = stringResource(R.string.budgets_rates_header),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(state.currencies, key = { it.code }) { spec ->
            CurrencyRateListRow(
                spec = spec,
                effectiveRate = CurrencyCatalog.effectiveRatePerUsd(spec.code, state.customRates),
                isOverridden = spec.code in state.customRates,
                onClick = { onEditRate(spec) },
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun BudgetsDialogs(
    editingBudget: BudgetProgress?,
    editingRateCurrency: CurrencySpec?,
    customRates: Map<String, Double>,
    onDismissBudget: () -> Unit,
    onSaveBudget: (BudgetProgress, String) -> Unit,
    onDismissRate: () -> Unit,
    onSaveRate: (String, String) -> Unit,
    onResetRate: (String) -> Unit,
) {
    editingBudget?.let { item ->
        EditBudgetLimitDialog(
            item = item,
            onDismiss = onDismissBudget,
            onSave = { limit -> onSaveBudget(item, limit) },
        )
    }
    editingRateCurrency?.let { spec ->
        EditCurrencyRateDialog(
            spec = spec,
            currentRate = CurrencyCatalog.effectiveRatePerUsd(spec.code, customRates),
            hasCustomOverride = spec.code in customRates,
            onDismiss = onDismissRate,
            onSave = { newRate -> onSaveRate(spec.code, newRate) },
            onReset = { onResetRate(spec.code) },
        )
    }
}

@Composable
private fun CurrencyRateListRow(
    spec: CurrencySpec,
    effectiveRate: Double,
    isOverridden: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val currencyLabel = CurrencyCatalog.localizedName(spec.code, spec.name)
                Text("${spec.code} • $currencyLabel", style = MaterialTheme.typography.titleSmall)
                Text(
                    text =
                    if (isOverridden) {
                        stringResource(R.string.budgets_custom_rate_region, spec.region)
                    } else {
                        spec.region
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color =
                    if (isOverridden) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            TabularAmountText(
                text = stringResource(R.string.budgets_rate_per_usd, String.format(Locale.US, "%.4f", effectiveRate)),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun BudgetBarCard(
    bar: BudgetProgress,
    onClick: () -> Unit,
) {
    val barColor =
        when {
            bar.utilizationRatio >= 1f -> MaterialTheme.colorScheme.error
            bar.utilizationRatio >= 0.8f -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.secondary
        }
    val statusGlyph =
        stringResource(
            when {
                bar.utilizationRatio >= 1f -> R.string.budgets_status_over
                bar.utilizationRatio >= 0.8f -> R.string.budgets_status_warn
                else -> R.string.budgets_status_ok
            },
        )
    val progressClamped = bar.utilizationRatio.coerceIn(0f, 1f)
    val percentInt = (bar.utilizationRatio * 100f).toInt().coerceAtLeast(0)
    val stateDesc = stringResource(R.string.budgets_bar_state_desc, statusGlyph, percentInt)
    val categoryName = stringResource(bar.category.displayNameRes)

    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(progressClamped, 0f..1f)
                stateDescription = stateDesc
            }
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.budgets_bar_title_format, categoryName, statusGlyph),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                TabularAmountText(
                    text =
                    "${MoneyFormatter.formatMinor(bar.spentMinor, bar.currencyCode)} / " +
                        MoneyFormatter.formatMinor(bar.limitMinor, bar.currencyCode),
                    style = MaterialTheme.typography.labelLarge,
                    color = barColor,
                )
            }
            LinearProgressIndicator(
                progress = { progressClamped },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
    }
}

@Composable
private fun TaxTravelBatchCard(
    state: BudgetsVaultUiState,
    onPickBatchFiles: () -> Unit,
    onRunBatchDemo: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onOpenProSheet: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.budgets_tax_folder_header),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Text(
                        text = stringResource(R.string.budgets_tax_receipts_count, state.taxDeductibleExpenses.size),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TabularAmountText(
                    text = MoneyFormatter.formatMinor(state.taxTotalMinor, state.baseCurrency),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            if (state.taxDeductibleExpenses.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.taxDeductibleExpenses.take(3).forEach { exp ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "• ${exp.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            TabularAmountText(
                                text = MoneyFormatter.formatMinor(exp.totalMinor, exp.currencyCode),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
            if (state.isBatchScanning) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (state.tier == AppTier.PRO) {
                TaxTravelProActions(onPickBatchFiles, onRunBatchDemo, onExportPdf, onExportCsv)
            } else {
                Button(onClick = onOpenProSheet, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.budgets_unlock_batch_pdf))
                }
            }
        }
    }
}

@Composable
private fun TaxTravelProActions(
    onPickBatchFiles: () -> Unit,
    onRunBatchDemo: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPickBatchFiles, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.FolderCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.budgets_batch_import))
        }
        OutlinedButton(onClick = onRunBatchDemo, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.budgets_batch_demo))
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onExportPdf, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.budgets_tax_pdf))
        }
        OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.budgets_tax_csv))
        }
    }
}

@Composable
private fun OfflineCurrencyConverterCard(
    state: BudgetsVaultUiState,
    onOpenFromPicker: () -> Unit,
    onOpenToPicker: () -> Unit,
    onUpdateConverter: (String, String, String) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.budgets_converter_header), style = MaterialTheme.typography.labelSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onOpenFromPicker, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.budgets_from_code, state.converterFrom))
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateConverter(state.converterAmountInput, state.converterTo, state.converterFrom)
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Outlined.SwapHoriz,
                        contentDescription = stringResource(R.string.budgets_swap_currencies_cd),
                    )
                }
                OutlinedButton(onClick = onOpenToPicker, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.budgets_to_code, state.converterTo))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = state.converterAmountInput,
                    onValueChange = { onUpdateConverter(it, state.converterFrom, state.converterTo) },
                    label = { Text(stringResource(R.string.budgets_amount_label, state.converterFrom)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TabularAmountText(
                    text = state.converterOutputFormatted,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

@Composable
private fun EditBudgetLimitDialog(
    item: BudgetProgress,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val context = LocalContext.current
    var limitInput by rememberSaveable(item.category.name) {
        mutableStateOf(MoneyFormatter.formatEditableAmount(item.limitMinor, item.currencyCode))
    }
    var errorMsg by rememberSaveable(item.category.name) { mutableStateOf<String?>(null) }
    val categoryName = stringResource(item.category.displayNameRes)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budgets_edit_title, categoryName)) },
        text = {
            OutlinedTextField(
                value = limitInput,
                onValueChange = {
                    limitInput = it.replace("-", "")
                    errorMsg = null
                },
                label = { Text(stringResource(R.string.budgets_monthly_limit_label, item.currencyCode)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = errorMsg != null,
                supportingText = errorMsg?.let { msg -> { Text(msg) } },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val minor = MoneyFormatter.parseToMinor(limitInput, item.currencyCode)
                    if (minor == null || minor < 0L) {
                        errorMsg = context.getString(R.string.budgets_err_non_negative)
                    } else {
                        onSave(limitInput)
                    }
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun EditCurrencyRateDialog(
    spec: CurrencySpec,
    currentRate: Double,
    hasCustomOverride: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    var rateText by rememberSaveable(spec.code) { mutableStateOf(currentRate.toString()) }
    var errorMsg by rememberSaveable(spec.code) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budgets_edit_rate_title, spec.code)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.budgets_edit_rate_desc, spec.code))
                OutlinedTextField(
                    value = rateText,
                    onValueChange = {
                        rateText = it.replace("-", "")
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.budgets_rate_per_1_usd, spec.code)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rate = rateText.toDoubleOrNull()
                    if (rate == null || !rate.isFinite() || rate <= 0.0) {
                        errorMsg = context.getString(R.string.budgets_err_positive_rate)
                    } else {
                        onSave(rateText)
                    }
                },
            ) {
                Text(stringResource(R.string.budgets_save_rate))
            }
        },
        dismissButton = {
            Row {
                if (hasCustomOverride) TextButton(onClick = onReset) { Text(stringResource(R.string.action_reset)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}
