package io.appfactory.axlelog.ui.screens.auth

import android.app.Activity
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.ui.components.AxleLogBrandEmblem
import io.appfactory.axlelog.ui.components.SegmentedClusterSelector

private enum class AuthFormMode(val label: String) {
    SIGN_IN("Sign In"),
    CREATE_ACCOUNT("Create Account"),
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
                val err = validateAuthInputs(mode, email, password)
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
        title = { Text("Cloud Backup Account", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back to AxleLog",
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
        GoogleSignInCta(isBusy = isBusy, onClick = { onGoogleSignIn(context as? Activity) })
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
            Text("Continue Offline Without Account")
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
        Text("Continue with Google")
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
                text = "Back Up Your Garage Logbook",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text =
                "Sync your vehicles, fill-ups, and maintenance records privately across devices. " +
                    "Sensitive VIN numbers stay strictly on your device.",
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
                        text = "Optional · Zero Ads · VINs Never Uploaded",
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
            text = "OR USE EMAIL",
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
                labelProvider = { it.label },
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
                Text(if (mode == AuthFormMode.SIGN_IN) "Sign In with Email" else "Create AxleLog Account")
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
            label = { Text("Driver Name (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text("Email Address") },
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
        label = { Text("Password") },
        supportingText = if (mode == AuthFormMode.CREATE_ACCOUNT) {
            { Text("Minimum 6 characters") }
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
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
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
                Text("Forgot Password?")
            }
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onSendReset: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter the email associated with your AxleLog account and we'll send a password reset link.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = {
                        resetEmail = it
                        errorMsg = null
                    },
                    label = { Text("Email Address") },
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
                        errorMsg = "Enter a valid email address."
                    } else {
                        onSendReset(trimmed)
                    }
                },
            ) {
                Text("Send Reset Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun validateAuthInputs(mode: AuthFormMode, email: String, password: String): String? {
    val cleanEmail = email.trim()
    return when {
        !EMAIL_PATTERN.matches(cleanEmail) -> "Please enter a valid email address."
        password.isBlank() -> "Please enter your password."
        mode == AuthFormMode.CREATE_ACCOUNT && password.length < 6 ->
            "Choose a password with at least 6 characters."
        else -> null
    }
}

private val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
