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
import io.appfactory.splitledger.BuildConfig
import io.appfactory.splitledger.R
import io.appfactory.splitledger.data.preferences.AppThemeMode
import io.appfactory.splitledger.data.preferences.UserSettings
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.data.repository.buildBackupJson
import io.appfactory.splitledger.data.repository.buildCompactBackupJson
import io.appfactory.splitledger.data.repository.clearTransientCaches
import io.appfactory.splitledger.data.repository.restoreFromBackupJson
import io.appfactory.splitledger.domain.export.LedgerExportEngine
import io.appfactory.splitledger.platform.AccountAuthCapabilities
import io.appfactory.splitledger.platform.AccountAuthRepository
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.AuthProviderKind
import io.appfactory.splitledger.platform.AuthResult
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.platform.CloudLedgerSyncRepository
import io.appfactory.splitledger.platform.DeleteAccountResult
import io.appfactory.splitledger.platform.DistributionInfo
import io.appfactory.splitledger.platform.EntitlementRepository
import io.appfactory.splitledger.platform.EntitlementSource
import io.appfactory.splitledger.platform.ShareFileHelper
import io.appfactory.splitledger.ui.LocalizedText
import io.appfactory.splitledger.ui.TextArg
import io.appfactory.splitledger.ui.localizedText
import io.appfactory.splitledger.ui.screens.subscription.BillingPlanOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

sealed interface DeleteAccountDialogState {
    data object Hidden : DeleteAccountDialogState

    data object StepOneExplain : DeleteAccountDialogState

    data object StepTwoConfirm : DeleteAccountDialogState

    data class RequiresReauth(
        val providerKind: AuthProviderKind,
        val email: String,
        val errorMessage: String? = null,
        val isSubmitting: Boolean = false,
    ) : DeleteAccountDialogState

    data object Deleting : DeleteAccountDialogState
}

sealed interface SettingsPrefAction {
    data class SetThemeMode(val mode: AppThemeMode) : SettingsPrefAction

    data class SetDynamicColor(val enabled: Boolean) : SettingsPrefAction

    data class SetHapticsEnabled(val enabled: Boolean) : SettingsPrefAction

    data class SetDefaultCurrency(val code: String) : SettingsPrefAction

    data class SetDefaultTipPercent(val percent: Int) : SettingsPrefAction

    data class SetDefaultTaxPercent(val percent: Int) : SettingsPrefAction

    data object ClearTransientCache : SettingsPrefAction
}

sealed interface SettingsAuthAction {
    data class SignInGoogle(val activity: Activity?) : SettingsAuthAction

    data class SignInEmail(val email: String, val password: String) : SettingsAuthAction

    data class CreateAccount(val displayName: String, val email: String, val password: String) : SettingsAuthAction

    data class SendPasswordReset(val email: String) : SettingsAuthAction

    data class SignInPreview(val displayName: String, val email: String) : SettingsAuthAction

    data object ClearAuthError : SettingsAuthAction

    data object SyncNow : SettingsAuthAction

    data object SignOut : SettingsAuthAction
}

sealed interface DeleteAccountAction {
    data object Start : DeleteAccountAction

    data object AdvanceToConfirm : DeleteAccountAction

    data object ConfirmDelete : DeleteAccountAction

    data class ReauthGoogle(val activity: Activity?) : DeleteAccountAction

    data class ReauthPassword(val password: String) : DeleteAccountAction

    data object Dismiss : DeleteAccountAction
}

private data class SettingsExtraState(
    val isSyncing: Boolean = false,
    val authBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val statusMessage: String? = null,
    val statusText: LocalizedText? = null,
    val deleteDialogState: DeleteAccountDialogState = DeleteAccountDialogState.Hidden,
)

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val distributionChannel: String = DistributionInfo.CHANNEL,
    val isFossFlavor: Boolean = DistributionInfo.IS_FOSS,
    val appVersionLabel: String = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    val settings: UserSettings = UserSettings(),
    val authState: AuthState = AuthState.SignedOut,
    val authCapabilities: AccountAuthCapabilities =
        AccountAuthCapabilities(supportsGoogleSignIn = false, modeTitle = "", modeDescription = ""),
    val groupCount: Int = 0,
    val expenseCount: Int = 0,
    val isSyncing: Boolean = false,
    val authBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val statusMessage: String? = null,
    val statusText: LocalizedText? = null,
    val deleteDialogState: DeleteAccountDialogState = DeleteAccountDialogState.Hidden,
)

