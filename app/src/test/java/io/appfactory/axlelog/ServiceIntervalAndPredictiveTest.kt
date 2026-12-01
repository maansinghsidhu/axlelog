package io.appfactory.axlelog

import io.appfactory.axlelog.domain.engine.FuelEconomyEngine
import io.appfactory.axlelog.domain.engine.PredictiveAnalyticsEngine
import io.appfactory.axlelog.domain.engine.ServiceIntervalEngine
import io.appfactory.axlelog.domain.model.AnomalySeverity
import io.appfactory.axlelog.domain.model.ForecastConfidence
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.IntervalStatus
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import io.appfactory.axlelog.domain.sample.SampleGarageFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceIntervalAndPredictiveTest {
    private val dayMs = 86_400_000L
    private val fixedNowMs = 1_750_000_000_000L

    private fun testVehicle(currentOdometer: Double) = Vehicle(
        id = "v-interval",
        name = "Test Outback",
        odometerUnit = OdometerUnit.MI,
        initialOdometer = 60_000.0,
        currentOdometer = currentOdometer,
        createdAtMs = fixedNowMs - 200L * dayMs,
    )

    private fun oilRule() = ServiceIntervalRule(
        id = "rule-oil",
        vehicleId = "v-interval",
        serviceType = ServiceType.OIL_CHANGE,
        title = "Oil & Filter",
        intervalDistance = 5_000.0,
        intervalMonths = 6,
    )

    @Test
    fun evaluateIntervals_okDueSoonOverdue_andFormatCountdown() {
        val lastLog =
            ServiceLog(
                id = "s-oil",
                vehicleId = "v-interval",
                serviceType = ServiceType.OIL_CHANGE,
                title = "Oil",
                servicedAtMs = fixedNowMs - 30L * dayMs,
                odometer = 61_000.0,
            )

        val okSummary =
            ServiceIntervalEngine.evaluateIntervals(
                vehicle = testVehicle(62_500.0),
                rules = listOf(oilRule()),
                serviceLogs = listOf(lastLog),
                nowMs = fixedNowMs,
            ).single()
        assertEquals(IntervalStatus.OK, okSummary.status)
        assertEquals(0.30f, okSummary.wearRatio, 0.01f)
        assertTrue(okSummary.formatCountdown(OdometerUnit.MI).contains("in "))

        val dueSoonSummary =
            ServiceIntervalEngine.evaluateIntervals(
                vehicle = testVehicle(65_620.0),
                rules = listOf(oilRule()),
                serviceLogs = listOf(lastLog),
                nowMs = fixedNowMs,
            ).single()
        assertEquals(IntervalStatus.DUE_SOON, dueSoonSummary.status)
        assertTrue(dueSoonSummary.wearRatio >= 0.80f)
        assertEquals("Oil in 380 mi", dueSoonSummary.formatCountdown(OdometerUnit.MI))

        val overdueDistSummary =
            ServiceIntervalEngine.evaluateIntervals(
                vehicle = testVehicle(66_250.0),
                rules = listOf(oilRule()),
                serviceLogs = listOf(lastLog),
                nowMs = fixedNowMs,
            ).single()
        assertEquals(IntervalStatus.OVERDUE, overdueDistSummary.status)
        assertEquals("OIL OVERDUE 250 mi", overdueDistSummary.formatCountdown(OdometerUnit.MI))
    }

    @Test
    fun evaluateIntervals_calendarTimeWearCanTriggerDueSoonAndOverdue() {
        val oldService =
            ServiceLog(
                id = "s-time",
                vehicleId = "v-interval",
                serviceType = ServiceType.OIL_CHANGE,
                title = "Oil & Filter",
                servicedAtMs = fixedNowMs - 200L * dayMs,
                odometer = 62_000.0,
            )
        val vehicleLowMiles = testVehicle(62_500.0)
        val overdueByTime =
            ServiceIntervalEngine.evaluateIntervals(
                vehicle = vehicleLowMiles,
                rules = listOf(oilRule()),
                serviceLogs = listOf(oldService),
                nowMs = fixedNowMs,
            ).single()
        assertEquals(IntervalStatus.OVERDUE, overdueByTime.status)
        assertTrue(overdueByTime.wearRatio >= 1.0f)
        assertTrue(overdueByTime.formatCountdown(OdometerUnit.MI).startsWith("OIL OVERDUE"))

        val recentHighTimeService =
            ServiceLog(
                id = "s-time-soon",
                vehicleId = "v-interval",
                serviceType = ServiceType.OIL_CHANGE,
                title = "Oil & Filter",
                servicedAtMs = fixedNowMs - 170L * dayMs,
                odometer = 62_000.0,
            )
        val dueSoonByTime =
            ServiceIntervalEngine.evaluateIntervals(
                vehicle = vehicleLowMiles,
                rules = listOf(oilRule()),
                serviceLogs = listOf(recentHighTimeService),
                nowMs = fixedNowMs,
            ).single()
        assertEquals(IntervalStatus.DUE_SOON, dueSoonByTime.status)
        assertTrue(dueSoonByTime.wearRatio > 0.80f)
    }

    @Test
    fun predictiveVelocityAndServiceForecast_estimatesDistancePerDayAndDueDate() {
        val vehicle = testVehicle(63_000.0)
        val fuelLogs =
            (0..4).map { idx ->
                val dayOffset = (4 - idx) * 10L
                FuelLog(
                    id = "vf-$idx",
                    vehicleId = vehicle.id,
                    loggedAtMs = fixedNowMs - dayOffset * dayMs,
                    odometer = 61_000.0 + idx * 500.0,
                    volume = 15.0,
                    volumeUnit = VolumeUnit.GAL_US,
                    fullTank = true,
                )
            }

        val velocity = PredictiveAnalyticsEngine.estimateDrivingVelocity(vehicle, fuelLogs, emptyList())
        assertEquals(50.0, velocity.distancePerDay, 0.01)
        assertEquals(40.0, velocity.sampleSpanDays, 0.01)
        assertEquals(ForecastConfidence.HIGH, velocity.confidence)

        val dueSummary =
            ServiceIntervalEngine.evaluateIntervals(
                vehicle = vehicle,
                rules = listOf(oilRule()),
                serviceLogs =
                listOf(
                    ServiceLog(
                        id = "s-pred",
                        vehicleId = vehicle.id,
                        serviceType = ServiceType.OIL_CHANGE,
                        title = "Oil",
                        servicedAtMs = fixedNowMs - 20L * dayMs,
                        odometer = 62_000.0,
                    ),
                ),
                nowMs = fixedNowMs,
            )

        val forecasts = PredictiveAnalyticsEngine.forecastServiceDates(dueSummary, velocity, nowMs = fixedNowMs)
        val forecast = forecasts.single()
        assertNotNull(forecast.projectedDueDateMs)
        // Remaining distance = 4000 mi at 50 mi/day -> 80 days (< 160 days calendar remainder).
        assertEquals(80L, forecast.projectedDaysRemaining)
        assertEquals(ForecastConfidence.HIGH, forecast.confidence)
    }

    @Test
    fun detectEconomyAnomalies_flagsModerateOnSampleOutback_andSevereOnSharpDrop() {
        val bundle = SampleGarageFactory.createSampleGarage(nowMs = fixedNowMs)
        val outback = bundle.vehicles.first { it.id == "veh-outback-2019" }
        val outbackLogs = bundle.fuelLogs.filter { it.vehicleId == outback.id }
        val summary = FuelEconomyEngine.computeSummary(outback, outbackLogs)

        val anomalies = PredictiveAnalyticsEngine.detectEconomyAnomalies(summary)
        assertEquals(1, anomalies.size)
        val moderate = anomalies.single()
        assertEquals(AnomalySeverity.MODERATE_DROP, moderate.severity)
        assertTrue(moderate.percentDrop in 15.0..24.99)
        assertTrue(moderate.suspectedCauses.isNotEmpty())

        val severeDropLog =
            FuelLog(
                id = "fuel-ob-7",
                vehicleId = outback.id,
                loggedAtMs = fixedNowMs,
                odometer = 66_700.0,
                volume = 17.5,
                volumeUnit = VolumeUnit.GAL_US,
                fullTank = true,
            )
        val severeSummary = FuelEconomyEngine.computeSummary(outback, outbackLogs + severeDropLog)
        val severeAnomalies = PredictiveAnalyticsEngine.detectEconomyAnomalies(severeSummary)
        assertEquals(AnomalySeverity.SEVERE_DROP, severeAnomalies.first().severity)
        assertTrue(severeAnomalies.first().percentDrop >= 25.0)
    }
}
