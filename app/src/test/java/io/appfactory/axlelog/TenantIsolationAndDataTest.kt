package io.appfactory.axlelog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.data.repository.AxleLogRepository
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.engine.PredictiveAnalyticsEngine
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.AppStatsSummary
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleTelemetrySnapshot
import io.appfactory.axlelog.domain.model.VolumeUnit
import io.appfactory.axlelog.domain.sample.SampleGarageFactory
import io.appfactory.axlelog.platform.AccountState
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.platform.CloudSyncRequest
import io.appfactory.axlelog.platform.EntitlementSource
import io.appfactory.axlelog.platform.LocalPreviewEntitlementRepository
import io.appfactory.axlelog.platform.PlatformFactory
import io.appfactory.axlelog.platform.ResaleDossierPdfExporter
import io.appfactory.axlelog.platform.TenantConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
class TenantIsolationAndDataTest {
    @Test
    fun tenantConfig_usesStrictAxleLogTenantId() {
        assertEquals("axlelog", TenantConfig.APP_TENANT_ID)
        assertEquals(1, TenantConfig.SCHEMA_VERSION)
    }

    @Test
    fun roomDatabase_cascadeDeletesLogs_andRepositoryLoadsSampleGarage() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AxleLogDatabase.buildInMemory(context)
        val prefs = UserPreferencesRepository(context)
        val repo = AxleLogRepository(context, db, prefs)

