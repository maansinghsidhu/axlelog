package io.appfactory.axlelog.domain.sample

import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VehicleType
import io.appfactory.axlelog.domain.model.VolumeUnit

data class SampleGarageBundle(
    val vehicles: List<Vehicle>,
    val fuelLogs: List<FuelLog>,
    val serviceLogs: List<ServiceLog>,
    val intervalRules: List<ServiceIntervalRule>,
)

/**
 * Generates realistic multi-vehicle garage datasets (ICE AWD wagon + EV crossover)
 * so first-time users or reviewers can explore gauges, anomaly detection, and PDF dossiers immediately.
 */
object SampleGarageFactory {
    private const val DAY_MS = 86_400_000L
    private const val OUTBACK_ID = "veh-outback-2019"
    private const val IONIQ_ID = "veh-ioniq5-2023"

    fun createSampleGarage(nowMs: Long = System.currentTimeMillis()): SampleGarageBundle {
        val outback = buildOutbackVehicle(nowMs)
        val ioniq = buildIoniqVehicle(nowMs)
        return SampleGarageBundle(
            vehicles = listOf(outback, ioniq),
            fuelLogs = buildOutbackFuelLogs(nowMs) + buildIoniqFuelLogs(nowMs),
            serviceLogs = buildSampleServiceLogs(nowMs),
            intervalRules =
            ServiceIntervalEngine.defaultRulesForVehicle(outback) +
                ServiceIntervalEngine.defaultRulesForVehicle(ioniq),
        )
    }

    private fun buildOutbackVehicle(nowMs: Long): Vehicle = Vehicle(
        id = OUTBACK_ID,
        name = "2019 Outback 2.5i",
        vehicleType = VehicleType.SUV,
        make = "Subaru",
        model = "Outback",
        modelYear = 2019,
        fuelType = FuelType.GASOLINE,
        odometerUnit = OdometerUnit.MI,
        initialOdometer = 64_200.0,
        currentOdometer = 66_370.0,
        tankCapacity = 18.5,
        vin = "4S4BSANC1K3214567",
        notes = "AWD daily & mountain roadtripper",
        createdAtMs = nowMs - 90L * DAY_MS,
        updatedAtMs = nowMs,
    )

    private fun buildIoniqVehicle(nowMs: Long): Vehicle = Vehicle(
        id = IONIQ_ID,
        name = "2023 Ioniq 5 SEL",
        vehicleType = VehicleType.EV,
        make = "Hyundai",
        model = "Ioniq 5",
        modelYear = 2023,
        fuelType = FuelType.ELECTRIC,
        odometerUnit = OdometerUnit.MI,
        initialOdometer = 18_400.0,
        currentOdometer = 19_620.0,
        tankCapacity = 77.4,
        vin = "KM8KRDAF2PU148920",
        notes = "77.4 kWh pack · Level 2 home charging",
        createdAtMs = nowMs - 60L * DAY_MS,
        updatedAtMs = nowMs,
    )

    private fun buildOutbackFuelLogs(nowMs: Long): List<FuelLog> = listOf(
        FuelLog(
            id = "fuel-ob-1",
            vehicleId = OUTBACK_ID,
            loggedAtMs = nowMs - 56L * DAY_MS,
            odometer = 64_200.0,
            volume = 14.20,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 4980,
            fullTank = true,
            fuelGrade = "87 Regular",
        ),
        FuelLog(
            id = "fuel-ob-2",
            vehicleId = OUTBACK_ID,
            loggedAtMs = nowMs - 45L * DAY_MS,
            odometer = 64_640.0,
            volume = 14.66,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 5190,
            fullTank = true,
            fuelGrade = "87 Regular",
        ),
        FuelLog(
            id = "fuel-ob-3",
            vehicleId = OUTBACK_ID,
            loggedAtMs = nowMs - 34L * DAY_MS,
            odometer = 65_095.0,
            volume = 14.90,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 5340,
            fullTank = true,
            fuelGrade = "87 Regular",
        ),
        FuelLog(
            id = "fuel-ob-4",
            vehicleId = OUTBACK_ID,
            loggedAtMs = nowMs - 22L * DAY_MS,
            odometer = 65_540.0,
            volume = 15.10,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 5490,
            fullTank = true,
            fuelGrade = "87 Regular",
        ),
        FuelLog(
            id = "fuel-ob-5",
            vehicleId = OUTBACK_ID,
            loggedAtMs = nowMs - 11L * DAY_MS,
            odometer = 65_975.0,
            volume = 14.65,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 5320,
            fullTank = true,
            fuelGrade = "87 Regular",
        ),
        FuelLog(
            id = "fuel-ob-6",
            vehicleId = OUTBACK_ID,
            loggedAtMs = nowMs - 2L * DAY_MS,
            odometer = 66_370.0,
            volume = 17.10,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 6210,
            fullTank = true,
            fuelGrade = "87 Regular",
            notes = "Roof cargo box + cold headwind",
        ),
    )

