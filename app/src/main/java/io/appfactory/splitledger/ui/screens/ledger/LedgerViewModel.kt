package io.appfactory.splitledger.ui.screens.ledger

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.data.repository.LedgerSnapshot
import io.appfactory.splitledger.data.repository.SettlementInput
import io.appfactory.splitledger.data.repository.loadSampleTripDemo
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.domain.math.DebtSimplifier
import io.appfactory.splitledger.domain.math.GroupLedgerSummary
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.SettlementRecord
import io.appfactory.splitledger.domain.model.SuggestedTransfer
import io.appfactory.splitledger.platform.AccountAuthRepository
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.platform.DistributionInfo
import io.appfactory.splitledger.platform.EntitlementRepository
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

data class LedgerUiState(
    val isLoading: Boolean = true,
    val isFossFlavor: Boolean = DistributionInfo.IS_FOSS,
    val groups: List<LedgerGroup> = emptyList(),
    val activeGroup: LedgerGroup? = null,
    val isPersonalScope: Boolean = false,
    val activeMembers: List<LedgerMember> = emptyList(),
    val visibleExpenses: List<ExpenseRecord> = emptyList(),
    val hasAnyExpensesInSpace: Boolean = false,
    val settlements: List<SettlementRecord> = emptyList(),
    val summary: GroupLedgerSummary? = null,
    val selfNetMinor: Long = 0L,
    val personalMonthSpendMinor: Long = 0L,
    val personalOnlyMonthSpendMinor: Long = 0L,
    val defaultCurrency: String = "USD",
    val defaultTaxPercent: Int = 0,
    val defaultTipPercent: Int = 0,
    val searchQuery: String = "",
    val tier: AppTier = AppTier.FREE,
    val authState: AuthState = AuthState.SignedOut,
    val showSyncBanner: Boolean = true,
    val canUndoDelete: Boolean = false,
    val statusMessage: String? = null,
)

enum class LedgerExportKind { PNG_CARD, MARKDOWN, GROUP_CSV }

