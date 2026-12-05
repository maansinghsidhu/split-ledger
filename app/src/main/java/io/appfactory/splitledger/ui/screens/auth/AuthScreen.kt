package io.appfactory.splitledger.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.splitledger.R
import io.appfactory.splitledger.platform.AccountAuthCapabilities
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.ui.LocalizedText
import io.appfactory.splitledger.ui.authProviderLabelRes
import io.appfactory.splitledger.ui.resolveLocalizedText

private const val MIN_PASSWORD_LEN = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    authState: AuthState,
    capabilities: AccountAuthCapabilities,
    isFossFlavor: Boolean,
    authBusy: Boolean,
    authErrorMessage: String?,
    statusMessage: String?,
    onClearStatus: () -> Unit,
    onClearAuthError: () -> Unit,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onActivateLocalProfile: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
    statusText: LocalizedText? = null,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage, statusText) {
        val msg = context.resolveLocalizedText(statusText, statusMessage) ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearStatus()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AuthTopBar(isFossFlavor = isFossFlavor, onContinueOffline = onContinueOffline)
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SplitLedgerVaultHero(isFossFlavor = isFossFlavor)

            when {
                isFossFlavor -> {
                    FossOfflineAuthCard(
                        authState = authState,
                        onActivateLocalProfile = onActivateLocalProfile,
                        onSignOut = onSignOut,
                        onContinueOffline = onContinueOffline,
                    )
                }
                authState is AuthState.SignedIn -> {
                    AuthSignedInContent(
                        auth = authState,
                        onContinue = onContinueOffline,
                        onSignOut = onSignOut,
                    )
                }
                else -> {
                    PlaySignInContent(
                        capabilities = capabilities,
                        authBusy = authBusy || authState == AuthState.SigningIn,
                        authErrorMessage = authErrorMessage,
                        onClearAuthError = onClearAuthError,
                        onGoogleSignIn = onGoogleSignIn,
                        onEmailSignIn = onEmailSignIn,
                        onCreateAccount = onCreateAccount,
                        onSendPasswordReset = onSendPasswordReset,
                        onContinueOffline = onContinueOffline,
                    )
                }
            }
        }
    }
}

@Composable
private fun SplitLedgerVaultHero(isFossFlavor: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SplitLedgerVaultHeroCanvas()
            Text(
                text =
                stringResource(
                    if (isFossFlavor) R.string.auth_hero_title_foss else R.string.auth_hero_title_play,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text =
                stringResource(
                    if (isFossFlavor) R.string.auth_hero_desc_foss else R.string.auth_hero_desc_play,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SplitLedgerVaultHeroCanvas() {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val cobalt = MaterialTheme.colorScheme.primary
    val emerald = MaterialTheme.colorScheme.secondary
    val amber = MaterialTheme.colorScheme.tertiary

    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
        val cardW = (size.width * 0.48f).coerceAtMost(210.dp.toPx())
        val cardH = size.height * 0.82f
        val left = (size.width - cardW) * 0.5f
        val top = (size.height - cardH) * 0.5f
        drawRoundRect(
            color = cobalt.copy(alpha = 0.08f),
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx()),
        )
        drawRoundRect(
            color = cobalt,
            topLeft = Offset(left, top),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(10.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        val lineLeft = left + 16.dp.toPx()
        val lineRight = left + cardW - 54.dp.toPx()
        listOf(0.32f, 0.54f, 0.74f).forEach { yFraction ->
            val y = top + cardH * yFraction
            drawLine(
                color = borderColor,
                start = Offset(lineLeft, y),
                end = Offset(lineRight, y),
                strokeWidth = 3.dp.toPx(),
            )
        }
        val shieldCenter = Offset(left + cardW - 26.dp.toPx(), top + cardH * 0.52f)
        drawCircle(color = emerald.copy(alpha = 0.16f), radius = 16.dp.toPx(), center = shieldCenter)
        val checkPath =
            Path().apply {
                moveTo(shieldCenter.x - 6.dp.toPx(), shieldCenter.y)
                lineTo(shieldCenter.x - 1.dp.toPx(), shieldCenter.y + 5.dp.toPx())
                lineTo(shieldCenter.x + 7.dp.toPx(), shieldCenter.y - 5.dp.toPx())
            }
        drawPath(path = checkPath, color = emerald, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = amber, radius = 4.dp.toPx(), center = Offset(left + 16.dp.toPx(), top + cardH * 0.17f))
    }
}

@Composable
private fun AuthSignedInContent(
    auth: AuthState.SignedIn,
    onContinue: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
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
                }
                Icon(
                    imageVector = Icons.Outlined.CloudDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.auth_return_settings))
            }
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.settings_log_out))
            }
        }
    }
}

