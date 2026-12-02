package io.appfactory.axlelog.ui.screens.subscription

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.components.AxleLogBrandEmblem
import io.appfactory.axlelog.ui.components.SectionHeaderTag
import io.appfactory.axlelog.ui.theme.TelemetrySmallStyle

private data class FeatureComparisonRow(
    val feature: String,
    val freeIncluded: Boolean,
    val proIncluded: Boolean,
)

private val COMPARISON_ROWS = listOf(
    FeatureComparisonRow("Unlimited Multi-Vehicle Garage", freeIncluded = true, proIncluded = true),
    FeatureComparisonRow("Fuel & EV Economy + Cost/Distance", freeIncluded = true, proIncluded = true),
    FeatureComparisonRow("RPM Service Gauges & Local Alerts", freeIncluded = true, proIncluded = true),
    FeatureComparisonRow("Offline VIN Decoder & OBD-II Guide", freeIncluded = true, proIncluded = true),
    FeatureComparisonRow("CSV Import/Export & JSON Backups", freeIncluded = true, proIncluded = true),
    FeatureComparisonRow("On-Device Odometer & Pump OCR", freeIncluded = false, proIncluded = true),
    FeatureComparisonRow("Predictive Service & Anomaly Radar", freeIncluded = false, proIncluded = true),
    FeatureComparisonRow("Branded Multi-Page PDF Resale Dossier", freeIncluded = false, proIncluded = true),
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
                title = { Text("AxleLog Plans", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Settings")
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
    Button(
        onClick = { onUpgradeSelected(selectedPlan) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text =
            when {
                currentTier == AppTier.PRO -> "Pro Toolkit Active"
                isBillingLive -> "Upgrade to ${selectedPlan.title} (${selectedPlan.price})"
                else -> "Try AxleLog Pro Free"
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
                Text("Restore Purchases", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        onReportStatus("Open Google Play Store > Payments & subscriptions to manage plans.")
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text("Manage Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onOpenTermsOfService) { Text("Terms of Service") }
        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onOpenPrivacyPolicy) { Text("Privacy Policy") }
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
                        text = if (isPro) "AXLELOG PRO ACTIVE" else "FREE CORE PLAN",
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
                    text = if (isPro) "Full Diagnostic & OCR Suite Unlocked" else "Complete Offline Garage Included",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                    if (isPro) {
                        "On-device OCR scanning, predictive anomaly alerts, and PDF resale dossiers are active."
                    } else {
                        "Upgrade anytime for OCR scanning, predictive forecasts, and PDF resale dossiers."
                    },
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
            SectionHeaderTag(title = "Free Core vs AxleLog Pro")
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "CAPABILITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "FREE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(48.dp),
                )
                Text(
                    text = "PRO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(44.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            COMPARISON_ROWS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = row.feature,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    PlanCheckIcon(included = row.freeIncluded, modifier = Modifier.width(48.dp))
                    PlanCheckIcon(
                        included = row.proIncluded,
                        accent = true,
                        modifier = Modifier.width(44.dp),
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
    Icon(
        imageVector = if (included) Icons.Outlined.CheckCircle else Icons.Outlined.Remove,
        contentDescription = if (included) "Included" else "Not included",
        tint = tint,
        modifier = modifier.size(18.dp),
    )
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
            title = "Pro Membership Options",
            badge = if (isBillingLive) "GOOGLE PLAY" else "PREVIEW",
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
                text =
                if (isFossBuild) {
                    "This open-source edition lets you explore every Pro feature locally with zero payments."
                } else {
                    "Subscriptions open when published on Google Play. You can evaluate all Pro features free today."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlanOptionCard(
    option: AxlePlanOption,
    selected: Boolean,
    onSelect: () -> Unit,
) {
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
                    Text(option.title, style = MaterialTheme.typography.titleSmall)
                    option.badge?.let { b ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = b,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = option.cadence,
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
