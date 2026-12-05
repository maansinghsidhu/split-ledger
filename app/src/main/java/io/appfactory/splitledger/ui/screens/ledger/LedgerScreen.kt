package io.appfactory.splitledger.ui.screens.ledger

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.splitledger.R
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
import io.appfactory.splitledger.ui.resolveLocalizedText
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
    val context = LocalContext.current
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(state.statusMessage, state.statusText) {
        val msg = context.resolveLocalizedText(state.statusText, state.statusMessage) ?: return@LaunchedEffect
        val actionLabel = if (state.canUndoDelete) undoLabel else null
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
            groupName = state.activeGroup?.name ?: stringResource(R.string.label_group_fallback),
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

@OptIn(ExperimentalLayoutApi::class)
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
            eyebrow = stringResource(R.string.ledger_eyebrow),
            title =
            if (state.isPersonalScope) {
                stringResource(R.string.ledger_personal_title)
            } else {
                state.activeGroup?.name ?: stringResource(R.string.label_ledger_fallback)
            },
            trailing = { TierBadgePill(tier = state.tier) },
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.groups.forEach { group ->
                FilterChip(
                    selected = !state.isPersonalScope && state.activeGroup?.id == group.id,
                    onClick = { onSelectGroup(group.id) },
                    label = {
                        Text(stringResource(R.string.ledger_group_chip_format, group.name, group.baseCurrency))
                    },
                )
            }
            FilterChip(
                selected = state.isPersonalScope,
                onClick = onSelectPersonal,
                label = { Text(stringResource(R.string.ledger_personal_only)) },
            )
            OutlinedButton(onClick = onNewGroup, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ledger_new_group))
            }
            if (!state.isPersonalScope && state.activeGroup != null) {
                OutlinedButton(onClick = onAddMember, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.ledger_add_diner))
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onScanReceipt,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ledger_scan_split), textAlign = TextAlign.Center)
            }
            OutlinedButton(
                onClick = onAddExpense,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.ledger_add_expense), textAlign = TextAlign.Center)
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
                    text =
                    stringResource(
                        if (isFossFlavor) {
                            R.string.ledger_sync_banner_foss_title
                        } else {
                            R.string.ledger_sync_banner_play_title
                        },
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text =
                    stringResource(
                        if (isFossFlavor) {
                            R.string.ledger_sync_banner_foss_desc
                        } else {
                            R.string.ledger_sync_banner_play_desc
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    stringResource(
                        if (isFossFlavor) R.string.ledger_sync_banner_backup else R.string.ledger_sync_banner_sync,
                    ),
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.ledger_sync_banner_dismiss_cd),
                )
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
                    text =
                    stringResource(
                        if (state.isPersonalScope) {
                            R.string.ledger_personal_spend_mo
                        } else {
                            R.string.ledger_your_net_position
                        },
                    ),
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
                    text =
                    stringResource(
                        if (state.isPersonalScope) R.string.ledger_all_spaces_mo else R.string.ledger_group_total,
                    ),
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
            text = stringResource(R.string.ledger_simplified_settlements, transfers.size),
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
            Text(stringResource(R.string.ledger_csv_btn))
        }
    }
    if (transfers.isEmpty()) {
        Text(
            text = stringResource(R.string.ledger_all_settled, groupName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    } else {
        val fallbackMember = stringResource(R.string.label_member_fallback)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            transfers.forEach { transfer ->
                val fromName = membersById[transfer.fromMemberId]?.name ?: fallbackMember
                val toName = membersById[transfer.toMemberId]?.name ?: fallbackMember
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
                            Text(
                                text = stringResource(R.string.ledger_transfer_arrow, fromName, toName),
                                style = MaterialTheme.typography.titleSmall,
                            )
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
                            Text(stringResource(R.string.ledger_settle_btn))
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
        placeholder = { Text(stringResource(R.string.ledger_search_placeholder)) },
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
            Text(stringResource(R.string.ledger_no_matches_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.ledger_no_matches_desc, query.trim()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onClearSearch, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.ledger_clear_search))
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
            Text(stringResource(R.string.ledger_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.ledger_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAddExpense,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ledger_first_expense), textAlign = TextAlign.Center)
                }
                OutlinedButton(
                    onClick = onScanReceipt,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ledger_scan_receipt), textAlign = TextAlign.Center)
                }
            }
            TextButton(
                onClick = onLoadSampleTrip,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.ledger_load_sample_trip))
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
    val selfFallback = stringResource(R.string.label_self_fallback)
    val payerName = expense.paidByMemberId?.let { membersById[it]?.name } ?: selfFallback
    val dateStr =
        remember(expense.occurredAtMs) {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(expense.occurredAtMs))
        }
    val paidByText = stringResource(R.string.ledger_paid_by, payerName)
    val itemsText = stringResource(R.string.ledger_items_count, expense.lineItems.size)
    val taxText = stringResource(R.string.ledger_tax_tag)
    val subtitle =
        buildString {
            append(paidByText)
            if (expense.lineItems.isNotEmpty()) {
                append(" • ")
                append(itemsText)
            }
            if (expense.isTaxDeductible) {
                append(" • ")
                append(taxText)
            }
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            ReceiptTapeHeaderBar(
                leftLabel = stringResource(R.string.ledger_tape_header_format, expense.category.shortCode, dateStr),
                rightLabel = stringResource(R.string.ledger_tape_header_right, expense.splitMode.badgeCode),
            )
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
                Text(stringResource(R.string.ledger_png_card))
            }
            OutlinedButton(onClick = onShareMarkdown, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.ledger_md_btn))
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.ledger_delete_cd, title),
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
    val context = LocalContext.current
    val defaultDiners = stringResource(R.string.ledger_default_diners)
    var name by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf(defaultCurrency) }
    var membersRaw by rememberSaveable { mutableStateOf(defaultDiners) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ledger_create_group_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.ledger_group_name_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = currency,
                    onValueChange = {
                        currency = it.uppercase().take(3)
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.ledger_base_currency_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = membersRaw,
                    onValueChange = { membersRaw = it },
                    label = { Text(stringResource(R.string.ledger_diners_label)) },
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
                        name.isBlank() -> errorMsg = context.getString(R.string.ledger_err_group_name)
                        !isSupported -> errorMsg = context.getString(R.string.ledger_err_currency)
                        else -> onCreate(name, code, membersRaw)
                    }
                },
            ) {
                Text(stringResource(R.string.action_create))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun AddMemberDialog(
    groupName: String,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    val context = LocalContext.current
    var memberName by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ledger_add_diner_title, groupName)) },
        text = {
            OutlinedTextField(
                value = memberName,
                onValueChange = {
                    memberName = it
                    errorMsg = null
                },
                label = { Text(stringResource(R.string.ledger_diner_name_label)) },
                singleLine = true,
                isError = errorMsg != null,
                supportingText = errorMsg?.let { msg -> { Text(msg) } },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (memberName.isBlank()) {
                        errorMsg = context.getString(R.string.ledger_err_diner_name)
                    } else {
                        onAdd(memberName)
                    }
                },
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