@Composable
private fun PlaySignInContent(
    capabilities: AccountAuthCapabilities,
    authBusy: Boolean,
    authErrorMessage: String?,
    onClearAuthError: () -> Unit,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onContinueOffline: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    PlayGoogleSectionHeader(
        authBusy = authBusy,
        googleEnabled = !authBusy && capabilities.supportsGoogleSignIn,
        onGoogleClick = {
            localError = null
            onClearAuthError()
            onGoogleSignIn(activity)
        },
    )

    PlayEmailFormContainer(
        authBusy = authBusy,
        visibleError = localError ?: authErrorMessage,
        onSetLocalError = { localError = it },
        onClearAuthError = onClearAuthError,
        onEmailSignIn = onEmailSignIn,
        onCreateAccount = onCreateAccount,
        onSendPasswordReset = onSendPasswordReset,
    )

    OutlinedButton(
        onClick = onContinueOffline,
        colors = ButtonDefaults.outlinedButtonColors(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(stringResource(R.string.auth_continue_offline_no_acct))
    }
}

@Composable
private fun PlayEmailFormContainer(
    authBusy: Boolean,
    visibleError: String?,
    onSetLocalError: (String?) -> Unit,
    onClearAuthError: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onCreateAccount: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
) {
    val context = LocalContext.current
    var createMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showForgotDialog = false },
            onSendReset = { targetEmail ->
                onSendPasswordReset(targetEmail)
                showForgotDialog = false
            },
        )
    }

    PlayEmailPasswordForm(
        createMode = createMode,
        displayName = displayName,
        email = email,
        password = password,
        passwordVisible = passwordVisible,
        authBusy = authBusy,
        visibleError = visibleError,
        onSelectMode = {
            createMode = it
            onSetLocalError(null)
            onClearAuthError()
        },
        onDisplayNameChange = {
            displayName = it
            onSetLocalError(null)
        },
        onEmailChange = {
            email = it
            onSetLocalError(null)
            onClearAuthError()
        },
        onPasswordChange = {
            password = it
            onSetLocalError(null)
            onClearAuthError()
        },
        onTogglePasswordVisible = { passwordVisible = !passwordVisible },
        onForgotPassword = { showForgotDialog = true },
        onSubmit = {
            onClearAuthError()
            val trimmedEmail = email.trim()
            val errRes = validateEmailForm(createMode, displayName, trimmedEmail, password)
            val errMsg =
                errRes?.let { res ->
                    if (res == R.string.auth_err_password_min) {
                        context.getString(res, MIN_PASSWORD_LEN)
                    } else {
                        context.getString(res)
                    }
                }
            onSetLocalError(errMsg)
            if (errMsg == null) {
                if (createMode) {
                    onCreateAccount(displayName.trim(), trimmedEmail, password)
                } else {
                    onEmailSignIn(trimmedEmail, password)
                }
            }
        },
    )
}

