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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.R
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
            Text(stringResource(R.string.settings_privacy_policy), style = MaterialTheme.typography.headlineSmall)
            LegalParagraph(
                heading = stringResource(R.string.privacy_heading_storage),
                body = stringResource(R.string.privacy_body_storage),
            )
            LegalParagraph(
                heading = stringResource(R.string.privacy_heading_camera),
                body = stringResource(R.string.privacy_body_camera),
            )
            LegalParagraph(
                heading = stringResource(R.string.privacy_heading_cloud),
                body =
                stringResource(
                    if (isFossFlavor) R.string.privacy_body_cloud_foss else R.string.privacy_body_cloud_play,
                ),
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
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
            Text(stringResource(R.string.settings_terms_of_service), style = MaterialTheme.typography.headlineSmall)
            LegalParagraph(
                heading = stringResource(R.string.terms_heading_utility),
                body = stringResource(R.string.terms_body_utility),
            )
            LegalParagraph(
                heading = stringResource(R.string.terms_heading_rates),
                body = stringResource(R.string.terms_body_rates),
            )
            LegalParagraph(
                heading = stringResource(R.string.terms_heading_subs),
                body = stringResource(R.string.terms_body_subs),
            )
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_close))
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
        title = { Text(stringResource(R.string.settings_open_source_licenses)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    stringResource(R.string.licenses_intro),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.licenses_list),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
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
                    label = { Text(stringResource(R.string.currency_search_label)) },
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
                                        text = CurrencyCatalog.localizedName(spec.code, spec.name),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isSelected) {
                                    Text(
                                        text = stringResource(R.string.currency_active_badge),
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
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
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
        title = { Text(stringResource(R.string.logout_dialog_title)) },
        text = {
            Text(
                text = stringResource(R.string.logout_dialog_body, userEmail),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(stringResource(R.string.settings_log_out)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
        title = { Text(stringResource(R.string.clear_cache_dialog_title)) },
        text = {
            Text(
                text = stringResource(R.string.clear_cache_dialog_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(stringResource(R.string.clear_cache_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
                title = stringResource(R.string.delete_step1_title),
                body = stringResource(R.string.delete_step1_body),
                confirmLabel = stringResource(R.string.action_continue),
                dismissLabel = stringResource(R.string.action_cancel),
                onConfirm = { onAction(DeleteAccountAction.AdvanceToConfirm) },
                onDismiss = { onAction(DeleteAccountAction.Dismiss) },
            )
        DeleteAccountDialogState.StepTwoConfirm ->
            DeleteStepConfirmDialog(
                title = stringResource(R.string.delete_step2_title),
                body = stringResource(R.string.delete_step2_body),
                confirmLabel = stringResource(R.string.delete_forever_btn),
                dismissLabel = stringResource(R.string.delete_keep_account_btn),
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
                title = { Text(stringResource(R.string.delete_deleting_title)) },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().imePadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            stringResource(R.string.delete_deleting_body),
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
        title = { Text(stringResource(R.string.reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = state.errorMessage
                        ?: stringResource(R.string.reauth_body, state.email),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (state.isSubmitting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (state.providerKind == AuthProviderKind.EMAIL) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.reauth_password_label)) },
                        singleLine = true,
                        visualTransformation =
                        if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }) {
                                Icon(
                                    imageVector =
                                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription =
                                    stringResource(
                                        if (visible) R.string.password_hide_cd else R.string.password_show_cd,
                                    ),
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
                    stringResource(
                        if (state.providerKind == AuthProviderKind.EMAIL) {
                            R.string.reauth_verify_delete
                        } else {
                            R.string.reauth_verify_google
                        },
                    )
                Text(label)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { onAction(DeleteAccountAction.Dismiss) },
                enabled = !state.isSubmitting,
            ) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
