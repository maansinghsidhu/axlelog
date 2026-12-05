package io.appfactory.axlelog.domain.backup

import io.appfactory.axlelog.domain.model.AxleLogBounds
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

internal object CsvImportHelper {
    private data class ImportState(
        var section: String = "LOG",
        var headerCols: List<String>? = null,
        var delimiter: Char = ',',
        var detectedFormat: String = "Generic CSV",
        var skipped: Int = 0,
        val fuelLogs: MutableList<FuelLog> = mutableListOf(),
        val serviceLogs: MutableList<ServiceLog> = mutableListOf(),
    )

    fun importCsv(rawCsv: String, targetVehicle: Vehicle, defaultCurrency: String): CsvImportResult {
        val cleanCsv = rawCsv.removePrefix("\uFEFF")
        val records = splitCsvRecords(cleanCsv)
        require(records.isNotEmpty()) { "CSV input is empty." }

        val state = ImportState()
        for (record in records) {
            processLine(record, state, targetVehicle, defaultCurrency)
        }
        require(state.fuelLogs.isNotEmpty() || state.serviceLogs.isNotEmpty()) {
            "No valid fuel or service rows found in CSV."
        }
        return CsvImportResult(
            sourceFormat = state.detectedFormat,
            fuelLogs = state.fuelLogs,
            serviceLogs = state.serviceLogs,
            skippedRows = state.skipped,
        )
    }

    private const val MAX_CSV_RECORDS = 50_000
    private const val MAX_RECORD_CHARS = 8_192
    private const val MAX_QUOTED_NEWLINES = 20

    private fun splitCsvRecords(raw: String): List<String> {
        val records = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var quotedNewlines = 0
        var recoveryStreamIdx = -1
        var recoveryBufLen = 0
        var i = 0
        while (i < raw.length && records.size < MAX_CSV_RECORDS) {
            val ch = raw[i]
            val next = raw.getOrNull(i + 1)
            when {
                ch == '"' -> {
                    if (current.length < MAX_RECORD_CHARS) current.append(ch)
                    if (inQuotes && next == '"') {
                        if (current.length < MAX_RECORD_CHARS) current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                        if (!inQuotes) {
                            quotedNewlines = 0
                            recoveryStreamIdx = -1
                        }
                    }
                }
                !inQuotes && (ch == '\n' || ch == '\r') -> {
                    flushRecord(current, records)
                    if (ch == '\r' && next == '\n') i++
                }
                inQuotes && (ch == '\n' || ch == '\r') -> {
                    val afterNewline = if (ch == '\r' && next == '\n') i + 2 else i + 1
                    if (quotedNewlines == 0) {
                        recoveryStreamIdx = afterNewline
                        recoveryBufLen = current.length
                    }
                    quotedNewlines++
                    if (quotedNewlines > MAX_QUOTED_NEWLINES || current.length >= MAX_RECORD_CHARS) {
                        current.setLength(recoveryBufLen.coerceAtMost(current.length))
                        flushRecord(current, records)
                        inQuotes = false
                        quotedNewlines = 0
                        i = recoveryStreamIdx
                        recoveryStreamIdx = -1
                        continue
                    }
                    if (ch == '\r' && next == '\n') i++
                    if (current.length < MAX_RECORD_CHARS) current.append('\n')
                }
                else -> if (current.length < MAX_RECORD_CHARS) current.append(ch)
            }
            i++
        }
        if (inQuotes && recoveryStreamIdx >= 0 && records.size < MAX_CSV_RECORDS) {
            current.setLength(recoveryBufLen.coerceAtMost(current.length))
            flushRecord(current, records)
            for (rec in splitCsvRecords(raw.substring(recoveryStreamIdx))) {
                if (records.size >= MAX_CSV_RECORDS) break
                records += rec
            }
        } else {
            flushRecord(current, records)
        }
        return records
    }

    private fun flushRecord(current: StringBuilder, records: MutableList<String>) {
        val trimmed = current.toString().trim()
        if (trimmed.isNotEmpty()) records += trimmed
        current.clear()
    }

    private fun processLine(line: String, state: ImportState, vehicle: Vehicle, defaultCurrency: String) {
        when {
            line.startsWith("##") -> handleSectionHeader(line, state)
            state.headerCols == null -> handleColumnHeader(line, state)
            state.section != "META" -> handleDataRow(line, state, vehicle, defaultCurrency)
        }
    }

    private fun handleSectionHeader(line: String, state: ImportState) {
        state.section =
            when {
                line.contains("Log", ignoreCase = true) -> "FUEL"
                line.contains("Cost", ignoreCase = true) -> "SERVICE"
                else -> "META"
            }
        state.detectedFormat = "Fuelio Multi-Section CSV"
        state.headerCols = null
    }

