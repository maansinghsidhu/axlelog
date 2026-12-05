package io.appfactory.axlelog.domain.engine

import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.IntervalStatus
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceDueSummary
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.max
import kotlin.math.round

/**
 * Evaluates time + mileage maintenance intervals and overdue countdowns.
 */
object ServiceIntervalEngine {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun defaultRulesForVehicle(vehicle: Vehicle): List<ServiceIntervalRule> {
        val factor = if (vehicle.odometerUnit == OdometerUnit.KM) 1.6 else 1.0
        fun dist(mi: Int): Double = round((mi * factor) / 500.0) * 500.0

        val rules = mutableListOf<ServiceIntervalRule>()
        if (vehicle.fuelType != FuelType.ELECTRIC) {
            rules +=
                ServiceIntervalRule(
                    id = "${vehicle.id}-oil",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.OIL_CHANGE,
                    title = "Engine Oil & Filter",
                    intervalDistance = dist(5_000),
                    intervalMonths = 6,
                )
        }
        rules +=
            listOf(
                ServiceIntervalRule(
                    id = "${vehicle.id}-tires",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.TIRES,
                    title = "Tire Rotation & Tread",
                    intervalDistance = dist(6_000),
                    intervalMonths = 6,
                ),
                ServiceIntervalRule(
                    id = "${vehicle.id}-filters",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.FILTERS,
                    title = if (vehicle.fuelType == FuelType.ELECTRIC) "Cabin HEPA Filter" else "Air & Cabin Filters",
                    intervalDistance = dist(15_000),
                    intervalMonths = 12,
                ),
                ServiceIntervalRule(
                    id = "${vehicle.id}-brakes",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.BRAKES,
                    title = "Brake Pads & Fluid",
                    intervalDistance = dist(25_000),
                    intervalMonths = 24,
                ),
                ServiceIntervalRule(
                    id = "${vehicle.id}-battery",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.BATTERY,
                    title = "12V Auxiliary Battery",
                    intervalDistance = null,
                    intervalMonths = 36,
                ),
                ServiceIntervalRule(
                    id = "${vehicle.id}-inspection",
                    vehicleId = vehicle.id,
                    serviceType = ServiceType.INSPECTION,
                    title = "Annual Safety Inspection",
                    intervalDistance = null,
                    intervalMonths = 12,
                ),
            )
        return rules
    }

