package io.appfactory.axlelog

import io.appfactory.axlelog.domain.engine.VinDecoderEngine
import io.appfactory.axlelog.domain.guide.DiagnosticGuideCatalog
import io.appfactory.axlelog.domain.guide.GuideSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VinDecoderAndGuideTest {
    @Test
    fun vinDecoder_validatesKnownSampleVins() {
        val outback = VinDecoderEngine.decode("4S4BSANC1K3214567")
        assertTrue(outback.isFormatValid)
        assertTrue(outback.isNorthAmericanCheckDigitRequired)
        assertTrue(outback.isCheckDigitValid)
        assertEquals("4S4", outback.wmi)
        assertEquals("Subaru SUV / Crossover (USA)", outback.manufacturer)
        assertEquals("United States", outback.countryOrRegion)
        assertEquals(2019, outback.modelYear)
        assertEquals('3', outback.assemblyPlantCode)
        assertEquals("214567", outback.serialNumber)
        assertTrue(outback.validationErrors.isEmpty())

        val ioniq = VinDecoderEngine.decode("KM8KRDAF2PU148920")
        assertTrue(ioniq.isFormatValid)
        assertFalse(ioniq.isNorthAmericanCheckDigitRequired)
        assertTrue(ioniq.isCheckDigitValid)
        assertEquals("KM8", ioniq.wmi)
        assertEquals("Hyundai SUV / EV (South Korea)", ioniq.manufacturer)
        assertEquals("South Korea", ioniq.countryOrRegion)
        assertEquals(2023, ioniq.modelYear)

        val f150 = VinDecoderEngine.decode("1FTFW1E5XNFA00112")
        assertTrue(f150.isFormatValid)
        assertTrue(f150.isNorthAmericanCheckDigitRequired)
        assertTrue(f150.isCheckDigitValid)
        assertEquals("1FT", f150.wmi)
        assertEquals("Ford Truck (USA)", f150.manufacturer)
        assertEquals("United States", f150.countryOrRegion)
        assertEquals(2022, f150.modelYear)
    }

    @Test
    fun vinDecoder_detectsBadCheckDigitForbiddenLettersAndLength() {
        val badChecksum = VinDecoderEngine.decode("4S4BSANC8K3214567")
        assertTrue(badChecksum.isFormatValid)
        assertFalse(badChecksum.isCheckDigitValid)
        assertEquals('1', badChecksum.expectedCheckDigit)
        assertEquals('8', badChecksum.actualCheckDigit)
        assertTrue(badChecksum.validationErrors.any { it.contains("Check digit mismatch") })

        val forbiddenLetters = VinDecoderEngine.decode("4S4BSANC1I321456O")
        assertFalse(forbiddenLetters.isFormatValid)
        assertTrue(forbiddenLetters.validationErrors.any { it.contains("Forbidden ISO-3779 letters") })

        val forbiddenQ = VinDecoderEngine.decode("4S4BSANC1Q3214567")
        assertFalse(forbiddenQ.isFormatValid)
        assertTrue(forbiddenQ.validationErrors.any { it.contains("Q") })

        val shortVin = VinDecoderEngine.decode("4S4BSANC1K321456")
        assertFalse(shortVin.isFormatValid)
        assertTrue(shortVin.validationErrors.any { it.contains("17 characters") })
    }

    @Test
    fun vinDecoder_disambiguatesModelYearCyclesAndGlobalWmis() {
        // Position 7 numeric ('1') -> 1980-2009 cycle; position 10 year code 'Y' = 2000
        val y2000 = VinDecoderEngine.decode("WVWZZZ1JZYW123456")
        assertEquals("Volkswagen (Germany)", y2000.manufacturer)
        assertEquals("Germany", y2000.countryOrRegion)
        assertEquals(2000, y2000.modelYear)

        // Position 7 alphabetic ('A') -> 2010-2039 cycle; position 10 year code 'K' = 2019
        val y2019Japan = VinDecoderEngine.decode("JT2BG2AKXK0123456")
        assertEquals("Toyota (Japan)", y2019Japan.manufacturer)
        assertEquals("Japan", y2019Japan.countryOrRegion)
        assertEquals(2019, y2019Japan.modelYear)
    }

    @Test
    fun diagnosticGuideCatalog_filtersWarningLightsAndObdCodes() {
        val allLights = DiagnosticGuideCatalog.filterLights("", null)
        assertEquals(DiagnosticGuideCatalog.warningLights.size, allLights.size)

        val oilLights = DiagnosticGuideCatalog.filterLights("oil", GuideSeverity.CRITICAL_STOP)
        assertTrue(oilLights.any { it.id == "oil_pressure" })
        assertTrue(oilLights.all { it.severity == GuideSeverity.CRITICAL_STOP })

        val p0420 = DiagnosticGuideCatalog.filterObdCodes("p0420", null)
        assertEquals(1, p0420.size)
        assertEquals("P0420", p0420.single().code)
        assertTrue(p0420.single().title.contains("Catalyst"))

        val criticalMisfires = DiagnosticGuideCatalog.filterObdCodes("misfire", GuideSeverity.CRITICAL_STOP)
        assertEquals(listOf("P0300"), criticalMisfires.map { it.code })
    }
}
