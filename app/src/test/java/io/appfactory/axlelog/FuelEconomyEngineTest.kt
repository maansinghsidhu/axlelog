package io.appfactory.axlelog

import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.model.EconomyDisplayUnit
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelEconomyEngineTest {
    private fun gasVehicle(unit: OdometerUnit = OdometerUnit.MI) = Vehicle(
        id = "veh-gas",
        name = "Test Wagon",
        fuelType = FuelType.GASOLINE,
        odometerUnit = unit,
        initialOdometer = 10_000.0,
        currentOdometer = 10_600.0,
    )

    private fun evVehicle(unit: OdometerUnit = OdometerUnit.MI) = Vehicle(
        id = "veh-ev",
        name = "Test EV",
        fuelType = FuelType.ELECTRIC,
        odometerUnit = unit,
        initialOdometer = 1_000.0,
        currentOdometer = 1_500.0,
    )

    @Test
    fun fullToFull_usMpg_computesExactEconomyAndCost() {
        val vehicle = gasVehicle(OdometerUnit.MI)
        val logs =
            listOf(
                FuelLog(
                    id = "f1",
                    vehicleId = vehicle.id,
                    loggedAtMs = 1_000L,
                    odometer = 10_000.0,
                    volume = 12.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    totalCostCents = 4200,
                    fullTank = true,
                ),
                FuelLog(
                    id = "f2",
                    vehicleId = vehicle.id,
                    loggedAtMs = 2_000L,
                    odometer = 10_300.0,
                    volume = 10.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    totalCostCents = 3500,
                    fullTank = true,
                ),
            )

        val summary = FuelEconomyEngine.computeSummary(vehicle, logs)
        assertEquals(EconomyDisplayUnit.MPG_US, summary.economyUnit)
        assertEquals(1, summary.segments.size)
        assertEquals(30.0, summary.latestEconomy!!, 0.001)
        assertEquals(30.0, summary.averageEconomy!!, 0.001)
        assertEquals(30.0, summary.bestEconomy!!, 0.001)
        assertEquals(300.0, summary.totalDistanceTracked, 0.001)
        assertEquals(7700L, summary.totalFuelCostCents)
        assertEquals(3500.0 / 300.0, summary.segments.first().costPerDistanceCents!!, 0.001)
        assertEquals(7700.0 / 300.0, summary.costPerDistanceCents!!, 0.001)
    }

    @Test
    fun fullToFull_litersPer100Km_picksLowestConsumptionAsBest() {
        val vehicle = gasVehicle(OdometerUnit.KM)
        val logs =
            listOf(
                FuelLog(
                    id = "k1",
                    vehicleId = vehicle.id,
                    loggedAtMs = 1_000L,
                    odometer = 50_000.0,
                    volume = 40.0,
                    volumeUnit = VolumeUnit.LITERS,
                    fullTank = true,
                ),
                FuelLog(
                    id = "k2",
                    vehicleId = vehicle.id,
                    loggedAtMs = 2_000L,
                    odometer = 50_500.0,
                    volume = 35.0,
                    volumeUnit = VolumeUnit.LITERS,
                    fullTank = true,
                ),
                FuelLog(
                    id = "k3",
                    vehicleId = vehicle.id,
                    loggedAtMs = 3_000L,
                    odometer = 51_000.0,
                    volume = 45.0,
                    volumeUnit = VolumeUnit.LITERS,
                    fullTank = true,
                ),
            )

        val summary = FuelEconomyEngine.computeSummary(vehicle, logs)
        assertEquals(EconomyDisplayUnit.L_PER_100KM, summary.economyUnit)
        assertEquals(2, summary.segments.size)
        assertEquals(7.0, summary.segments[0].economyValue, 0.001)
        assertEquals(9.0, summary.segments[1].economyValue, 0.001)
        assertEquals(9.0, summary.latestEconomy!!, 0.001)
        assertEquals(7.0, summary.bestEconomy!!, 0.001)
        assertEquals(8.0, summary.averageEconomy!!, 0.001)
    }

    @Test
    fun electricVehicle_supportsMiPerKwh_kwhPer100Km_andWhPerKm() {
        val miEv = evVehicle(OdometerUnit.MI)
        val miLogs =
            listOf(
                FuelLog(
                    id = "e1",
                    vehicleId = miEv.id,
                    loggedAtMs = 1_000L,
                    odometer = 1_000.0,
                    volume = 30.0,
                    volumeUnit = VolumeUnit.KWH,
                    fullTank = true,
                ),
                FuelLog(
                    id = "e2",
                    vehicleId = miEv.id,
                    loggedAtMs = 2_000L,
                    odometer = 1_200.0,
                    volume = 50.0,
                    volumeUnit = VolumeUnit.KWH,
                    fullTank = true,
                ),
            )

        val miSummary = FuelEconomyEngine.computeSummary(miEv, miLogs)
        assertEquals(EconomyDisplayUnit.MI_PER_KWH, miSummary.economyUnit)
        assertEquals(4.0, miSummary.latestEconomy!!, 0.001)

        val kmEv = evVehicle(OdometerUnit.KM)
        val kmLogs =
            listOf(
                FuelLog(
                    id = "ek1",
                    vehicleId = kmEv.id,
                    loggedAtMs = 1_000L,
                    odometer = 1_000.0,
                    volume = 25.0,
                    volumeUnit = VolumeUnit.KWH,
                    fullTank = true,
                ),
                FuelLog(
                    id = "ek2",
                    vehicleId = kmEv.id,
                    loggedAtMs = 2_000L,
                    odometer = 1_250.0,
                    volume = 45.0,
                    volumeUnit = VolumeUnit.KWH,
                    fullTank = true,
                ),
            )

        val kwhPer100Km = FuelEconomyEngine.computeSummary(kmEv, kmLogs)
        assertEquals(EconomyDisplayUnit.KWH_PER_100KM, kwhPer100Km.economyUnit)
        assertEquals(18.0, kwhPer100Km.latestEconomy!!, 0.001)

        val whPerKm = FuelEconomyEngine.computeSummary(kmEv, kmLogs, EconomyDisplayUnit.WH_PER_KM)
        assertEquals(EconomyDisplayUnit.WH_PER_KM, whPerKm.economyUnit)
        assertEquals(180.0, whPerKm.latestEconomy!!, 0.001)
    }

    @Test
    fun partialFillUps_aggregateIntoClosingFullTankSegment() {
        val vehicle = gasVehicle(OdometerUnit.MI)
        val logs =
            listOf(
                FuelLog(
                    id = "p0",
                    vehicleId = vehicle.id,
                    loggedAtMs = 1_000L,
                    odometer = 10_000.0,
                    volume = 10.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    totalCostCents = 3000,
                    fullTank = true,
                ),
                FuelLog(
                    id = "p1",
                    vehicleId = vehicle.id,
                    loggedAtMs = 2_000L,
                    odometer = 10_150.0,
                    volume = 5.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    totalCostCents = 2000,
                    fullTank = false,
                ),
                FuelLog(
                    id = "p2",
                    vehicleId = vehicle.id,
                    loggedAtMs = 3_000L,
                    odometer = 10_300.0,
                    volume = 5.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    totalCostCents = 2000,
                    fullTank = false,
                ),
                FuelLog(
                    id = "p3",
                    vehicleId = vehicle.id,
                    loggedAtMs = 4_000L,
                    odometer = 10_600.0,
                    volume = 10.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    totalCostCents = 4000,
                    fullTank = true,
                ),
            )

        val summary = FuelEconomyEngine.computeSummary(vehicle, logs)
        assertEquals(1, summary.segments.size)
        val seg = summary.segments.single()
        assertEquals(600.0, seg.distanceDelta, 0.001)
        assertEquals(20.0, seg.totalVolumeInOriginalUnit, 0.001)
        assertEquals(30.0, seg.economyValue, 0.001)
        assertEquals(2, seg.partialFillCount)
        assertEquals(8000.0 / 600.0, seg.costPerDistanceCents!!, 0.001)
    }

    @Test
    fun missedPrevious_resetsAnchorWithoutSkewingEconomy() {
        val vehicle = gasVehicle(OdometerUnit.MI)
        val logs =
            listOf(
                FuelLog(
                    id = "m1",
                    vehicleId = vehicle.id,
                    loggedAtMs = 1_000L,
                    odometer = 10_000.0,
                    volume = 10.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    fullTank = true,
                ),
                FuelLog(
                    id = "m2",
                    vehicleId = vehicle.id,
                    loggedAtMs = 2_000L,
                    odometer = 10_300.0,
                    volume = 10.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    fullTank = true,
                ),
                FuelLog(
                    id = "m3",
                    vehicleId = vehicle.id,
                    loggedAtMs = 3_000L,
                    odometer = 11_000.0,
                    volume = 12.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    fullTank = true,
                    missedPrevious = true,
                ),
                FuelLog(
                    id = "m4",
                    vehicleId = vehicle.id,
                    loggedAtMs = 4_000L,
                    odometer = 11_330.0,
                    volume = 11.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    fullTank = true,
                ),
            )

        val summary = FuelEconomyEngine.computeSummary(vehicle, logs)
        assertEquals(2, summary.segments.size)
        assertEquals(30.0, summary.segments[0].economyValue, 0.001)
        assertEquals(30.0, summary.segments[1].economyValue, 0.001)
        assertEquals(30.0, summary.averageEconomy!!, 0.001)
    }

    @Test
    fun emptyAndSingleLog_returnGracefulNullMetrics() {
        val idleVehicle = gasVehicle(OdometerUnit.MI).copy(
            initialOdometer = 10_000.0,
            currentOdometer = 10_000.0,
        )
        val emptySummary = FuelEconomyEngine.computeSummary(idleVehicle, emptyList())
        assertTrue(emptySummary.segments.isEmpty())
        assertNull(emptySummary.latestEconomy)
        assertNull(emptySummary.averageEconomy)
        assertNull(emptySummary.bestEconomy)
        assertNull(emptySummary.costPerDistanceCents)
        assertEquals(0.0, emptySummary.totalDistanceTracked, 0.001)

        val singleLog =
            FuelLog(
                id = "solo",
                vehicleId = idleVehicle.id,
                loggedAtMs = 1_000L,
                odometer = 10_000.0,
                volume = 14.5,
                volumeUnit = VolumeUnit.GAL_US,
                totalCostCents = 5075,
                fullTank = true,
            )
        val singleSummary = FuelEconomyEngine.computeSummary(idleVehicle, listOf(singleLog))
        assertTrue(singleSummary.segments.isEmpty())
        assertNull(singleSummary.latestEconomy)
        assertNull(singleSummary.averageEconomy)
        assertNull(singleSummary.bestEconomy)
        assertEquals(14.5, singleSummary.totalVolumeDispensed, 0.001)
        assertEquals(5075L, singleSummary.totalFuelCostCents)
        assertNull(singleSummary.costPerDistanceCents)

        val singleMoved = idleVehicle.copy(currentOdometer = 10_100.0)
        val movedSummary = FuelEconomyEngine.computeSummary(singleMoved, listOf(singleLog))
        assertNotNull(movedSummary.costPerDistanceCents)
        assertEquals(5075.0 / 100.0, movedSummary.costPerDistanceCents!!, 0.001)
    }
}