    fun evaluateIntervals(
        vehicle: Vehicle,
        rules: List<ServiceIntervalRule>,
        serviceLogs: List<ServiceLog>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<ServiceDueSummary> {
        val enabledRules = rules.filter { it.enabled && it.vehicleId == vehicle.id }
        val activeRules = enabledRules.ifEmpty { defaultRulesForVehicle(vehicle) }
        return activeRules.map { evaluateSingleRule(vehicle, it, serviceLogs, nowMs) }
            .sortedByDescending { it.wearRatio }
    }

    private fun evaluateSingleRule(
        vehicle: Vehicle,
        rule: ServiceIntervalRule,
        serviceLogs: List<ServiceLog>,
        nowMs: Long,
    ): ServiceDueSummary {
        val lastLog =
            serviceLogs
                .filter { it.vehicleId == vehicle.id && it.serviceType == rule.serviceType }
                .maxWithOrNull(compareBy<ServiceLog> { it.odometer }.thenBy { it.servicedAtMs })

        val baseOdo = (lastLog?.odometer ?: vehicle.initialOdometer).takeIf { it.isFinite() } ?: 0.0
        val baseTimeMs =
            (lastLog?.servicedAtMs?.takeIf { it >= 0L })
                ?: vehicle.createdAtMs.takeIf { it > 0L }
                ?: nowMs.coerceAtLeast(0L)
        val targetOdo = lastLog?.nextDueOdometer ?: rule.intervalDistance?.let { baseOdo + it }
        val targetDateMs =
            parseYmdToUtcEndMs(lastLog?.nextDueDateYmd)?.takeIf { it >= 0L }
                ?: rule.intervalMonths?.takeIf { it > 0 }?.let { addMonthsEpochMs(baseTimeMs, it) }

        val remainingDist = targetOdo?.let { it - vehicle.currentOdometer }
        val remainingDays = targetDateMs?.let { (it - nowMs) / MILLIS_PER_DAY }
        val distWear = computeIntervalDistanceWear(baseOdo, targetOdo, vehicle.currentOdometer)
        val timeWear = computeIntervalTimeWear(baseTimeMs, targetDateMs, nowMs, MILLIS_PER_DAY)
        val wearRatio = max(distWear, timeWear)
        val status = resolveIntervalStatus(vehicle.odometerUnit, remainingDist, remainingDays, wearRatio)

        return ServiceDueSummary(
            rule = rule,
            lastService = lastLog,
            baselineOdometer = baseOdo,
            baselineAtMs = baseTimeMs,
            targetOdometer = targetOdo,
            targetDateMs = targetDateMs,
            remainingDistance = remainingDist,
            remainingDays = remainingDays,
            wearRatio = wearRatio,
            status = status,
        )
    }

    fun newRuleId(): String = "rule-${UUID.randomUUID()}"

    fun parseYmdToUtcEndMs(ymd: String?): Long? = if (ymd.isNullOrBlank()) {
        null
    } else {
        runCatching {
            LocalDate.parse(ymd.trim()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
    }

    fun addMonthsEpochMs(baseMs: Long, months: Int): Long {
        val safeBaseMs = baseMs.coerceAtLeast(0L)
        val safeMonths = months.coerceIn(1, 600)
        return runCatching {
            val date = Instant.ofEpochMilli(safeBaseMs).atZone(ZoneOffset.UTC).toLocalDate()
            date.plusMonths(safeMonths.toLong()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrDefault(safeBaseMs + safeMonths.toLong() * 30L * MILLIS_PER_DAY)
    }

    fun formatEpochToYmd(epochMs: Long): String = Instant.ofEpochMilli(epochMs)
        .atZone(ZoneOffset.UTC)
        .toLocalDate()
        .toString()

    fun daysBetween(startMs: Long, endMs: Long): Long {
        val d1 = Instant.ofEpochMilli(startMs).atZone(ZoneOffset.UTC).toLocalDate()
        val d2 = Instant.ofEpochMilli(endMs).atZone(ZoneOffset.UTC).toLocalDate()
        return ChronoUnit.DAYS.between(d1, d2)
    }
}

private fun computeIntervalDistanceWear(baseOdo: Double, targetOdo: Double?, currentOdo: Double): Float {
    if (targetOdo == null) return 0f
    val span = max(1.0, targetOdo - baseOdo)
    return ((currentOdo - baseOdo) / span).toFloat().coerceAtLeast(0f)
}

private fun computeIntervalTimeWear(baseTimeMs: Long, targetDateMs: Long?, nowMs: Long, millisPerDay: Long): Float {
    if (targetDateMs == null) return 0f
    val spanMs = max(millisPerDay.toDouble(), (targetDateMs - baseTimeMs).toDouble())
    return ((nowMs - baseTimeMs).toDouble() / spanMs).toFloat().coerceAtLeast(0f)
}

private fun resolveIntervalStatus(
    unit: OdometerUnit,
    remainingDist: Double?,
    remainingDays: Long?,
    wearRatio: Float,
): IntervalStatus {
    val threshold = if (unit == OdometerUnit.MI) 500.0 else 800.0
    val isDistOverdue = remainingDist != null && remainingDist <= 0.0
    val isTimeOverdue = remainingDays != null && remainingDays <= 0L
    val isDistSoon = remainingDist != null && remainingDist <= threshold
    val isTimeSoon = remainingDays != null && remainingDays <= 14L
    return when {
        isDistOverdue || isTimeOverdue -> IntervalStatus.OVERDUE
        wearRatio >= 0.80f || isDistSoon || isTimeSoon -> IntervalStatus.DUE_SOON
        else -> IntervalStatus.OK
    }
}
