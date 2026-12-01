package io.appfactory.splitledger.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.splitledger.data.preferences.UserSettings
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.data.repository.restoreFromBackupJson
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.platform.AccountAuthCapabilities
import io.appfactory.splitledger.platform.AccountAuthRepository
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.AuthResult
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.platform.CloudLedgerSyncRepository
import io.appfactory.splitledger.platform.DistributionInfo
import io.appfactory.splitledger.platform.EntitlementRepository
import io.appfactory.splitledger.platform.EntitlementSource
import io.appfactory.splitledger.platform.ShareFileHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val isFossFlavor: Boolean = DistributionInfo.IS_FOSS,
    val settings: UserSettings = UserSettings(),
    val authState: AuthState = AuthState.SignedOut,
    val authCapabilities: AccountAuthCapabilities = AccountAuthCapabilities(false, false, "", ""),
    val groupCount: Int = 0,
    val expenseCount: Int = 0,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val repository: LedgerRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudLedgerSyncRepository,
    @Suppress("unused")
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val isSyncing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            repository.snapshotFlow,
            entitlementRepository.tier,
            entitlementRepository.source,
            accountAuthRepository.authState,
            isSyncing,
        ) { snap, tier, source, auth, syncing ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                distributionChannel = DistributionInfo.CHANNEL,
                isFossFlavor = DistributionInfo.IS_FOSS,
                settings = snap.settings,
                authState = auth,
                authCapabilities = accountAuthRepository.capabilities,
                groupCount = snap.groups.size,
                expenseCount = snap.expenses.size,
                isSyncing = syncing,
            )
        }.combine(statusMessage) { state, msg ->
            state.copy(statusMessage = msg)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(authCapabilities = accountAuthRepository.capabilities),
        )

    fun toggleProPreview(enablePro: Boolean) {
        viewModelScope.launch {
            try {
                entitlementRepository.setPreviewTier(if (enablePro) AppTier.PRO else AppTier.FREE)
                statusMessage.value = if (enablePro) "Switched to Pro Vision Preview" else "Switched to Free Tier"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not update preview tier."
            }
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            try {
                repository.preferences.setDynamicColor(enabled)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not save theme preference."
            }
        }
    }

    fun setDefaultCurrency(code: String) {
        viewModelScope.launch {
            try {
                repository.preferences.setDefaultCurrency(code)
                statusMessage.value = "Default currency set to $code"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not save currency preference."
            }
        }
    }

    fun signInWithGoogle(activity: Activity?) {
        viewModelScope.launch {
            try {
                statusMessage.value =
                    when (val res = accountAuthRepository.signInWithGoogle(activity)) {
                        is AuthResult.Success -> "Signed in as ${res.user.displayName}"
                        AuthResult.Cancelled -> "Sign-in cancelled"
                        is AuthResult.Error -> res.message
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Sign-in failed."
            }
        }
    }

    fun signInPreviewProfile(
        displayName: String,
        email: String,
    ) {
        viewModelScope.launch {
            try {
                val res = accountAuthRepository.signInPreview(displayName, email)
                if (res is AuthResult.Success) {
                    statusMessage.value = "Active profile: ${res.user.displayName}"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not activate preview profile."
            }
        }
    }

    fun syncSnapshotNow() {
        viewModelScope.launch {
            isSyncing.value = true
            try {
                val backupJson = repository.buildBackupJson()
                val state = uiState.value
                val result =
                    cloudSyncRepository.syncSnapshot(state.authState, backupJson, state.expenseCount, state.groupCount)
                result.onSuccess { syncRes ->
                    accountAuthRepository.updateSyncTimestamp("${syncRes.summary} (${syncRes.destinationLabel})")
                    statusMessage.value = syncRes.summary
                }.onFailure { err ->
                    statusMessage.value = "Sync failed: ${err.message}"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Sync failed."
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try {
                accountAuthRepository.signOut()
                statusMessage.value = "Signed out — all local ledger data stays on device"
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Could not sign out."
            }
        }
    }

    fun runBackupAction(
        context: Context,
        exportCsv: Boolean = false,
        restoreUri: Uri? = null,
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            try {
                val msg = SettingsBackupHelper.execute(appContext, repository, exportCsv, restoreUri)
                if (msg != null) statusMessage.value = msg
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                statusMessage.value = "Backup action failed."
            }
        }
    }

    internal fun clearMessageInternal() {
        statusMessage.value = null
    }

    class Factory(
        private val repository: LedgerRepository,
        private val entitlementRepository: EntitlementRepository,
        private val accountAuthRepository: AccountAuthRepository,
        private val cloudSyncRepository: CloudLedgerSyncRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(
            modelClass: Class<T>,
            extras: CreationExtras,
        ): T = SettingsViewModel(
            repository,
            entitlementRepository,
            accountAuthRepository,
            cloudSyncRepository,
            extras.createSavedStateHandle(),
        ) as T
    }
}

fun SettingsViewModel.clearStatusMessage() = clearMessageInternal()

fun SettingsViewModel.exportJsonBackup(context: Context) = runBackupAction(context = context, exportCsv = false)

fun SettingsViewModel.exportAllCsv(context: Context) = runBackupAction(context = context, exportCsv = true)

fun SettingsViewModel.restoreBackupUri(
    context: Context,
    uri: Uri,
) = runBackupAction(context = context, restoreUri = uri)

private object SettingsBackupHelper {
    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
    private const val SENTINEL_TOO_LARGE = "__TOO_LARGE__"

    suspend fun execute(
        context: Context,
        repository: LedgerRepository,
        exportCsv: Boolean,
        restoreUri: Uri?,
    ): String? = if (restoreUri != null) {
        restoreFromUri(context, repository, restoreUri)
    } else {
        exportData(context, repository, exportCsv)
    }

    private suspend fun restoreFromUri(
        context: Context,
        repository: LedgerRepository,
        restoreUri: Uri,
    ): String {
        val raw =
            withContext(Dispatchers.IO) {
                readBoundedBackupText(context, restoreUri)
            }
        return when {
            raw == SENTINEL_TOO_LARGE -> "Selected backup file exceeds the 5 MB safety limit."
            raw.isNullOrBlank() -> "Could not read selected backup file."
            else ->
                repository.restoreFromBackupJson(raw).fold(
                    onSuccess = { count -> "Restored $count expense(s) from backup" },
                    onFailure = { err -> "Invalid backup JSON: ${err.message}" },
                )
        }
    }

    private suspend fun exportData(
        context: Context,
        repository: LedgerRepository,
        exportCsv: Boolean,
    ): String? {
        val raw = repository.buildBackupJson()
        if (exportCsv) {
            val csv =
                withContext(Dispatchers.Default) {
                    LedgerExportEngine.decodeBackupJson(raw).getOrNull()?.let { payload ->
                        LedgerExportEngine.exportExpensesCsv(
                            expenses = payload.expenses,
                            groupsById = payload.groups.associateBy { it.id },
                            membersById = payload.members.associateBy { it.id },
                        )
                    }
                }
            if (csv != null) {
                val file = ShareFileHelper.writeExportTextFile(context, "splitledger-all-expenses.csv", csv)
                ShareFileHelper.shareFile(context, file, "text/csv", "Export All Expenses CSV")
            }
        } else {
            val file = ShareFileHelper.writeExportTextFile(context, "splitledger-backup.json", raw)
            ShareFileHelper.shareFile(context, file, "application/json", "Export SplitLedger Backup JSON")
        }
        return null
    }

    private fun readBoundedBackupText(
        context: Context,
        uri: Uri,
    ): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(8 * 1024)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_BACKUP_BYTES) return@runCatching SENTINEL_TOO_LARGE
                out.write(buffer, 0, read)
            }
            out.toString(Charsets.UTF_8.name())
        }
    }.getOrNull()
}
