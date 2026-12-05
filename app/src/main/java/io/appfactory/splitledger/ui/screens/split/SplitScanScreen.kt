package io.appfactory.splitledger.ui.screens.split

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.splitledger.R
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.SplitMode
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.components.ClaimableReceiptItemRow
import io.appfactory.splitledger.ui.components.ReceiptCameraCaptureCard
import io.appfactory.splitledger.ui.components.SerratedReceiptCard
import io.appfactory.splitledger.ui.components.SwissLedgerSectionHeader
import io.appfactory.splitledger.ui.components.SwissRuleDivider
import io.appfactory.splitledger.ui.components.TabularAmountText
import io.appfactory.splitledger.ui.components.TapToClaimVisualReceiptOverlay
import io.appfactory.splitledger.ui.components.TierBadgePill
import io.appfactory.splitledger.ui.resolveLocalizedText
import io.appfactory.splitledger.ui.theme.SplitAmberDark
import io.appfactory.splitledger.ui.theme.SplitAmberTextLight

@Composable
fun SplitScanScreen(
    viewModel: SplitScanViewModel,
    isExpandedWidth: Boolean,
    pendingSharedUri: Uri?,
    onConsumedSharedUri: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onSavedToLedger: () -> Unit,
    onOpenProPreviewSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContext = context.applicationContext
    val galleryPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onSharedOrPickedUri(appContext, uri)
        }

    LaunchedEffect(state.savedImagePath, state.receiptBitmap) {
        if (state.savedImagePath != null && state.receiptBitmap == null) {
            viewModel.restoreBitmapIfNeeded()
        }
    }
    LaunchedEffect(pendingSharedUri) {
        if (pendingSharedUri != null) {
            viewModel.onSharedOrPickedUri(appContext, pendingSharedUri)
            onConsumedSharedUri()
        }
    }
    LaunchedEffect(state.statusMessage, state.statusText) {
        val msg = context.resolveLocalizedText(state.statusText, state.statusMessage) ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val openPicker = { galleryPicker.launch(arrayOf("image/*", "application/pdf")) }
    val loadDemo: (DemoReceiptId) -> Unit = { demo ->
        viewModel.loadDemoReceipt(appContext, demo, state.tier == AppTier.PRO)
    }

    if (isExpandedWidth) {
        SplitDualPaneBody(
            state = state,
            viewModel = viewModel,
            onPickFile = openPicker,
            onLoadDemo = loadDemo,
            onSavedToLedger = onSavedToLedger,
            onOpenProPreviewSheet = onOpenProPreviewSheet,
            modifier = modifier,
        )
    } else {
        SplitSinglePaneBody(
            state = state,
            viewModel = viewModel,
            onPickFile = openPicker,
            onLoadDemo = loadDemo,
            onSavedToLedger = onSavedToLedger,
            onOpenProPreviewSheet = onOpenProPreviewSheet,
            modifier = modifier,
        )
    }
}

@Composable
private fun SplitDualPaneBody(
    state: SplitScanUiState,
    viewModel: SplitScanViewModel,
    onPickFile: () -> Unit,
    onLoadDemo: (DemoReceiptId) -> Unit,
    onSavedToLedger: () -> Unit,
    onOpenProPreviewSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    Row(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LazyColumn(modifier = Modifier.weight(0.48f).fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                ScannerCaptureSection(
                    state = state,
                    onCapturedBitmap = { viewModel.onCapturedBitmap(appContext, it) },
                    onPickFile = onPickFile,
                    onLoadDemo = onLoadDemo,
                    onRunOcr = viewModel::runOcrOnCurrentReceipt,
                    onOpenProSheet = onOpenProPreviewSheet,
                )
            }
        }
        LazyColumn(modifier = Modifier.weight(0.52f).fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                SplitBreakdownAndActionsSection(state = state, viewModel = viewModel, onSavedToLedger = onSavedToLedger)
            }
        }
    }
}

