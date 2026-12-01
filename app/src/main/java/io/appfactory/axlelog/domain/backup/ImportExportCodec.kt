package io.appfactory.axlelog.domain.backup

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

    fun decodeBackupJson(rawJson: String): Result<AxleLogBackupV1> = runCatching {
        val clean = rawJson.removePrefix("\uFEFF").trim()
        val parsed = json.decodeFromString<AxleLogBackupV1>(clean)
        require(parsed.schemaVersion in 1..10) { "Unsupported backup schema version: ${parsed.schemaVersion}" }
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

    private fun formatNumber(value: Double): String = if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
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
            require(v.id.isNotBlank() && v.name.isNotBlank()) { "Invalid blank vehicle entry in backup." }
            require(v.initialOdometer.isFinite() && v.initialOdometer >= 0.0) { "Invalid initial odometer." }
            require(v.currentOdometer.isFinite() && v.currentOdometer >= 0.0) { "Invalid current odometer." }
            require(v.tankCapacity == null || (v.tankCapacity.isFinite() && v.tankCapacity > 0.0)) {
                "Invalid tank capacity."
            }
            ids.add(v.id)
        }
        return ids
    }

    private fun validateFuelLogs(logs: List<FuelLog>, vehicleIds: Set<String>) {
        logs.forEach { log ->
            require(log.id.isNotBlank() && log.vehicleId in vehicleIds) {
                "Fuel log ${log.id} references unknown vehicle ${log.vehicleId}."
            }
            require(log.odometer.isFinite() && log.odometer >= 0.0) { "Invalid fuel log odometer." }
            require(log.volume.isFinite() && log.volume > 0.0) { "Invalid fuel log volume." }
            require(log.totalCostCents == null || log.totalCostCents >= 0) { "Invalid fuel log cost." }
        }
    }

    private fun validateServiceLogs(logs: List<ServiceLog>, vehicleIds: Set<String>) {
        logs.forEach { log ->
            require(log.id.isNotBlank() && log.vehicleId in vehicleIds) {
                "Service log ${log.id} references unknown vehicle ${log.vehicleId}."
            }
            require(log.odometer.isFinite() && log.odometer >= 0.0) { "Invalid service log odometer." }
            require(log.costCents == null || log.costCents >= 0) { "Invalid service log cost." }
            require(log.nextDueOdometer == null || (log.nextDueOdometer.isFinite() && log.nextDueOdometer >= 0.0)) {
                "Invalid next due odometer."
            }
        }
    }

    private fun validateIntervalRules(rules: List<ServiceIntervalRule>, vehicleIds: Set<String>) {
        rules.forEach { rule ->
            require(rule.id.isNotBlank() && rule.vehicleId in vehicleIds) {
                "Interval rule ${rule.id} references unknown vehicle ${rule.vehicleId}."
            }
            require(
                rule.intervalDistance == null || (rule.intervalDistance.isFinite() && rule.intervalDistance > 0.0),
            ) {
                "Invalid interval rule distance."
            }
        }
    }
}
