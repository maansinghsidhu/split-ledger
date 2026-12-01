package io.appfactory.splitledger.ui.screens.ledger

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.math.MoneyFormatter
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.SuggestedTransfer
import io.appfactory.splitledger.ui.components.ReceiptTapeHeaderBar
import io.appfactory.splitledger.ui.components.SerratedReceiptCard
import io.appfactory.splitledger.ui.components.SwissLedgerSectionHeader
import io.appfactory.splitledger.ui.components.SwissRuleDivider
import io.appfactory.splitledger.ui.components.TabularAmountText
import io.appfactory.splitledger.ui.components.TierBadgePill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class LedgerModalTriggers(
    private val addExpenseState: MutableState<Boolean>,
    private val createGroupState: MutableState<Boolean>,
    private val addMemberState: MutableState<Boolean>,
) {
    var showAddExpense: Boolean
        get() = addExpenseState.value
        set(value) {
            addExpenseState.value = value
        }
    var showCreateGroup: Boolean
        get() = createGroupState.value
        set(value) {
            createGroupState.value = value
        }
    var showAddMember: Boolean
        get() = addMemberState.value
        set(value) {
            addMemberState.value = value
        }
}

@Composable
fun LedgerScreen(
    viewModel: LedgerViewModel,
    isExpandedWidth: Boolean,
    openAddExpenseTrigger: Int,
    snackbarHostState: SnackbarHostState,
    onNavigateToScanner: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onConsumedAddExpense: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val addExpenseState = rememberSaveable { mutableStateOf(false) }
    val createGroupState = rememberSaveable { mutableStateOf(false) }
    val addMemberState = rememberSaveable { mutableStateOf(false) }
    val triggers = remember { LedgerModalTriggers(addExpenseState, createGroupState, addMemberState) }

    LaunchedEffect(openAddExpenseTrigger) {
        if (openAddExpenseTrigger > 0) {
            triggers.showAddExpense = true
            onConsumedAddExpense()
        }
    }
    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        val actionLabel = if (state.canUndoDelete) "Undo" else null
        val result =
            snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = actionLabel,
                duration = if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
        if (result == SnackbarResult.ActionPerformed && state.canUndoDelete) {
            viewModel.restoreLastDeletedExpense()
        } else {
            viewModel.clearStatusMessage()
        }
    }

    LedgerDialogsAndSheets(state = state, triggers = triggers, viewModel = viewModel)

    if (isExpandedWidth) {
        LedgerDualPaneLayout(state, viewModel, triggers, onNavigateToScanner, onNavigateToSettings, modifier)
    } else {
        LedgerSingleColumnLayout(state, viewModel, triggers, onNavigateToScanner, onNavigateToSettings, modifier)
    }
}

@Composable
private fun LedgerDialogsAndSheets(
    state: LedgerUiState,
    triggers: LedgerModalTriggers,
    viewModel: LedgerViewModel,
) {
    if (triggers.showAddExpense) {
        AddExpenseBottomSheet(
            activeGroup = state.activeGroup,
            isPersonal = state.isPersonalScope,
            members = state.activeMembers,
            defaultCurrency = state.defaultCurrency,
            onDismiss = { triggers.showAddExpense = false },
            onSaveExpense = viewModel::saveExpense,
            defaultTaxPercent = state.defaultTaxPercent,
            defaultTipPercent = state.defaultTipPercent,
        )
    }
    if (triggers.showCreateGroup) {
        CreateGroupDialog(
            defaultCurrency = state.defaultCurrency,
            onDismiss = { triggers.showCreateGroup = false },
            onCreate = { name, currency, membersRaw ->
                viewModel.createGroup(name, currency, membersRaw)
                triggers.showCreateGroup = false
            },
        )
    }
    if (triggers.showAddMember) {
        AddMemberDialog(
            groupName = state.activeGroup?.name ?: "Group",
            onDismiss = { triggers.showAddMember = false },
            onAdd = { memberName ->
                viewModel.addMemberToActiveGroup(memberName)
                triggers.showAddMember = false
            },
        )
    }
}