@Suppress("TooManyFunctions")
class SettingsViewModel(
    private val repository: LedgerRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val cloudSyncRepository: CloudLedgerSyncRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val extraState =
        MutableStateFlow(
            SettingsExtraState(
                deleteDialogState = restoreDeleteDialogState(savedStateHandle),
            ),
        )

    private fun updateDeleteDialogState(state: DeleteAccountDialogState) {
        saveDeleteDialogState(savedStateHandle, state)
        extraState.update { it.copy(deleteDialogState = state) }
    }

    val uiState: StateFlow<SettingsUiState> =
        combine(
            repository.snapshotFlow,
            entitlementRepository.tier,
            entitlementRepository.source,
            accountAuthRepository.authState,
            extraState,
        ) { snap, tier, source, auth, extra ->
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
                isSyncing = extra.isSyncing,
                authBusy = extra.authBusy,
                authErrorMessage = extra.authErrorMessage,
                statusMessage = extra.statusMessage,
                statusText = extra.statusText,
                deleteDialogState = extra.deleteDialogState,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(authCapabilities = accountAuthRepository.capabilities),
        )

    fun toggleProPreview(enablePro: Boolean) {
        viewModelScope.launch {
            runCatchingCancellable {
                entitlementRepository.setPreviewTier(if (enablePro) AppTier.PRO else AppTier.FREE)
                if (enablePro) {
                    setStatus("Switched to SplitLedger Pro preview", R.string.msg_settings_pro_on)
                } else {
                    setStatus("Switched to SplitLedger Free", R.string.msg_settings_pro_off)
                }
            } ?: setStatus("Could not update subscription preview.", R.string.msg_settings_preview_error)
        }
    }

    fun selectUpgradePlan(plan: BillingPlanOption) {
        if (!entitlementRepository.isBillingLive) {
            toggleProPreview(true)
            return
        }
        viewModelScope.launch {
            setStatus(
                "Play Billing purchase flow for ${plan.title} is starting soon.",
                R.string.msg_settings_billing_soon,
                TextArg.Res(plan.titleRes),
            )
        }
    }

    fun refreshPurchases() {
        viewModelScope.launch {
            runCatchingCancellable {
                entitlementRepository.refreshEntitlements()
                val isPro = entitlementRepository.tier.value == AppTier.PRO
                if (isPro) {
                    setStatus("SplitLedger Pro entitlement active.", R.string.msg_settings_pro_active)
                } else {
                    setStatus("No prior Play purchase found — Free plan active.", R.string.msg_settings_free_active)
                }
            } ?: setStatus("Could not refresh purchases right now.", R.string.msg_settings_refresh_error)
        }
    }

    fun onPreferenceAction(action: SettingsPrefAction) {
        viewModelScope.launch {
            runCatchingCancellable {
                when (action) {
                    is SettingsPrefAction.SetThemeMode -> repository.preferences.setThemeMode(action.mode)
                    is SettingsPrefAction.SetDynamicColor -> repository.preferences.setDynamicColor(action.enabled)
                    is SettingsPrefAction.SetHapticsEnabled -> repository.preferences.setHapticsEnabled(action.enabled)
                    is SettingsPrefAction.SetDefaultCurrency -> {
                        repository.preferences.setDefaultCurrency(action.code)
                        setStatus(
                            "Default currency set to ${action.code}",
                            R.string.msg_settings_currency_set,
                            TextArg.Raw(action.code),
                        )
                    }
                    is SettingsPrefAction.SetDefaultTipPercent ->
                        repository.preferences.setDefaultTipPercent(action.percent)
                    is SettingsPrefAction.SetDefaultTaxPercent ->
                        repository.preferences.setDefaultTaxPercent(action.percent)
                    SettingsPrefAction.ClearTransientCache -> {
                        val summary = repository.clearTransientCaches()
                        val mb = String.format(Locale.US, "%.2f", summary.freedBytes / (1024f * 1024f))
                        if (summary.deletedFiles == 0) {
                            setStatus("Temporary cache is already clean.", R.string.msg_settings_cache_clean)
                        } else {
                            setStatus(
                                "Cleared ${summary.deletedFiles} cached file(s) ($mb MB freed).",
                                R.string.msg_settings_cache_cleared,
                                TextArg.Raw(summary.deletedFiles),
                                TextArg.Raw(mb),
                            )
                        }
                    }
                }
            } ?: setStatus("Could not update preference.", R.string.msg_settings_pref_error)
        }
    }

    fun onAuthAction(action: SettingsAuthAction) {
        viewModelScope.launch {
            when (action) {
                SettingsAuthAction.ClearAuthError -> extraState.update { it.copy(authErrorMessage = null) }
                SettingsAuthAction.SyncNow -> syncSnapshotInternal()
                SettingsAuthAction.SignOut -> signOutInternal()
                is SettingsAuthAction.SendPasswordReset -> sendResetInternal(action.email)
                is SettingsAuthAction.SignInGoogle ->
                    handleAuthSubmission { accountAuthRepository.signInWithGoogle(action.activity) }
                is SettingsAuthAction.SignInEmail ->
                    handleAuthSubmission { accountAuthRepository.signInWithEmail(action.email, action.password) }
                is SettingsAuthAction.CreateAccount ->
                    handleAuthSubmission {
                        accountAuthRepository.createAccountWithEmail(
                            action.displayName,
                            action.email,
                            action.password,
                        )
                    }
                is SettingsAuthAction.SignInPreview ->
                    handleAuthSubmission { accountAuthRepository.signInPreview(action.displayName, action.email) }
            }
        }
    }

    fun onDeleteAccountAction(action: DeleteAccountAction) {
        when (action) {
            DeleteAccountAction.Start -> updateDeleteDialogState(DeleteAccountDialogState.StepOneExplain)
            DeleteAccountAction.AdvanceToConfirm -> updateDeleteDialogState(DeleteAccountDialogState.StepTwoConfirm)
            DeleteAccountAction.Dismiss -> updateDeleteDialogState(DeleteAccountDialogState.Hidden)
            DeleteAccountAction.ConfirmDelete -> viewModelScope.launch { executeAccountDeletion() }
            is DeleteAccountAction.ReauthGoogle ->
                viewModelScope.launch {
                    reauthAndDelete { accountAuthRepository.reauthenticateWithGoogle(action.activity) }
                }
            is DeleteAccountAction.ReauthPassword ->
                viewModelScope.launch {
                    reauthAndDelete { accountAuthRepository.reauthenticateWithPassword(action.password) }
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
            runCatchingCancellable {
                val payload = SettingsBackupHelper.execute(appContext, repository, exportCsv, restoreUri)
                if (payload != null) setStatus(payload.first, payload.second)
            } ?: setStatus("Backup action failed.", R.string.msg_settings_backup_error)
        }
    }

    internal fun clearMessageInternal() {
        extraState.update { it.copy(statusMessage = null, statusText = null) }
    }

    private suspend fun handleAuthSubmission(block: suspend () -> AuthResult) {
        extraState.update { it.copy(authBusy = true, authErrorMessage = null) }
        try {
            when (val res = block()) {
                is AuthResult.Success ->
                    extraState.update {
                        it.copy(
                            authBusy = false,
                            authErrorMessage = null,
                            statusMessage = "Signed in as ${res.user.displayName}",
                            statusText =
                            localizedText(
                                R.string.msg_settings_signed_in,
                                TextArg.Raw(res.user.displayName),
                            ),
                        )
                    }
                AuthResult.Cancelled ->
                    extraState.update {
                        it.copy(
                            authBusy = false,
                            statusMessage = "Sign-in cancelled.",
                            statusText = localizedText(R.string.msg_settings_signin_cancelled),
                        )
                    }
                is AuthResult.Error ->
                    extraState.update {
                        it.copy(authBusy = false, authErrorMessage = res.message)
                    }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            extraState.update {
                it.copy(authBusy = false, authErrorMessage = "Authentication failed. Please try again.")
            }
        } finally {
            extraState.update { it.copy(authBusy = false) }
        }
    }

    private suspend fun sendResetInternal(email: String) {
        extraState.update { it.copy(authBusy = true, authErrorMessage = null) }
        try {
            accountAuthRepository.sendPasswordResetEmail(email)
                .onSuccess { msg ->
                    extraState.update { it.copy(authBusy = false, statusMessage = msg, statusText = null) }
                }
                .onFailure { err ->
                    extraState.update {
                        it.copy(
                            authBusy = false,
                            authErrorMessage = err.message ?: "Could not send password reset email.",
                        )
                    }
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            extraState.update {
                it.copy(authBusy = false, authErrorMessage = "Could not send password reset email.")
            }
        }
    }

    private suspend fun syncSnapshotInternal() {
        extraState.update { it.copy(isSyncing = true) }
        try {
            val backupJson = repository.buildCompactBackupJson()
            val state = uiState.value
            val result =
                cloudSyncRepository.syncSnapshot(state.authState, backupJson, state.expenseCount, state.groupCount)
            result.onSuccess { syncRes ->
                accountAuthRepository.updateSyncTimestamp("${syncRes.summary} (${syncRes.destinationLabel})")
                extraState.update { it.copy(statusMessage = syncRes.summary, statusText = null) }
            }.onFailure { err ->
                val detail = err.message ?: "Please check your connection."
                setStatus(
                    "Sync failed: $detail",
                    R.string.msg_settings_sync_failed,
                    TextArg.Raw(detail),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            setStatus(
                "Sync failed. Your local ledger remains intact.",
                R.string.msg_settings_sync_failed_offline,
            )
        } finally {
            extraState.update { it.copy(isSyncing = false) }
        }
    }

    private suspend fun signOutInternal() {
        runCatchingCancellable {
            accountAuthRepository.signOut()
            setStatus(
                "Logged out — all local ledger data stays safe on your device.",
                R.string.msg_settings_logged_out,
            )
        } ?: setStatus("Could not log out.", R.string.msg_settings_logout_error)
    }

    private suspend fun executeAccountDeletion() {
        updateDeleteDialogState(DeleteAccountDialogState.Deleting)
        val result =
            try {
                accountAuthRepository.deleteAccount { uid ->
                    cloudSyncRepository.deleteCloudBackup(uid)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                DeleteAccountResult.Error("Could not delete account. Please try again.")
            }
        when (result) {
            DeleteAccountResult.Success -> {
                saveDeleteDialogState(savedStateHandle, DeleteAccountDialogState.Hidden)
                extraState.update {
                    it.copy(
                        deleteDialogState = DeleteAccountDialogState.Hidden,
                        statusMessage = "Account & cloud backup deleted. Local ledger data stays on this device.",
                        statusText = localizedText(R.string.msg_settings_account_deleted),
                    )
                }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                updateDeleteDialogState(
                    DeleteAccountDialogState.RequiresReauth(
                        providerKind = result.providerKind,
                        email = result.email,
                        errorMessage = result.message,
                    ),
                )
            }
            is DeleteAccountResult.Error -> {
                saveDeleteDialogState(savedStateHandle, DeleteAccountDialogState.Hidden)
                extraState.update {
                    it.copy(
                        deleteDialogState = DeleteAccountDialogState.Hidden,
                        statusMessage = result.message,
                        statusText = null,
                    )
                }
            }
        }
    }

    private suspend fun reauthAndDelete(reauthBlock: suspend () -> AuthResult) {
        val currentReauth = extraState.value.deleteDialogState as? DeleteAccountDialogState.RequiresReauth ?: return
        updateDeleteDialogState(currentReauth.copy(isSubmitting = true, errorMessage = null))
        val res =
            try {
                reauthBlock()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AuthResult.Error("Verification failed. Please try again.")
            }
        when (res) {
            is AuthResult.Success -> executeAccountDeletion()
            AuthResult.Cancelled ->
                updateDeleteDialogState(
                    currentReauth.copy(
                        isSubmitting = false,
                        errorMessage = "Verification cancelled.",
                    ),
                )
            is AuthResult.Error ->
                updateDeleteDialogState(
                    currentReauth.copy(
                        isSubmitting = false,
                        errorMessage = res.message,
                    ),
                )
        }
    }

    private fun setStatus(
        message: String,
        resId: Int,
        arg1: TextArg? = null,
        arg2: TextArg? = null,
    ) {
        extraState.update {
            it.copy(
                statusMessage = message,
                statusText = localizedText(resId, arg1, arg2),
            )
        }
    }

    private fun setStatus(
        message: String,
        text: LocalizedText,
    ) {
        extraState.update { it.copy(statusMessage = message, statusText = text) }
    }

    private suspend inline fun runCatchingCancellable(crossinline block: suspend () -> Unit): Unit? = try {
        block()
        Unit
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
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

    private companion object {
        const val KEY_DELETE_STEP = "settings_delete_step"
        const val KEY_REAUTH_PROVIDER = "settings_reauth_provider"
        const val KEY_REAUTH_EMAIL = "settings_reauth_email"
        const val KEY_REAUTH_ERROR = "settings_reauth_error"

        fun saveDeleteDialogState(
            handle: SavedStateHandle,
            state: DeleteAccountDialogState,
        ) {
            when (state) {
                DeleteAccountDialogState.Hidden -> handle[KEY_DELETE_STEP] = "HIDDEN"
                DeleteAccountDialogState.StepOneExplain -> handle[KEY_DELETE_STEP] = "STEP1"
                DeleteAccountDialogState.StepTwoConfirm -> handle[KEY_DELETE_STEP] = "STEP2"
                DeleteAccountDialogState.Deleting -> handle[KEY_DELETE_STEP] = "STEP2"
                is DeleteAccountDialogState.RequiresReauth -> {
                    handle[KEY_DELETE_STEP] = "REAUTH"
                    handle[KEY_REAUTH_PROVIDER] = state.providerKind.name
                    handle[KEY_REAUTH_EMAIL] = state.email.take(256)
                    handle[KEY_REAUTH_ERROR] = state.errorMessage?.take(256)
                }
            }
        }

        fun restoreDeleteDialogState(handle: SavedStateHandle): DeleteAccountDialogState {
            val step = handle.get<String>(KEY_DELETE_STEP)
            return when (step) {
                "STEP1" -> DeleteAccountDialogState.StepOneExplain
                "STEP2" -> DeleteAccountDialogState.StepTwoConfirm
                "REAUTH" -> {
                    val provName = handle.get<String>(KEY_REAUTH_PROVIDER)
                    val prov =
                        runCatching { AuthProviderKind.valueOf(provName.orEmpty()) }
                            .getOrDefault(AuthProviderKind.EMAIL)
                    DeleteAccountDialogState.RequiresReauth(
                        providerKind = prov,
                        email = handle.get<String>(KEY_REAUTH_EMAIL).orEmpty(),
                        errorMessage = handle.get<String>(KEY_REAUTH_ERROR),
                    )
                }
                else -> DeleteAccountDialogState.Hidden
            }
        }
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
    ): Pair<String, LocalizedText>? = if (restoreUri != null) {
        restoreFromUri(context, repository, restoreUri)
    } else {
        exportData(context, repository, exportCsv)
        null
    }

    private suspend fun restoreFromUri(
        context: Context,
        repository: LedgerRepository,
        restoreUri: Uri,
    ): Pair<String, LocalizedText> {
        val raw =
            withContext(Dispatchers.IO) {
                readBoundedBackupText(context, restoreUri)
            }
        return when {
            raw == SENTINEL_TOO_LARGE ->
                "Selected backup file exceeds the 5 MB safety limit." to
                    localizedText(R.string.msg_settings_backup_too_large)
            raw.isNullOrBlank() ->
                "Could not read selected backup file." to
                    localizedText(R.string.msg_settings_backup_unreadable)
            else ->
                repository.restoreFromBackupJson(raw).fold(
                    onSuccess = { count ->
                        "Restored $count expense(s) from backup" to
                            localizedText(R.string.msg_settings_backup_restored, TextArg.Raw(count))
                    },
                    onFailure = { err ->
                        val msg = err.message.orEmpty()
                        "Invalid backup JSON: $msg" to
                            localizedText(R.string.msg_settings_backup_invalid, TextArg.Raw(msg))
                    },
                )
        }
    }

    private suspend fun exportData(
        context: Context,
        repository: LedgerRepository,
        exportCsv: Boolean,
    ) {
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
