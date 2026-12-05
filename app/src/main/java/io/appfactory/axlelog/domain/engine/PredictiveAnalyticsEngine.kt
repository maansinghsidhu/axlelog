package io.appfactory.axlelog.domain.engine

import io.appfactory.axlelog.domain.model.AnomalySeverity
import io.appfactory.axlelog.domain.model.AxleLogBounds
import io.appfactory.axlelog.domain.model.DrivingVelocityEstimate
import io.appfactory.axlelog.domain.model.EconomyAnomaly
import io.appfactory.axlelog.domain.model.ForecastConfidence
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelSummary
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.PredictiveServiceForecast
import io.appfactory.axlelog.domain.model.ServiceDueSummary
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.Vehicle
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * PRO Predictive Service & Fuel-Economy Anomaly Engine.
 * Estimates rolling daily driving velocity from odometer timestamps to forecast
 * calendar service dates and flags sudden efficiency drops against a rolling baseline.
 */
object PredictiveAnalyticsEngine {
    private const val MILLIS_PER_DAY = 86_400_000.0
    private const val MILLIS_PER_DAY_LONG = 86_400_000L
    private const val DEFAULT_MI_PER_DAY = 33.0
    private const val DEFAULT_KM_PER_DAY = 53.0
    private const val MAX_FORECAST_DAYS = 36_500.0
    private const val MAX_FORECAST_DAYS_LONG = 36_500L
    private const val MAX_FORECAST_MS = MAX_FORECAST_DAYS_LONG * MILLIS_PER_DAY_LONG

    fun estimateDrivingVelocity(
        vehicle: Vehicle,
        fuelLogs: List<FuelLog>,
        serviceLogs: List<ServiceLog>,
    ): DrivingVelocityEstimate {
        val points =
            (
                fuelLogs
                    .filter {
                        it.vehicleId == vehicle.id &&
                            it.loggedAtMs >= 0L &&
                            it.odometer.isFinite() &&
                            it.odometer in 0.0..AxleLogBounds.MAX_ODOMETER
                    }
                    .map { it.loggedAtMs to it.odometer } +
                    serviceLogs
                        .filter {
                            it.vehicleId == vehicle.id &&
                                it.servicedAtMs >= 0L &&
                                it.odometer.isFinite() &&
                                it.odometer in 0.0..AxleLogBounds.MAX_ODOMETER
                        }
                        .map { it.servicedAtMs to it.odometer }
                ).sortedBy { it.first }

        if (points.size >= 2) {
            val recent = if (points.size > 8) points.takeLast(8) else points
            val spanDays = (recent.last().first - recent.first().first) / MILLIS_PER_DAY
            val distDelta = recent.last().second - recent.first().second
            if (spanDays.isFinite() && spanDays >= 3.0 && distDelta.isFinite() && distDelta > 0.0) {
                val velocity = (distDelta / spanDays).coerceIn(1.0, 2_000.0)
                val confidence =
                    when {
                        recent.size >= 5 && spanDays >= 30.0 -> ForecastConfidence.HIGH
                        recent.size >= 3 && spanDays >= 10.0 -> ForecastConfidence.MEDIUM
                        else -> ForecastConfidence.LOW
                    }
                return DrivingVelocityEstimate(
                    distancePerDay = velocity,
                    sampleSpanDays = spanDays,
                    confidence = confidence,
                )
            }
        }

        val fallback =
            if (vehicle.odometerUnit == OdometerUnit.MI) DEFAULT_MI_PER_DAY else DEFAULT_KM_PER_DAY
        return DrivingVelocityEstimate(
            distancePerDay = fallback,
            sampleSpanDays = 0.0,
            confidence = ForecastConfidence.LOW,
        )
    }

