package io.appfactory.splitledger.ui.screens.ledger

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.R
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.LargestRemainderAllocator
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseCategory
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.ExpenseShare
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.SplitMode
import io.appfactory.splitledger.domain.ocr.MerchantCategoryCatalog
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.ui.components.SwissRuleDivider
import io.appfactory.splitledger.ui.components.TabularAmountText
import kotlinx.coroutines.launch

private class SheetFormState(
    initialCurrency: String,
    initialPersonal: Boolean,
    initialPaidById: Long?,
) {
    var title by mutableStateOf("")
    var subtotalText by mutableStateOf("")
    var taxText by mutableStateOf("0.00")
    var serviceText by mutableStateOf("0.00")
    var tipText by mutableStateOf("0.00")
    var currencyCode by mutableStateOf(initialCurrency)
    var category by mutableStateOf(ExpenseCategory.DINING)
    var splitMode by mutableStateOf(SplitMode.EQUAL)
    var isPersonalEntry by mutableStateOf(initialPersonal)
    var isTaxDeductible by mutableStateOf(false)
    var paidById by mutableStateOf(initialPaidById)
    var attachedReceiptPath by mutableStateOf<String?>(null)
    var validationError by mutableStateOf<String?>(null)
    var contextSeeded by mutableStateOf(false)
}

private val SheetFormSaver: Saver<SheetFormState, Any> =
    listSaver(
        save = { f ->
            listOf(
                f.title,
                f.subtotalText,
                f.taxText,
                f.serviceText,
                f.tipText,
                f.currencyCode,
                f.category.name,
                f.splitMode.name,
                f.isPersonalEntry,
                f.isTaxDeductible,
                f.paidById ?: -1L,
                f.attachedReceiptPath.orEmpty(),
                f.contextSeeded,
            )
        },
        restore = { raw ->
            val paidId = (raw[10] as Long).takeIf { it >= 0L }
            val path = (raw[11] as String).ifBlank { null }
            SheetFormState(
                initialCurrency = raw[5] as String,
                initialPersonal = raw[8] as Boolean,
                initialPaidById = paidId,
            ).apply {
                title = raw[0] as String
                subtotalText = raw[1] as String
                taxText = raw[2] as String
                serviceText = raw[3] as String
                tipText = raw[4] as String
                category = ExpenseCategory.valueOf(raw[6] as String)
                splitMode = SplitMode.valueOf(raw[7] as String)
                isTaxDeductible = raw[9] as Boolean
                attachedReceiptPath = path
                contextSeeded = (raw.getOrNull(12) as? Boolean) ?: false
            }
        },
    )

private val ParticipantSelectionSaver: Saver<SnapshotStateMap<Long, Boolean>, Any> =
    listSaver(
        save = { map -> map.entries.flatMap { listOf(it.key, it.value) } },
        restore = { list ->
            mutableStateMapOf<Long, Boolean>().apply {
                for (i in list.indices step 2) {
                    put(list[i] as Long, list[i + 1] as Boolean)
                }
            }
        },
    )

private val CustomInputsSaver: Saver<SnapshotStateMap<Long, String>, Any> =
    listSaver(
        save = { map -> map.entries.flatMap { listOf(it.key, it.value) } },
        restore = { list ->
            mutableStateMapOf<Long, String>().apply {
                for (i in list.indices step 2) {
                    put(list[i] as Long, list[i + 1] as String)
                }
            }
        },
    )

private data class SyncedSheetParticipants(
    val form: SheetFormState,
    val selectedParticipants: SnapshotStateMap<Long, Boolean>,
    val customInputs: SnapshotStateMap<Long, String>,
)