class LedgerViewModel(
    internal val repository: LedgerRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val searchQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_SEARCH_QUERY, "")
    private val personalScope: StateFlow<Boolean> = savedStateHandle.getStateFlow(KEY_PERSONAL_SCOPE, false)
    internal val deletedExpenseUndoCandidate = MutableStateFlow<ExpenseRecord?>(null)
    internal val statusMessage = MutableStateFlow<String?>(null)
    private var isSettling = false

    val uiState: StateFlow<LedgerUiState> =
        combine(
            repository.snapshotFlow,
            entitlementRepository.tier,
            accountAuthRepository.authState,
            searchQuery,
            personalScope,
        ) { snap, tier, auth, query, isPersonal ->
            LedgerStateAssembler.buildUiState(snap, tier, auth, query, isPersonal)
        }.combine(statusMessage) { state, msg ->
            state.copy(
                statusMessage = msg,
                canUndoDelete = deletedExpenseUndoCandidate.value != null,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LedgerUiState(),
        )

    init {
        viewModelScope.launch {
            try {
                repository.ensureDefaultSpace()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not initialize local ledger database."
            }
        }
    }

    fun selectSpace(groupId: Long?) {
        if (groupId == null) {
            savedStateHandle[KEY_PERSONAL_SCOPE] = true
        } else {
            savedStateHandle[KEY_PERSONAL_SCOPE] = false
            viewModelScope.launch {
                try {
                    repository.preferences.setActiveGroupId(groupId)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    statusMessage.value = "Could not switch ledger space."
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }

    fun dismissSyncBanner() {
        viewModelScope.launch {
            try {
                repository.preferences.setSyncBannerDismissed(true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not update sync banner preference."
            }
        }
    }

    fun createGroup(
        name: String,
        baseCurrency: String,
        memberNamesRaw: String,
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        val upperCode = baseCurrency.trim().uppercase()
        val validCurrency =
            CurrencyCatalog.currencies.firstOrNull { it.code == upperCode }?.code
                ?: uiState.value.defaultCurrency
        viewModelScope.launch {
            try {
                val names = memberNamesRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val finalNames = if (names.isEmpty()) listOf("You", "Friend") else names
                repository.createGroup(trimmedName, validCurrency, finalNames)
                savedStateHandle[KEY_PERSONAL_SCOPE] = false
                statusMessage.value = "Created ledger \"$trimmedName\" ($validCurrency)"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not create group ledger."
            }
        }
    }

    fun addMemberToActiveGroup(name: String) {
        val groupId = uiState.value.activeGroup?.id ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                repository.addMember(groupId, name)
                statusMessage.value = "Added ${name.trim()} to ${uiState.value.activeGroup?.name}"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not add diner."
            }
        }
    }

    fun saveExpense(record: ExpenseRecord) {
        viewModelScope.launch {
            try {
                repository.saveExpense(record)
                statusMessage.value = "Saved \"${record.title}\""
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not save expense."
            }
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            try {
                val removed = repository.deleteExpense(expenseId)
                deletedExpenseUndoCandidate.value = removed
                statusMessage.value =
                    if (removed != null) {
                        "Removed \"${removed.title}\""
                    } else {
                        "Removed expense entry"
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not remove expense."
            }
        }
    }

    fun settleTransfer(transfer: SuggestedTransfer) {
        if (isSettling) return
        val groupId = uiState.value.activeGroup?.id ?: return
        isSettling = true
        viewModelScope.launch {
            try {
                repository.recordSettlement(
                    SettlementInput(
                        groupId = groupId,
                        fromMemberId = transfer.fromMemberId,
                        toMemberId = transfer.toMemberId,
                        amountMinor = transfer.amountMinor,
                        currencyCode = transfer.currencyCode,
                    ),
                )
                statusMessage.value = "Marked settlement complete"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not record settlement."
            } finally {
                isSettling = false
            }
        }
    }

    fun loadSampleTripDemo() {
        viewModelScope.launch {
            try {
                repository.loadSampleTripDemo()
                savedStateHandle[KEY_PERSONAL_SCOPE] = false
                statusMessage.value = "Loaded Tokyo Autumn Trip sample ledger"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not load sample trip."
            }
        }
    }

    fun export(
        context: Context,
        kind: LedgerExportKind,
        expense: ExpenseRecord? = null,
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                LedgerExportRunner.run(appContext, uiState.value, kind, expense)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Export could not be completed."
            }
        }
    }

    class Factory(
        private val repository: LedgerRepository,
        private val entitlementRepository: EntitlementRepository,
        private val accountAuthRepository: AccountAuthRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T = LedgerViewModel(
            repository,
            entitlementRepository,
            accountAuthRepository,
            extras.createSavedStateHandle(),
        ) as T
    }

    companion object {
        private const val KEY_SEARCH_QUERY = "ledger_search_query"
        private const val KEY_PERSONAL_SCOPE = "ledger_personal_scope"
    }
}

fun LedgerViewModel.clearStatusMessage() {
    statusMessage.value = null
    deletedExpenseUndoCandidate.value = null
}

fun LedgerViewModel.restoreLastDeletedExpense() {
    val candidate = deletedExpenseUndoCandidate.value ?: return
    deletedExpenseUndoCandidate.value = null
    viewModelScope.launch {
        try {
            repository.saveExpense(candidate.copy(id = 0L))
            statusMessage.value = "Restored \"${candidate.title}\""
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            statusMessage.value = "Could not restore deleted expense."
        }
    }
}

private object LedgerStateAssembler {
    fun buildUiState(
        snap: LedgerSnapshot,
        tier: AppTier,
        auth: AuthState,
        query: String,
        isPersonal: Boolean,
    ): LedgerUiState {
        val activeGroup =
            if (isPersonal) {
                null
            } else {
                snap.groups.firstOrNull { it.id == snap.settings.activeGroupId } ?: snap.groups.firstOrNull()
            }
        val activeMembers =
            if (activeGroup != null) snap.members.filter { it.groupId == activeGroup.id } else snap.members
        val scopedExpenses =
            if (isPersonal) {
                snap.expenses.filter { it.groupId == null }
            } else {
                snap.expenses.filter { it.groupId == activeGroup?.id }
            }

        val filtered = filterExpenses(scopedExpenses, query)
        val groupSettlements =
            if (activeGroup != null) snap.settlements.filter { it.groupId == activeGroup.id } else emptyList()
        val summary =
            activeGroup?.let {
                DebtSimplifier.summarizeGroup(
                    activeMembers,
                    scopedExpenses,
                    groupSettlements,
                    it.baseCurrency,
                    snap.customRates,
                )
            }
        val selfId = activeMembers.firstOrNull { it.isSelf }?.id ?: activeMembers.firstOrNull()?.id
        val selfNet = summary?.balances?.firstOrNull { it.memberId == selfId }?.netMinor ?: 0L

        return LedgerUiState(
            isLoading = false,
            isFossFlavor = DistributionInfo.IS_FOSS,
            groups = snap.groups,
            activeGroup = activeGroup,
            isPersonalScope = isPersonal,
            activeMembers = activeMembers,
            visibleExpenses = filtered,
            hasAnyExpensesInSpace = scopedExpenses.isNotEmpty(),
            settlements = groupSettlements,
            summary = summary,
            selfNetMinor = selfNet,
            personalMonthSpendMinor = computeMonthSpend(snap, personalOnly = false),
            personalOnlyMonthSpendMinor = computeMonthSpend(snap, personalOnly = true),
            defaultCurrency = snap.settings.defaultCurrency,
            defaultTaxPercent = snap.settings.defaultTaxPercent,
            defaultTipPercent = snap.settings.defaultTipPercent,
            searchQuery = query,
            tier = tier,
            authState = auth,
            showSyncBanner = auth is AuthState.SignedOut && !snap.settings.syncBannerDismissed,
        )
    }

    private fun filterExpenses(
        expenses: List<ExpenseRecord>,
        query: String,
    ): List<ExpenseRecord> = if (query.isBlank()) {
        expenses
    } else {
        val q = query.trim().lowercase()
        expenses.filter { exp ->
            exp.title.lowercase().contains(q) ||
                exp.merchantNormalized.lowercase().contains(q) ||
                exp.category.displayName.lowercase().contains(q)
        }
    }

    private fun computeMonthSpend(
        snap: LedgerSnapshot,
        personalOnly: Boolean,
    ): Long {
        val monthStart = LedgerRepository.monthStartMillis()
        return snap.expenses
            .filter { exp ->
                exp.occurredAtMs >= monthStart && (!personalOnly || exp.groupId == null)
            }
            .sumOf { exp ->
                CurrencyCatalog.convertMinor(
                    exp.totalMinor,
                    exp.currencyCode,
                    snap.settings.defaultCurrency,
                    snap.customRates,
                )
            }
    }
}

private object LedgerExportRunner {
    suspend fun run(
        context: Context,
        state: LedgerUiState,
        kind: LedgerExportKind,
        expense: ExpenseRecord?,
    ) {
        val membersById = state.activeMembers.associateBy { it.id }
        when (kind) {
            LedgerExportKind.PNG_CARD -> {
                val target = expense ?: return
                val groupName = state.groups.firstOrNull { it.id == target.groupId }?.name ?: "Personal"
                val file = SplitCardRenderer.renderExpenseCardPng(context, target, membersById, groupName)
                ShareFileHelper.shareFile(context, file, "image/png", "Share Receipt Split Card")
            }
            LedgerExportKind.MARKDOWN -> {
                val target = expense ?: return
                val md = LedgerExportEngine.exportExpenseMarkdown(target, membersById)
                ShareFileHelper.sharePlainText(context, md, "SplitLedger — ${target.title}", "Share Markdown Summary")
            }
            LedgerExportKind.GROUP_CSV -> {
                val csv =
                    withContext(Dispatchers.Default) {
                        LedgerExportEngine.exportExpensesCsv(
                            expenses = state.visibleExpenses,
                            groupsById = state.groups.associateBy { it.id },
                            membersById = membersById,
                        )
                    }
                val file = ShareFileHelper.writeExportTextFile(context, "splitledger-expenses.csv", csv)
                ShareFileHelper.shareFile(context, file, "text/csv", "Export CSV")
            }
        }
    }
}
