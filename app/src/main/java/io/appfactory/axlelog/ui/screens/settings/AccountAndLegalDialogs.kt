package io.appfactory.axlelog.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.platform.AuthMethod
import io.appfactory.axlelog.platform.DistributionInfo
import io.appfactory.axlelog.ui.findActivity

enum class LegalSheetKind(val title: String, @StringRes val titleRes: Int) {
    PRIVACY("Privacy Policy", R.string.legal_privacy),
    TERMS("Terms of Service", R.string.legal_terms),
    LICENSES("Open-Source Licenses", R.string.legal_licenses),
}

sealed interface DeleteAccountStep {
    data object None : DeleteAccountStep

    data object StepOneWarning : DeleteAccountStep

    data object StepTwoFinalConfirm : DeleteAccountStep

    data class ReauthRequired(val authMethod: AuthMethod, val errorMessage: String? = null) : DeleteAccountStep
}

@Composable
fun LogoutConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(stringResource(R.string.settings_btn_log_out)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun DeleteVehicleConfirmDialog(vehicle: Vehicle, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_vehicle_title, vehicle.name)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_delete_vehicle_body, vehicle.name),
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
                Text(stringResource(R.string.dialog_delete_vehicle_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun ClearCacheConfirmDialog(cacheSummary: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_cache_body, cacheSummary),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text(stringResource(R.string.dialog_clear_cache_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
                onReauthGoogle = { onReauthGoogle(context.findActivity()) },
                onReauthPassword = onReauthPassword,
                onDismiss = onDismiss,
            )
    }
}

@Composable
private fun DeleteStepOneDialog(isBusy: Boolean, onAdvanceToStepTwo: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(stringResource(R.string.dialog_delete_account_step1_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_account_step1_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!DistributionInfo.IS_FOSS) {
                    TextButton(
                        onClick = { openExternalUrl(context, context.getString(R.string.url_account_deletion)) },
                    ) {
                        Text(stringResource(R.string.legal_delete_account_portal))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAdvanceToStepTwo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun DeleteStepTwoDialog(isBusy: Boolean, onConfirmDelete: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(stringResource(R.string.dialog_delete_account_step2_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_account_step2_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!DistributionInfo.IS_FOSS) {
                    TextButton(
                        onClick = { openExternalUrl(context, context.getString(R.string.url_account_deletion)) },
                        enabled = !isBusy,
                    ) {
                        Text(stringResource(R.string.legal_delete_account_portal))
                    }
                }
            }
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
                Text(stringResource(R.string.dialog_delete_account_forever))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(stringResource(R.string.dialog_delete_account_keep))
            }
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
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dialog_reauth_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (authMethod != AuthMethod.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.dialog_reauth_password_label)) },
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
                                    contentDescription = stringResource(
                                        if (passwordVisible) R.string.cd_hide_password else R.string.cd_show_password,
                                    ),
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
                    Text(
                        stringResource(
                            if (isBusy) R.string.dialog_reauth_verifying else R.string.dialog_reauth_verify_google,
                        ),
                    )
                }
            } else {
                Button(
                    onClick = { onReauthPassword(password) },
                    enabled = !isBusy && password.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        stringResource(
                            if (isBusy) R.string.dialog_reauth_deleting else R.string.dialog_reauth_verify_delete,
                        ),
                    )
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isBusy) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
fun LegalInfoDialog(kind: LegalSheetKind, isFossBuild: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(kind.titleRes)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                legalParagraphs(kind, isFossBuild).forEach { (headingRes, bodyRes) ->
                    Text(stringResource(headingRes), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(bodyRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (kind == LegalSheetKind.PRIVACY) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, context.getString(R.string.url_privacy_policy)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.legal_privacy_portal))
                    }
                    if (!isFossBuild && !DistributionInfo.IS_FOSS) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, context.getString(R.string.url_account_deletion)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.legal_delete_account_portal))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

internal fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent =
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(intent)
    }
}

private fun legalParagraphs(kind: LegalSheetKind, isFossBuild: Boolean): List<Pair<Int, Int>> = when (kind) {
    LegalSheetKind.PRIVACY -> listOf(
        R.string.legal_privacy_h1 to R.string.legal_privacy_b1,
        R.string.legal_privacy_h2 to
            if (isFossBuild) R.string.legal_privacy_b2_foss else R.string.legal_privacy_b2_play,
        R.string.legal_privacy_h3 to R.string.legal_privacy_b3,
        R.string.legal_privacy_h4 to R.string.legal_privacy_b4,
    )
    LegalSheetKind.TERMS -> listOf(
        R.string.legal_terms_h1 to R.string.legal_terms_b1,
        R.string.legal_terms_h2 to R.string.legal_terms_b2,
        R.string.legal_terms_h3 to R.string.legal_terms_b3,
    )
    LegalSheetKind.LICENSES -> listOf(
        R.string.legal_licenses_h1 to R.string.legal_licenses_b1,
        R.string.legal_licenses_h2 to R.string.legal_licenses_b2,
        R.string.legal_licenses_h3 to
            if (isFossBuild) R.string.legal_licenses_b3_foss else R.string.legal_licenses_b3_play,
    )
}
