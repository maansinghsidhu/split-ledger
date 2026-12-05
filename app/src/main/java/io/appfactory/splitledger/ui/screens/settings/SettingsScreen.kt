package io.appfactory.splitledger.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.splitledger.R
import io.appfactory.splitledger.platform.AppLocaleManager
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.ui.authProviderLabelRes
import io.appfactory.splitledger.ui.components.SwissLedgerSectionHeader
import io.appfactory.splitledger.ui.components.TierBadgePill
import io.appfactory.splitledger.ui.resolveLocalizedText
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenProPreviewSheet: () -> Unit,
    onOpenAuthScreen: () -> Unit = {},
    onOpenPrivacyPolicy: (() -> Unit)? = null,
    onOpenTermsOfService: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContext = context.applicationContext
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    var showPreviewLoginDialog by rememberSaveable { mutableStateOf(false) }
    var showCurrencyPicker by rememberSaveable { mutableStateOf(false) }
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }
    var showLocalPrivacySheet by rememberSaveable { mutableStateOf(false) }
    var showLocalTermsSheet by rememberSaveable { mutableStateOf(false) }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.restoreBackupUri(appContext, uri)
        }

    LaunchedEffect(state.statusMessage, state.statusText) {
        val msg = context.resolveLocalizedText(state.statusText, state.statusMessage) ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    SettingsDialogsHost(
        state = state,
        activity = activity,
        viewModel = viewModel,
        showPreviewLoginDialog = showPreviewLoginDialog,
        onDismissPreviewLogin = { showPreviewLoginDialog = false },
        showCurrencyPicker = showCurrencyPicker,
        onDismissCurrencyPicker = { showCurrencyPicker = false },
        showLanguagePicker = showLanguagePicker,
        onDismissLanguagePicker = { showLanguagePicker = false },
        showLogoutDialog = showLogoutDialog,
        onDismissLogoutDialog = { showLogoutDialog = false },
        showClearCacheDialog = showClearCacheDialog,
        onDismissClearCacheDialog = { showClearCacheDialog = false },
        showLicensesDialog = showLicensesDialog,
        onDismissLicensesDialog = { showLicensesDialog = false },
        showLocalPrivacySheet = showLocalPrivacySheet,
        onDismissLocalPrivacySheet = { showLocalPrivacySheet = false },
        showLocalTermsSheet = showLocalTermsSheet,
        onDismissLocalTermsSheet = { showLocalTermsSheet = false },
    )

    SettingsMainLazyList(
        modifier = modifier,
        context = context,
        appContext = appContext,
        activity = activity,
        state = state,
        viewModel = viewModel,
        onOpenProPreviewSheet = onOpenProPreviewSheet,
        onOpenAuthScreen = onOpenAuthScreen,
        onOpenPrivacyPolicy = {
            if (onOpenPrivacyPolicy != null) onOpenPrivacyPolicy() else showLocalPrivacySheet = true
        },
        onOpenTermsOfService = {
            if (onOpenTermsOfService != null) onOpenTermsOfService() else showLocalTermsSheet = true
        },
        onOpenPreviewLogin = { showPreviewLoginDialog = true },
        onOpenCurrencyPicker = { showCurrencyPicker = true },
        onOpenLanguagePicker = { showLanguagePicker = true },
        onOpenLogout = { showLogoutDialog = true },
        onRestoreBackup = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
        onOpenClearCache = { showClearCacheDialog = true },
        onOpenLicenses = { showLicensesDialog = true },
        onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
    )
}