@Composable
private fun SplitSinglePaneBody(
    state: SplitScanUiState,
    viewModel: SplitScanViewModel,
    onPickFile: () -> Unit,
    onLoadDemo: (DemoReceiptId) -> Unit,
    onSavedToLedger: () -> Unit,
    onOpenProPreviewSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScannerCaptureSection(
                state = state,
                onCapturedBitmap = { viewModel.onCapturedBitmap(appContext, it) },
                onPickFile = onPickFile,
                onLoadDemo = onLoadDemo,
                onRunOcr = viewModel::runOcrOnCurrentReceipt,
                onOpenProSheet = onOpenProPreviewSheet,
            )
        }
        item {
            SplitBreakdownAndActionsSection(state = state, viewModel = viewModel, onSavedToLedger = onSavedToLedger)
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ScannerCaptureSection(
    state: SplitScanUiState,
    onCapturedBitmap: (android.graphics.Bitmap) -> Unit,
    onPickFile: () -> Unit,
    onLoadDemo: (DemoReceiptId) -> Unit,
    onRunOcr: () -> Unit,
    onOpenProSheet: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SwissLedgerSectionHeader(
            eyebrow = stringResource(R.string.split_eyebrow),
            title = stringResource(R.string.split_title),
            trailing = { TierBadgePill(tier = state.tier) },
        )
        ReceiptCameraCaptureCard(
            onCapturedBitmap = onCapturedBitmap,
            onPickFromGallery = onPickFile,
            onOpenSampleBench = { onLoadDemo(DemoReceiptId.BISTRO_RAMEN) },
        )
        Text(
            text = stringResource(R.string.split_demo_bench_header),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DemoReceiptId.entries.forEach { demo ->
                FilterChip(
                    selected = state.selectedDemoId == demo,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLoadDemo(demo)
                    },
                    label = { Text(stringResource(demo.titleRes)) },
                )
            }
        }
        if (state.isScanningOcr) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (state.tier == AppTier.PRO && state.receiptBitmap != null) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRunOcr()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.split_run_ocr_btn))
            }
        } else if (state.tier == AppTier.FREE) {
            ProVisionUpsellCard(onOpenProSheet = onOpenProSheet)
        }
    }
}

@Composable
private fun ProVisionUpsellCard(
    onOpenProSheet: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
        shape = MaterialTheme.shapes.small,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.split_upsell_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.split_upsell_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenProSheet,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.split_upsell_cta))
            }
        }
    }
}

@Composable
private fun SplitBreakdownAndActionsSection(
    state: SplitScanUiState,
    viewModel: SplitScanViewModel,
    onSavedToLedger: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        VisualOrListItemsSection(state = state, viewModel = viewModel)
        if (state.reconciliationWarning != null) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.reconciliationWarning,
                    modifier = Modifier.padding(10.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        ManualAddItemCard(currencyCode = state.currencyCode, onAddItem = viewModel::addManualItem)
        ReceiptExtrasEditorCard(state = state, viewModel = viewModel)
        ProportionalSplitSummaryCard(state = state, onAssignAllUnclaimed = viewModel::assignAllUnclaimedEvenly)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.saveSplitToLedger(onSavedToLedger)
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text =
                    stringResource(
                        R.string.split_save_to,
                        state.activeGroup?.name ?: stringResource(R.string.label_ledger_fallback),
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.exportPngCard(context.applicationContext)
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Image, contentDescription = stringResource(R.string.split_export_png_cd))
            }
            OutlinedButton(
                onClick = { viewModel.exportMarkdownSummary(context.applicationContext) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.split_share_md_cd))
            }
        }
        if (state.lineItems.isNotEmpty() || state.receiptBitmap != null || state.merchantTitle.isNotBlank()) {
            TextButton(
                onClick = viewModel::clearDraft,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) {
                Text(stringResource(R.string.split_clear_draft))
            }
        }
    }
}

