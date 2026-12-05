package io.appfactory.axlelog.domain.backup

import io.appfactory.axlelog.domain.model.AxleLogBounds
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

@Serializable
data class AxleLogBackupV1(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val vehicles: List<Vehicle>,
    val fuelLogs: List<FuelLog>,
    val serviceLogs: List<ServiceLog>,
    val intervalRules: List<ServiceIntervalRule> = emptyList(),
)

data class CsvImportResult(
    val sourceFormat: String,
    val fuelLogs: List<FuelLog>,
    val serviceLogs: List<ServiceLog>,
    val skippedRows: Int,
)

/**
 * Full JSON backup/restore + Fuelio / Car Report / LubeLogger / AxleLog CSV importer & RFC-4180 exporter.
 */
object ImportExportCodec {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encodeBackupJson(
        vehicles: List<Vehicle>,
        fuelLogs: List<FuelLog>,
        serviceLogs: List<ServiceLog>,
        intervalRules: List<ServiceIntervalRule>,
        nowMs: Long = System.currentTimeMillis(),
    ): String = json.encodeToString(
        AxleLogBackupV1(
            schemaVersion = 1,
            exportedAtMs = nowMs,
            vehicles = vehicles,
            fuelLogs = fuelLogs,
            serviceLogs = serviceLogs,
            intervalRules = intervalRules,
        ),
    )

    private const val MAX_BACKUP_JSON_CHARS = 10 * 1024 * 1024

    fun decodeBackupJson(rawJson: String): Result<AxleLogBackupV1> = runCatching {
        val clean = rawJson.removePrefix("\uFEFF").trim()
        require(clean.length <= MAX_BACKUP_JSON_CHARS) { "Backup file exceeds maximum allowed size." }
        val parsed = json.decodeFromString<AxleLogBackupV1>(clean)
        require(parsed.schemaVersion in 1..10) { "Unsupported backup schema version: ${parsed.schemaVersion}" }
        require(parsed.exportedAtMs >= 0L) { "Invalid backup timestamp." }
        BackupIntegrityValidator.validate(parsed)
        parsed
    }

    fun formatCurrencyCents(cents: Long, currencyCode: String): String {
        val symbol =
            when (currencyCode.uppercase(Locale.US)) {
                "USD", "CAD", "AUD" -> "$"
                "EUR" -> "€"
                "GBP" -> "£"
                else -> "${currencyCode.uppercase(Locale.US)} "
            }
        return "$symbol${String.format(Locale.US, "%.2f", cents / 100.0)}"
    }

    fun exportFuelLogsCsv(vehicle: Vehicle, logs: List<FuelLog>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "Date,Odometer,OdometerUnit,Volume,VolumeUnit,TotalCost,Currency," +
                "FullTank,MissedPrevious,Grade,Notes",
        )
        logs.filter { it.vehicleId == vehicle.id }
            .sortedBy { it.odometer }
            .forEach { log ->
                val date = formatIsoDate(log.loggedAtMs)
                val costStr = log.totalCostCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: ""
                sb.appendLine(
                    listOf(
                        date,
                        formatNumber(log.odometer),
                        vehicle.odometerUnit.shortLabel,
                        formatNumber(log.volume),
                        log.volumeUnit.firestoreValue,
                        costStr,
                        log.currencyCode,
                        log.fullTank.toString(),
                        log.missedPrevious.toString(),
                        log.fuelGrade,
                        log.notes,
                    ).joinToString(",") { escapeCsv(it) },
                )
            }
        return sb.toString()
    }

    fun exportServiceLogsCsv(vehicle: Vehicle, logs: List<ServiceLog>): String {
        val sb = StringBuilder()
        sb.appendLine("Date,Odometer,OdometerUnit,ServiceType,Title,Cost,Currency,NextDueOdometer,NextDueDate,Notes")
        logs.filter { it.vehicleId == vehicle.id }
            .sortedBy { it.odometer }
            .forEach { log ->
                val date = formatIsoDate(log.servicedAtMs)
                val costStr = log.costCents?.let { String.format(Locale.US, "%.2f", it / 100.0) } ?: ""
                val nextOdoStr = log.nextDueOdometer?.let { formatNumber(it) } ?: ""
                sb.appendLine(
                    listOf(
                        date,
                        formatNumber(log.odometer),
                        vehicle.odometerUnit.shortLabel,
                        log.serviceType.firestoreValue,
                        log.title,
                        costStr,
                        log.currencyCode,
                        nextOdoStr,
                        log.nextDueDateYmd.orEmpty(),
                        log.notes,
                    ).joinToString(",") { escapeCsv(it) },
                )
            }
        return sb.toString()
    }

    fun importCsv(rawCsv: String, targetVehicle: Vehicle, defaultCurrency: String = "USD"): Result<CsvImportResult> =
        runCatching {
            CsvImportHelper.importCsv(rawCsv, targetVehicle, defaultCurrency)
        }

    fun formatIsoDate(epochMs: Long): String = Instant.ofEpochMilli(epochMs)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .toString()

    private fun formatNumber(value: Double): String = when {
        !value.isFinite() -> "0"
        value in -9e15..9e15 && value % 1.0 == 0.0 -> value.toLong().toString()
        else -> String.format(Locale.US, "%.2f", value)
    }

    private fun escapeCsv(field: String): String =
        if (field.contains(',') || field.contains('"') || field.contains('\n')) {
            "\"${field.replace("\"", "\"\"")}\""
        } else {
            field
        }
}