@Composable
private fun SettingsMainLazyList(
    modifier: Modifier,
    context: Context,
    appContext: Context,
    activity: Activity?,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onOpenProPreviewSheet: () -> Unit,
    onOpenAuthScreen: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onOpenPreviewLogin: () -> Unit,
    onOpenCurrencyPicker: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenLogout: () -> Unit,
    onRestoreBackup: () -> Unit,
    onOpenClearCache: () -> Unit,
    onOpenLicenses: () -> Unit,
    onNotify: (String) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SwissLedgerSectionHeader(
                eyebrow = stringResource(R.string.settings_eyebrow),
                title = stringResource(R.string.settings_title),
                trailing = { TierBadgePill(tier = state.tier) },
            )
        }
        item {
            AccountAndSyncCard(
                state = state,
                onOpenAuth = { if (state.isFossFlavor) onOpenPreviewLogin() else onOpenAuthScreen() },
                onQuickGoogleSignIn = { viewModel.onAuthAction(SettingsAuthAction.SignInGoogle(activity)) },
                onSyncNow = { viewModel.onAuthAction(SettingsAuthAction.SyncNow) },
                onRequestLogout = onOpenLogout,
                onRequestDeleteAccount = { viewModel.onDeleteAccountAction(DeleteAccountAction.Start) },
            )
        }
        item {
            SubscriptionPlanSummaryCard(
                state = state,
                onOpenSubscription = onOpenProPreviewSheet,
                onRestorePurchases = viewModel::refreshPurchases,
            )
        }
        item {
            PreferencesCard(
                state = state,
                onPrefAction = viewModel::onPreferenceAction,
                onOpenCurrencyPicker = onOpenCurrencyPicker,
            )
        }
        item {
            LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
        }
        item {
            DataAndPrivacyCard(
                onExportJson = { viewModel.exportJsonBackup(appContext) },
                onRestoreJson = onRestoreBackup,
                onExportCsv = { viewModel.exportAllCsv(appContext) },
                onClearCache = onOpenClearCache,
                onOpenPrivacyPolicy = onOpenPrivacyPolicy,
                onOpenTerms = onOpenTermsOfService,
            )
        }
        item {
            AboutAndGrowthCard(
                context = context,
                state = state,
                onOpenLicenses = onOpenLicenses,
                onNotify = onNotify,
            )
        }
        item {
            DeveloperPreviewAccordionCard(
                state = state,
                onToggleProPreview = viewModel::toggleProPreview,
                onActivateDemoProfile = onOpenPreviewLogin,
            )
        }
    }
}

@Composable
private fun SettingsDialogsHost(
    state: SettingsUiState,
    activity: Activity?,
    viewModel: SettingsViewModel,
    showPreviewLoginDialog: Boolean,
    onDismissPreviewLogin: () -> Unit,
    showCurrencyPicker: Boolean,
    onDismissCurrencyPicker: () -> Unit,
    showLanguagePicker: Boolean,
    onDismissLanguagePicker: () -> Unit,
    showLogoutDialog: Boolean,
    onDismissLogoutDialog: () -> Unit,
    showClearCacheDialog: Boolean,
    onDismissClearCacheDialog: () -> Unit,
    showLicensesDialog: Boolean,
    onDismissLicensesDialog: () -> Unit,
    showLocalPrivacySheet: Boolean,
    onDismissLocalPrivacySheet: () -> Unit,
    showLocalTermsSheet: Boolean,
    onDismissLocalTermsSheet: () -> Unit,
) {
    if (showPreviewLoginDialog) {
        CustomPreviewAccountDialog(
            isFoss = state.isFossFlavor,
            onDismiss = onDismissPreviewLogin,
            onConfirm = { name, email ->
                viewModel.onAuthAction(SettingsAuthAction.SignInPreview(name, email))
                onDismissPreviewLogin()
            },
        )
    }
    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selectedCode = state.settings.defaultCurrency,
            title = stringResource(R.string.settings_default_currency_title),
            onSelect = { viewModel.onPreferenceAction(SettingsPrefAction.SetDefaultCurrency(it)) },
            onDismiss = onDismissCurrencyPicker,
        )
    }
    if (showLanguagePicker) {
        LanguagePickerDialog(onDismiss = onDismissLanguagePicker)
    }
    if (showLogoutDialog) {
        val email = (state.authState as? AuthState.SignedIn)?.user?.email.orEmpty()
        LogoutConfirmationDialog(
            userEmail = email,
            onConfirm = {
                onDismissLogoutDialog()
                viewModel.onAuthAction(SettingsAuthAction.SignOut)
            },
            onDismiss = onDismissLogoutDialog,
        )
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmDialog(
            onConfirm = {
                onDismissClearCacheDialog()
                viewModel.onPreferenceAction(SettingsPrefAction.ClearTransientCache)
            },
            onDismiss = onDismissClearCacheDialog,
        )
    }
    if (showLicensesDialog) OpenSourceLicensesDialog(onDismiss = onDismissLicensesDialog)
    if (showLocalPrivacySheet) {
        PrivacyPolicySheet(isFossFlavor = state.isFossFlavor, onDismiss = onDismissLocalPrivacySheet)
    }
    if (showLocalTermsSheet) TermsOfServiceSheet(onDismiss = onDismissLocalTermsSheet)
    DeleteAccountFlowDialog(
        dialogState = state.deleteDialogState,
        activity = activity,
        onAction = viewModel::onDeleteAccountAction,
    )
}

