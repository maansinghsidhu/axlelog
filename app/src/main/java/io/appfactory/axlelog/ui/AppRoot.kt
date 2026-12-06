package io.appfactory.axlelog.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.axlelog.AppContainer
import io.appfactory.axlelog.AxleLogApplication
import io.appfactory.axlelog.MainActivity
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.ThemePreference
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.components.FuelEntrySheet
import io.appfactory.axlelog.ui.components.IntervalRuleEditorSheet
import io.appfactory.axlelog.ui.components.OcrScannerSheet
import io.appfactory.axlelog.ui.components.ProPreviewSheet
import io.appfactory.axlelog.ui.components.ServiceEntrySheet
import io.appfactory.axlelog.ui.components.VehicleEditorSheet
import io.appfactory.axlelog.ui.screens.auth.AuthScreen
import io.appfactory.axlelog.ui.screens.cluster.ClusterScreen
import io.appfactory.axlelog.ui.screens.cluster.ClusterSheetState
import io.appfactory.axlelog.ui.screens.cluster.ClusterUiState
import io.appfactory.axlelog.ui.screens.cluster.ClusterViewModel
import io.appfactory.axlelog.ui.screens.guide.FieldGuideScreen
import io.appfactory.axlelog.ui.screens.guide.FieldGuideTab
import io.appfactory.axlelog.ui.screens.guide.FieldGuideUiState
import io.appfactory.axlelog.ui.screens.guide.FieldGuideViewModel
import io.appfactory.axlelog.ui.screens.logbook.LogbookScreen
import io.appfactory.axlelog.ui.screens.settings.GarageSettingsActions
import io.appfactory.axlelog.ui.screens.settings.GarageSettingsScreen
import io.appfactory.axlelog.ui.screens.settings.GarageSettingsUiState
import io.appfactory.axlelog.ui.screens.settings.GarageSettingsViewModel
import io.appfactory.axlelog.ui.screens.settings.LegalInfoDialog
import io.appfactory.axlelog.ui.screens.settings.LegalSheetKind
import io.appfactory.axlelog.ui.screens.subscription.SubscriptionScreen
import io.appfactory.axlelog.ui.theme.AxleLogTheme