    private fun handleColumnHeader(line: String, state: ImportState) {
        state.delimiter = if (line.count { it == ';' } > line.count { it == ',' }) ';' else ','
        val cols = parseCsvLine(line, state.delimiter).map { it.trim().lowercase() }
        if (looksLikeHeader(cols)) {
            state.headerCols = cols
            state.detectedFormat = classifyCsvHeader(cols, state.detectedFormat)
        }
    }

    private fun handleDataRow(line: String, state: ImportState, vehicle: Vehicle, defaultCurrency: String) {
        val cols = state.headerCols ?: return
        val fields = parseCsvLine(line, state.delimiter)
        if (fields.size < 3) {
            state.skipped++
            return
        }
        val row = cols.mapIndexedNotNull { idx, name -> fields.getOrNull(idx)?.let { name to it.trim() } }.toMap()
        if (state.section == "SERVICE" || row.containsKey("servicetype")) {
            parseServiceRow(row, vehicle, defaultCurrency)?.let { state.serviceLogs += it } ?: state.skipped++
        } else {
            parseFuelRow(row, vehicle, defaultCurrency)?.let { state.fuelLogs += it } ?: state.skipped++
        }
    }

    fun parseFlexibleDateMs(raw: String?): Long? {
        val s = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val formats =
            listOf(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("M/d/yyyy"),
                DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            )
        val parsed =
            formats.firstNotNullOfOrNull { fmt ->
                runCatching {
                    if (s.length <= 10) {
                        LocalDate.parse(s, fmt).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                    } else {
                        LocalDateTime.parse(s, fmt).toInstant(ZoneOffset.UTC).toEpochMilli()
                    }
                }.getOrNull()
            }
        return parsed ?: runCatching { Instant.parse(s).toEpochMilli() }.getOrNull()
    }

    fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result += current.toString()
        return result
    }
}

private fun looksLikeHeader(cols: List<String>): Boolean = cols.any {
    it.contains("odo") ||
        it.contains("date") ||
        it.contains("data") ||
        it.contains("mileage") ||
        it.contains("servicetype") ||
        it.contains("title") ||
        it.contains("cost")
}

private fun classifyCsvHeader(cols: List<String>, current: String): String {
    if (current == "Fuelio Multi-Section CSV") return current
    val joined = cols.joinToString(",")
    return when {
        joined.contains("fuelconsumed") || joined.contains("isfilltofull") -> "LubeLogger CSV"
        joined.contains("data") && joined.contains("odo") -> "Fuelio CSV"
        joined.contains("mileage") && joined.contains("partial") -> "Car Report CSV"
        joined.contains("odometerunit") -> "AxleLog CSV"
        else -> current
    }
}

private val EXCLUDED_FUEL_VOLUME_COLS = setOf("fuelgrade", "fuel grade", "fueltype", "fuel type")

private fun parseFuelRow(row: Map<String, String>, vehicle: Vehicle, defaultCurrency: String): FuelLog? {
    val odo =
        parseDoubleFlexible(findByPrefix(row, "odo", "mileage"))
            ?.takeIf { it in 0.0..AxleLogBounds.MAX_ODOMETER }
    val vol =
        parseDoubleFlexible(
            findByPrefix(
                row,
                "volume",
                "fuelconsumed",
                "fuel",
                "quantity",
                "litres",
                "gallons",
                excludedKeys = EXCLUDED_FUEL_VOLUME_COLS,
            ),
        )?.takeIf { it in AxleLogBounds.MIN_FUEL_VOLUME..AxleLogBounds.MAX_FUEL_VOLUME }
    return if (odo == null || vol == null) {
        null
    } else {
        val loggedAt =
            CsvImportHelper.parseFlexibleDateMs(findByPrefix(row, "date", "data", "time"))
                ?.takeIf { it >= 0L }
                ?: System.currentTimeMillis()
        val costCents = parseCostCents(findByPrefix(row, "totalcost", "cost", "price"))
        val currency = row["currency"]?.takeIf { it.length == 3 }?.uppercase() ?: defaultCurrency
        FuelLog(
            id = "fuel-${UUID.randomUUID()}",
            vehicleId = vehicle.id,
            loggedAtMs = loggedAt,
            odometer = odo,
            volume = vol,
            volumeUnit = resolveVolumeUnit(row, vehicle),
            totalCostCents = costCents,
            currencyCode = currency,
            fullTank = resolveFullTankFlag(row),
            missedPrevious =
            parseBoolFlag(findByPrefix(row, "missedprevious", "missedfuelup", "missed"), false),
            fuelGrade = findByPrefix(row, "grade", "fuelgrade").orEmpty().take(32),
            notes = findByPrefix(row, "notes", "comment").orEmpty().take(500),
        )
    }
}

