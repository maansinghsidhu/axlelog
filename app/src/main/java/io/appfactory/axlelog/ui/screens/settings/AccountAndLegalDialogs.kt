package io.appfactory.axlelog.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AuthMethod

enum class LegalSheetKind(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
}

sealed interface DeleteAccountStep {
    data object None : DeleteAccountStep

    data object StepOneWarning : DeleteAccountStep

    data object StepTwoFinalConfirm : DeleteAccountStep

    data class ReauthRequired(
        val authMethod: AuthMethod,
        val errorMessage: String? = null,
    ) : DeleteAccountStep
}

@Composable
fun LogoutConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out of AxleLog?") },
        text = {
            Text(
                text =
                "Your vehicles, fill-ups, service records, and VINs stay safely stored on this device. " +
                    "Cloud backup will pause until you sign in again.",
                style = MaterialTheme.typography.bodyMedium,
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
fun DeleteVehicleConfirmDialog(vehicle: Vehicle, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete ${vehicle.name}?") },
        text = {
            Text(
                text =
                "This permanently removes ${vehicle.name} and all its fill-ups, service records, and " +
                    "interval rules from this device.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("Delete Vehicle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(cacheSummary: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Temporary Cache?") },
        text = {
            Text(
                text =
                "Clears temporary PDF exports and camera capture files ($cacheSummary). " +
                    "Your vehicles, fuel logs, and service history are never deleted.",
                style = MaterialTheme.typography.bodyMedium,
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

@Suppress("LongParameterList")
@Composable
fun DeleteAccountDialogs(
    step: DeleteAccountStep,
    isBusy: Boolean,
    onAdvanceToStepTwo: () -> Unit,
    onConfirmDelete: () -> Unit,
    onReauthGoogle: (Activity?) -> Unit,
    onReauthPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    when (step) {
        DeleteAccountStep.None -> Unit
        DeleteAccountStep.StepOneWarning ->
            DeleteStepOneDialog(
                isBusy = isBusy,
                onAdvanceToStepTwo = onAdvanceToStepTwo,
                onDismiss = onDismiss,
            )
        DeleteAccountStep.StepTwoFinalConfirm ->
            DeleteStepTwoDialog(
                isBusy = isBusy,
                onConfirmDelete = onConfirmDelete,
                onDismiss = onDismiss,
            )
        is DeleteAccountStep.ReauthRequired ->
            ReauthForDeletionDialog(
                authMethod = step.authMethod,
                errorMessage = step.errorMessage,
                isBusy = isBusy,
                onReauthGoogle = { onReauthGoogle(context as? Activity) },
                onReauthPassword = onReauthPassword,
                onDismiss = onDismiss,
            )
    }
}

@Composable
private fun DeleteStepOneDialog(isBusy: Boolean, onAdvanceToStepTwo: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text("Delete Cloud Account?") },
        text = {
            Text(
                text =
                "Deleting your account permanently removes your AxleLog login and all synced cloud " +
                    "backups. Your local on-device logbook stays intact unless you uninstall the app.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onAdvanceToStepTwo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DeleteStepTwoDialog(isBusy: Boolean, onConfirmDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Confirm Permanent Deletion") },
        text = {
            Text(
                text =
                "This action cannot be undone. Your synced cloud vehicles, fuel logs, service " +
                    "records, and authentication account will be erased permanently.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Delete Forever")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Keep Account") }
        },
    )
}

@Composable
private fun ReauthForDeletionDialog(
    authMethod: AuthMethod,
    errorMessage: String?,
    isBusy: Boolean,
    onReauthGoogle: () -> Unit,
    onReauthPassword: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Verify Your Identity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                    "For your security, please verify your sign-in again before permanently deleting " +
                        "your cloud data and account.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (authMethod != AuthMethod.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                errorMessage?.let { msg ->
                    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            if (authMethod == AuthMethod.GOOGLE) {
                Button(
                    onClick = onReauthGoogle,
                    enabled = !isBusy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (isBusy) "Verifying…" else "Verify with Google")
                }
            } else {
                Button(
                    onClick = { onReauthPassword(password) },
                    enabled = !isBusy && password.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (isBusy) "Deleting…" else "Verify & Delete")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        },
    )
}

@Composable
fun LegalInfoDialog(kind: LegalSheetKind, isFossBuild: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(kind.title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                legalParagraphs(kind, isFossBuild).forEach { (heading, body) ->
                    if (heading.isNotEmpty()) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

private fun legalParagraphs(kind: LegalSheetKind, isFossBuild: Boolean): List<Pair<String, String>> = when (kind) {
    LegalSheetKind.PRIVACY -> listOf(
        "Offline-First Storage" to
            "Your vehicles, fill-ups, service logs, and VINs are stored privately on your device inside " +
            "AxleLog's local Room/SQLite database.",
        "Optional Cloud Backup" to
            if (isFossBuild) {
                "This FOSS build removes all network permissions, Play Services, and Firebase SDKs. " +
                    "No data ever leaves your device unless you manually export a CSV or JSON file."
            } else {
                "Sign-In is optional. If you sign in with Google or Email, AxleLog backs up vehicles and " +
                    "logs to an isolated database scoped strictly to your account. VINs are never uploaded."
            },
        "Camera & Files" to
            "Camera access is used only on-device to scan odometer or pump displays. Images are never " +
            "uploaded. File access runs strictly when you import or export backups.",
        "Zero Trackers & Account Deletion" to
            "AxleLog includes zero advertising SDKs and zero analytics trackers. You can permanently " +
            "delete your cloud account and synced backups anytime in Settings.",
    )
    LegalSheetKind.TERMS -> listOf(
        "Open-Source License" to
            "AxleLog is open-source software licensed under the Apache License 2.0.",
        "Driver Safety & Accuracy" to
            "Warning light descriptions, OBD-II P-codes, VIN decoding, and maintenance countdowns are " +
            "informational tools only. Never operate AxleLog while driving. Always consult a certified " +
            "mechanic for vehicle diagnostics and safety repairs.",
        "Pro Plans & Warranty" to
            "Optional Pro features may be unlocked via Google Play or previewed locally. AxleLog is " +
            "provided \"as is\" without warranty of any kind.",
    )
    LegalSheetKind.LICENSES -> listOf(
        "AxleLog Core" to "Apache License 2.0 — Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance.",
        "Typography" to "Space Grotesk, IBM Plex Sans, and JetBrains Mono (SIL Open Font License 1.1).",
        "Camera & Scanning" to
            if (isFossBuild) {
                "AndroidX CameraX (Apache-2.0) + local contrast 7-segment digit parser."
            } else {
                "AndroidX CameraX (Apache-2.0), Google ML Kit Text Recognition (on-device), " +
                    "Credential Manager, and Firebase Auth/Firestore."
            },
    )
}