@Composable
fun AppRoot(
    launchAction: String? = null,
    onLaunchActionHandled: () -> Unit = {},
    container: AppContainer? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resolvedContainer =
        remember(context, container) {
            container
                ?: (context.applicationContext as? AxleLogApplication)?.appContainer
                ?: AppContainer(context.applicationContext)
        }

    val factory = remember(resolvedContainer) { AxleViewModelFactory(resolvedContainer) }
    val clusterVm: ClusterViewModel = viewModel(factory = factory)
    val guideVm: FieldGuideViewModel = viewModel(factory = factory)
    val settingsVm: GarageSettingsViewModel = viewModel(factory = factory)

    val clusterState by clusterVm.uiState.collectAsStateWithLifecycle()
    val guideState by guideVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()

    val darkTheme =
        when (settingsState.prefs.themePreference) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.DARK -> true
            ThemePreference.LIGHT -> false
        }

    LaunchedEffect(darkTheme) {
        runCatching {
            val activity = context as? ComponentActivity ?: return@LaunchedEffect
            val style =
                if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
            activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }
    }

    AxleLogTheme(
        darkTheme = darkTheme,
        dynamicColor = settingsState.prefs.dynamicColor,
        hapticsEnabled = settingsState.prefs.hapticsEnabled,
    ) {
        AppRootContent(
            context = context,
            launchAction = launchAction,
            onLaunchActionHandled = onLaunchActionHandled,
            clusterState = clusterState,
            guideState = guideState,
            settingsState = settingsState,
            clusterVm = clusterVm,
            guideVm = guideVm,
            settingsVm = settingsVm,
            modifier = modifier,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun AppRootContent(
    context: Context,
    launchAction: String?,
    onLaunchActionHandled: () -> Unit,
    clusterState: ClusterUiState,
    guideState: FieldGuideUiState,
    settingsState: GarageSettingsUiState,
    clusterVm: ClusterViewModel,
    guideVm: FieldGuideViewModel,
    settingsVm: GarageSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    var selectedDestination by rememberSaveable { mutableStateOf(AxleDestination.CLUSTER) }
    var isAuthScreenOpen by rememberSaveable { mutableStateOf(false) }
    var isSubscriptionScreenOpen by rememberSaveable { mutableStateOf(false) }
    var activeLegalSheet by rememberSaveable { mutableStateOf<LegalSheetKind?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    AppRootSideEffects(
        context = context,
        launchAction = launchAction,
        onLaunchActionHandled = onLaunchActionHandled,
        onNavigate = { selectedDestination = it },
        snackbarHostState = snackbarHostState,
        clusterState = clusterState,
        guideState = guideState,
        settingsState = settingsState,
        clusterVm = clusterVm,
        guideVm = guideVm,
        settingsVm = settingsVm,
    )

    when {
        isAuthScreenOpen && !settingsState.isFossBuild -> {
            BackHandler { isAuthScreenOpen = false }
            AppRootAuthDestination(
                settingsState = settingsState,
                settingsVm = settingsVm,
                onCloseAuth = { isAuthScreenOpen = false },
            )
        }
        isSubscriptionScreenOpen -> {
            BackHandler { isSubscriptionScreenOpen = false }
            SubscriptionScreen(
                currentTier = settingsState.tier,
                isFossBuild = settingsState.isFossBuild,
                isBillingLive = settingsState.isBillingLive,
                onUpgradeSelected = settingsVm::activatePlanPreview,
                onRestorePurchases = settingsVm::restorePurchases,
                onOpenPrivacyPolicy = { activeLegalSheet = LegalSheetKind.PRIVACY },
                onOpenTermsOfService = { activeLegalSheet = LegalSheetKind.TERMS },
                onReportStatus = settingsVm::reportStatus,
                onBack = { isSubscriptionScreenOpen = false },
            )
        }
        else -> {
            AppRootScaffold(
                context = context,
                selectedDestination = selectedDestination,
                onSelectDestination = { selectedDestination = it },
                onOpenAuthScreen = {
                    settingsVm.clearAuthError()
                    isAuthScreenOpen = true
                },
                onOpenSubscriptionScreen = { isSubscriptionScreenOpen = true },
                onOpenLegalSheet = { activeLegalSheet = it },
                snackbarHostState = snackbarHostState,
                clusterState = clusterState,
                guideState = guideState,
                settingsState = settingsState,
                clusterVm = clusterVm,
                guideVm = guideVm,
                settingsVm = settingsVm,
                modifier = modifier,
            )
            AppRootModals(
                clusterState = clusterState,
                clusterVm = clusterVm,
                onOpenPlans = { isSubscriptionScreenOpen = true },
            )
        }
    }

    activeLegalSheet?.let { kind ->
        LegalInfoDialog(
            kind = kind,
            isFossBuild = settingsState.isFossBuild,
            onDismiss = { activeLegalSheet = null },
        )
    }
}

@Composable
private fun AppRootAuthDestination(
    settingsState: GarageSettingsUiState,
    settingsVm: GarageSettingsViewModel,
    onCloseAuth: () -> Unit,
) {
    AuthScreen(
        isBusy = settingsState.isAuthBusy,
        authError = settingsState.authError,
        onClearError = settingsVm::clearAuthError,
        onGoogleSignIn = { activity -> settingsVm.signInWithGoogle(activity, onCloseAuth) },
        onEmailSignIn = { email, pass -> settingsVm.signInWithEmail(email, pass, onCloseAuth) },
        onCreateAccount = { email, pass, name ->
            settingsVm.createAccountWithEmail(email, pass, name, onCloseAuth)
        },
        onSendPasswordReset = settingsVm::sendPasswordReset,
        onContinueOffline = {
            settingsVm.clearAuthError()
            onCloseAuth()
        },
    )
}

@Suppress("LongParameterList")
@Composable
private fun AppRootSideEffects(
    context: Context,
    launchAction: String?,
    onLaunchActionHandled: () -> Unit,
    onNavigate: (AxleDestination) -> Unit,
    snackbarHostState: SnackbarHostState,
    clusterState: ClusterUiState,
    guideState: FieldGuideUiState,
    settingsState: GarageSettingsUiState,
    clusterVm: ClusterViewModel,
    guideVm: FieldGuideViewModel,
    settingsVm: GarageSettingsViewModel,
) {
    LaunchedEffect(launchAction, clusterState.isLoading) {
        if (launchAction == null || clusterState.isLoading) return@LaunchedEffect
        when (launchAction) {
            MainActivity.ACTION_LOG_FUEL -> {
                onNavigate(AxleDestination.CLUSTER)
                clusterVm.openFuelShortcut()
                onLaunchActionHandled()
            }
            MainActivity.ACTION_LOG_SERVICE -> {
                onNavigate(AxleDestination.CLUSTER)
                clusterVm.openServiceShortcut()
                onLaunchActionHandled()
            }
            MainActivity.ACTION_WARNING_LIGHTS -> {
                onNavigate(AxleDestination.GUIDE)
                guideVm.selectTab(FieldGuideTab.LIGHTS)
                onLaunchActionHandled()
            }
            else -> onLaunchActionHandled()
        }
    }
    LaunchedEffect(clusterState.statusMessage) {
        clusterState.statusMessage?.let {
            snackbarHostState.showSnackbar(it.resolve(context))
            clusterVm.clearStatusMessage()
        }
    }
    LaunchedEffect(guideState.feedbackMessage) {
        guideState.feedbackMessage?.let {
            snackbarHostState.showSnackbar(it.resolve(context))
            guideVm.clearFeedback()
        }
    }
    LaunchedEffect(settingsState.statusMessage) {
        settingsState.statusMessage?.let {
            snackbarHostState.showSnackbar(it.resolve(context))
            settingsVm.clearStatusMessage()
        }
    }
    LaunchedEffect(clusterState.exportedPdfFile) {
        val file = clusterState.exportedPdfFile ?: return@LaunchedEffect
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val share =
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            context.startActivity(
                Intent.createChooser(share, context.getString(R.string.share_resale_dossier_chooser)),
            )
        }.onFailure {
            snackbarHostState.showSnackbar(context.getString(R.string.pdf_saved_fallback, file.name))
        }
        clusterVm.consumeExportedPdf()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
private fun AppRootScaffold(
    context: Context,
    selectedDestination: AxleDestination,
    onSelectDestination: (AxleDestination) -> Unit,
    onOpenAuthScreen: () -> Unit,
    onOpenSubscriptionScreen: () -> Unit,
    onOpenLegalSheet: (LegalSheetKind) -> Unit,
    snackbarHostState: SnackbarHostState,
    clusterState: ClusterUiState,
    guideState: FieldGuideUiState,
    settingsState: GarageSettingsUiState,
    clusterVm: ClusterViewModel,
    guideVm: FieldGuideViewModel,
    settingsVm: GarageSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    },
                    actions = {
                        if (clusterState.tier == AppTier.PRO) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(end = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.badge_pro),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    },
                    colors =
                    TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        AxleDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = selectedDestination == dest,
                                onClick = { onSelectDestination(dest) },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = { Text(stringResource(dest.labelRes)) },
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useNavRail) {
                    NavigationRail(windowInsets = WindowInsets(0)) {
                        AxleDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = selectedDestination == dest,
                                onClick = { onSelectDestination(dest) },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = { Text(stringResource(dest.labelRes)) },
                            )
                        }
                    }
                }
                AppRootDestinationBody(
                    context = context,
                    destination = selectedDestination,
                    onOpenAuthScreen = onOpenAuthScreen,
                    onOpenSubscriptionScreen = onOpenSubscriptionScreen,
                    onOpenLegalSheet = onOpenLegalSheet,
                    clusterState = clusterState,
                    guideState = guideState,
                    settingsState = settingsState,
                    clusterVm = clusterVm,
                    guideVm = guideVm,
                    settingsVm = settingsVm,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun AppRootDestinationBody(
    context: Context,
    destination: AxleDestination,
    onOpenAuthScreen: () -> Unit,
    onOpenSubscriptionScreen: () -> Unit,
    onOpenLegalSheet: (LegalSheetKind) -> Unit,
    clusterState: ClusterUiState,
    guideState: FieldGuideUiState,
    settingsState: GarageSettingsUiState,
    clusterVm: ClusterViewModel,
    guideVm: FieldGuideViewModel,
    settingsVm: GarageSettingsViewModel,
    modifier: Modifier = Modifier,
) {
    when (destination) {
        AxleDestination.CLUSTER ->
            ClusterScreen(
                uiState = clusterState,
                onSelectVehicle = clusterVm::selectVehicle,
                onAddVehicle = { clusterVm.openSheet(ClusterSheetState.VehicleEditor(null)) },
                onLoadSampleGarage = clusterVm::loadSampleGarage,
                onLogFuel = { clusterVm.openSheet(ClusterSheetState.FuelEditor(null)) },
                onOpenOcrScanner = clusterVm::openOcrScanner,
                onLogService = { clusterVm.openSheet(ClusterSheetState.ServiceEditor(null)) },
                onEditFuel = { log -> clusterVm.openSheet(ClusterSheetState.FuelEditor(log)) },
                onEditService = { svc -> clusterVm.openSheet(ClusterSheetState.ServiceEditor(svc)) },
                onOpenProPreview = { title ->
                    clusterVm.openSheet(ClusterSheetState.ProUpgradePreview(title))
                },
                modifier = modifier,
            )
        AxleDestination.LOGBOOK ->
            LogbookScreen(
                uiState = clusterState,
                onSelectTab = clusterVm::selectLogbookTab,
                onAddFuel = { clusterVm.openSheet(ClusterSheetState.FuelEditor(null)) },
                onEditFuel = { log -> clusterVm.openSheet(ClusterSheetState.FuelEditor(log)) },
                onDeleteFuel = clusterVm::deleteFuelLog,
                onAddService = { clusterVm.openSheet(ClusterSheetState.ServiceEditor(null)) },
                onEditService = { svc -> clusterVm.openSheet(ClusterSheetState.ServiceEditor(svc)) },
                onDeleteService = clusterVm::deleteServiceLog,
                onAddInterval = { clusterVm.openSheet(ClusterSheetState.IntervalEditor(null)) },
                onEditInterval = { r -> clusterVm.openSheet(ClusterSheetState.IntervalEditor(r)) },
                onExportResalePdf = { clusterVm.exportResalePdf(context) },
                modifier = modifier,
            )
        AxleDestination.GUIDE ->
            FieldGuideScreen(
                uiState = guideState,
                activeVehicle = clusterState.activeVehicle,
                onSelectTab = guideVm::selectTab,
                onVinChange = guideVm::updateVinInput,
                onApplyVinToVehicle = guideVm::applyDecodedVinToVehicle,
                onLightsSearch = guideVm::updateLightsSearch,
                onSelectLight = guideVm::selectWarningLight,
                onObdSearch = guideVm::updateObdSearch,
                modifier = modifier,
            )
        AxleDestination.GARAGE ->
            GarageSettingsDestination(
                context = context,
                settingsState = settingsState,
                activeVehicle = clusterState.activeVehicle,
                clusterVm = clusterVm,
                settingsVm = settingsVm,
                onOpenAuthScreen = onOpenAuthScreen,
                onOpenSubscriptionScreen = onOpenSubscriptionScreen,
                onOpenLegalSheet = onOpenLegalSheet,
                modifier = modifier,
            )
    }
}

@Suppress("LongParameterList")
@Composable
private fun GarageSettingsDestination(
    context: Context,
    settingsState: GarageSettingsUiState,
    activeVehicle: io.appfactory.axlelog.domain.model.Vehicle?,
    clusterVm: ClusterViewModel,
    settingsVm: GarageSettingsViewModel,
    onOpenAuthScreen: () -> Unit,
    onOpenSubscriptionScreen: () -> Unit,
    onOpenLegalSheet: (LegalSheetKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions =
        remember(context, clusterVm, settingsVm, onOpenAuthScreen, onOpenSubscriptionScreen, onOpenLegalSheet) {
            GarageSettingsActions(
                onEditVehicle = { v -> clusterVm.openSheet(ClusterSheetState.VehicleEditor(v)) },
                onDeleteVehicle = settingsVm::deleteVehicle,
                onAddVehicle = { clusterVm.openSheet(ClusterSheetState.VehicleEditor(null)) },
                onOpenAuthScreen = onOpenAuthScreen,
                onOpenSubscriptionScreen = onOpenSubscriptionScreen,
                onSetPreviewTier = settingsVm::setPreviewTier,
                onSetTheme = settingsVm::setThemePreference,
                onSetDynamicColor = settingsVm::setDynamicColor,
                onSetHapticsEnabled = settingsVm::setHapticsEnabled,
                onSetCurrency = settingsVm::setCurrencyCode,
                onSetEconomyUnit = settingsVm::setEconomyUnit,
                onToggleReminders = { enable -> settingsVm.toggleServiceReminders(context, enable) },
                onCheckRemindersNow = { settingsVm.checkRemindersNow(context) },
                onBuildBackupJson = settingsVm::buildJsonBackup,
                onRestoreBackupJson = settingsVm::restoreJsonBackup,
                onBuildFuelCsv = settingsVm::buildFuelCsv,
                onBuildServiceCsv = settingsVm::buildServiceCsv,
                onImportCsv = settingsVm::importCsv,
                onExportResalePdf = { clusterVm.exportResalePdf(context) },
                onSyncCloud = settingsVm::syncCloud,
                onSignOut = settingsVm::signOut,
                onBeginDeleteAccount = settingsVm::beginDeleteAccount,
                onAdvanceDeleteStepTwo = settingsVm::advanceDeleteAccountToStepTwo,
                onConfirmDeleteAccount = settingsVm::confirmDeleteAccount,
                onReauthGoogle = settingsVm::reauthenticateWithGoogleAndDelete,
                onReauthPassword = settingsVm::reauthenticateWithPasswordAndDelete,
                onDismissDeleteAccount = settingsVm::dismissDeleteAccount,
                onClearCache = { settingsVm.clearAppCache(context) },
                onOpenLegalSheet = onOpenLegalSheet,
                onReportStatus = settingsVm::reportStatus,
            )
        }
    GarageSettingsScreen(
        uiState = settingsState,
        activeVehicle = activeVehicle,
        actions = actions,
        modifier = modifier,
    )
}

@Composable
private fun AppRootModals(clusterState: ClusterUiState, clusterVm: ClusterViewModel, onOpenPlans: () -> Unit) {
    val activeVehicle = clusterState.activeVehicle
    when (val sheet = clusterState.activeSheet) {
        ClusterSheetState.None -> Unit
        is ClusterSheetState.FuelEditor ->
            if (activeVehicle != null) {
                FuelEntrySheet(
                    vehicle = activeVehicle,
                    existingLog = sheet.existing,
                    lastOdometer = activeVehicle.currentOdometer,
                    currencyCode = clusterState.currencyCode,
                    economyUnit =
                    clusterState.telemetry?.fuelSummary?.economyUnit
                        ?: EconomyDisplayUnit.defaultFor(activeVehicle.fuelType, activeVehicle.odometerUnit),
                    ocrPrefill = clusterState.pendingOcrPrefill,
                    isPro = clusterState.tier == AppTier.PRO,
                    onOpenOcrScanner = clusterVm::openOcrScanner,
                    onConsumeOcrPrefill = clusterVm::consumeOcrPrefill,
                    onSave = clusterVm::saveFuelLog,
                    onDismiss = clusterVm::dismissSheet,
                )
            }
        is ClusterSheetState.ServiceEditor ->
            if (activeVehicle != null) {
                ServiceEntrySheet(
                    vehicle = activeVehicle,
                    existingLog = sheet.existing,
                    currencyCode = clusterState.currencyCode,
                    intervalRules = clusterState.activeIntervalRules,
                    onSave = clusterVm::saveServiceLog,
                    onDismiss = clusterVm::dismissSheet,
                )
            }
        is ClusterSheetState.VehicleEditor ->
            VehicleEditorSheet(
                existingVehicle = sheet.existing,
                onSave = clusterVm::saveVehicle,
                onDismiss = clusterVm::dismissSheet,
            )
        is ClusterSheetState.IntervalEditor ->
            if (activeVehicle != null) {
                IntervalRuleEditorSheet(
                    vehicle = activeVehicle,
                    existingRule = sheet.existing,
                    onSave = clusterVm::saveIntervalRule,
                    onDismiss = clusterVm::dismissSheet,
                )
            }
        is ClusterSheetState.ProUpgradePreview ->
            ProPreviewSheet(
                featureTitle = sheet.featureTitleRes?.let { stringResource(it) } ?: sheet.featureTitle,
                isProActive = clusterState.tier == AppTier.PRO,
                onEnableProPreview = clusterVm::enableProPreview,
                onOpenPlans = onOpenPlans,
                onDismiss = clusterVm::dismissSheet,
            )
    }

    if (clusterState.isOcrSheetOpen) {
        OcrScannerSheet(
            isScanning = clusterState.isOcrScanning,
            lastResult = clusterState.lastOcrResult,
            currencyCode = clusterState.currencyCode,
            onAnalyzeBitmap = clusterVm::analyzeOcrBitmap,
            onApplyResult = clusterVm::applyOcrResult,
            onDismiss = clusterVm::closeOcrScanner,
        )
    }
}

private class AxleViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val savedStateHandle = extras.createSavedStateHandle()
        return when {
            modelClass.isAssignableFrom(ClusterViewModel::class.java) ->
                ClusterViewModel(
                    repository = container.repository,
                    prefsRepository = container.preferencesRepository,
                    entitlementRepository = container.entitlementRepository,
                    ocrEngine = container.ocrEngine,
                    savedStateHandle = savedStateHandle,
                ) as T
            modelClass.isAssignableFrom(FieldGuideViewModel::class.java) ->
                FieldGuideViewModel(
                    repository = container.repository,
                    savedStateHandle = savedStateHandle,
                ) as T
            modelClass.isAssignableFrom(GarageSettingsViewModel::class.java) ->
                GarageSettingsViewModel(
                    repository = container.repository,
                    prefsRepository = container.preferencesRepository,
                    entitlementRepository = container.entitlementRepository,
                    authRepository = container.accountAuthRepository,
                    cloudSyncRepository = container.cloudSyncRepository,
                ) as T
            else -> error("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