@Composable
private fun LedgerDualPaneLayout(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    triggers: LedgerModalTriggers,
    onNavigateToScanner: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appContext = LocalContext.current.applicationContext
    Row(
        modifier = modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(0.45f).fillMaxSize(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LedgerTopHeaderAndSelector(
                    state = state,
                    onSelectGroup = { viewModel.selectSpace(it) },
                    onSelectPersonal = { viewModel.selectSpace(null) },
                    onNewGroup = { triggers.showCreateGroup = true },
                    onAddMember = { triggers.showAddMember = true },
                    onAddExpense = { triggers.showAddExpense = true },
                    onScanReceipt = onNavigateToScanner,
                )
            }
            if (state.showSyncBanner) {
                item {
                    OptionalSyncBanner(
                        isFossFlavor = state.isFossFlavor,
                        onSignIn = onNavigateToSettings,
                        onDismiss = viewModel::dismissSyncBanner,
                    )
                }
            }
            item {
                LedgerBalanceAndSettlementsCard(
                    state = state,
                    onSettleTransfer = viewModel::settleTransfer,
                    onExportCsv = { viewModel.export(appContext, LedgerExportKind.GROUP_CSV) },
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(0.55f).fillMaxSize(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SearchFilterRow(query = state.searchQuery, onQueryChange = viewModel::updateSearchQuery) }
            if (state.visibleExpenses.isEmpty()) {
                item {
                    if (state.hasAnyExpensesInSpace && state.searchQuery.isNotBlank()) {
                        EmptySearchResultsCard(
                            query = state.searchQuery,
                            onClearSearch = { viewModel.updateSearchQuery("") },
                        )
                    } else {
                        EmptyLedgerCard(
                            onAddExpense = { triggers.showAddExpense = true },
                            onScanReceipt = onNavigateToScanner,
                            onLoadSampleTrip = viewModel::loadSampleTripDemo,
                        )
                    }
                }
            } else {
                items(state.visibleExpenses, key = { it.id }) { expense ->
                    ExpenseTapeItemCard(
                        expense = expense,
                        members = state.activeMembers,
                        onSharePng = { viewModel.export(appContext, LedgerExportKind.PNG_CARD, expense) },
                        onShareMarkdown = { viewModel.export(appContext, LedgerExportKind.MARKDOWN, expense) },
                        onDelete = { viewModel.deleteExpense(expense.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LedgerSingleColumnLayout(
    state: LedgerUiState,
    viewModel: LedgerViewModel,
    triggers: LedgerModalTriggers,
    onNavigateToScanner: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appContext = LocalContext.current.applicationContext
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LedgerTopHeaderAndSelector(
                state = state,
                onSelectGroup = { viewModel.selectSpace(it) },
                onSelectPersonal = { viewModel.selectSpace(null) },
                onNewGroup = { triggers.showCreateGroup = true },
                onAddMember = { triggers.showAddMember = true },
                onAddExpense = { triggers.showAddExpense = true },
                onScanReceipt = onNavigateToScanner,
            )
        }
        if (state.showSyncBanner) {
            item {
                OptionalSyncBanner(
                    isFossFlavor = state.isFossFlavor,
                    onSignIn = onNavigateToSettings,
                    onDismiss = viewModel::dismissSyncBanner,
                )
            }
        }
        item {
            LedgerBalanceAndSettlementsCard(
                state = state,
                onSettleTransfer = viewModel::settleTransfer,
                onExportCsv = { viewModel.export(appContext, LedgerExportKind.GROUP_CSV) },
            )
        }
        item { SearchFilterRow(query = state.searchQuery, onQueryChange = viewModel::updateSearchQuery) }
        if (state.visibleExpenses.isEmpty()) {
            item {
                if (state.hasAnyExpensesInSpace && state.searchQuery.isNotBlank()) {
                    EmptySearchResultsCard(
                        query = state.searchQuery,
                        onClearSearch = { viewModel.updateSearchQuery("") },
                    )
                } else {
                    EmptyLedgerCard(
                        onAddExpense = { triggers.showAddExpense = true },
                        onScanReceipt = onNavigateToScanner,
                        onLoadSampleTrip = viewModel::loadSampleTripDemo,
                    )
                }
            }
        } else {
            items(state.visibleExpenses, key = { it.id }) { expense ->
                ExpenseTapeItemCard(
                    expense = expense,
                    members = state.activeMembers,
                    onSharePng = { viewModel.export(appContext, LedgerExportKind.PNG_CARD, expense) },
                    onShareMarkdown = { viewModel.export(appContext, LedgerExportKind.MARKDOWN, expense) },
                    onDelete = { viewModel.deleteExpense(expense.id) },
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun LedgerTopHeaderAndSelector(
    state: LedgerUiState,
    onSelectGroup: (Long) -> Unit,
    onSelectPersonal: () -> Unit,
    onNewGroup: () -> Unit,
    onAddMember: () -> Unit,
    onAddExpense: () -> Unit,
    onScanReceipt: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SwissLedgerSectionHeader(
            eyebrow = "SplitLedger // Offline Swiss Ledger",
            title = if (state.isPersonalScope) "Personal Ledger" else state.activeGroup?.name ?: "Ledger",
            trailing = { TierBadgePill(tier = state.tier) },
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.groups.forEach { group ->
                FilterChip(
                    selected = !state.isPersonalScope && state.activeGroup?.id == group.id,
                    onClick = { onSelectGroup(group.id) },
                    label = { Text("${group.name} (${group.baseCurrency})") },
                )
            }
            FilterChip(selected = state.isPersonalScope, onClick = onSelectPersonal, label = { Text("Personal Only") })
            OutlinedButton(onClick = onNewGroup, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Group")
            }
            if (!state.isPersonalScope && state.activeGroup != null) {
                OutlinedButton(onClick = onAddMember, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Diner")
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onScanReceipt, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan & Split")
            }
            OutlinedButton(onClick = onAddExpense, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Expense")
            }
        }
    }
}

@Composable
private fun OptionalSyncBanner(
    isFossFlavor: Boolean,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isFossFlavor) "Local-first offline ledger" else "Local-first storage active",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text =
                    if (isFossFlavor) {
                        "Export portable JSON or CSV backups anytime in Settings."
                    } else {
                        "Optional cloud backup & sync available in Settings."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (isFossFlavor) "Backup" else "Sync")
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "Dismiss sync banner")
            }
        }
    }
}

@Composable
private fun LedgerBalanceAndSettlementsCard(
    state: LedgerUiState,
    onSettleTransfer: (SuggestedTransfer) -> Unit,
    onExportCsv: () -> Unit,
) {
    val baseCurrency = state.activeGroup?.baseCurrency ?: state.defaultCurrency
    val membersById = state.activeMembers.associateBy { it.id }
    val displayNet = if (state.isPersonalScope) state.personalOnlyMonthSpendMinor else state.selfNetMinor
    val netColor =
        when {
            state.isPersonalScope -> MaterialTheme.colorScheme.onSurface
            displayNet > 0L -> MaterialTheme.colorScheme.secondary
            displayNet < 0L -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
        }

    SerratedReceiptCard(showSerratedEdges = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isPersonalScope) "PERSONAL SPEND (MO)" else "YOUR NET POSITION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AnimatedContent(targetState = displayNet, label = "netBalanceRoll") { netValue ->
                    TabularAmountText(
                        text =
                        MoneyFormatter.formatMinor(
                            netValue,
                            baseCurrency,
                            showPlusSign = !state.isPersonalScope,
                        ),
                        color = netColor,
                        style = MaterialTheme.typography.headlineLarge,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (state.isPersonalScope) "ALL SPACES (MO)" else "GROUP TOTAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TabularAmountText(
                    text =
                    MoneyFormatter.formatMinor(
                        state.summary?.totalSpendMinor ?: state.personalMonthSpendMinor,
                        baseCurrency,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        val transfers = state.summary?.simplifiedTransfers.orEmpty()
        if (!state.isPersonalScope && state.activeGroup != null) {
            Spacer(modifier = Modifier.height(10.dp))
            SwissRuleDivider()
            Spacer(modifier = Modifier.height(10.dp))
            SettlementsSection(
                groupName = state.activeGroup.name,
                transfers = transfers,
                membersById = membersById,
                onSettleTransfer = onSettleTransfer,
                onExportCsv = onExportCsv,
            )
        }
    }
}

@Composable
private fun SettlementsSection(
    groupName: String,
    transfers: List<SuggestedTransfer>,
    membersById: Map<Long, LedgerMember>,
    onSettleTransfer: (SuggestedTransfer) -> Unit,
    onExportCsv: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "SIMPLIFIED SETTLEMENTS (${transfers.size})",
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(onClick = onExportCsv, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("CSV")
        }
    }
    if (transfers.isEmpty()) {
        Text(
            text = "All balances in $groupName are settled.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            transfers.forEach { transfer ->
                val fromName = membersById[transfer.fromMemberId]?.name ?: "Member"
                val toName = membersById[transfer.toMemberId]?.name ?: "Member"
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$fromName → $toName", style = MaterialTheme.typography.titleSmall)
                            TabularAmountText(
                                text = MoneyFormatter.formatMinor(transfer.amountMinor, transfer.currencyCode),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSettleTransfer(transfer)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Settle")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchFilterRow(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search merchant, title, or category...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun EmptySearchResultsCard(
    query: String,
    onClearSearch: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("No matching expenses", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Nothing in this space matches \"${query.trim()}\".",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onClearSearch, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear Search Filter")
            }
        }
    }
}

@Composable
private fun EmptyLedgerCard(
    onAddExpense: () -> Unit,
    onScanReceipt: () -> Unit,
    onLoadSampleTrip: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = Icons.Outlined.Receipt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Text("Your offline receipt tape is clean.", style = MaterialTheme.typography.titleLarge)
            Text(
                text =
                "Log unlimited personal or group expenses with zero daily caps, snap a receipt, " +
                    "or load the Tokyo Sample Trip to preview Tap-to-Claim & debt simplification.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onAddExpense, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("+ First Expense")
                }
                OutlinedButton(onClick = onScanReceipt, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Scan Receipt")
                }
            }
            TextButton(
                onClick = onLoadSampleTrip,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Load Sample Tokyo Trip Ledger")
            }
        }
    }
}

@Composable
private fun ExpenseTapeItemCard(
    expense: ExpenseRecord,
    members: List<LedgerMember>,
    onSharePng: () -> Unit,
    onShareMarkdown: () -> Unit,
    onDelete: () -> Unit,
) {
    val membersById = members.associateBy { it.id }
    val payerName = expense.paidByMemberId?.let { membersById[it]?.name } ?: "Self"
    val dateStr =
        remember(expense.occurredAtMs) {
            SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(expense.occurredAtMs))
        }
    val subtitle =
        buildString {
            append("Paid by $payerName")
            if (expense.lineItems.isNotEmpty()) append(" • ${expense.lineItems.size} items")
            if (expense.isTaxDeductible) append(" • TAX")
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            ReceiptTapeHeaderBar("${expense.category.shortCode} • $dateStr", "${expense.splitMode.badgeCode} SPLIT")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TabularAmountText(
                    text = MoneyFormatter.formatMinor(expense.totalMinor, expense.currencyCode),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            ExpenseCardActionsRow(expense.title, onSharePng, onShareMarkdown, onDelete)
        }
    }
}

@Composable
private fun ExpenseCardActionsRow(
    title: String,
    onSharePng: () -> Unit,
    onShareMarkdown: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onSharePng, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("PNG Card")
            }
            OutlinedButton(onClick = onShareMarkdown, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("MD")
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete $title",
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun CreateGroupDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf(defaultCurrency) }
    var membersRaw by rememberSaveable { mutableStateOf("You, Alex, Maya") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group Ledger") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Group / Trip Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = {
                        currency = it.uppercase().take(3)
                        errorMsg = null
                    },
                    label = { Text("Base Currency (e.g. USD, EUR, JPY)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = membersRaw,
                    onValueChange = { membersRaw = it },
                    label = { Text("Diners (comma-separated)") },
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val code = currency.trim().ifBlank { defaultCurrency }.uppercase()
                    val isSupported = CurrencyCatalog.currencies.any { it.code == code }
                    when {
                        name.isBlank() -> errorMsg = "Enter a group or trip name."
                        !isSupported -> errorMsg = "Use a supported 3-letter ISO currency (e.g. USD, EUR, JPY)."
                        else -> onCreate(name, code, membersRaw)
                    }
                },
            ) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddMemberDialog(
    groupName: String,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var memberName by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Diner to $groupName") },
        text = {
            OutlinedTextField(
                value = memberName,
                onValueChange = { memberName = it },
                label = { Text("Diner Name") },
                singleLine = true,
            )
        },
        confirmButton = { Button(onClick = { if (memberName.isNotBlank()) onAdd(memberName) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