@Composable
private fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onQuickGoogleSignIn: () -> Unit,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    val caps = state.authCapabilities
    val resolvedModeTitle =
        when {
            state.isFossFlavor -> stringResource(R.string.auth_mode_title_foss)
            caps.isLiveGoogleFirebaseConfigured -> stringResource(R.string.auth_mode_title_play_live)
            caps.modeTitle == "Cloud Account (Offline Preview)" ->
                stringResource(R.string.auth_mode_title_play_preview)
            else -> caps.modeTitle
        }
    val resolvedModeDesc =
        when {
            state.isFossFlavor -> stringResource(R.string.auth_mode_desc_foss)
            caps.isLiveGoogleFirebaseConfigured -> stringResource(R.string.auth_mode_desc_play_live)
            caps.modeTitle == "Cloud Account (Offline Preview)" ->
                stringResource(R.string.auth_mode_desc_play_preview)
            else -> caps.modeDescription
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = resolvedModeTitle.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = resolvedModeDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isSyncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            when (val auth = state.authState) {
                is AuthState.SignedIn ->
                    SignedInAccountBody(
                        auth = auth,
                        canDeleteAccount = caps.supportsAccountDeletion && !state.isFossFlavor,
                        onSyncNow = onSyncNow,
                        onRequestLogout = onRequestLogout,
                        onRequestDeleteAccount = onRequestDeleteAccount,
                    )
                AuthState.SigningIn -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                AuthState.SignedOut ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenAuth,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text =
                                stringResource(
                                    if (state.isFossFlavor) {
                                        R.string.settings_configure_local_profile
                                    } else {
                                        R.string.settings_sign_in_or_create
                                    },
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!state.isFossFlavor && caps.supportsGoogleSignIn) {
                            OutlinedButton(
                                onClick = onQuickGoogleSignIn,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(stringResource(R.string.settings_google_btn))
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun SignedInAccountBody(
    auth: AuthState.SignedIn,
    canDeleteAccount: Boolean,
    onSyncNow: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = auth.user.initials,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(auth.user.displayName, style = MaterialTheme.typography.titleMedium)
            val providerLabel = stringResource(authProviderLabelRes(auth.user))
            Text(
                text = "${auth.user.email} · $providerLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (auth.lastSyncedAtMs != null) {
                val timeStr = SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()).format(Date(auth.lastSyncedAtMs))
                Text(
                    text = stringResource(R.string.settings_last_snapshot, timeStr),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSyncNow, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_sync_now), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onRequestLogout, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(stringResource(R.string.settings_log_out))
        }
    }
    if (canDeleteAccount) {
        TextButton(
            onClick = onRequestDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_delete_account_data))
        }
    }
}

@Composable
private fun CustomPreviewAccountDialog(
    isFoss: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    val defaultFossName = stringResource(R.string.settings_local_foss_user_default)
    var name by rememberSaveable { mutableStateOf(if (isFoss) defaultFossName else "Alex Rivera") }
    var email by rememberSaveable { mutableStateOf(if (isFoss) "offline@device.local" else "alex.rivera@gmail.com") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isFoss) {
                        R.string.settings_local_foss_profile_title
                    } else {
                        R.string.settings_offline_demo_profile_title
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.settings_display_name_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.settings_email_identifier_label)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, email) }) {
                Text(stringResource(R.string.settings_save_profile))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun LanguagePickerDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