    private fun buildIoniqFuelLogs(nowMs: Long): List<FuelLog> = listOf(
        FuelLog(
            id = "fuel-ev-1",
            vehicleId = IONIQ_ID,
            loggedAtMs = nowMs - 30L * DAY_MS,
            odometer = 18_400.0,
            volume = 52.0,
            volumeUnit = VolumeUnit.KWH,
            totalCostCents = 884,
            fullTank = true,
            fuelGrade = "L2 Home 11kW",
        ),
        FuelLog(
            id = "fuel-ev-2",
            vehicleId = IONIQ_ID,
            loggedAtMs = nowMs - 16L * DAY_MS,
            odometer = 19_010.0,
            volume = 165.0,
            volumeUnit = VolumeUnit.KWH,
            totalCostCents = 2805,
            fullTank = true,
            fuelGrade = "DC Fast + Home",
        ),
        FuelLog(
            id = "fuel-ev-3",
            vehicleId = IONIQ_ID,
            loggedAtMs = nowMs - 3L * DAY_MS,
            odometer = 19_620.0,
            volume = 158.0,
            volumeUnit = VolumeUnit.KWH,
            totalCostCents = 2686,
            fullTank = true,
            fuelGrade = "L2 Home 11kW",
        ),
    )

    private fun buildSampleServiceLogs(nowMs: Long): List<ServiceLog> = listOf(
        ServiceLog(
            id = "svc-ob-oil",
            vehicleId = OUTBACK_ID,
            serviceType = ServiceType.OIL_CHANGE,
            title = "0W-20 Synthetic Oil & OEM Filter",
            servicedAtMs = nowMs - 75L * DAY_MS,
            odometer = 61_750.0,
            costCents = 8900,
            nextDueOdometer = 66_750.0,
            notes = "Subaru OEM blue filter + crush washer",
        ),
        ServiceLog(
            id = "svc-ob-tires",
            vehicleId = OUTBACK_ID,
            serviceType = ServiceType.TIRES,
            title = "Cross-Rotate & Balance + Alignment",
            servicedAtMs = nowMs - 52L * DAY_MS,
            odometer = 63_400.0,
            costCents = 6500,
            notes = "7/32 tread remaining across all 4",
        ),
        ServiceLog(
            id = "svc-ob-brakes",
            vehicleId = OUTBACK_ID,
            serviceType = ServiceType.BRAKES,
            title = "Rear Ceramic Pads & DOT3 Flush",
            servicedAtMs = nowMs - 140L * DAY_MS,
            odometer = 55_800.0,
            costCents = 28500,
            notes = "Rotors resurfaced",
        ),
        ServiceLog(
            id = "svc-ev-tires",
            vehicleId = IONIQ_ID,
            serviceType = ServiceType.TIRES,
            title = "EV Tire Rotation & Pressure Check",
            servicedAtMs = nowMs - 40L * DAY_MS,
            odometer = 17_800.0,
            costCents = 3500,
            notes = "Set cold PSI 36 front / 36 rear",
        ),
    )
}
