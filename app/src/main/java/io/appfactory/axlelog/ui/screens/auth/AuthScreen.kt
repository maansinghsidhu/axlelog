package io.appfactory.axlelog.ui.screens.auth

import android.app.Activity
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.R
import io.appfactory.axlelog.ui.components.AxleLogBrandEmblem
import io.appfactory.axlelog.ui.components.SegmentedClusterSelector
import io.appfactory.axlelog.ui.findActivity

private enum class AuthFormMode(@StringRes val labelRes: Int) {
    SIGN_IN(R.string.auth_mode_sign_in),
    CREATE_ACCOUNT(R.string.auth_mode_create),
}

/**
 * Optional, branded Login & Create Account screen for the Play flavor.
 * Never forced on launch; includes a clear "Continue Offline" escape hatch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
fun AuthScreen(
    isBusy: Boolean,
    authError: String?,
    onClearError: () -> Unit,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (email: String, password: String) -> Unit,
    onCreateAccount: (email: String, password: String, displayName: String) -> Unit,
    onSendPasswordReset: (email: String) -> Unit,
    onContinueOffline: () -> Unit,
) {
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(AuthFormMode.SIGN_IN) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { AuthTopBar(onBack = onContinueOffline) },
    ) { innerPadding ->
        AuthScreenBody(
            innerPadding = innerPadding,
            mode = mode,
            onModeChange = {
                mode = it
                localError = null
                onClearError()
            },
            displayName = displayName,
            onDisplayNameChange = { displayName = it },
            email = email,
            onEmailChange = {
                email = it
                localError = null
                onClearError()
            },
            password = password,
            onPasswordChange = {
                password = it
                localError = null
                onClearError()
            },
            passwordVisible = passwordVisible,
            onTogglePasswordVisible = { passwordVisible = !passwordVisible },
            isBusy = isBusy,
            activeError = localError ?: authError,
            onGoogleSignIn = { act ->
                localError = null
                onClearError()
                onGoogleSignIn(act)
            },
            onForgotPassword = { showForgotDialog = true },
            onSubmit = {
                val err = validateAuthInputs(context, mode, email, password)
                if (err != null) {
                    localError = err
                } else if (mode == AuthFormMode.SIGN_IN) {
                    onEmailSignIn(email.trim(), password)
                } else {
                    onCreateAccount(email.trim(), password, displayName.trim())
                }
            },
            onContinueOffline = onContinueOffline,
        )
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onSendReset = { resetEmail ->
                showForgotDialog = false
                onSendPasswordReset(resetEmail)
            },
            onDismiss = { showForgotDialog = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.auth_topbar_title), style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.auth_cd_back),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

@Suppress("LongParameterList")
@Composable
private fun AuthScreenBody(
    innerPadding: PaddingValues,
    mode: AuthFormMode,
    onModeChange: (AuthFormMode) -> Unit,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    isBusy: Boolean,
    activeError: String?,
    onGoogleSignIn: (Activity?) -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AuthHeroCard()
        GoogleSignInCta(isBusy = isBusy, onClick = { onGoogleSignIn(context.findActivity()) })
        OrDividerRow()
        EmailAuthCard(
            mode = mode,
            onModeChange = onModeChange,
            displayName = displayName,
            onDisplayNameChange = onDisplayNameChange,
            email = email,
            onEmailChange = onEmailChange,
            password = password,
            onPasswordChange = onPasswordChange,
            passwordVisible = passwordVisible,
            onTogglePasswordVisible = onTogglePasswordVisible,
            isBusy = isBusy,
            activeError = activeError,
            onForgotPassword = onForgotPassword,
            onSubmit = onSubmit,
        )
        OutlinedButton(
            onClick = onContinueOffline,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.auth_btn_continue_offline))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun GoogleSignInCta(isBusy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else {
            Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(stringResource(R.string.auth_btn_google))
    }
}

@Composable
private fun AuthHeroCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AxleLogBrandEmblem(size = 76.dp, needleFraction = 0.72f)
            Text(
                text = stringResource(R.string.auth_hero_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.auth_hero_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.auth_hero_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun OrDividerRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.auth_or_divider),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Suppress("LongParameterList")
@Composable
private fun EmailAuthCard(
    mode: AuthFormMode,
    onModeChange: (AuthFormMode) -> Unit,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    isBusy: Boolean,
    activeError: String?,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SegmentedClusterSelector(
                items = AuthFormMode.entries,
                selected = mode,
                labelProvider = { context.getString(it.labelRes) },
                onSelect = onModeChange,
            )
            EmailPasswordFields(
                mode = mode,
                displayName = displayName,
                onDisplayNameChange = onDisplayNameChange,
                email = email,
                onEmailChange = onEmailChange,
                password = password,
                onPasswordChange = onPasswordChange,
                passwordVisible = passwordVisible,
                onTogglePasswordVisible = onTogglePasswordVisible,
                isBusy = isBusy,
                onForgotPassword = onForgotPassword,
                onSubmit = onSubmit,
            )
            activeError?.let { msg ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                    )
                }
            }
            Button(
                onClick = onSubmit,
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Text(
                    stringResource(
                        if (mode == AuthFormMode.SIGN_IN) {
                            R.string.auth_btn_sign_in_email
                        } else {
                            R.string.auth_btn_create_account
                        },
                    ),
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun EmailPasswordFields(
    mode: AuthFormMode,
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    isBusy: Boolean,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    if (mode == AuthFormMode.CREATE_ACCOUNT) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text(stringResource(R.string.auth_label_driver_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_label_email)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )

    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_label_password)) },
        supportingText = if (mode == AuthFormMode.CREATE_ACCOUNT) {
            { Text(stringResource(R.string.auth_password_min_hint)) }
        } else {
            null
        },
        singleLine = true,
        visualTransformation =
        if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = onTogglePasswordVisible) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(
                        if (passwordVisible) R.string.cd_hide_password else R.string.cd_show_password,
                    ),
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        modifier = Modifier.fillMaxWidth(),
    )

    if (mode == AuthFormMode.SIGN_IN) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPassword, enabled = !isBusy) {
                Icon(Icons.Outlined.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.auth_btn_forgot_password))
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(initialEmail: String, onSendReset: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_reset_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.auth_reset_dialog_desc),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.auth_label_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = resetEmail.trim()
                    if (!EMAIL_PATTERN.matches(trimmed)) {
                        errorMsg = context.getString(R.string.auth_err_invalid_email)
                    } else {
                        onSendReset(trimmed)
                    }
                },
            ) {
                Text(stringResource(R.string.auth_btn_send_reset))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun validateAuthInputs(context: Context, mode: AuthFormMode, email: String, password: String): String? {
    val cleanEmail = email.trim()
    return when {
        !EMAIL_PATTERN.matches(cleanEmail) -> context.getString(R.string.auth_val_invalid_email)
        password.isBlank() -> context.getString(R.string.auth_val_empty_password)
        mode == AuthFormMode.CREATE_ACCOUNT && password.length < 6 ->
            context.getString(R.string.auth_val_short_password)
        else -> null
    }
}

private val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