@Composable
private fun rememberSyncParticipantMaps(
    activeGroup: LedgerGroup?,
    isPersonal: Boolean,
    defaultCurrency: String,
    members: List<LedgerMember>,
): SyncedSheetParticipants {
    val form =
        rememberSaveable(key = "add_expense_sheet_form", saver = SheetFormSaver) {
            SheetFormState(
                initialCurrency = activeGroup?.baseCurrency ?: defaultCurrency,
                initialPersonal = isPersonal || activeGroup == null,
                initialPaidById = defaultPayerId(members),
            ).apply { contextSeeded = activeGroup != null }
        }
    val selectedParticipants =
        rememberSaveable(key = "add_expense_sheet_selected", saver = ParticipantSelectionSaver) {
            mutableStateMapOf<Long, Boolean>().apply { members.forEach { put(it.id, true) } }
        }
    val customInputs =
        rememberSaveable(key = "add_expense_sheet_custom", saver = CustomInputsSaver) {
            mutableStateMapOf<Long, String>().apply { members.forEach { put(it.id, "1") } }
        }
    LaunchedEffect(activeGroup?.id, isPersonal, defaultCurrency, members) {
        val canSeedContext = !form.contextSeeded && activeGroup != null
        val formUntouched = form.title.isEmpty() && form.subtotalText.isEmpty()
        if (canSeedContext && formUntouched) {
            form.currencyCode = activeGroup?.baseCurrency ?: defaultCurrency
            form.isPersonalEntry = isPersonal
            form.contextSeeded = true
        }
        if (members.isNotEmpty()) {
            reconcileMemberMaps(members, selectedParticipants, customInputs, form)
        }
    }
    return SyncedSheetParticipants(form, selectedParticipants, customInputs)
}

private fun defaultPayerId(members: List<LedgerMember>): Long? {
    val selfId = members.firstOrNull { it.isSelf }?.id
    return selfId ?: members.firstOrNull()?.id
}

private fun reconcileMemberMaps(
    members: List<LedgerMember>,
    selectedParticipants: SnapshotStateMap<Long, Boolean>,
    customInputs: SnapshotStateMap<Long, String>,
    form: SheetFormState,
) {
    val validIds = members.map { it.id }.toSet()
    members.forEach { member ->
        if (member.id !in selectedParticipants) selectedParticipants[member.id] = true
        if (member.id !in customInputs) customInputs[member.id] = "1"
    }
    selectedParticipants.keys.filter { it !in validIds }.forEach { selectedParticipants.remove(it) }
    customInputs.keys.filter { it !in validIds }.forEach { customInputs.remove(it) }
    if (form.paidById == null || form.paidById !in validIds) {
        form.paidById = defaultPayerId(members)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseBottomSheet(
    activeGroup: LedgerGroup?,
    isPersonal: Boolean,
    members: List<LedgerMember>,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSaveExpense: (ExpenseRecord) -> Unit,
    defaultTaxPercent: Int = 0,
    defaultTipPercent: Int = 0,
) {
    val appContext = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val sheetData = rememberSyncParticipantMaps(activeGroup, isPersonal, defaultCurrency, members)
    val form = sheetData.form
    val selectedParticipants = sheetData.selectedParticipants
    val customInputs = sheetData.customInputs

    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    val bitmap = ReceiptBitmapUtils.decodeReceiptOrPdfBitmap(appContext, uri)
                    if (bitmap != null) {
                        try {
                            form.attachedReceiptPath = ReceiptBitmapUtils.saveReceiptBitmap(appContext, bitmap)
                            form.validationError = null
                        } finally {
                            bitmap.recycle()
                        }
                    } else {
                        form.validationError = appContext.getString(R.string.add_expense_err_load_file)
                    }
                }
            }
        }

    val subtotalMinor = (MoneyFormatter.parseToMinor(form.subtotalText, form.currencyCode) ?: 0L).coerceAtLeast(0L)
    val totals = computeSheetTotals(form, members, selectedParticipants, customInputs, subtotalMinor)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.add_expense_title), style = MaterialTheme.typography.headlineMedium)
            ExpenseAmountsAndMerchantSection(
                form = form,
                grandTotalMinor = totals.grandTotalMinor,
                subtotalMinor = subtotalMinor,
                defaultTaxPercent = defaultTaxPercent,
                defaultTipPercent = defaultTipPercent,
            )
            ExpenseCategoryAndScopeSection(form, activeGroup)
            if (!form.isPersonalEntry && members.isNotEmpty()) {
                ParticipantSplitSection(
                    form = form,
                    members = members,
                    selectedParticipants = selectedParticipants,
                    customInputs = customInputs,
                    computedShares = totals.computedShares,
                )
            }
            SheetAttachmentAndSaveSection(
                form = form,
                activeGroup = activeGroup,
                totals = totals,
                customInputs = customInputs,
                onPickPhoto = { photoPicker.launch(arrayOf("image/*", "application/pdf")) },
                onSaveExpense = onSaveExpense,
                onDismiss = onDismiss,
            )
        }
    }
}

