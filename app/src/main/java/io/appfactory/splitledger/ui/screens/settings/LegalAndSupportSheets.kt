package io.appfactory.splitledger.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.domain.currency.CurrencyCatalog
import io.appfactory.splitledger.platform.AuthProviderKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicySheet(
    isFossFlavor: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Privacy Policy", style = MaterialTheme.typography.headlineSmall)
            LegalParagraph(
                heading = "Local-First Ledger Storage",
                body = "Your expense groups, balances, settlement history, and receipt scans are stored " +
                    "locally in your device database. SplitLedger works without creating an account.",
            )
            LegalParagraph(
                heading = "Camera, Gallery & Shared Receipts",
                body = "Receipt images and PDFs you scan or share into SplitLedger are processed locally on " +
                    "device to extract line items and totals. Temporary shared copies can be cleared anytime.",
            )
            LegalParagraph(
                heading = "Optional Cloud Backup & Account Deletion",
                body =
                if (isFossFlavor) {
                    "This open-source FOSS edition contains zero advertising SDKs, analytics, or network " +
                        "tracking. Use JSON and CSV exports to keep portable backups under your own control."
                } else {
                    "If you optionally sign in with Google or Email/Password, SplitLedger stores an isolated " +
                        "JSON backup snapshot in your dedicated Firebase tenant and database for your account. " +
                        "You can log out or permanently delete your cloud account and backup anytime in Settings."
                },
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermsOfServiceSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Terms of Service", style = MaterialTheme.typography.headlineSmall)
            LegalParagraph(
                heading = "Personal & Shared Expense Utility",
                body = "SplitLedger helps groups log bills, split receipts accurately to the smallest minor unit, " +
                    "and simplify settlements. Always review scanned totals before settling payments.",
            )
            LegalParagraph(
                heading = "Exchange Rates & Tax Estimates",
                body = "Offline exchange rates are bundled estimates that you can customize manually per trip. " +
                    "Exported PDF and CSV packets are helper records and not formal tax advice.",
            )
            LegalParagraph(
                heading = "Subscriptions & Open-Source Code",
                body = "Optional Pro subscriptions on Google Play renew automatically unless cancelled through " +
                    "Play Subscriptions at least 24 hours before renewal. Licensed under Apache 2.0.",
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun LegalParagraph(
    heading: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(heading, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun OpenSourceLicensesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open-Source Licenses") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "SplitLedger is built with open-source libraries:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "• Kotlin, Coroutines & Serialization (Apache 2.0)\n" +
                        "• AndroidX Compose, Material 3, Room, DataStore & CameraX (Apache 2.0)\n" +
                        "• Google Play services & Firebase Android SDK (Play edition only)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
fun CurrencyPickerDialog(
    selectedCode: String,
    title: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered =
        CurrencyCatalog.currencies.filter { spec ->
            val q = query.trim()
            q.isEmpty() ||
                spec.code.contains(q, ignoreCase = true) ||
                spec.name.contains(q, ignoreCase = true)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search 32 currencies") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.code }) { spec ->
                        val isSelected = spec.code == selectedCode
                        Surface(
                            onClick = {
                                onSelect(spec.code)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${spec.code} · ${spec.symbol}", fontWeight = FontWeight.Bold)
                                    Text(
                                        text = spec.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun LogoutConfirmationDialog(
    userEmail: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log out of SplitLedger Sync?") },
        text = {
            Text(
                text = "You will be signed out of $userEmail. All groups, expenses, settlements, and receipt " +
                    "files stay safe on your device offline.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Log Out") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear temporary cache?") },
        text = {
            Text(
                text = "This removes temporary exported JSON/CSV/PDF share files and shared-import copies. " +
                    "Saved groups, expenses, and stored receipt images remain intact.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Clear Cache") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteAccountFlowDialog(
    dialogState: DeleteAccountDialogState,
    activity: Activity?,
    onAction: (DeleteAccountAction) -> Unit,
) {
    when (dialogState) {
        DeleteAccountDialogState.Hidden -> Unit
        DeleteAccountDialogState.StepOneExplain ->
            DeleteStepConfirmDialog(
                title = "Delete Account & Cloud Backup?",
                body = "Deleting your account permanently removes your Firebase sign-in and your cloud " +
                    "snapshot backup. Local ledger data on this device stays available for offline use.",
                confirmLabel = "Continue",
                dismissLabel = "Cancel",
                onConfirm = { onAction(DeleteAccountAction.AdvanceToConfirm) },
                onDismiss = { onAction(DeleteAccountAction.Dismiss) },
            )
        DeleteAccountDialogState.StepTwoConfirm ->
            DeleteStepConfirmDialog(
                title = "Permanently Delete Account",
                body = "This action cannot be undone. Confirm to delete your cloud backup and remove " +
                    "your SplitLedger account now.",
                confirmLabel = "Delete Forever",
                dismissLabel = "Keep Account",
                onConfirm = { onAction(DeleteAccountAction.ConfirmDelete) },
                onDismiss = { onAction(DeleteAccountAction.Dismiss) },
            )
        is DeleteAccountDialogState.RequiresReauth ->
            ReauthForDeletionDialog(
                state = dialogState,
                activity = activity,
                onAction = onAction,
            )
        DeleteAccountDialogState.Deleting ->
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Deleting Account") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().imePadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "Removing cloud backup snapshot and account credentials...",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {},
            )
    }
}

@Composable
private fun DeleteStepConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text = body, style = MaterialTheme.typography.bodySmall) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(dismissLabel) }
        },
    )
}

@Composable
private fun ReauthForDeletionDialog(
    state: DeleteAccountDialogState.RequiresReauth,
    activity: Activity?,
    onAction: (DeleteAccountAction) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) onAction(DeleteAccountAction.Dismiss) },
        title = { Text("Verify Identity to Delete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = state.errorMessage
                        ?: "For security, confirm your identity for ${state.email} before deleting your account.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (state.isSubmitting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (state.providerKind == AuthProviderKind.EMAIL) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation =
                        if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }) {
                                Icon(
                                    imageVector =
                                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (visible) "Hide password" else "Show password",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (state.providerKind == AuthProviderKind.EMAIL) {
                        onAction(DeleteAccountAction.ReauthPassword(password))
                    } else {
                        onAction(DeleteAccountAction.ReauthGoogle(activity))
                    }
                },
                enabled =
                !state.isSubmitting &&
                    (state.providerKind != AuthProviderKind.EMAIL || password.length >= 6),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                val label =
                    if (state.providerKind == AuthProviderKind.EMAIL) {
                        "Verify & Delete"
                    } else {
                        "Verify with Google"
                    }
                Text(label)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onAction(DeleteAccountAction.Dismiss) },
                enabled = !state.isSubmitting,
            ) {
                Spacer(modifier = Modifier.width(4.dp))
                Text("Cancel")
            }
        },
    )
}
