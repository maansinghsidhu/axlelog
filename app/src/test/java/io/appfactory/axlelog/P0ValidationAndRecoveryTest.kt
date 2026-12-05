package io.appfactory.axlelog

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.engine.PredictiveAnalyticsEngine
import io.appfactory.axlelog.domain.model.DrivingVelocityEstimate
import io.appfactory.axlelog.domain.model.ForecastConfidence
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.IntervalStatus
import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceDueSummary
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.EntitlementRepository
import io.appfactory.axlelog.platform.EntitlementSource
import io.appfactory.axlelog.platform.ocr.OcrEngine
import io.appfactory.axlelog.ui.screens.cluster.ClusterSheetState
import io.appfactory.axlelog.ui.screens.cluster.ClusterViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class P0ValidationAndRecoveryTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }
    private val sampleVehicle =
        Vehicle(
            id = "v-p0",
            name = "2020 Civic",
            fuelType = FuelType.GASOLINE,
            odometerUnit = OdometerUnit.MI,
            initialOdometer = 10_000.0,
            currentOdometer = 15_000.0,
        )

    @Test
    fun csvImport_excludesFuelGradeWhenResolvingFuelVolume_andPrefersExactColumnMatch() {
        val csvWithLitres =
            """
            Date,Odometer,FuelGrade,Litres,Notes
            2025-04-01,15200,91,42.50,Premium fill
            """.trimIndent()
        val resLitres = ImportExportCodec.importCsv(csvWithLitres, sampleVehicle).getOrThrow()
        assertEquals(1, resLitres.fuelLogs.size)
        assertEquals(42.50, resLitres.fuelLogs.single().volume, 0.001)
        assertEquals("91", resLitres.fuelLogs.single().fuelGrade)

        val csvWithFuelPrefix =
            """
            Date,Odometer,FuelGrade,Fuel (gal),Notes
            2025-04-02,15500,87,12.75,Regular fill
            """.trimIndent()
        val resPrefix = ImportExportCodec.importCsv(csvWithFuelPrefix, sampleVehicle).getOrThrow()
        assertEquals(1, resPrefix.fuelLogs.size)
        assertEquals(12.75, resPrefix.fuelLogs.single().volume, 0.001)
        assertEquals("87", resPrefix.fuelLogs.single().fuelGrade)
    }

    @Test
    fun csvImport_parsesEuropeanGroupingAndDecimalNumbers() {
        val euCsv =
            """
            Date;Odometer;Volume;Cost;Notes
            2025-04-05;"64.200,5";"14,25";"1.234,56";Euro format
            """.trimIndent()
        val res = ImportExportCodec.importCsv(euCsv, sampleVehicle).getOrThrow()
        assertEquals(1, res.fuelLogs.size)
        val log = res.fuelLogs.single()
        assertEquals(64_200.5, log.odometer, 0.01)
        assertEquals(14.25, log.volume, 0.001)
        assertEquals(123_456, log.totalCostCents)
    }

    @Test
    fun csvImport_recoversSubsequentRowsAfterUnclosedQuote() {
        val malformedCsv =
            """
            Date,Odometer,Volume,Cost,Notes
            2025-04-01,15100,11.00,40.00,"Unclosed quote here
            2025-04-02,15400,12.50,45.00,Recovered row 1
            2025-04-03,15700,13.00,47.00,Recovered row 2
            """.trimIndent()
        val res = ImportExportCodec.importCsv(malformedCsv, sampleVehicle).getOrThrow()
        assertEquals(3, res.fuelLogs.size)
        assertEquals(15_400.0, res.fuelLogs[1].odometer, 0.01)
        assertEquals(15_700.0, res.fuelLogs[2].odometer, 0.01)
    }

    @Test
    fun decodeBackupJson_rejectsOversizedStringsAndNegativeTimestamps() {
        val baseFuel = sampleFuelLog()
        val baseService = sampleServiceLog()

        val hugeNotesJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle.copy(notes = "a".repeat(2_001))),
                fuelLogs = emptyList(),
                serviceLogs = emptyList(),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(hugeNotesJson).isFailure)

        val hugeTitleJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = emptyList(),
                serviceLogs = listOf(baseService.copy(title = "x".repeat(121))),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(hugeTitleJson).isFailure)

        val negativeTsJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = listOf(baseFuel.copy(loggedAtMs = -1L)),
                serviceLogs = emptyList(),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(negativeTsJson).isFailure)
    }

    @Test
    fun decodeBackupJson_rejectsInvalidIntervalsAndExtremeNumbers() {
        val baseFuel = sampleFuelLog()
        val baseRule = sampleIntervalRule()

        listOf(
            baseRule.copy(intervalMonths = 0),
            baseRule.copy(intervalMonths = -3),
            baseRule.copy(intervalMonths = 601),
            baseRule.copy(intervalDistance = null, intervalMonths = null),
            baseRule.copy(intervalDistance = 2_000_000.0),
        ).forEach { invalidRule ->
            val badRuleJson =
                ImportExportCodec.encodeBackupJson(
                    vehicles = listOf(sampleVehicle),
                    fuelLogs = emptyList(),
                    serviceLogs = emptyList(),
                    intervalRules = listOf(invalidRule),
                )
            assertTrue(ImportExportCodec.decodeBackupJson(badRuleJson).isFailure)
        }

        listOf(
            baseFuel.copy(odometer = 1e300),
            baseFuel.copy(volume = 1e300),
            baseFuel.copy(volume = 1e-300),
        ).forEach { extremeFuel ->
            val badFuelJson =
                ImportExportCodec.encodeBackupJson(
                    vehicles = listOf(sampleVehicle),
                    fuelLogs = listOf(extremeFuel),
                    serviceLogs = emptyList(),
                    intervalRules = emptyList(),
                )
            assertTrue(ImportExportCodec.decodeBackupJson(badFuelJson).isFailure)
        }
    }

    private fun sampleFuelLog() = FuelLog(
        id = "fl-1",
        vehicleId = sampleVehicle.id,
        loggedAtMs = 1_740_000_000_000L,
        odometer = 15_100.0,
        volume = 12.0,
        volumeUnit = VolumeUnit.GAL_US,
    )

    private fun sampleServiceLog() = ServiceLog(
        id = "sl-1",
        vehicleId = sampleVehicle.id,
        serviceType = ServiceType.OIL_CHANGE,
        title = "Oil",
        servicedAtMs = 1_740_000_000_000L,
        odometer = 15_000.0,
    )

    private fun sampleIntervalRule() = ServiceIntervalRule(
        id = "r-1",
        vehicleId = sampleVehicle.id,
        serviceType = ServiceType.OIL_CHANGE,
        title = "Oil",
        intervalDistance = 5_000.0,
        intervalMonths = 6,
    )

    @Test
    fun predictiveAnalytics_boundsHugeAndNegativeRemainingDistancesWithoutOverflow() {
        val nowMs = 1_750_000_000_000L
        val rule =
            ServiceIntervalRule(
                id = "r-overflow",
                vehicleId = sampleVehicle.id,
                serviceType = ServiceType.OIL_CHANGE,
                title = "Oil",
                intervalDistance = 5_000.0,
                intervalMonths = null,
            )
        val hugeFutureDue =
            ServiceDueSummary(
                rule = rule,
                lastService = null,
                baselineOdometer = 0.0,
                baselineAtMs = nowMs,
                targetOdometer = 1e300,
                targetDateMs = null,
                remainingDistance = 1e300,
                remainingDays = null,
                wearRatio = 0f,
                status = IntervalStatus.OK,
            )
        val hugeOverdue = hugeFutureDue.copy(remainingDistance = -1e300, status = IntervalStatus.OVERDUE)
        val velocity = DrivingVelocityEstimate(30.0, 10.0, ForecastConfidence.MEDIUM)

        val forecasts =
            PredictiveAnalyticsEngine.forecastServiceDates(listOf(hugeFutureDue, hugeOverdue), velocity, nowMs)
        assertEquals(2, forecasts.size)

        val future = forecasts[0]
        assertNotNull(future.projectedDueDateMs)
        assertTrue(future.projectedDueDateMs!! >= nowMs)
        assertTrue(future.projectedDaysRemaining!! in 0L..36_500L)

        val overdue = forecasts[1]
        assertNotNull(overdue.projectedDueDateMs)
        assertTrue(overdue.projectedDueDateMs!! >= 0L)
        assertTrue(overdue.projectedDaysRemaining!! in -36_500L..0L)
    }

    @Test
    fun repositoryResolvesTargetVehicleFromDbAfterProcessDeath_andViewModelRestoresSheet() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AxleLogDatabase.buildInMemory(context)
        val prefs = UserPreferencesRepository(context)
        val repo = AxleLogRepository(context, db, prefs)

        try {
            repo.saveVehicle(sampleVehicle)
            val csv = "Date,Odometer,Volume,Cost\n2025-04-01,15250,11.50,41.00"
            val imported = repo.importCsvIntoVehicleId(csv, preferredVehicleId = null).getOrThrow()
            assertEquals(1, imported.fuelLogs.size)
            val exportedCsv = repo.exportFuelLogsCsv(vehicleId = null)
            assertTrue(exportedCsv.contains("15250"))

            val handle = SavedStateHandle()
            val fakeEnt = FakeEntitlementRepository()
            val fakeOcr = FakeOcrEngine()
            val vm1 = ClusterViewModel(repo, prefs, fakeEnt, fakeOcr, handle)
            val firstState = withTimeout(10_000L) { vm1.uiState.first { !it.isLoading } }
            assertEquals(sampleVehicle.id, firstState.activeVehicle?.id)

            vm1.openSheet(ClusterSheetState.VehicleEditor(sampleVehicle))
            vm1.applyOcrResult(OcrParseResult(odometerReading = 15_300.0, fuelVolume = 10.5))

            // Recreate ViewModel from the same SavedStateHandle (simulating process death restore)
            val vm2 = ClusterViewModel(repo, prefs, fakeEnt, fakeOcr, handle)
            val restored = withTimeout(10_000L) { vm2.uiState.first { !it.isLoading } }
            assertTrue(restored.activeSheet is ClusterSheetState.FuelEditor)
            assertEquals(15_300.0, restored.pendingOcrPrefill?.odometerReading ?: 0.0, 0.01)
        } finally {
            prefs.setActiveVehicleId(null)
            db.close()
        }
    }

    private class FakeEntitlementRepository : EntitlementRepository {
        override val tier: StateFlow<AppTier> = MutableStateFlow(AppTier.PRO)
        override val source: StateFlow<EntitlementSource> = MutableStateFlow(EntitlementSource.LOCAL_PREVIEW_UNLOCK)
        override val isBillingLive: Boolean = false

        override suspend fun setPreviewTier(tier: AppTier) = Unit

        override suspend fun refreshEntitlements() = Unit
    }

    private class FakeOcrEngine : OcrEngine {
        override val engineLabel: String = "FakeOCR"

        override suspend fun recognizeOdometerAndPump(
            bitmap: Bitmap,
            currentVehicleOdometer: Double?,
        ): OcrParseResult = OcrParseResult()
    }
}
