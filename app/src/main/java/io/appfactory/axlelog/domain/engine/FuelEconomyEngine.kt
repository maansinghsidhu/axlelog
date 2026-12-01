package io.appfactory.axlelog.domain.engine

import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.FuelEconomySegment
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelSummary
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import kotlin.math.max

/**
 * Pure-Kotlin full-to-full fuel & EV energy economy engine.
 * Aggregates partial fill-ups cleanly between closing full-tank fill-ups and
 * respects missed-previous flags so efficiency curves never spike erroneously.
 */
object FuelEconomyEngine {
    private const val LITERS_PER_US_GALLON = 3.785411784
    private const val LITERS_PER_UK_GALLON = 4.54609
    private const val KM_PER_MILE = 1.609344

    fun computeSummary(
        vehicle: Vehicle,
        logs: List<FuelLog>,
        preferredDisplayUnit: EconomyDisplayUnit? = null,
    ): FuelSummary {
        val displayUnit =
            preferredDisplayUnit ?: EconomyDisplayUnit.defaultFor(vehicle.fuelType, vehicle.odometerUnit)
        val sorted = logs.sortedWith(compareBy<FuelLog> { it.odometer }.thenBy { it.loggedAtMs })
        val totalFuelCostCents = sorted.sumOf { (it.totalCostCents ?: 0).toLong() }
        val totalVolume = sorted.sumOf { it.volume }
        val segments = buildSegments(vehicle, sorted, displayUnit)

        val totalSegmentDistance = segments.sumOf { it.distanceDelta }
        val fallbackSpan =
            if (sorted.size >= 2) {
                max(0.0, sorted.last().odometer - sorted.first().odometer)
            } else {
                max(0.0, vehicle.currentOdometer - vehicle.initialOdometer)
            }
        val totalDistance = max(totalSegmentDistance, fallbackSpan)
        val avgEconomy = computeWeightedAverage(segments, vehicle.odometerUnit, displayUnit)
        val bestEconomy =
            when {
                segments.isEmpty() -> null
                displayUnit.higherIsBetter -> segments.maxOf { it.economyValue }
                else -> segments.minOf { it.economyValue }
            }
        val costPerDist =
            if (totalDistance > 0.0 && totalFuelCostCents > 0L) {
                totalFuelCostCents.toDouble() / totalDistance
            } else {
                null
            }

        return FuelSummary(
            segments = segments,
            latestEconomy = segments.lastOrNull()?.economyValue,
            averageEconomy = avgEconomy,
            bestEconomy = bestEconomy,
            economyUnit = displayUnit,
            totalDistanceTracked = totalDistance,
            totalFuelCostCents = totalFuelCostCents,
            costPerDistanceCents = costPerDist,
            totalVolumeDispensed = totalVolume,
        )
    }

    private fun buildSegments(
        vehicle: Vehicle,
        sorted: List<FuelLog>,
        displayUnit: EconomyDisplayUnit,
    ): List<FuelEconomySegment> {
        val segments = mutableListOf<FuelEconomySegment>()
        val acc = SegmentAccumulator()
        for (log in sorted) {
            processLog(vehicle, log, displayUnit, acc)?.let { segments += it }
        }
        return segments
    }

    fun calculateEconomyValue(
        distance: Double,
        odometerUnit: OdometerUnit,
        liters: Double,
        kwh: Double,
        targetUnit: EconomyDisplayUnit,
    ): Double? {
        if (distance <= 0.0) return null
        val km = toKilometers(distance, odometerUnit)
        val miles = toMiles(distance, odometerUnit)
        return if (targetUnit.isElectric) {
            computeElectricEconomyValue(km, miles, kwh, targetUnit)
        } else {
            computeLiquidEconomyValue(km, miles, liters, targetUnit)
        }
    }

    fun toLiters(volume: Double, unit: VolumeUnit): Double = when (unit) {
        VolumeUnit.LITERS -> volume
        VolumeUnit.GAL_US -> volume * LITERS_PER_US_GALLON
        VolumeUnit.GAL_UK -> volume * LITERS_PER_UK_GALLON
        VolumeUnit.KWH -> 0.0
    }

    fun toKwh(volume: Double, unit: VolumeUnit): Double = when (unit) {
        VolumeUnit.KWH -> volume
        VolumeUnit.GAL_US -> volume * 33.7
        VolumeUnit.GAL_UK -> volume * 40.47
        VolumeUnit.LITERS -> volume * 8.9
    }

    fun toKilometers(distance: Double, unit: OdometerUnit): Double =
        if (unit == OdometerUnit.KM) distance else distance * KM_PER_MILE

    fun toMiles(distance: Double, unit: OdometerUnit): Double =
        if (unit == OdometerUnit.MI) distance else distance / KM_PER_MILE
}