private fun resolveVolumeUnit(row: Map<String, String>, vehicle: Vehicle): VolumeUnit =
    row["volumeunit"]?.let { VolumeUnit.fromString(it) }
        ?: if (vehicle.odometerUnit == OdometerUnit.MI && vehicle.fuelType.defaultVolumeUnit == VolumeUnit.GAL_US) {
            VolumeUnit.GAL_US
        } else {
            vehicle.fuelType.defaultVolumeUnit
        }

private fun resolveFullTankFlag(row: Map<String, String>): Boolean {
    val fullRaw = findByPrefix(row, "fulltank", "isfilltofull", "full")
    val partialRaw = findByPrefix(row, "partial")
    return when {
        fullRaw != null -> parseBoolFlag(fullRaw, true)
        partialRaw != null -> !parseBoolFlag(partialRaw, false)
        else -> true
    }
}

private fun parseServiceRow(row: Map<String, String>, vehicle: Vehicle, defaultCurrency: String): ServiceLog? {
    val odo =
        (parseDoubleFlexible(findByPrefix(row, "odo", "mileage")) ?: vehicle.currentOdometer)
            .takeIf { it in 0.0..AxleLogBounds.MAX_ODOMETER } ?: return null
    val title =
        findByPrefix(row, "title", "costtitle", "description", "notes")?.ifBlank { null } ?: "Service Entry"
    val dateMs =
        CsvImportHelper.parseFlexibleDateMs(findByPrefix(row, "date", "data"))
            ?.takeIf { it >= 0L }
            ?: System.currentTimeMillis()
    val costCents = parseCostCents(findByPrefix(row, "cost", "price"))
    val serviceType = row["servicetype"]?.let { ServiceType.fromString(it) } ?: ServiceType.OTHER
    val nextOdo = parseDoubleFlexible(row["nextdueodometer"])?.takeIf { it in 0.0..AxleLogBounds.MAX_ODOMETER }
    val nextDate = row["nextduedate"]?.takeIf { Regex("""\d{4}-\d{2}-\d{2}""").matches(it) }
    val notes = findByPrefix(row, "notes", "comment").orEmpty().take(AxleLogBounds.MAX_NOTES_CHARS)
    return ServiceLog(
        id = "svc-${UUID.randomUUID()}",
        vehicleId = vehicle.id,
        serviceType = serviceType,
        title = title.take(AxleLogBounds.MAX_TITLE_CHARS),
        servicedAtMs = dateMs,
        odometer = odo,
        costCents = costCents,
        currencyCode = row["currency"]?.takeIf { it.length == 3 }?.uppercase() ?: defaultCurrency,
        nextDueOdometer = nextOdo,
        nextDueDateYmd = nextDate,
        notes = notes,
    )
}

private fun parseCostCents(raw: String?): Int? {
    val value = parseDoubleFlexible(raw) ?: return null
    if (value < 0.0 || value * 100.0 > Int.MAX_VALUE) return null
    return (value * 100.0).roundToInt().coerceAtLeast(0)
}

private fun findByPrefix(
    row: Map<String, String>,
    vararg keys: String,
    excludedKeys: Set<String> = emptySet(),
): String? {
    val filtered = if (excludedKeys.isEmpty()) row else row.filterKeys { it !in excludedKeys }
    return keys.firstNotNullOfOrNull { k -> filtered[k] }
        ?: keys.firstNotNullOfOrNull { k ->
            filtered.entries.firstOrNull { it.key.startsWith(k) }?.value
        }
}

private fun parseDoubleFlexible(raw: String?): Double? {
    val cleaned = raw?.replace(Regex("[^0-9.,-]"), "").orEmpty()
    if (cleaned.isEmpty()) return null
    val hasComma = cleaned.contains(',')
    val hasDot = cleaned.contains('.')
    val normalized =
        when {
            hasComma && hasDot -> {
                if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            hasComma -> {
                if (cleaned.count { it == ',' } > 1) {
                    cleaned.replace(",", "")
                } else {
                    cleaned.replace(',', '.')
                }
            }
            hasDot -> {
                if (cleaned.count { it == '.' } > 1) {
                    cleaned.replace(".", "")
                } else {
                    cleaned
                }
            }
            else -> cleaned
        }
    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}

private fun parseBoolFlag(raw: String?, defaultVal: Boolean): Boolean = when (raw?.trim()?.lowercase(Locale.US)) {
    "1", "true", "yes", "y", "full" -> true
    "0", "false", "no", "n", "partial" -> false
    else -> defaultVal
}
