package io.appfactory.axlelog.ui.screens.subscription

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.BuildConfig
import io.appfactory.axlelog.R
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.components.AxleLogBrandEmblem
import io.appfactory.axlelog.ui.components.SectionHeaderTag
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle

private data class FeatureComparisonRow(
    @StringRes val featureRes: Int,
    val freeIncluded: Boolean,
    val proIncluded: Boolean,
)

private val COMPARISON_ROWS = listOf(
    FeatureComparisonRow(R.string.sub_row_1, freeIncluded = true, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_2, freeIncluded = true, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_3, freeIncluded = true, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_4, freeIncluded = true, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_5, freeIncluded = true, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_6, freeIncluded = false, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_7, freeIncluded = false, proIncluded = true),
    FeatureComparisonRow(R.string.sub_row_8, freeIncluded = false, proIncluded = true),
)

/**
 * Dedicated Subscription & Plan Management screen tailored to AxleLog's Free Core and Pro Toolkit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    currentTier: AppTier,
    isFossBuild: Boolean,
    isBillingLive: Boolean,
    onUpgradeSelected: (AxlePlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onReportStatus: (String) -> Unit,
    onBack: () -> Unit,
) {
    var selectedPlan by rememberSaveable { mutableStateOf(AxlePlanOption.YEARLY) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.sub_screen_title), style = MaterialTheme.typography.titleLarge)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.sub_cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        SubscriptionContent(
            innerPadding = innerPadding,
            currentTier = currentTier,
            selectedPlan = selectedPlan,
            onSelectPlan = { selectedPlan = it },
            isFossBuild = isFossBuild,
            isBillingLive = isBillingLive,
            onUpgradeSelected = onUpgradeSelected,
            onRestorePurchases = onRestorePurchases,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenTermsOfService = onOpenTermsOfService,
            onReportStatus = onReportStatus,
        )
    }
}

@Composable
private fun SubscriptionContent(
    innerPadding: PaddingValues,
    currentTier: AppTier,
    selectedPlan: AxlePlanOption,
    onSelectPlan: (AxlePlanOption) -> Unit,
    isFossBuild: Boolean,
    isBillingLive: Boolean,
    onUpgradeSelected: (AxlePlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onReportStatus: (String) -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CurrentPlanStatusCard(currentTier = currentTier)
        FeatureComparisonCard()
        PricingPreviewSection(
            selectedPlan = selectedPlan,
            onSelectPlan = onSelectPlan,
            isBillingLive = isBillingLive,
            isFossBuild = isFossBuild,
        )
        SubscriptionActionsSection(
            currentTier = currentTier,
            selectedPlan = selectedPlan,
            isFossBuild = isFossBuild,
            isBillingLive = isBillingLive,
            onUpgradeSelected = onUpgradeSelected,
            onRestorePurchases = onRestorePurchases,
            onOpenPrivacyPolicy = onOpenPrivacyPolicy,
            onOpenTermsOfService = onOpenTermsOfService,
            onReportStatus = onReportStatus,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SubscriptionActionsSection(
    currentTier: AppTier,
    selectedPlan: AxlePlanOption,
    isFossBuild: Boolean,
    isBillingLive: Boolean,
    onUpgradeSelected: (AxlePlanOption) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onReportStatus: (String) -> Unit,
) {
    val context = LocalContext.current
    val selectedTitle = stringResource(selectedPlan.titleRes)
    if (isBillingLive || BuildConfig.DEBUG) {
        Button(
            onClick = { onUpgradeSelected(selectedPlan) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text =
                when {
                    currentTier == AppTier.PRO -> stringResource(R.string.sub_btn_pro_active)
                    isBillingLive -> stringResource(R.string.sub_btn_upgrade_live, selectedTitle, selectedPlan.price)
                    else -> stringResource(R.string.sub_btn_try_free)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    if (!isFossBuild) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.sub_btn_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://play.google.com/store/account/subscriptions"),
                        )
                        context.startActivity(intent)
                    }.onFailure {
                        onReportStatus(context.getString(R.string.sub_manage_fallback_status))
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.sub_btn_manage), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpenTermsOfService) { Text(stringResource(R.string.legal_terms)) }
        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onOpenPrivacyPolicy) { Text(stringResource(R.string.legal_privacy)) }
    }
}

@Composable
private fun CurrentPlanStatusCard(currentTier: AppTier) {
    val isPro = currentTier == AppTier.PRO
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AxleLogBrandEmblem(size = 60.dp, needleFraction = if (isPro) 0.92f else 0.50f)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (isPro) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (isPro) R.string.sub_badge_pro_active else R.string.sub_badge_free_core,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPro) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = stringResource(
                        if (isPro) R.string.sub_status_pro_title else R.string.sub_status_free_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        if (isPro) R.string.sub_status_pro_desc else R.string.sub_status_free_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FeatureComparisonCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeaderTag(title = stringResource(R.string.sub_compare_heading))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.sub_col_capability),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.sub_col_free),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(72.dp),
                )
                Text(
                    text = stringResource(R.string.sub_col_pro),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(52.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            COMPARISON_ROWS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(row.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    PlanCheckIcon(included = row.freeIncluded, modifier = Modifier.width(72.dp))
                    PlanCheckIcon(
                        included = row.proIncluded,
                        accent = true,
                        modifier = Modifier.width(52.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanCheckIcon(included: Boolean, accent: Boolean = false, modifier: Modifier = Modifier) {
    val tint =
        when {
            !included -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            accent -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.tertiary
        }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val descRes = if (included) R.string.sub_cd_included else R.string.sub_cd_not_included
        Icon(
            imageVector = if (included) Icons.Outlined.CheckCircle else Icons.Outlined.Remove,
            contentDescription = stringResource(descRes),
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun PricingPreviewSection(
    selectedPlan: AxlePlanOption,
    onSelectPlan: (AxlePlanOption) -> Unit,
    isBillingLive: Boolean,
    isFossBuild: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeaderTag(
            title = stringResource(R.string.sub_pricing_heading),
            badge = stringResource(if (isBillingLive) R.string.sub_badge_google_play else R.string.sub_badge_preview),
        )
        AxlePlanOption.entries.forEach { option ->
            PlanOptionCard(
                option = option,
                selected = option == selectedPlan,
                onSelect = { onSelectPlan(option) },
            )
        }
        if (!isBillingLive) {
            Text(
                text = stringResource(if (isFossBuild) R.string.sub_note_foss else R.string.sub_note_play_preview),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlanOptionCard(option: AxlePlanOption, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color =
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(option.titleRes), style = MaterialTheme.typography.titleSmall)
                    option.badgeRes?.let { badgeRes ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(option.cadenceRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = option.price,
                style = TelemetrySmallStyle.copy(
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    fontWeight = FontWeight.Bold,
                ),
                color =
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}
