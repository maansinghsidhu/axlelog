package io.appfactory.axlelog.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.BuildConfig
import io.appfactory.axlelog.R

/**
 * Pro Toolkit preview sheet offering instant local evaluation or full plan comparison.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPreviewSheet(
    featureTitle: String,
    isProActive: Boolean,
    onEnableProPreview: () -> Unit,
    onOpenPlans: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        ProPreviewSheetContent(
            featureTitle = featureTitle,
            isProActive = isProActive,
            onEnableProPreview = onEnableProPreview,
            onOpenPlans = onOpenPlans,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ProPreviewSheetContent(
    featureTitle: String,
    isProActive: Boolean,
    onEnableProPreview: () -> Unit,
    onOpenPlans: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(text = stringResource(R.string.pro_sheet_title), style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            text = stringResource(R.string.pro_sheet_intro, featureTitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ProFeatureBullet(
            icon = Icons.Outlined.CameraAlt,
            title = stringResource(R.string.pro_bullet_ocr_title),
            subtitle = stringResource(R.string.pro_bullet_ocr_sub),
        )
        ProFeatureBullet(
            icon = Icons.AutoMirrored.Outlined.ShowChart,
            title = stringResource(R.string.pro_bullet_pred_title),
            subtitle = stringResource(R.string.pro_bullet_pred_sub),
        )
        ProFeatureBullet(
            icon = Icons.Outlined.PictureAsPdf,
            title = stringResource(R.string.pro_bullet_pdf_title),
            subtitle = stringResource(R.string.pro_bullet_pdf_sub),
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (BuildConfig.DEBUG) {
            Button(
                onClick = {
                    onEnableProPreview()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Text(
                    stringResource(if (isProActive) R.string.pro_sheet_btn_active else R.string.pro_sheet_btn_try),
                )
            }
        }
        OutlinedButton(
            onClick = {
                onDismiss()
                onOpenPlans()
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.pro_sheet_btn_compare))
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.pro_sheet_btn_keep_free))
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ProFeatureBullet(icon: ImageVector, title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
