package io.appfactory.axlelog

import io.appfactory.axlelog.domain.backup.ImportExportCodec
import io.appfactory.axlelog.domain.model.FuelLog
import io.appfactory.axlelog.domain.model.FuelType
import io.appfactory.axlelog.domain.model.OdometerUnit
import io.appfactory.axlelog.domain.model.ServiceIntervalRule
import io.appfactory.axlelog.domain.model.ServiceLog
import io.appfactory.axlelog.domain.model.ServiceType
import io.appfactory.axlelog.domain.model.Vehicle
import io.appfactory.axlelog.domain.model.VolumeUnit
import io.appfactory.axlelog.domain.ocr.OdometerPumpTextParser
import io.appfactory.axlelog.platform.ocr.DemoOcrBitmapFactory
import io.appfactory.axlelog.platform.ocr.LocalContrastDigitRecognizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OcrAndImportExportTest {
    private val sampleVehicle =
        Vehicle(
            id = "v-csv",
            name = "2019 Outback",
            fuelType = FuelType.GASOLINE,
            odometerUnit = OdometerUnit.MI,
            initialOdometer = 60_000.0,
            currentOdometer = 65_000.0,
        )

    @Test
    fun odometerPumpParser_extractsOdometerIgnoringTripA_andCrossValidatesCost() {
        val raw =
            """
            TRIP A 248.4
            ODO 66,745 MI
            14.82 GAL
            $3.64/GAL
            TOTAL $53.94
            """.trimIndent()

        val parsed = OdometerPumpTextParser.parse(rawText = raw, engineName = "UnitTest")
        assertEquals(66_745.0, parsed.odometerReading!!, 0.01)
        assertEquals(14.82, parsed.fuelVolume!!, 0.001)
        assertEquals(VolumeUnit.GAL_US, parsed.volumeUnit)
        assertEquals(364, parsed.unitPriceCents)
        assertEquals(5394, parsed.totalCostCents)
        assertTrue(parsed.confidence >= 0.95f)
    }

    @Test
    fun odometerPumpParser_recognizesLitersAndKwhUnits() {
        val liters = OdometerPumpTextParser.parse("42.50 L\n$1.72/L\nTOTAL $73.10")
        assertEquals(42.50, liters.fuelVolume!!, 0.001)
        assertEquals(VolumeUnit.LITERS, liters.volumeUnit)
        assertEquals(172, liters.unitPriceCents)
        assertEquals(7310, liters.totalCostCents)

        val ev = OdometerPumpTextParser.parse("48.60 kWh\n$0.40/KWH\nTOTAL $19.44")
        assertEquals(48.60, ev.fuelVolume!!, 0.001)
        assertEquals(VolumeUnit.KWH, ev.volumeUnit)
        assertEquals(40, ev.unitPriceCents)
        assertEquals(1944, ev.totalCostCents)
    }

    @Test
    fun demoOcrBitmaps_extractNonEmptyDigitsViaLocalContrastRecognizer() {
        DemoOcrBitmapFactory.samples.forEach { sample ->
            val bitmap = DemoOcrBitmapFactory.renderSampleBitmap(sample)
            try {
                val result = LocalContrastDigitRecognizer.analyzeBitmap(bitmap)
                assertTrue(
                    "Expected non-empty digits for ${sample.id}, got '${result.rawText}'",
                    result.rawText.any { it.isDigit() },
                )
            } finally {
                bitmap.recycle()
            }
        }
    }

    @Test
    fun importExportCodec_parsesFuelioCarReportAndLubeLoggerCsv() {
        val fuelioCsv =
            """
            ## Vehicle
            Name,Outback
            ## Log
            Data,Odo (mi),Fuel (gal),Full,Price (optional),Notes
            2025-02-01,64200,14.20,1,49.80,First tank
            ## Cost
            CostTitle,Data,Odo,Cost,Notes
            Oil Change,2025-02-10,64500,89.00,Synthetic 0W-20
            """.trimIndent()
        val fuelio = ImportExportCodec.importCsv(fuelioCsv, sampleVehicle).getOrThrow()
        assertEquals("Fuelio Multi-Section CSV", fuelio.sourceFormat)
        assertEquals(1, fuelio.fuelLogs.size)
        assertEquals(1, fuelio.serviceLogs.size)
        assertEquals(64_200.0, fuelio.fuelLogs.single().odometer, 0.01)
        assertEquals(8900, fuelio.serviceLogs.single().costCents)

        val carReportCsv =
            """
            Date;Mileage;Fuel;Price;Partial;Note
            2025-03-01;64800;13.50;48.60;1;Partial top-up
            """.trimIndent()
        val carReport = ImportExportCodec.importCsv(carReportCsv, sampleVehicle).getOrThrow()
        assertEquals("Car Report CSV", carReport.sourceFormat)
        assertEquals(1, carReport.fuelLogs.size)
        assertFalse(carReport.fuelLogs.single().fullTank)

        val lubeLoggerCsv =
            """
            Date,Odometer,FuelConsumed,Cost,IsFillToFull,Notes
            2025-03-15,65100,14.10,51.20,true,Highway
            """.trimIndent()
        val lube = ImportExportCodec.importCsv(lubeLoggerCsv, sampleVehicle).getOrThrow()
        assertEquals("LubeLogger CSV", lube.sourceFormat)
        assertEquals(1, lube.fuelLogs.size)
        assertTrue(lube.fuelLogs.single().fullTank)
        assertEquals(5120, lube.fuelLogs.single().totalCostCents)
    }

    @Test
    fun importExportCodec_axleLogCsvRoundTrip_andJsonBackupValidation() {
        val fuelLog =
            FuelLog(
                id = "fl-1",
                vehicleId = sampleVehicle.id,
                loggedAtMs = 1_740_000_000_000L,
                odometer = 64_500.0,
                volume = 14.25,
                volumeUnit = VolumeUnit.GAL_US,
                totalCostCents = 5130,
                fullTank = true,
                fuelGrade = "87",
                notes = "Station, Hwy 9",
            )
        val serviceLog =
            ServiceLog(
                id = "sl-1",
                vehicleId = sampleVehicle.id,
                serviceType = ServiceType.OIL_CHANGE,
                title = "0W-20 Oil",
                servicedAtMs = 1_740_100_000_000L,
                odometer = 64_700.0,
                costCents = 8900,
                nextDueOdometer = 69_700.0,
                nextDueDateYmd = "2025-09-01",
                notes = "OEM filter",
            )

        val fuelCsv = ImportExportCodec.exportFuelLogsCsv(sampleVehicle, listOf(fuelLog))
        val reimportedFuel = ImportExportCodec.importCsv(fuelCsv, sampleVehicle).getOrThrow()
        assertEquals("AxleLog CSV", reimportedFuel.sourceFormat)
        assertEquals(1, reimportedFuel.fuelLogs.size)
        assertEquals(14.25, reimportedFuel.fuelLogs.single().volume, 0.001)
        assertEquals("Station, Hwy 9", reimportedFuel.fuelLogs.single().notes)

        val svcCsv = ImportExportCodec.exportServiceLogsCsv(sampleVehicle, listOf(serviceLog))
        val reimportedSvc = ImportExportCodec.importCsv(svcCsv, sampleVehicle).getOrThrow()
        assertEquals(1, reimportedSvc.serviceLogs.size)
        assertEquals(ServiceType.OIL_CHANGE, reimportedSvc.serviceLogs.single().serviceType)
        assertEquals("2025-09-01", reimportedSvc.serviceLogs.single().nextDueDateYmd)

        val rules =
            listOf(
                ServiceIntervalRule(
                    id = "r-1",
                    vehicleId = sampleVehicle.id,
                    serviceType = ServiceType.OIL_CHANGE,
                    title = "Oil",
                    intervalDistance = 5_000.0,
                    intervalMonths = 6,
                ),
            )
        val backupJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = listOf(fuelLog),
                serviceLogs = listOf(serviceLog),
                intervalRules = rules,
                nowMs = 1_740_200_000_000L,
            )
        val decoded = ImportExportCodec.decodeBackupJson(backupJson).getOrThrow()
        assertNotNull(decoded)
        assertEquals(1, decoded.vehicles.size)
        assertEquals(1, decoded.fuelLogs.size)
        assertEquals(1, decoded.serviceLogs.size)
        assertEquals(1, decoded.intervalRules.size)

        val invalidResult = ImportExportCodec.decodeBackupJson("{not valid json")
        assertTrue(invalidResult.isFailure)
    }

    @Test
    fun importExportCodec_roundTripsMultilineQuotedNotesInFuelAndServiceCsv() {
        val multilineFuelNote = "Pump 4\nRegular 87, \"cash\" price"
        val multilineSvcNote = "Torque: 85 ft-lbs\nReplaced gasket, \"OEM\" part"
        val fuelLog = sampleFuelLog(notes = multilineFuelNote)
        val serviceLog = sampleServiceLog(notes = multilineSvcNote)

        val fuelCsv = ImportExportCodec.exportFuelLogsCsv(sampleVehicle, listOf(fuelLog))
        val fuelResult = ImportExportCodec.importCsv(fuelCsv, sampleVehicle).getOrThrow()
        assertEquals(1, fuelResult.fuelLogs.size)
        assertEquals(multilineFuelNote, fuelResult.fuelLogs.single().notes)

        val svcCsv = ImportExportCodec.exportServiceLogsCsv(sampleVehicle, listOf(serviceLog))
        val svcResult = ImportExportCodec.importCsv(svcCsv, sampleVehicle).getOrThrow()
        assertEquals(1, svcResult.serviceLogs.size)
        assertEquals(multilineSvcNote, svcResult.serviceLogs.single().notes)
    }

    @Test
    fun importExportCodec_stripsUtf8BomFromFuelioAndGenericCsv() {
        val fuelioBomCsv =
            "\uFEFF" +
                """
                ## Vehicle
                Name,Outback
                ## Log
                Data,Odo (mi),Fuel (gal),Full,Price (optional),Notes
                2025-02-01,64200,14.20,1,49.80,BOM Fuelio
                """.trimIndent()
        val fuelio = ImportExportCodec.importCsv(fuelioBomCsv, sampleVehicle).getOrThrow()
        assertEquals("Fuelio Multi-Section CSV", fuelio.sourceFormat)
        assertEquals(1, fuelio.fuelLogs.size)
        assertEquals(64_200.0, fuelio.fuelLogs.single().odometer, 0.01)

        val genericBomCsv =
            "\uFEFFDate,Odometer,Volume,Cost,Notes\n2025-02-05,64400,12.50,44.00,BOM Generic"
        val generic = ImportExportCodec.importCsv(genericBomCsv, sampleVehicle).getOrThrow()
        assertEquals(1, generic.fuelLogs.size)
        assertEquals(64_400.0, generic.fuelLogs.single().odometer, 0.01)
        assertEquals(12.50, generic.fuelLogs.single().volume, 0.001)
    }

    @Test
    fun importExportCodec_parsesThreeColumnServiceCsvWithoutDateOrOdometer() {
        val csv =
            """
            ServiceType,Title,Cost
            oil_change,Express Oil Change,69.95
            """.trimIndent()
        val imported = ImportExportCodec.importCsv(csv, sampleVehicle).getOrThrow()
        assertTrue(imported.fuelLogs.isEmpty())
        assertEquals(1, imported.serviceLogs.size)
        val svc = imported.serviceLogs.single()
        assertEquals(ServiceType.OIL_CHANGE, svc.serviceType)
        assertEquals("Express Oil Change", svc.title)
        assertEquals(6995, svc.costCents)
        assertEquals(sampleVehicle.currentOdometer, svc.odometer, 0.01)
    }

    @Test
    fun csvImportHelper_skipsNanAndInfinityRowsWithoutCrashing() {
        val mixedCsv =
            """
            Date,Odometer,Volume,Cost,Notes
            2025-04-01,NaN,12.50,45.00,Bad odometer
            2025-04-02,65200,Infinity,45.00,Bad volume
            2025-04-03,65400,11.25,40.50,Valid row
            """.trimIndent()
        val mixed = ImportExportCodec.importCsv(mixedCsv, sampleVehicle).getOrThrow()
        assertEquals(1, mixed.fuelLogs.size)
        assertEquals(2, mixed.skippedRows)
        assertEquals(65_400.0, mixed.fuelLogs.single().odometer, 0.01)

        val allInvalidCsv =
            """
            Date,Odometer,Volume,Cost
            2025-04-01,NaN,Infinity,NaN
            """.trimIndent()
        assertTrue(ImportExportCodec.importCsv(allInvalidCsv, sampleVehicle).isFailure)
    }

    @Test
    fun decodeBackupJson_rejectsOrphanIdsAndEmptyVehicleRuleBackups() {
        val orphanFuelJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = listOf(sampleFuelLog(vehicleId = "unknown-veh")),
                serviceLogs = emptyList(),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(orphanFuelJson).isFailure)

        val orphanServiceJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = emptyList(),
                serviceLogs = listOf(sampleServiceLog(vehicleId = "unknown-veh")),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(orphanServiceJson).isFailure)

        val orphanRuleJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = emptyList(),
                serviceLogs = emptyList(),
                intervalRules = listOf(sampleIntervalRule(vehicleId = "unknown-veh")),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(orphanRuleJson).isFailure)

        val emptyVehiclesWithRuleJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = emptyList(),
                fuelLogs = emptyList(),
                serviceLogs = emptyList(),
                intervalRules = listOf(sampleIntervalRule()),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(emptyVehiclesWithRuleJson).isFailure)
    }

    @Test
    fun decodeBackupJson_rejectsNonFiniteAndNegativeNumbers() {
        val validJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = listOf(sampleFuelLog()),
                serviceLogs = emptyList(),
                intervalRules = emptyList(),
            )
        assertTrue(validJson.contains("60000.0"))
        assertTrue(ImportExportCodec.decodeBackupJson(validJson.replace("60000.0", "NaN")).isFailure)
        assertTrue(ImportExportCodec.decodeBackupJson(validJson.replace("60000.0", "Infinity")).isFailure)

        val negativeOdoJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle.copy(initialOdometer = -1.0)),
                fuelLogs = emptyList(),
                serviceLogs = emptyList(),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(negativeOdoJson).isFailure)

        val negativeVolJson =
            ImportExportCodec.encodeBackupJson(
                vehicles = listOf(sampleVehicle),
                fuelLogs = listOf(sampleFuelLog().copy(volume = -4.0)),
                serviceLogs = emptyList(),
                intervalRules = emptyList(),
            )
        assertTrue(ImportExportCodec.decodeBackupJson(negativeVolJson).isFailure)
    }

    private fun sampleFuelLog(vehicleId: String = sampleVehicle.id, notes: String = "Station, Hwy 9"): FuelLog =
        FuelLog(
            id = "fl-test",
            vehicleId = vehicleId,
            loggedAtMs = 1_740_000_000_000L,
            odometer = 64_500.0,
            volume = 14.25,
            volumeUnit = VolumeUnit.GAL_US,
            totalCostCents = 5130,
            fullTank = true,
            fuelGrade = "87",
            notes = notes,
        )

    private fun sampleServiceLog(vehicleId: String = sampleVehicle.id, notes: String = "OEM filter"): ServiceLog =
        ServiceLog(
            id = "sl-test",
            vehicleId = vehicleId,
            serviceType = ServiceType.OIL_CHANGE,
            title = "0W-20 Oil",
            servicedAtMs = 1_740_100_000_000L,
            odometer = 64_700.0,
            costCents = 8900,
            nextDueOdometer = 69_700.0,
            nextDueDateYmd = "2025-09-01",
            notes = notes,
        )

    private fun sampleIntervalRule(vehicleId: String = sampleVehicle.id): ServiceIntervalRule = ServiceIntervalRule(
        id = "r-test",
        vehicleId = vehicleId,
        serviceType = ServiceType.OIL_CHANGE,
        title = "Oil",
        intervalDistance = 5_000.0,
        intervalMonths = 6,
    )
}