private data class SheetComputedTotals(
    val subtotalMinor: Long,
    val taxMinor: Long,
    val serviceMinor: Long,
    val tipMinor: Long,
    val grandTotalMinor: Long,
    val activeMemberIds: List<Long>,
    val computedShares: Map<Long, Long>,
)

private fun computeSheetTotals(
    form: SheetFormState,
    members: List<LedgerMember>,
    selectedParticipants: Map<Long, Boolean>,
    customInputs: Map<Long, String>,
    subtotalMinor: Long,
): SheetComputedTotals {
    val taxMinor = (MoneyFormatter.parseToMinor(form.taxText, form.currencyCode) ?: 0L).coerceAtLeast(0L)
    val serviceMinor = (MoneyFormatter.parseToMinor(form.serviceText, form.currencyCode) ?: 0L).coerceAtLeast(0L)
    val tipMinor = (MoneyFormatter.parseToMinor(form.tipText, form.currencyCode) ?: 0L).coerceAtLeast(0L)
    val grandTotalMinor = (subtotalMinor + taxMinor + serviceMinor + tipMinor).coerceAtLeast(0L)
    val activeMemberIds = members.filter { selectedParticipants[it.id] == true }.map { it.id }
    val shares =
        ExpenseSharesCalculator.compute(
            SplitComputationRequest(
                splitMode = form.splitMode,
                grandTotalMinor = grandTotalMinor,
                subtotalMinor = subtotalMinor,
                taxMinor = taxMinor,
                serviceMinor = serviceMinor,
                tipMinor = tipMinor,
                activeMemberIds = activeMemberIds,
                customInputs = customInputs,
                currencyCode = form.currencyCode,
            ),
        )
    return SheetComputedTotals(
        subtotalMinor = subtotalMinor,
        taxMinor = taxMinor,
        serviceMinor = serviceMinor,
        tipMinor = tipMinor,
        grandTotalMinor = grandTotalMinor,
        activeMemberIds = activeMemberIds,
        computedShares = shares,
    )
}