private object BackupIntegrityValidator {
    fun validate(backup: AxleLogBackupV1) {
        val noLogsOrRules = backup.fuelLogs.isEmpty() && backup.serviceLogs.isEmpty() && backup.intervalRules.isEmpty()
        require(backup.vehicles.isNotEmpty() || noLogsOrRules) {
            "Backup file contains logs or interval rules without any vehicle metadata."
        }
        val vehicleIds = validateVehicles(backup.vehicles)
        validateFuelLogs(backup.fuelLogs, vehicleIds)
        validateServiceLogs(backup.serviceLogs, vehicleIds)
        validateIntervalRules(backup.intervalRules, vehicleIds)
    }

    private fun validateVehicles(vehicles: List<Vehicle>): Set<String> {
        val ids = HashSet<String>(vehicles.size)
        vehicles.forEach { v ->
            require(v.id.isNotBlank() && v.id.length <= AxleLogBounds.MAX_ID_CHARS) {
                "Invalid vehicle id in backup."
            }
            require(v.name.isNotBlank() && v.name.length <= AxleLogBounds.MAX_NAME_CHARS) {
                "Invalid vehicle name in backup."
            }
            require(v.make.length <= AxleLogBounds.MAX_MAKE_MODEL_CHARS) { "Vehicle make exceeds max length." }
            require(v.model.length <= AxleLogBounds.MAX_MAKE_MODEL_CHARS) { "Vehicle model exceeds max length." }
            require(v.modelYear == null || v.modelYear in 1900..2100) { "Invalid vehicle model year." }
            require(v.vin.length <= AxleLogBounds.MAX_VIN_CHARS) { "Vehicle VIN exceeds max length." }
            require(v.notes.length <= AxleLogBounds.MAX_NOTES_CHARS) { "Vehicle notes exceed max length." }
            require(v.initialOdometer.isFinite() && v.initialOdometer in 0.0..AxleLogBounds.MAX_ODOMETER) {
                "Invalid initial odometer."
            }
            require(v.currentOdometer.isFinite() && v.currentOdometer in 0.0..AxleLogBounds.MAX_ODOMETER) {
                "Invalid current odometer."
            }
            require(
                v.tankCapacity == null ||
                    (
                        v.tankCapacity.isFinite() &&
                            v.tankCapacity > 0.0 &&
                            v.tankCapacity <= AxleLogBounds.MAX_FUEL_VOLUME
                        ),
            ) {
                "Invalid tank capacity."
            }
            require(v.createdAtMs >= 0L && v.updatedAtMs >= 0L) { "Invalid vehicle timestamp." }
            ids.add(v.id)
        }
        return ids
    }

