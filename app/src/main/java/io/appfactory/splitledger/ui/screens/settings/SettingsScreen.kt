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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.ui.components.SwissLedgerSectionHeader
import io.appfactory.splitledger.ui.components.TierBadgePill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenProPreviewSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appContext = context.applicationContext
    val activity = remember(context) { context.findActivity() }
    var showPreviewLoginDialog by rememberSaveable { mutableStateOf(false) }

    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.restoreBackupUri(appContext, uri)
        }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    if (showPreviewLoginDialog) {
        CustomPreviewAccountDialog(
            isFoss = state.isFossFlavor,
            onDismiss = { showPreviewLoginDialog = false },
            onConfirm = { name, email ->
                viewModel.signInPreviewProfile(name, email)
                showPreviewLoginDialog = false
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SwissLedgerSectionHeader(
                eyebrow = "Tier, Account & Backups",
                title = "Settings & Sync",
                trailing = { TierBadgePill(tier = state.tier) },
            )
        }
        item {
            ProPreviewToggleCard(
                state = state,
                onToggle = viewModel::toggleProPreview,
                onOpenDetails = onOpenProPreviewSheet,
            )
        }
        item {
            OptionalAccountSyncCard(
                state = state,
                onSignIn = { viewModel.signInWithGoogle(activity) },
                onCustomizeProfile = { showPreviewLoginDialog = true },
                onSyncNow = viewModel::syncSnapshotNow,
                onSignOut = viewModel::signOut,
            )
        }
        item {
            PreferencesCard(
                state = state,
                onSelectCurrency = viewModel::setDefaultCurrency,
                onToggleDynamicColor = viewModel::setDynamicColor,
            )
        }
        item {
            BackupAndOwnershipCard(
                onExportJson = { viewModel.exportJsonBackup(appContext) },
                onRestoreJson = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
                onExportCsv = { viewModel.exportAllCsv(appContext) },
            )
        }
        item { ChannelSummaryFooter(state) }
    }
}

@Composable
private fun ChannelSummaryFooter(state: SettingsUiState) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Channel: ${state.distributionChannel}", style = MaterialTheme.typography.labelLarge)
            Text(
                text = "Tracked locally: ${state.groupCount} group(s), ${state.expenseCount} expense(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProPreviewToggleCard(
    state: SettingsUiState,
    onToggle: (Boolean) -> Unit,
    onOpenDetails: () -> Unit,
) {
    val isPro = state.tier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {}
                    .toggleable(
                        value = isPro,
                        role = Role.Switch,
                        onValueChange = onToggle,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Free <-> Pro Preview", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text =
                            if (state.isBillingLive) {
                                "Active source: ${state.entitlementSource.name}"
                            } else {
                                "Pre-console preview (${state.entitlementSource.name})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(checked = isPro, onCheckedChange = null)
            }
            OutlinedButton(onClick = onOpenDetails, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Compare Free vs Pro Vision Features", maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun OptionalAccountSyncCard(
    state: SettingsUiState,
    onSignIn: () -> Unit,
    onCustomizeProfile: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val caps = state.authCapabilities
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = caps.modeTitle.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = caps.modeDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.isSyncing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            when (val auth = state.authState) {
                is AuthState.SignedIn -> SignedInAccountBody(auth, onSyncNow, onSignOut)
                AuthState.SigningIn -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                AuthState.SignedOut ->
                    SignedOutAccountBody(caps.supportsGoogleSignIn, onSignIn, onCustomizeProfile)
            }
        }
    }
}

@Composable
private fun SignedInAccountBody(
    auth: AuthState.SignedIn,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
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
            Text(
                text = "${auth.user.email} • ${auth.user.providerLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (auth.lastSyncedAtMs != null) {
                val timeStr = SimpleDateFormat("MMM dd HH:mm", Locale.US).format(Date(auth.lastSyncedAtMs))
                Text(
                    text = "Last snapshot: $timeStr",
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
            Text("Sync Snapshot", maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Sign Out")
        }
    }
}

@Composable
private fun SignedOutAccountBody(
    supportsGoogleSignIn: Boolean,
    onSignIn: () -> Unit,
    onCustomizeProfile: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSignIn, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (supportsGoogleSignIn) "Sign in with Google" else "Activate Local Profile",
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(onClick = onCustomizeProfile, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Custom")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesCard(
    state: SettingsUiState,
    onSelectCurrency: (String) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("PREFERENCES", style = MaterialTheme.typography.labelSmall)
            Text("Default Ledger Currency", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("USD", "EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "INR").forEach { code ->
                    FilterChip(
                        selected = state.settings.defaultCurrency == code,
                        onClick = { onSelectCurrency(code) },
                        label = { Text(code) },
                    )
                }
            }
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {}
                    .toggleable(
                        value = state.settings.dynamicColor,
                        role = Role.Switch,
                        onValueChange = onToggleDynamicColor,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Material You Dynamic Palette", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Optional Android 12+ wallpaper tint (default off for Swiss Utility theme)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(checked = state.settings.dynamicColor, onCheckedChange = null)
            }
        }
    }
}

@Composable
private fun BackupAndOwnershipCard(
    onExportJson: () -> Unit,
    onRestoreJson: () -> Unit,
    onExportCsv: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PORTABLE DATA & BACKUPS", style = MaterialTheme.typography.labelSmall)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onRestoreJson, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore")
                }
            }
            OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Export All Expenses (.csv)")
            }
        }
    }
}

@Composable
private fun CustomPreviewAccountDialog(
    isFoss: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(if (isFoss) "Local FOSS User" else "Alex Rivera") }
    var email by rememberSaveable { mutableStateOf(if (isFoss) "offline@device.local" else "alex.rivera@gmail.com") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isFoss) "Local FOSS Profile" else "Google OAuth Preview Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email / Identifier") },
                    singleLine = true,
                )
            }
        },
        confirmButton = { Button(onClick = { onConfirm(name, email) }) { Text("Save Profile") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