@Composable
private fun ExpenseAmountsAndMerchantSection(
    form: SheetFormState,
    grandTotalMinor: Long,
    subtotalMinor: Long,
    defaultTaxPercent: Int,
    defaultTipPercent: Int,
) {
    OutlinedTextField(
        value = form.title,
        onValueChange = {
            form.title = it
            form.validationError = null
            if (it.length >= 3) {
                val classified = MerchantCategoryCatalog.classify(it)
                form.category = classified.category
                form.isTaxDeductible = classified.isTaxDeductible
            }
        },
        label = { Text(stringResource(R.string.add_expense_merchant_label)) },
        placeholder = { Text(stringResource(R.string.add_expense_merchant_placeholder)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.subtotalText,
            onValueChange = {
                form.subtotalText = it
                form.validationError = null
            },
            label = { Text(stringResource(R.string.add_expense_subtotal_label, form.currencyCode)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1.4f),
        )
        CurrencyMiniSelector(
            selectedCode = form.currencyCode,
            onSelect = { form.currencyCode = it },
            modifier = Modifier.weight(1f),
        )
    }
    TaxServiceTipRow(form)
    if (subtotalMinor > 0L && (defaultTaxPercent > 0 || defaultTipPercent > 0)) {
        FilterChip(
            selected = false,
            onClick = {
                val calcTax = ((subtotalMinor * defaultTaxPercent) + 50L) / 100L
                val calcTip = ((subtotalMinor * defaultTipPercent) + 50L) / 100L
                form.taxText = MoneyFormatter.formatEditableAmount(calcTax, form.currencyCode)
                form.tipText = MoneyFormatter.formatEditableAmount(calcTip, form.currencyCode)
                form.validationError = null
            },
            label = {
                Text(stringResource(R.string.add_expense_apply_defaults, defaultTaxPercent, defaultTipPercent))
            },
        )
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.add_expense_total_exact),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            TabularAmountText(
                text = MoneyFormatter.formatMinor(grandTotalMinor, form.currencyCode),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun TaxServiceTipRow(form: SheetFormState) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = form.taxText,
            onValueChange = {
                form.taxText = it
                form.validationError = null
            },
            label = { Text(stringResource(R.string.add_expense_tax_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = form.serviceText,
            onValueChange = {
                form.serviceText = it
                form.validationError = null
            },
            label = { Text(stringResource(R.string.add_expense_service_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = form.tipText,
            onValueChange = {
                form.tipText = it
                form.validationError = null
            },
            label = { Text(stringResource(R.string.add_expense_tip_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpenseCategoryAndScopeSection(
    form: SheetFormState,
    activeGroup: LedgerGroup?,
) {
    Text(stringResource(R.string.add_expense_category_label), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ExpenseCategory.entries.forEach { cat ->
            FilterChip(
                selected = form.category == cat,
                onClick = { form.category = cat },
                label = { Text(stringResource(cat.displayNameRes)) },
            )
        }
    }
    if (activeGroup != null) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !form.isPersonalEntry,
                onClick = { form.isPersonalEntry = false },
                label = { Text(stringResource(R.string.add_expense_scope_group, activeGroup.name)) },
            )
            FilterChip(
                selected = form.isPersonalEntry,
                onClick = { form.isPersonalEntry = true },
                label = { Text(stringResource(R.string.add_expense_scope_personal)) },
            )
        }
    }
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = form.isTaxDeductible,
                role = Role.Checkbox,
                onValueChange = { form.isTaxDeductible = it },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = form.isTaxDeductible, onCheckedChange = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.add_expense_tax_deductible), style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParticipantSplitSection(
    form: SheetFormState,
    members: List<LedgerMember>,
    selectedParticipants: MutableMap<Long, Boolean>,
    customInputs: MutableMap<Long, String>,
    computedShares: Map<Long, Long>,
) {
    val haptics = LocalHapticFeedback.current
    SwissRuleDivider()
    Text(stringResource(R.string.add_expense_paid_by), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        members.forEach { member ->
            FilterChip(
                selected = form.paidById == member.id,
                onClick = { form.paidById = member.id },
                label = { Text(member.name) },
            )
        }
    }
    Text(stringResource(R.string.add_expense_split_method), style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(SplitMode.EQUAL, SplitMode.UNEQUAL, SplitMode.PERCENTAGE, SplitMode.SHARES).forEach { mode ->
            FilterChip(
                selected = form.splitMode == mode,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    form.splitMode = mode
                    form.validationError = null
                    applySplitModeDefaults(form, members, selectedParticipants, customInputs, computedShares)
                },
                label = { Text(stringResource(mode.labelRes)) },
            )
        }
    }
    members.forEach { member ->
        ParticipantShareRow(
            member = member,
            included = selectedParticipants[member.id] == true,
            splitMode = form.splitMode,
            currencyCode = form.currencyCode,
            customValue = customInputs[member.id] ?: "",
            shareMinor = computedShares[member.id] ?: 0L,
            onToggle = {
                selectedParticipants[member.id] = it
                form.validationError = null
            },
            onCustomChange = {
                customInputs[member.id] = it
                form.validationError = null
            },
        )
    }
}

private fun applySplitModeDefaults(
    form: SheetFormState,
    members: List<LedgerMember>,
    selectedParticipants: Map<Long, Boolean>,
    customInputs: MutableMap<Long, String>,
    computedShares: Map<Long, Long>,
) {
    when (form.splitMode) {
        SplitMode.PERCENTAGE -> {
            val activeIds = members.filter { selectedParticipants[it.id] == true }.map { it.id }
            val count = activeIds.size.coerceAtLeast(1)
            val base = 100 / count
            val rem = 100 % count
            members.forEach { member ->
                val idx = activeIds.indexOf(member.id)
                customInputs[member.id] =
                    when {
                        idx < 0 -> "0"
                        idx < rem -> (base + 1).toString()
                        else -> base.toString()
                    }
            }
        }
        SplitMode.UNEQUAL -> {
            members.forEach { member ->
                customInputs[member.id] =
                    MoneyFormatter.formatEditableAmount(computedShares[member.id] ?: 0L, form.currencyCode)
            }
        }
        else -> members.forEach { member -> customInputs[member.id] = "1" }
    }
}

@Composable
private fun ParticipantShareRow(
    member: LedgerMember,
    included: Boolean,
    splitMode: SplitMode,
    currencyCode: String,
    customValue: String,
    shareMinor: Long,
    onToggle: (Boolean) -> Unit,
    onCustomChange: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = included,
                        role = Role.Checkbox,
                        onValueChange = onToggle,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = included, onCheckedChange = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(member.name, style = MaterialTheme.typography.bodyMedium)
            }
            if (included && splitMode != SplitMode.EQUAL) {
                OutlinedTextField(
                    value = customValue,
                    onValueChange = onCustomChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(88.dp),
                    label = {
                        Text(
                            when (splitMode) {
                                SplitMode.PERCENTAGE -> stringResource(R.string.add_expense_percent_symbol)
                                SplitMode.SHARES -> stringResource(R.string.add_expense_weight_label)
                                else -> currencyCode
                            },
                        )
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            TabularAmountText(
                text = MoneyFormatter.formatMinor(shareMinor, currencyCode),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun SheetAttachmentAndSaveSection(
    form: SheetFormState,
    activeGroup: LedgerGroup?,
    totals: SheetComputedTotals,
    customInputs: Map<Long, String>,
    onPickPhoto: () -> Unit,
    onSaveExpense: (ExpenseRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPickPhoto, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(
                imageVector = if (form.attachedReceiptPath != null) Icons.Outlined.Check else Icons.Outlined.AttachFile,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            val attachLabel =
                stringResource(
                    if (form.attachedReceiptPath != null) {
                        R.string.add_expense_receipt_attached
                    } else {
                        R.string.add_expense_attach_receipt
                    },
                )
            Text(attachLabel)
        }
        if (form.attachedReceiptPath != null) {
            OutlinedButton(
                onClick = { form.attachedReceiptPath = null },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_remove))
            }
        }
    }
    if (form.validationError != null) {
        Text(
            text = form.validationError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
    Button(
        onClick = {
            val errorRes = validateExpenseForm(form, totals, customInputs)
            if (errorRes != null) {
                form.validationError = context.getString(errorRes)
            } else {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSaveExpense(buildSheetExpenseRecord(form, activeGroup, totals))
                onDismiss()
            }
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) {
        Text(stringResource(R.string.add_expense_save_btn))
    }
}

private fun validateExpenseForm(
    form: SheetFormState,
    totals: SheetComputedTotals,
    customInputs: Map<Long, String>,
): Int? {
    val rawSubtotal = MoneyFormatter.parseToMinor(form.subtotalText, form.currencyCode)
    val hasNegativeExtra =
        listOf(form.taxText, form.serviceText, form.tipText).any {
            (MoneyFormatter.parseToMinor(it, form.currencyCode) ?: 0L) < 0L
        }
    return when {
        form.title.isBlank() -> R.string.add_expense_err_title
        (rawSubtotal ?: 0L) < 0L || hasNegativeExtra -> R.string.add_expense_err_negative
        totals.grandTotalMinor <= 0L -> R.string.add_expense_err_zero_total
        !form.isPersonalEntry && totals.activeMemberIds.isEmpty() -> R.string.add_expense_err_no_participant
        !form.isPersonalEntry -> validateSplitConsistency(form, totals, customInputs)
        else -> null
    }
}

private fun validateSplitConsistency(
    form: SheetFormState,
    totals: SheetComputedTotals,
    customInputs: Map<Long, String>,
): Int? = when {
    hasNegativeMemberInputs(form, totals, customInputs) -> R.string.add_expense_err_negative_shares
    else -> checkSplitModeTotals(form, totals, customInputs)
        ?: if (totals.computedShares.values.sum() != totals.grandTotalMinor) {
            R.string.add_expense_err_shares_mismatch
        } else {
            null
        }
}

private fun parseFiniteNonNegative(raw: String): Double? {
    val parsed = raw.trim().toDoubleOrNull() ?: return null
    return if (parsed.isFinite()) parsed else null
}

private fun hasNegativeMemberInputs(
    form: SheetFormState,
    totals: SheetComputedTotals,
    customInputs: Map<Long, String>,
): Boolean = totals.activeMemberIds.any { id ->
    val raw = customInputs[id] ?: "0"
    val parsed = raw.trim().toDoubleOrNull()
    val nonFinite = parsed != null && !parsed.isFinite()
    val numericNegative = (parsed ?: 0.0) < 0.0
    val moneyNegative = (MoneyFormatter.parseToMinor(raw, form.currencyCode) ?: 0L) < 0L
    nonFinite || numericNegative || moneyNegative
}

private fun checkSplitModeTotals(
    form: SheetFormState,
    totals: SheetComputedTotals,
    customInputs: Map<Long, String>,
): Int? = when (form.splitMode) {
    SplitMode.PERCENTAGE -> {
        val parsed = totals.activeMemberIds.map { id -> parseFiniteNonNegative(customInputs[id] ?: "0") }
        if (parsed.any { it == null }) {
            R.string.add_expense_err_percent_sum
        } else {
            val pctSum = parsed.sumOf { it ?: 0.0 }
            if (pctSum !in 99.5..100.5) R.string.add_expense_err_percent_sum else null
        }
    }
    SplitMode.UNEQUAL -> validateUnequalAmounts(form, totals, customInputs)
    SplitMode.SHARES -> {
        val weights =
            totals.activeMemberIds.map { id ->
                val raw = customInputs[id]
                val v = if (raw.isNullOrBlank()) 0.0 else parseFiniteNonNegative(raw)
                v?.let { (it * 100.0).toLong() }
            }
        val validPositiveWeight = weights.all { it != null } && weights.sumOf { it ?: 0L } > 0L
        if (!validPositiveWeight) R.string.add_expense_err_positive_weights else null
    }
    else -> null
}

private fun validateUnequalAmounts(
    form: SheetFormState,
    totals: SheetComputedTotals,
    customInputs: Map<Long, String>,
): Int? {
    val exactSum =
        totals.activeMemberIds.sumOf { id ->
            MoneyFormatter.parseToMinor(customInputs[id] ?: "0", form.currencyCode) ?: 0L
        }
    val matchesGrand = exactSum == totals.grandTotalMinor
    val extrasTotal = totals.taxMinor + totals.serviceMinor + totals.tipMinor
    val matchesSubtotal = extrasTotal > 0L && totals.subtotalMinor > 0L && exactSum == totals.subtotalMinor
    return if (!matchesGrand && !matchesSubtotal) {
        R.string.add_expense_err_exact_sum
    } else {
        null
    }
}

private fun buildSheetExpenseRecord(
    form: SheetFormState,
    activeGroup: LedgerGroup?,
    totals: SheetComputedTotals,
): ExpenseRecord {
    val isPersonal = form.isPersonalEntry || activeGroup == null
    val shares =
        if (isPersonal) {
            emptyList()
        } else {
            totals.activeMemberIds.map { id ->
                ExpenseShare(memberId = id, amountMinor = totals.computedShares[id] ?: 0L)
            }
        }
    return ExpenseRecord(
        groupId = if (form.isPersonalEntry) null else activeGroup?.id,
        title = form.title.trim(),
        merchantRaw = form.title.trim(),
        merchantNormalized = MerchantCategoryCatalog.normalizeMerchant(form.title),
        category = form.category,
        currencyCode = form.currencyCode,
        subtotalMinor = totals.subtotalMinor,
        taxMinor = totals.taxMinor,
        serviceChargeMinor = totals.serviceMinor,
        tipMinor = totals.tipMinor,
        totalMinor = totals.grandTotalMinor,
        paidByMemberId = if (form.isPersonalEntry) null else form.paidById,
        splitMode = if (form.isPersonalEntry) SplitMode.EQUAL else form.splitMode,
        shares = shares,
        receiptImagePath = form.attachedReceiptPath,
        isTaxDeductible = form.isTaxDeductible,
        occurredAtMs = System.currentTimeMillis(),
    )
}

@Composable
private fun CurrencyMiniSelector(
    selectedCode: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val quickCodes = remember { listOf("USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "INR") }
    Surface(
        modifier =
        modifier
            .heightIn(min = 56.dp)
            .semantics { role = Role.Button }
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val idx = quickCodes.indexOf(selectedCode)
                onSelect(quickCodes[(idx + 1) % quickCodes.size])
            },
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(R.string.add_expense_currency_tap), style = MaterialTheme.typography.labelSmall)
            Text(
                text = "${CurrencyCatalog.findByCode(selectedCode).symbol.trim()} $selectedCode",
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

private data class SplitComputationRequest(
    val splitMode: SplitMode,
    val grandTotalMinor: Long,
    val subtotalMinor: Long,
    val taxMinor: Long,
    val serviceMinor: Long,
    val tipMinor: Long,
    val activeMemberIds: List<Long>,
    val customInputs: Map<Long, String>,
    val currencyCode: String,
)

private object ExpenseSharesCalculator {
    fun compute(req: SplitComputationRequest): Map<Long, Long> {
        if (req.activeMemberIds.isEmpty()) return emptyMap()
        return when (req.splitMode) {
            SplitMode.EQUAL, SplitMode.ITEMIZED ->
                LargestRemainderAllocator.allocateEqual(req.grandTotalMinor, req.activeMemberIds)
            SplitMode.PERCENTAGE ->
                LargestRemainderAllocator.allocateByWeights(
                    req.grandTotalMinor,
                    req.activeMemberIds.associateWith { id ->
                        val v = parseFiniteNonNegative(req.customInputs[id] ?: "0") ?: 0.0
                        (v * 100.0).toLong().coerceAtLeast(0L)
                    },
                )
            SplitMode.SHARES ->
                LargestRemainderAllocator.allocateByWeights(
                    req.grandTotalMinor,
                    req.activeMemberIds.associateWith { id ->
                        val v = parseFiniteNonNegative(req.customInputs[id] ?: "1") ?: 0.0
                        (v * 100.0).toLong().coerceAtLeast(0L)
                    },
                )
            SplitMode.UNEQUAL -> computeUnequalWithExtras(req)
        }
    }

    private fun computeUnequalWithExtras(req: SplitComputationRequest): Map<Long, Long> {
        val baseMap =
            req.activeMemberIds.associateWith { id ->
                (MoneyFormatter.parseToMinor(req.customInputs[id] ?: "0", req.currencyCode) ?: 0L).coerceAtLeast(0L)
            }
        val baseSum = baseMap.values.sum()
        val extrasTotal = req.taxMinor + req.serviceMinor + req.tipMinor
        return when {
            baseSum == req.grandTotalMinor -> baseMap
            baseSum > 0L && req.subtotalMinor > 0L && extrasTotal > 0L -> {
                val taxAlloc = LargestRemainderAllocator.allocateByWeights(req.taxMinor, baseMap)
                val svcAlloc = LargestRemainderAllocator.allocateByWeights(req.serviceMinor, baseMap)
                val tipAlloc = LargestRemainderAllocator.allocateByWeights(req.tipMinor, baseMap)
                req.activeMemberIds.associateWith { id ->
                    (baseMap[id] ?: 0L) + (taxAlloc[id] ?: 0L) + (svcAlloc[id] ?: 0L) + (tipAlloc[id] ?: 0L)
                }
            }
            else -> LargestRemainderAllocator.allocateByWeights(req.grandTotalMinor, baseMap)
        }
    }
}