@Composable
private fun VisualOrListItemsSection(
    state: SplitScanUiState,
    viewModel: SplitScanViewModel,
) {
    val hasVisualBoxes =
        state.tier == AppTier.PRO &&
            state.receiptBitmap != null &&
            state.lineItems.any { it.box != null }
    if (hasVisualBoxes) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.useVisualOverlay,
                onClick = { viewModel.toggleVisualMode(true) },
                label = { Text(stringResource(R.string.split_visual_overlay_chip)) },
            )
            FilterChip(
                selected = !state.useVisualOverlay,
                onClick = { viewModel.toggleVisualMode(false) },
                label = { Text(stringResource(R.string.split_line_list_chip, state.lineItems.size)) },
            )
        }
    }
    if (hasVisualBoxes && state.useVisualOverlay) {
        TapToClaimVisualReceiptOverlay(
            receiptBitmap = state.receiptBitmap,
            lineItems = state.lineItems,
            members = state.members,
            activeClaimantId = state.activeClaimantId,
            currencyCode = state.currencyCode,
            onSelectClaimant = viewModel::selectClaimant,
            onToggleItemClaim = viewModel::toggleItemClaim,
        )
    } else if (state.lineItems.isNotEmpty()) {
        DinerSelectorBar(state = state, onSelectClaimant = viewModel::selectClaimant)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.lineItems.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ClaimableReceiptItemRow(
                        item = item,
                        members = state.members,
                        activeClaimantId = state.activeClaimantId,
                        currencyCode = state.currencyCode,
                        onToggleClaim = { viewModel.toggleItemClaim(item.id) },
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { viewModel.removeItem(item.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.split_remove_item_cd, item.name),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualAddItemCard(
    currencyCode: String,
    onAddItem: (String, String) -> Unit,
) {
    var newItemName by rememberSaveable { mutableStateOf("") }
    var newItemPrice by rememberSaveable { mutableStateOf("") }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.split_add_item_header), style = MaterialTheme.typography.labelSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newItemName,
                    onValueChange = { newItemName = it },
                    label = { Text(stringResource(R.string.split_dish_item_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f),
                )
                OutlinedTextField(
                    value = newItemPrice,
                    onValueChange = { newItemPrice = it },
                    label = { Text(currencyCode) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f),
                )
                Button(
                    onClick = {
                        val validPrice = (MoneyFormatter.parseToMinor(newItemPrice, currencyCode) ?: 0L) > 0L
                        onAddItem(newItemName, newItemPrice)
                        if (newItemName.isNotBlank() && validPrice) {
                            newItemName = ""
                            newItemPrice = ""
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.split_add_item_cd))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptExtrasEditorCard(
    state: SplitScanUiState,
    viewModel: SplitScanViewModel,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = state.merchantTitle,
                onValueChange = {
                    viewModel.updateMetadataAndExtras(it, state.taxText, state.serviceText, state.tipText)
                },
                label = { Text(stringResource(R.string.split_merchant_title_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.taxText,
                    onValueChange = {
                        viewModel.updateMetadataAndExtras(state.merchantTitle, it, state.serviceText, state.tipText)
                    },
                    label = { Text(stringResource(R.string.add_expense_tax_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.serviceText,
                    onValueChange = {
                        viewModel.updateMetadataAndExtras(state.merchantTitle, state.taxText, it, state.tipText)
                    },
                    label = { Text(stringResource(R.string.add_expense_service_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = state.tipText,
                    onValueChange = {
                        viewModel.updateMetadataAndExtras(state.merchantTitle, state.taxText, state.serviceText, it)
                    },
                    label = { Text(stringResource(R.string.add_expense_tip_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            TipAndSplitModeChipsRow(state = state, viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TipAndSplitModeChipsRow(
    state: SplitScanUiState,
    viewModel: SplitScanViewModel,
) {
    val haptics = LocalHapticFeedback.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val tipOptions =
            (listOf(state.defaultTipPercent).filter { it > 0 } + listOf(15, 18, 20, 22)).distinct().sorted()
        tipOptions.forEach { pct ->
            FilterChip(
                selected = state.tipPercentPreset == pct,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.applyTipPercent(pct)
                },
                label = { Text(stringResource(R.string.split_tip_chip, pct)) },
            )
        }
        FilterChip(
            selected = state.splitMode == SplitMode.ITEMIZED,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setSplitMode(SplitMode.ITEMIZED)
            },
            label = { Text(stringResource(R.string.split_by_claim)) },
        )
        FilterChip(
            selected = state.splitMode == SplitMode.EQUAL,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setSplitMode(SplitMode.EQUAL)
            },
            label = { Text(stringResource(SplitMode.EQUAL.labelRes)) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DinerSelectorBar(
    state: SplitScanUiState,
    onSelectClaimant: (Long) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.split_claiming_as_diner),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.members.forEach { member ->
                FilterChip(
                    selected = state.activeClaimantId == member.id,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectClaimant(member.id)
                    },
                    label = { Text(member.name) },
                )
            }
        }
    }
}

@Composable
private fun ProportionalSplitSummaryCard(
    state: SplitScanUiState,
    onAssignAllUnclaimed: () -> Unit,
) {
    val breakdown = state.breakdown
    SerratedReceiptCard(showSerratedEdges = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.split_proportional_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                AnimatedContent(targetState = breakdown.grandTotalMinor, label = "grandTotalRoll") { total ->
                    TabularAmountText(
                        text = MoneyFormatter.formatMinor(total, state.currencyCode),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
            }
            if (breakdown.unassignedItemsSubtotalMinor > 0L) {
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(onClick = onAssignAllUnclaimed, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.split_unclaimed_btn))
                }
            }
        }
        if (breakdown.unassignedItemsSubtotalMinor > 0L) {
            val unclaimedFmt = MoneyFormatter.formatMinor(breakdown.unassignedItemsSubtotalMinor, state.currencyCode)
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val warnColor = if (isDark) SplitAmberDark else SplitAmberTextLight
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.split_unclaimed_remaining, unclaimedFmt),
                style = MaterialTheme.typography.bodySmall,
                color = warnColor,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        SwissRuleDivider()
        Spacer(modifier = Modifier.height(8.dp))
        state.members.forEach { member ->
            val sub = breakdown.perMemberSubtotal[member.id] ?: 0L
            val extras =
                (breakdown.perMemberTax[member.id] ?: 0L) +
                    (breakdown.perMemberService[member.id] ?: 0L) +
                    (breakdown.perMemberTip[member.id] ?: 0L)
            val total = breakdown.perMemberTotal[member.id] ?: 0L
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text =
                        stringResource(
                            R.string.split_items_tax_tip_format,
                            MoneyFormatter.formatMinor(sub, state.currencyCode),
                            MoneyFormatter.formatMinor(extras, state.currencyCode),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                TabularAmountText(
                    text = MoneyFormatter.formatMinor(total, state.currencyCode),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