@Composable
private fun PlayGoogleSectionHeader(
    authBusy: Boolean,
    googleEnabled: Boolean,
    onGoogleClick: () -> Unit,
) {
    if (authBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    GoogleContinueButton(enabled = googleEnabled, onClick = onGoogleClick)
    OrUseEmailDivider()
}

@Composable
private fun OrUseEmailDivider() {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = "  ${stringResource(R.string.auth_or_use_email)}  ",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun PlayEmailPasswordForm(
    createMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    passwordVisible: Boolean,
    authBusy: Boolean,
    visibleError: String?,
    onSelectMode: (Boolean) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    EmailAuthModeToggle(createMode = createMode, onSelectMode = onSelectMode)

    if (createMode) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text(stringResource(R.string.auth_full_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_email_label)) },
        singleLine = true,
        keyboardOptions =
        KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )

    EmailPasswordInputField(
        password = password,
        passwordVisible = passwordVisible,
        onPasswordChange = onPasswordChange,
        onTogglePasswordVisible = onTogglePasswordVisible,
        onSubmit = onSubmit,
    )

    if (!createMode) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onForgotPassword, enabled = !authBusy) {
                Text(stringResource(R.string.auth_forgot_password))
            }
        }
    }

    if (visibleError != null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
        ) {
            Text(
                text = visibleError,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }

    Button(
        onClick = onSubmit,
        enabled = !authBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) {
        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            stringResource(
                if (createMode) R.string.auth_create_account else R.string.auth_sign_in_email,
            ),
        )
    }
}

@Composable
private fun EmailAuthModeToggle(
    createMode: Boolean,
    onSelectMode: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val modes =
                listOf(
                    false to stringResource(R.string.auth_sign_in),
                    true to stringResource(R.string.auth_create_account),
                )
            modes.forEach { (isCreate, label) ->
                val selected = createMode == isCreate
                Surface(
                    onClick = { onSelectMode(isCreate) },
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color =
                            if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSendReset: (String) -> Unit,
) {
    val context = LocalContext.current
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_password_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        emailError = null
                    },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = emailError != null,
                    supportingText = emailError?.let { msg -> { Text(msg) } },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = resetEmail.trim()
                    if (!trimmed.contains("@") || !trimmed.contains(".")) {
                        emailError = context.getString(R.string.auth_err_valid_email)
                    } else {
                        onSendReset(trimmed)
                    }
                },
            ) {
                Text(stringResource(R.string.auth_send_reset_link))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun FossOfflineAuthCard(
    authState: AuthState,
    onActivateLocalProfile: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    val defaultName = stringResource(R.string.settings_local_foss_user_default)
    var name by rememberSaveable { mutableStateOf(defaultName) }
    var email by rememberSaveable { mutableStateOf("offline@device.local") }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.auth_offline_identity_header), style = MaterialTheme.typography.labelSmall)
            Text(
                text = stringResource(R.string.auth_offline_identity_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (authState is AuthState.SignedIn) {
                Text(
                    text =
                    stringResource(
                        R.string.auth_active_profile_format,
                        authState.user.displayName,
                        authState.user.email,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.auth_clear_local_profile))
                }
            } else {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.settings_display_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.auth_local_identifier_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onActivateLocalProfile(name, email) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    Text(stringResource(R.string.auth_save_local_profile))
                }
            }
            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.auth_continue_offline))
            }
        }
    }
}

private fun validateEmailForm(
    createMode: Boolean,
    displayName: String,
    trimmedEmail: String,
    password: String,
): Int? = when {
    createMode && displayName.trim().length < 2 -> R.string.auth_err_full_name
    !trimmedEmail.contains("@") || !trimmedEmail.contains(".") -> R.string.auth_err_valid_email
    password.length < MIN_PASSWORD_LEN -> R.string.auth_err_password_min
    else -> null
}

@Composable
private fun GoogleContinueButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
            shape = CircleShape,
        ) {
            Text(
                text = "G",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(stringResource(R.string.auth_continue_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthTopBar(
    isFossFlavor: Boolean,
    onContinueOffline: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                text =
                stringResource(
                    if (isFossFlavor) R.string.auth_title_local else R.string.auth_title_cloud,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onContinueOffline) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
        },
        colors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun EmailPasswordInputField(
    password: String,
    passwordVisible: Boolean,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_password_label)) },
        singleLine = true,
        visualTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onTogglePasswordVisible) {
                Icon(
                    imageVector =
                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(
                        if (passwordVisible) R.string.password_hide_cd else R.string.password_show_cd,
                    ),
                )
            }
        },
        keyboardOptions =
        KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = Modifier.fillMaxWidth(),
    )
}