    private fun validateFuelLogs(logs: List<FuelLog>, vehicleIds: Set<String>) {
        logs.forEach { log ->
            require(
                log.id.isNotBlank() &&
                    log.id.length <= AxleLogBounds.MAX_ID_CHARS &&
                    log.vehicleId in vehicleIds,
            ) {
                "Fuel log ${log.id} references unknown or invalid vehicle ${log.vehicleId}."
            }
            require(log.loggedAtMs >= 0L && log.createdAtMs >= 0L && log.updatedAtMs >= 0L) {
                "Invalid fuel log timestamp."
            }
            require(log.odometer.isFinite() && log.odometer in 0.0..AxleLogBounds.MAX_ODOMETER) {
                "Invalid fuel log odometer."
            }
            require(
                log.volume.isFinite() &&
                    log.volume in AxleLogBounds.MIN_FUEL_VOLUME..AxleLogBounds.MAX_FUEL_VOLUME,
            ) {
                "Invalid fuel log volume."
            }
            require(log.totalCostCents == null || log.totalCostCents >= 0) { "Invalid fuel log cost." }
            require(log.currencyCode.isNotBlank() && log.currencyCode.length <= AxleLogBounds.MAX_CURRENCY_CHARS) {
                "Invalid fuel log currency code."
            }
            require(log.fuelGrade.length <= AxleLogBounds.MAX_FUEL_GRADE_CHARS) { "Fuel grade exceeds max length." }
            require(log.notes.length <= AxleLogBounds.MAX_NOTES_CHARS) { "Fuel log notes exceed max length." }
        }
    }

    private fun validateServiceLogs(logs: List<ServiceLog>, vehicleIds: Set<String>) {
        logs.forEach { log ->
            require(
                log.id.isNotBlank() &&
                    log.id.length <= AxleLogBounds.MAX_ID_CHARS &&
                    log.vehicleId in vehicleIds,
            ) {
                "Service log ${log.id} references unknown or invalid vehicle ${log.vehicleId}."
            }
            require(log.title.isNotBlank() && log.title.length <= AxleLogBounds.MAX_TITLE_CHARS) {
                "Invalid service log title."
            }
            require(log.servicedAtMs >= 0L && log.createdAtMs >= 0L && log.updatedAtMs >= 0L) {
                "Invalid service log timestamp."
            }
            require(log.odometer.isFinite() && log.odometer in 0.0..AxleLogBounds.MAX_ODOMETER) {
                "Invalid service log odometer."
            }
            require(log.costCents == null || log.costCents >= 0) { "Invalid service log cost." }
            require(log.currencyCode.isNotBlank() && log.currencyCode.length <= AxleLogBounds.MAX_CURRENCY_CHARS) {
                "Invalid service log currency code."
            }
            require(
                log.nextDueOdometer == null ||
                    (log.nextDueOdometer.isFinite() && log.nextDueOdometer in 0.0..AxleLogBounds.MAX_ODOMETER),
            ) {
                "Invalid next due odometer."
            }
            require(log.nextDueDateYmd == null || log.nextDueDateYmd.length <= 16) {
                "Invalid next due date."
            }
            require(log.notes.length <= AxleLogBounds.MAX_NOTES_CHARS) { "Service log notes exceed max length." }
        }
    }

    private fun validateIntervalRules(rules: List<ServiceIntervalRule>, vehicleIds: Set<String>) {
        rules.forEach { rule ->
            require(
                rule.id.isNotBlank() &&
                    rule.id.length <= AxleLogBounds.MAX_ID_CHARS &&
                    rule.vehicleId in vehicleIds,
            ) {
                "Interval rule ${rule.id} references unknown or invalid vehicle ${rule.vehicleId}."
            }
            require(rule.title.isNotBlank() && rule.title.length <= AxleLogBounds.MAX_TITLE_CHARS) {
                "Invalid interval rule title."
            }
            require(rule.intervalDistance != null || rule.intervalMonths != null) {
                "Interval rule must specify distance or months."
            }
            require(
                rule.intervalDistance == null ||
                    (
                        rule.intervalDistance.isFinite() &&
                            rule.intervalDistance > 0.0 &&
                            rule.intervalDistance <= AxleLogBounds.MAX_INTERVAL_DISTANCE
                        ),
            ) {
                "Invalid interval rule distance."
            }
            require(
                rule.intervalMonths == null || rule.intervalMonths in 1..AxleLogBounds.MAX_INTERVAL_MONTHS,
            ) {
                "Invalid interval rule months."
            }
        }
    }
}