    fun forecastServiceDates(
        dueSummaries: List<ServiceDueSummary>,
        velocity: DrivingVelocityEstimate,
        nowMs: Long = System.currentTimeMillis(),
    ): List<PredictiveServiceForecast> {
        val safeNowMs = nowMs.coerceAtLeast(0L)
        return dueSummaries.map { due ->
            val mileageProjectedMs =
                due.remainingDistance?.let { remDist ->
                    if (remDist.isFinite() && velocity.distancePerDay.isFinite() && velocity.distancePerDay > 0.0) {
                        val rawDays = remDist / velocity.distancePerDay
                        if (rawDays.isFinite()) {
                            val clampedDays = rawDays.coerceIn(-MAX_FORECAST_DAYS, MAX_FORECAST_DAYS)
                            val deltaMs = (clampedDays * MILLIS_PER_DAY).roundToLong()
                            (safeNowMs + deltaMs).coerceAtLeast(0L)
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                }
            val calendarMs =
                due.targetDateMs
                    ?.takeIf { it >= 0L }
                    ?.coerceAtMost(safeNowMs + MAX_FORECAST_MS)
            val earliestMs =
                when {
                    mileageProjectedMs != null && calendarMs != null -> min(mileageProjectedMs, calendarMs)
                    mileageProjectedMs != null -> mileageProjectedMs
                    else -> calendarMs
                }
            val daysRemaining =
                earliestMs?.let {
                    ((it - safeNowMs).toDouble() / MILLIS_PER_DAY)
                        .roundToLong()
                        .coerceIn(-MAX_FORECAST_DAYS_LONG, MAX_FORECAST_DAYS_LONG)
                }
            val confidence =
                if (due.remainingDistance == null && calendarMs != null) {
                    ForecastConfidence.HIGH
                } else {
                    velocity.confidence
                }
            PredictiveServiceForecast(
                dueSummary = due,
                projectedDueDateMs = earliestMs,
                projectedDaysRemaining = daysRemaining,
                confidence = confidence,
            )
        }
    }

    fun detectEconomyAnomalies(
        fuelSummary: FuelSummary,
        moderateDropRatio: Double = 0.15,
        severeDropRatio: Double = 0.25,
    ): List<EconomyAnomaly> {
        val segments = fuelSummary.segments
        if (segments.size < 3) return emptyList()

        val anomalies = mutableListOf<EconomyAnomaly>()
        val higherIsBetter = fuelSummary.economyUnit.higherIsBetter

        for (index in 2 until segments.size) {
            val current = segments[index]
            if (!current.economyValue.isFinite() || current.economyValue <= 0.0) continue
            val window =
                segments
                    .subList(maxOf(0, index - 5), index)
                    .map { it.economyValue }
                    .filter { it.isFinite() && it > 0.0 }
                    .sorted()
            val baseline = median(window)
            if (!baseline.isFinite() || baseline <= 0.0) continue

            val dropRatio =
                if (higherIsBetter) {
                    (baseline - current.economyValue) / baseline
                } else {
                    // For L/100km or kWh/100km, higher consumption means worse efficiency.
                    (current.economyValue - baseline) / baseline
                }

            if (dropRatio.isFinite() && dropRatio >= moderateDropRatio) {
                val severity =
                    if (dropRatio >= severeDropRatio) {
                        AnomalySeverity.SEVERE_DROP
                    } else {
                        AnomalySeverity.MODERATE_DROP
                    }
                val causes =
                    if (fuelSummary.economyUnit.isElectric) {
                        listOf(
                            "Cold ambient temp / cabin HVAC load",
                            "Under-inflated tires (+rolling resistance)",
                            "Roof rack / highway speed spike",
                        )
                    } else {
                        listOf(
                            "Low tire pressure or dragging brake caliper",
                            "Clogged engine air filter or fouled spark plugs",
                            "O2 / MAF sensor drift or winter fuel blend",
                        )
                    }
                anomalies +=
                    EconomyAnomaly(
                        segment = current,
                        baselineEconomy = baseline,
                        percentDrop = dropRatio * 100.0,
                        severity = severity,
                        suspectedCauses = causes,
                    )
            }
        }
        return anomalies.reversed()
    }

    private fun median(sorted: List<Double>): Double {
        if (sorted.isEmpty()) return 0.0
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        } else {
            sorted[mid]
        }
    }
}