private class SegmentAccumulator {
    var anchorOdometer: Double? = null
    var liters: Double = 0.0
    var kwh: Double = 0.0
    var originalVolume: Double = 0.0
    var costCents: Long = 0L
    var partialCount: Int = 0

    fun reset(newAnchor: Double?) {
        anchorOdometer = newAnchor
        liters = 0.0
        kwh = 0.0
        originalVolume = 0.0
        costCents = 0L
        partialCount = 0
    }

    fun accumulate(log: FuelLog) {
        liters += FuelEconomyEngine.toLiters(log.volume, log.volumeUnit)
        kwh += FuelEconomyEngine.toKwh(log.volume, log.volumeUnit)
        originalVolume += log.volume
        costCents += (log.totalCostCents ?: 0).toLong()
    }
}

private fun processLog(
    vehicle: Vehicle,
    log: FuelLog,
    displayUnit: EconomyDisplayUnit,
    acc: SegmentAccumulator,
): FuelEconomySegment? {
    var produced: FuelEconomySegment? = null
    val anchor = acc.anchorOdometer
    when {
        log.missedPrevious -> acc.reset(if (log.fullTank) log.odometer else null)
        anchor == null -> if (log.fullTank) acc.anchorOdometer = log.odometer
        else -> {
            acc.accumulate(log)
            if (log.fullTank) {
                produced = closeSegment(vehicle, log, anchor, acc, displayUnit)
                acc.reset(log.odometer)
            } else {
                acc.partialCount++
            }
        }
    }
    return produced
}

private fun closeSegment(
    vehicle: Vehicle,
    log: FuelLog,
    anchor: Double,
    acc: SegmentAccumulator,
    displayUnit: EconomyDisplayUnit,
): FuelEconomySegment? {
    val distanceDelta = log.odometer - anchor
    val hasEnergy = acc.liters > 0.0 || acc.kwh > 0.0
    val economy =
        if (distanceDelta > 0.5 && hasEnergy) {
            FuelEconomyEngine.calculateEconomyValue(
                distanceDelta,
                vehicle.odometerUnit,
                acc.liters,
                acc.kwh,
                displayUnit,
            )
        } else {
            null
        }
    return if (economy != null && economy.isFinite() && economy > 0.0) {
        val costPerDist = if (acc.costCents > 0L) acc.costCents.toDouble() / distanceDelta else null
        FuelEconomySegment(
            closingLog = log,
            distanceDelta = distanceDelta,
            totalVolumeInOriginalUnit = acc.originalVolume,
            economyValue = economy,
            economyUnit = displayUnit,
            costPerDistanceCents = costPerDist,
            partialFillCount = acc.partialCount,
        )
    } else {
        null
    }
}

private fun computeWeightedAverage(
    segments: List<FuelEconomySegment>,
    odometerUnit: OdometerUnit,
    displayUnit: EconomyDisplayUnit,
): Double? {
    val totalDistance = segments.sumOf { it.distanceDelta }
    if (segments.isEmpty() || totalDistance <= 0.0) return null
    val totalKwh =
        if (displayUnit.isElectric) {
            segments.sumOf { FuelEconomyEngine.toKwh(it.totalVolumeInOriginalUnit, it.closingLog.volumeUnit) }
        } else {
            0.0
        }
    val totalLiters =
        if (!displayUnit.isElectric) {
            segments.sumOf { FuelEconomyEngine.toLiters(it.totalVolumeInOriginalUnit, it.closingLog.volumeUnit) }
        } else {
            0.0
        }
    return FuelEconomyEngine.calculateEconomyValue(totalDistance, odometerUnit, totalLiters, totalKwh, displayUnit)
}

private const val US_GAL_TO_L = 3.785411784
private const val UK_GAL_TO_L = 4.54609

private fun computeLiquidEconomyValue(
    km: Double,
    miles: Double,
    liters: Double,
    targetUnit: EconomyDisplayUnit,
): Double? = if (liters <= 0.0) {
    null
} else {
    when (targetUnit) {
        EconomyDisplayUnit.MPG_US -> miles / (liters / US_GAL_TO_L)
        EconomyDisplayUnit.MPG_UK -> miles / (liters / UK_GAL_TO_L)
        EconomyDisplayUnit.L_PER_100KM -> (liters / km) * 100.0
        EconomyDisplayUnit.KM_PER_L -> km / liters
        else -> null
    }
}

private fun computeElectricEconomyValue(
    km: Double,
    miles: Double,
    kwh: Double,
    targetUnit: EconomyDisplayUnit,
): Double? = if (kwh <= 0.0) {
    null
} else {
    when (targetUnit) {
        EconomyDisplayUnit.MI_PER_KWH -> miles / kwh
        EconomyDisplayUnit.KWH_PER_100KM -> (kwh / km) * 100.0
        EconomyDisplayUnit.WH_PER_KM -> (kwh * 1000.0) / km
        else -> null
    }
}