        try {
            val vehicle = Vehicle(id = "v-del", name = "Cascade Test", initialOdometer = 1_000.0)
            repo.saveVehicle(vehicle)
            repo.saveFuelLog(
                FuelLog(
                    id = "fl-del",
                    vehicleId = vehicle.id,
                    loggedAtMs = 1_000L,
                    odometer = 1_200.0,
                    volume = 10.0,
                    volumeUnit = VolumeUnit.GAL_US,
                ),
            )
            repo.saveServiceLog(
                ServiceLog(
                    id = "sl-del",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.OIL_CHANGE,
                    title = "Oil",
                    servicedAtMs = 1_100L,
                    odometer = 1_200.0,
                ),
            )

            assertEquals(1, db.fuelLogDao().getAllSnapshot().size)
            assertEquals(1, db.serviceLogDao().getAllSnapshot().size)
            assertTrue(db.serviceIntervalDao().getAllSnapshot().isNotEmpty())

            repo.deleteVehicle(vehicle.id)
            assertTrue(db.vehicleDao().getAllSnapshot().isEmpty())
            assertTrue(db.fuelLogDao().getAllSnapshot().isEmpty())
            assertTrue(db.serviceLogDao().getAllSnapshot().isEmpty())
            assertTrue(db.serviceIntervalDao().getAllSnapshot().isEmpty())

            val active = repo.loadSampleGarage()
            assertEquals("veh-outback-2019", active.id)
            assertEquals(2, db.vehicleDao().getAllSnapshot().size)
            assertEquals(9, db.fuelLogDao().getAllSnapshot().size)
            assertEquals(4, db.serviceLogDao().getAllSnapshot().size)
        } finally {
            prefs.setActiveVehicleId(null)
            db.close()
        }
    }

    @Config(shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun resaleDossierPdfExporter_createsNonEmptyPdfDocument() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = SampleGarageFactory.createSampleGarage()
        val vehicle = bundle.vehicles.first()
        val fuelLogs = bundle.fuelLogs.filter { it.vehicleId == vehicle.id }
        val serviceLogs = bundle.serviceLogs.filter { it.vehicleId == vehicle.id }
        val rules = bundle.intervalRules.filter { it.vehicleId == vehicle.id }
        val fuelSummary = FuelEconomyEngine.computeSummary(vehicle, fuelLogs)
        val due = ServiceIntervalEngine.evaluateIntervals(vehicle, rules, serviceLogs)
        val velocity = PredictiveAnalyticsEngine.estimateDrivingVelocity(vehicle, fuelLogs, serviceLogs)
        val snapshot =
            VehicleTelemetrySnapshot(
                vehicle = vehicle,
                fuelSummary = fuelSummary,
                dueSummaries = due,
                velocityEstimate = velocity,
                predictiveForecasts = PredictiveAnalyticsEngine.forecastServiceDates(due, velocity),
                anomalies = PredictiveAnalyticsEngine.detectEconomyAnomalies(fuelSummary),
                totalServiceCostCents = serviceLogs.sumOf { (it.costCents ?: 0).toLong() },
            )

        val pdfFile = ResaleDossierPdfExporter.exportResaleDossier(context, snapshot, fuelLogs, serviceLogs)
        try {
            assertTrue(pdfFile.exists())
            assertTrue(pdfFile.length() > 0L)
            val header = pdfFile.inputStream().use { it.readNBytes(5).decodeToString() }
            assertEquals("%PDF-", header)
        } finally {
            pdfFile.delete()
        }
    }

    @Test
    fun platformAuthAndCloudSync_workCleanlyInRobolectricFallback() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authRepo = PlatformFactory.createAccountAuthRepository(context)
        val syncRepo = PlatformFactory.createCloudSyncRepository(context)

        val signIn = authRepo.signIn(null)
        assertTrue(signIn.isSuccess)
        val signedInState = authRepo.accountState.value
        assertTrue(signedInState is AccountState.SignedIn)

        val bundle = SampleGarageFactory.createSampleGarage()
        val syncResult =
            syncRepo.syncGarage(
                CloudSyncRequest(
                    accountState = signedInState,
                    vehicles = bundle.vehicles,
                    fuelLogs = bundle.fuelLogs,
                    serviceLogs = bundle.serviceLogs,
                    stats =
                    AppStatsSummary(
                        totalVehicles = bundle.vehicles.size,
                        totalFuelLogs = bundle.fuelLogs.size,
                        totalServiceLogs = bundle.serviceLogs.size,
                        totalDistanceTracked = 3_390.0,
                        lastLoggedAtMs = 1_750_000_000_000L,
                    ),
                    appVersion = "1.0.0",
                ),
            )
        assertTrue(syncResult.isSuccess)
        assertTrue(syncResult.getOrThrow().isPreviewOnly)

        authRepo.signOut()
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
    }

    @Test
    fun localPreviewEntitlementRepository_togglesFreeAndPro() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LocalPreviewEntitlementRepository(context)
        try {
            repo.setPreviewTier(AppTier.PRO)
            assertEquals(AppTier.PRO, repo.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

            repo.setPreviewTier(AppTier.FREE)
            assertEquals(AppTier.FREE, repo.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)
        } finally {
            repo.setPreviewTier(AppTier.FREE)
        }
    }

    @Test
    fun restoreFullBackupJson_returnsFailureOnOrphanVehicleIdWithoutUncaughtException() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AxleLogDatabase.buildInMemory(context)
        val prefs = UserPreferencesRepository(context)
        val repo = AxleLogRepository(context, db, prefs)
        try {
            val orphanJson =
                ImportExportCodec.encodeBackupJson(
                    vehicles = listOf(Vehicle(id = "v-real", name = "Real Car", initialOdometer = 10_000.0)),
                    fuelLogs =
                    listOf(
                        FuelLog(
                            id = "fl-orphan",
                            vehicleId = "v-missing",
                            loggedAtMs = 1_740_000_000_000L,
                            odometer = 10_200.0,
                            volume = 12.0,
                            volumeUnit = VolumeUnit.GAL_US,
                        ),
                    ),
                    serviceLogs = emptyList(),
                    intervalRules = emptyList(),
                )
            val result = repo.restoreFullBackupJson(orphanJson)
            assertTrue(result.isFailure)
            assertTrue(db.vehicleDao().getAllSnapshot().isEmpty())
            assertTrue(db.fuelLogDao().getAllSnapshot().isEmpty())
        } finally {
            prefs.setActiveVehicleId(null)
            db.close()
        }
    }

    @Test
    fun fuelLogSaveAndDelete_recalculatesVehicleOdometerBackDownAccurately() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AxleLogDatabase.buildInMemory(context)
        val prefs = UserPreferencesRepository(context)
        val repo = AxleLogRepository(context, db, prefs)
        try {
            val vehicle =
                Vehicle(
                    id = "v-odo",
                    name = "Odo Recalc Car",
                    initialOdometer = 50_000.0,
                    currentOdometer = 50_000.0,
                )
            repo.saveVehicle(vehicle)
            repo.saveFuelLog(
                FuelLog(
                    id = "fl-normal",
                    vehicleId = vehicle.id,
                    loggedAtMs = 1_000L,
                    odometer = 50_450.0,
                    volume = 12.5,
                    volumeUnit = VolumeUnit.GAL_US,
                ),
            )
            assertEquals(50_450.0, db.vehicleDao().getById(vehicle.id)!!.currentOdometer, 0.01)

            repo.saveFuelLog(
                FuelLog(
                    id = "fl-typo",
                    vehicleId = vehicle.id,
                    loggedAtMs = 2_000L,
                    odometer = 999_999.0,
                    volume = 11.0,
                    volumeUnit = VolumeUnit.GAL_US,
                ),
            )
            assertEquals(999_999.0, db.vehicleDao().getById(vehicle.id)!!.currentOdometer, 0.01)

            repo.deleteFuelLog("fl-typo")
            assertEquals(50_450.0, db.vehicleDao().getById(vehicle.id)!!.currentOdometer, 0.01)

            repo.deleteFuelLog("fl-normal")
            assertEquals(50_000.0, db.vehicleDao().getById(vehicle.id)!!.currentOdometer, 0.01)
        } finally {
            prefs.setActiveVehicleId(null)
            db.close()
        }
    }

    @Config(shadows = [ShadowPdfDocumentStub::class])
    @Test
    fun resaleDossierPdfExporter_paginatesThirtyFiveNoteHeavyServiceLogsCleanly() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bundle = SampleGarageFactory.createSampleGarage()
        val vehicle = bundle.vehicles.first()
        val fuelLogs = bundle.fuelLogs.filter { it.vehicleId == vehicle.id }
        val heavyServices =
            (1..35).map { idx ->
                ServiceLog(
                    id = "sl-heavy-$idx",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.entries[idx % ServiceType.entries.size],
                    title = "Detailed Inspection & Service #$idx",
                    servicedAtMs = 1_740_000_000_000L + idx * 86_400_000L,
                    odometer = vehicle.initialOdometer + idx * 1_000.0,
                    costCents = 7500 + idx * 100,
                    notes = "Multi-point dealer inspection #$idx, torqued drain plug & verified fluid levels.",
                )
            }
        val rules = bundle.intervalRules.filter { it.vehicleId == vehicle.id }
        val fuelSummary = FuelEconomyEngine.computeSummary(vehicle, fuelLogs)
        val due = ServiceIntervalEngine.evaluateIntervals(vehicle, rules, heavyServices)
        val velocity = PredictiveAnalyticsEngine.estimateDrivingVelocity(vehicle, fuelLogs, heavyServices)
        val snapshot =
            VehicleTelemetrySnapshot(
                vehicle = vehicle,
                fuelSummary = fuelSummary,
                dueSummaries = due,
                velocityEstimate = velocity,
                predictiveForecasts = PredictiveAnalyticsEngine.forecastServiceDates(due, velocity),
                anomalies = PredictiveAnalyticsEngine.detectEconomyAnomalies(fuelSummary),
                totalServiceCostCents = heavyServices.sumOf { (it.costCents ?: 0).toLong() },
            )

        val pdfFile = ResaleDossierPdfExporter.exportResaleDossier(context, snapshot, fuelLogs, heavyServices)
        try {
            assertTrue(pdfFile.exists())
            assertTrue(pdfFile.length() > 0L)
            val header = pdfFile.inputStream().use { it.readNBytes(5).decodeToString() }
            assertEquals("%PDF-", header)
        } finally {
            pdfFile.delete()
        }
    }
}

@Implements(PdfDocument::class)
class ShadowPdfDocumentStub {
    private val bitmaps = mutableListOf<Bitmap>()

    @Suppress("ktlint:standard:function-naming", "FunctionNaming")
    @Implementation
    fun __constructor__() = Unit

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        val bitmap = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        bitmaps += bitmap
        val canvas = Canvas(bitmap)
        return ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ClassParameter.from(Canvas::class.java, canvas),
            ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo),
        )
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        check(page.info.pageWidth > 0)
    }

    @Implementation
    fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n%%AxleLogTest\n".toByteArray())
    }

    @Implementation
    fun close() {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
        bitmaps.clear()
    }
}
