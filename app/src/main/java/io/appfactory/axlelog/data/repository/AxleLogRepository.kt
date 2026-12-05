package io.appfactory.axlelog.data.repository

import android.content.Context
import androidx.room.withTransaction
import io.appfactory.axlelog.data.local.AxleLogDatabase
import io.appfactory.axlelog.data.local.toDomain
import io.appfactory.axlelog.data.local.toEntity
import io.appfactory.axlelog.data.preferences.UserPreferencesRepository
import io.appfactory.axlelog.domain.backup.AxleLogBackupV1
import io.appfactory.axlelog.domain.backup.CsvImportResult
import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.AppStatsSummary
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.sample.SampleGarageFactory
import io.appfactory.axlelog.platform.AxleLogGlanceWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Single source of truth for vehicles, fuel logs, service logs, maintenance intervals,
 * and JSON/CSV data ownership. Automatically keeps [Vehicle.currentOdometer] synchronized
 * with logged entries and refreshes the Jetpack Glance home screen widget.
 */
@Suppress("TooManyFunctions")
class AxleLogRepository(
    private val context: Context,
    private val db: AxleLogDatabase,
    private val prefs: UserPreferencesRepository,
) {
    val vehicles: Flow<List<Vehicle>> =
        db.vehicleDao().observeAll().map { list -> list.map { it.toDomain() } }

    val fuelLogs: Flow<List<FuelLog>> =
        db.fuelLogDao().observeAll().map { list -> list.map { it.toDomain() } }

    val serviceLogs: Flow<List<ServiceLog>> =
        db.serviceLogDao().observeAll().map { list -> list.map { it.toDomain() } }

    val intervalRules: Flow<List<ServiceIntervalRule>> =
        db.serviceIntervalDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveVehicle(vehicle: Vehicle) {
        val now = System.currentTimeMillis()
        val existingRules = db.serviceIntervalDao().getForVehicle(vehicle.id)
        val normalized =
            vehicle.copy(
                currentOdometer = max(vehicle.initialOdometer, vehicle.currentOdometer),
                createdAtMs = if (vehicle.createdAtMs > 0L) vehicle.createdAtMs else now,
                updatedAtMs = now,
            )
        db.withTransaction {
            db.vehicleDao().upsert(normalized.toEntity())
            if (existingRules.isEmpty()) {
                val defaults = ServiceIntervalEngine.defaultRulesForVehicle(normalized)
                db.serviceIntervalDao().upsertAll(defaults.map { it.toEntity() })
            }
        }
        if (prefs.getSnapshot().activeVehicleId.isNullOrBlank()) {
            prefs.setActiveVehicleId(normalized.id)
        }
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun deleteVehicle(vehicleId: String) {
        db.vehicleDao().deleteById(vehicleId)
        val remaining = db.vehicleDao().getAllSnapshot().filterNot { it.archived }
        if (prefs.getSnapshot().activeVehicleId == vehicleId) {
            prefs.setActiveVehicleId(remaining.firstOrNull()?.id)
        }
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun saveFuelLog(log: FuelLog) {
        val now = System.currentTimeMillis()
        val normalized =
            log.copy(
                createdAtMs = if (log.createdAtMs > 0L) log.createdAtMs else now,
                updatedAtMs = now,
            )
        db.withTransaction {
            db.fuelLogDao().upsert(normalized.toEntity())
            recalculateVehicleOdometer(normalized.vehicleId, now)
        }
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun deleteFuelLog(logId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val vehicleId = db.fuelLogDao().getById(logId)?.vehicleId
            db.fuelLogDao().deleteById(logId)
            if (vehicleId != null) {
                recalculateVehicleOdometer(vehicleId, now)
            }
        }
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun saveServiceLog(log: ServiceLog) {
        val now = System.currentTimeMillis()
        val normalized =
            log.copy(
                createdAtMs = if (log.createdAtMs > 0L) log.createdAtMs else now,
                updatedAtMs = now,
            )
        db.withTransaction {
            db.serviceLogDao().upsert(normalized.toEntity())
            recalculateVehicleOdometer(normalized.vehicleId, now)
        }
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun deleteServiceLog(serviceId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val vehicleId = db.serviceLogDao().getById(serviceId)?.vehicleId
            db.serviceLogDao().deleteById(serviceId)
            if (vehicleId != null) {
                recalculateVehicleOdometer(vehicleId, now)
            }
        }
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun saveIntervalRule(rule: ServiceIntervalRule) {
        db.serviceIntervalDao().upsert(rule.toEntity())
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun deleteIntervalRule(ruleId: String) {
        db.serviceIntervalDao().deleteById(ruleId)
        AxleLogGlanceWidget.refreshAll(context)
    }

    suspend fun loadSampleGarage(): Vehicle {
        val bundle = SampleGarageFactory.createSampleGarage()
        db.withTransaction {
            db.vehicleDao().upsertAll(bundle.vehicles.map { it.toEntity() })
            db.fuelLogDao().upsertAll(bundle.fuelLogs.map { it.toEntity() })
            db.serviceLogDao().upsertAll(bundle.serviceLogs.map { it.toEntity() })
            db.serviceIntervalDao().upsertAll(bundle.intervalRules.map { it.toEntity() })
        }
        val first = bundle.vehicles.first()
        prefs.setActiveVehicleId(first.id)
        AxleLogGlanceWidget.refreshAll(context)
        return first
    }

    suspend fun resolveTargetVehicle(preferredId: String?): Vehicle? {
        val visible = db.vehicleDao().getAllSnapshot().map { it.toDomain() }.filterNot { it.archived }
        val activeId = prefs.getSnapshot().activeVehicleId
        return preferredId?.let { id -> visible.firstOrNull { it.id == id } }
            ?: activeId?.let { id -> visible.firstOrNull { it.id == id } }
            ?: visible.firstOrNull()
    }

    suspend fun exportFuelLogsCsv(vehicleId: String?): String {
        val target = checkNotNull(resolveTargetVehicle(vehicleId)) { "No vehicle available for CSV export." }
        val logs = db.fuelLogDao().getAllSnapshot().map { it.toDomain() }
        return withContext(Dispatchers.Default) {
            ImportExportCodec.exportFuelLogsCsv(target, logs)
        }
    }

    suspend fun exportServiceLogsCsv(vehicleId: String?): String {
        val target = checkNotNull(resolveTargetVehicle(vehicleId)) { "No vehicle available for CSV export." }
        val logs = db.serviceLogDao().getAllSnapshot().map { it.toDomain() }
        return withContext(Dispatchers.Default) {
            ImportExportCodec.exportServiceLogsCsv(target, logs)
        }
    }

    suspend fun exportFullBackupJson(): String {
        val vehicles = db.vehicleDao().getAllSnapshot().map { it.toDomain() }
        val fuelLogs = db.fuelLogDao().getAllSnapshot().map { it.toDomain() }
        val serviceLogs = db.serviceLogDao().getAllSnapshot().map { it.toDomain() }
        val rules = db.serviceIntervalDao().getAllSnapshot().map { it.toDomain() }
        return withContext(Dispatchers.Default) {
            ImportExportCodec.encodeBackupJson(vehicles, fuelLogs, serviceLogs, rules)
        }
    }

    suspend fun restoreFullBackupJson(rawJson: String): Result<AxleLogBackupV1> {
        val decoded = withContext(Dispatchers.Default) { ImportExportCodec.decodeBackupJson(rawJson) }
        val backup = decoded.getOrElse { return Result.failure(it) }
        return runCatching {
            db.withTransaction {
                db.vehicleDao().upsertAll(backup.vehicles.map { it.toEntity() })
                db.fuelLogDao().upsertAll(backup.fuelLogs.map { it.toEntity() })
                db.serviceLogDao().upsertAll(backup.serviceLogs.map { it.toEntity() })
                if (backup.intervalRules.isNotEmpty()) {
                    db.serviceIntervalDao().upsertAll(backup.intervalRules.map { it.toEntity() })
                } else {
                    backup.vehicles.forEach { v ->
                        if (db.serviceIntervalDao().getForVehicle(v.id).isEmpty()) {
                            db.serviceIntervalDao().upsertAll(
                                ServiceIntervalEngine.defaultRulesForVehicle(v).map { it.toEntity() },
                            )
                        }
                    }
                }
            }
            backup.vehicles.firstOrNull { !it.archived }?.let { prefs.setActiveVehicleId(it.id) }
            AxleLogGlanceWidget.refreshAll(context)
            backup
        }.onFailure { err ->
            if (err is CancellationException) throw err
        }
    }

    suspend fun importCsvIntoVehicleId(
        rawCsv: String,
        preferredVehicleId: String?,
        currencyCode: String? = null,
    ): Result<CsvImportResult> {
        val targetVehicle =
            resolveTargetVehicle(preferredVehicleId)
                ?: return Result.failure(IllegalStateException("No vehicle available for CSV import."))
        val resolvedCurrency = currencyCode ?: prefs.getSnapshot().currencyCode
        return importCsvIntoVehicle(rawCsv, targetVehicle, resolvedCurrency)
    }

    suspend fun importCsvIntoVehicle(
        rawCsv: String,
        targetVehicle: Vehicle,
        currencyCode: String,
    ): Result<CsvImportResult> {
        val result =
            withContext(Dispatchers.Default) {
                ImportExportCodec.importCsv(rawCsv, targetVehicle, currencyCode)
            }
        val parsed = result.getOrElse { return Result.failure(it) }
        val maxOdo =
            (parsed.fuelLogs.map { it.odometer } + parsed.serviceLogs.map { it.odometer })
                .maxOrNull() ?: targetVehicle.currentOdometer
        db.withTransaction {
            if (parsed.fuelLogs.isNotEmpty()) {
                db.fuelLogDao().upsertAll(parsed.fuelLogs.map { it.toEntity() })
            }
            if (parsed.serviceLogs.isNotEmpty()) {
                db.serviceLogDao().upsertAll(parsed.serviceLogs.map { it.toEntity() })
            }
            syncVehicleCurrentOdometer(targetVehicle.id, maxOdo, System.currentTimeMillis())
        }
        AxleLogGlanceWidget.refreshAll(context)
        return Result.success(parsed)
    }

    suspend fun getGarageSnapshotForSync(): GarageSyncPayload {
        val vehicles = db.vehicleDao().getAllSnapshot().map { it.toDomain() }
        val fuelLogs = db.fuelLogDao().getAllSnapshot().map { it.toDomain() }
        val serviceLogs = db.serviceLogDao().getAllSnapshot().map { it.toDomain() }
        val totalDist =
            vehicles.sumOf { v ->
                val vLogs = fuelLogs.filter { it.vehicleId == v.id }
                FuelEconomyEngine.computeSummary(v, vLogs).totalDistanceTracked
            }
        val lastAt =
            (fuelLogs.map { it.loggedAtMs } + serviceLogs.map { it.servicedAtMs })
                .maxOrNull()
        return GarageSyncPayload(
            vehicles = vehicles,
            fuelLogs = fuelLogs,
            serviceLogs = serviceLogs,
            stats =
            AppStatsSummary(
                totalVehicles = vehicles.size,
                totalFuelLogs = fuelLogs.size,
                totalServiceLogs = serviceLogs.size,
                totalDistanceTracked = totalDist,
                lastLoggedAtMs = lastAt,
            ),
        )
    }

    private suspend fun syncVehicleCurrentOdometer(vehicleId: String, newOdometer: Double, nowMs: Long) {
        val entity = db.vehicleDao().getById(vehicleId) ?: return
        if (newOdometer.isFinite() && newOdometer > entity.currentOdometer) {
            db.vehicleDao().upsert(
                entity.copy(
                    currentOdometer = newOdometer,
                    updatedAtMs = nowMs,
                ),
            )
        }
    }

    private suspend fun recalculateVehicleOdometer(vehicleId: String, nowMs: Long) {
        val entity = db.vehicleDao().getById(vehicleId) ?: return
        val maxFuel = db.fuelLogDao().getMaxOdometerForVehicle(vehicleId) ?: 0.0
        val maxSvc = db.serviceLogDao().getMaxOdometerForVehicle(vehicleId) ?: 0.0
        val recalculated = max(entity.initialOdometer, max(maxFuel, maxSvc))
        if (recalculated != entity.currentOdometer) {
            db.vehicleDao().upsert(
                entity.copy(
                    currentOdometer = recalculated,
                    updatedAtMs = nowMs,
                ),
            )
        }
    }
}

data class GarageSyncPayload(
    val vehicles: List<Vehicle>,
    val fuelLogs: List<FuelLog>,
    val serviceLogs: List<ServiceLog>,
    val stats: AppStatsSummary,
)
