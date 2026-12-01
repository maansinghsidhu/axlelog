package io.appfactory.axlelog.domain.ocr

import io.appfactory.axlelog.domain.model.OcrParseResult
import io.appfactory.axlelog.domain.model.VolumeUnit
import kotlin.math.abs
import kotlin.math.round

/**
 * Pure-Kotlin parser extracting odometer readings, dispensed fuel/kWh volume,
 * unit price, and total cost from raw OCR text captured off dash clusters or pumps.
 */
object OdometerPumpTextParser {
    private val tripLineRegex = Regex("""\bTRIP\s*[AB]?\b""", RegexOption.IGNORE_CASE)
    private val odoKeywordRegex =
        Regex(
            """(?:ODO|ODOMETER|MILEAGE|TOTAL\s*(?:MI|KM)|MI|KM)\D{0,6}(\d[\d,.\s]{2,9})""",
            RegexOption.IGNORE_CASE,
        )
    private val volumeRegex =
        Regex(
            """(\d{1,4}[.,]\d{1,3}|\d{1,4})\s*(GAL(?:LONS?)?|GALS|L|LTR|LITERS?|LITRES?|KWH)\b""",
            RegexOption.IGNORE_CASE,
        )
    private val unitPriceRegex =
        Regex("""[$€£]?\s*(\d{1,2}[.,]\d{2,3})\s*/\s*(GAL|L|KWH)\b""", RegexOption.IGNORE_CASE)
    private val currencyTotalRegex =
        Regex("""(?:TOTAL|SALE|AMT|AMOUNT|DUE)?\s*[$€£]\s*(\d{1,4}[.,]\d{2})\b""", RegexOption.IGNORE_CASE)
    private val totalKeywordRegex =
        Regex("""\b(?:TOTAL|SALE|AMOUNT|PAID)\b\D{0,6}(\d{1,4}[.,]\d{2})\b""", RegexOption.IGNORE_CASE)
    private val integerOdoCandidateRegex = Regex("""\b\d{4,7}\b""")
    private val formattedOdoCandidateRegex = Regex("""\b\d{1,3}(?:[,\s]\d{3})+\b""")

    fun parse(rawText: String, engineName: String = "Parser", currentVehicleOdometer: Double? = null): OcrParseResult {
        if (rawText.isBlank()) {
            return OcrParseResult(rawText = rawText, engineName = engineName)
        }
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val joined = lines.joinToString("\n")
        val volumeMatch = extractVolume(joined)
        val unitPriceCents = extractUnitPriceCents(joined)
        val totalCostCents = extractTotalCostCents(joined, volumeMatch?.first, unitPriceCents)
        val odometer = extractOdometer(lines, joined, currentVehicleOdometer)

        val confidence = computeConfidence(odometer, volumeMatch, totalCostCents, unitPriceCents)
        return OcrParseResult(
            odometerReading = odometer,
            fuelVolume = volumeMatch?.first,
            volumeUnit = volumeMatch?.second,
            totalCostCents = totalCostCents,
            unitPriceCents = unitPriceCents,
            confidence = confidence,
            rawText = joined,
            engineName = engineName,
        )
    }

    private fun computeConfidence(
        odometer: Double?,
        volumeMatch: Pair<Double, VolumeUnit>?,
        totalCostCents: Int?,
        unitPriceCents: Int?,
    ): Float {
        var signals = 0
        if (odometer != null) signals++
        if (volumeMatch != null) signals++
        if (totalCostCents != null) signals++

        val crossValidated =
            volumeMatch != null &&
                unitPriceCents != null &&
                totalCostCents != null &&
                abs((volumeMatch.first * unitPriceCents).toInt() - totalCostCents) <= 50

        return when {
            signals >= 2 && crossValidated -> 0.96f
            signals >= 2 -> 0.86f
            signals == 1 -> 0.72f
            else -> 0.15f
        }
    }

    private fun extractVolume(text: String): Pair<Double, VolumeUnit>? {
        val match = volumeRegex.find(text)
        val value = match?.let { parseNumber(it.groupValues[1]) }?.takeIf { it > 0.0 && it <= 5_000.0 }
        return if (match == null || value == null) {
            null
        } else {
            val unitToken = match.groupValues[2].uppercase()
            val unit =
                when {
                    unitToken.startsWith("KWH") -> VolumeUnit.KWH
                    unitToken.startsWith("GAL") -> VolumeUnit.GAL_US
                    else -> VolumeUnit.LITERS
                }
            value to unit
        }
    }

    private fun extractUnitPriceCents(text: String): Int? = unitPriceRegex
        .find(text)
        ?.let { parseNumber(it.groupValues[1]) }
        ?.let { round(it * 100.0).toInt() }
        ?.takeIf { it in 10..50_000 }

    private fun extractTotalCostCents(text: String, volume: Double?, unitPriceCents: Int?): Int? {
        val candidates =
            (currencyTotalRegex.findAll(text) + totalKeywordRegex.findAll(text))
                .mapNotNull { m -> parseNumber(m.groupValues[1])?.let { round(it * 100.0).toInt() } }
                .filter { it in 100..500_000 }
                .toList()

        return when {
            candidates.isEmpty() -> null
            volume != null && unitPriceCents != null -> {
                val expected = volume * unitPriceCents
                candidates.minByOrNull { abs(it - expected) }
            }
            else -> candidates.maxOrNull()
        }
    }

    private fun extractOdometer(lines: List<String>, joined: String, currentVehicleOdometer: Double?): Double? {
        val nonTripText = lines.filterNot { tripLineRegex.containsMatchIn(it) }.joinToString("\n")
        val keywordHit =
            odoKeywordRegex.find(nonTripText)
                ?.groupValues
                ?.getOrNull(1)
                ?.replace(" ", "")
                ?.replace(",", "")
                ?.toDoubleOrNull()
                ?.takeIf { it in 50.0..2_000_000.0 }

        val candidates = collectOdometerCandidates(nonTripText, joined)
        return keywordHit ?: pickBestOdometerCandidate(candidates, currentVehicleOdometer)
    }

    private fun collectOdometerCandidates(nonTripText: String, joined: String): List<Double> {
        val formatted =
            formattedOdoCandidateRegex.findAll(nonTripText).mapNotNull {
                it.value.replace(",", "").replace(" ", "").toDoubleOrNull()
            }
        val primary =
            integerOdoCandidateRegex.findAll(nonTripText).mapNotNull {
                it.value.toDoubleOrNull()?.takeIf { v -> v in 1000.0..999_999.0 }
            }
        val list = (formatted + primary).distinct().filter { it >= 500.0 }.toList()
        return if (list.isNotEmpty()) {
            list
        } else {
            integerOdoCandidateRegex.findAll(joined).mapNotNull {
                it.value.toDoubleOrNull()?.takeIf { v -> v in 1000.0..999_999.0 }
            }.distinct().toList()
        }
    }

    private fun pickBestOdometerCandidate(candidates: List<Double>, currentVehicleOdometer: Double?): Double? = when {
        candidates.isEmpty() -> null
        currentVehicleOdometer != null && currentVehicleOdometer > 0.0 -> {
            val plausible =
                candidates.filter {
                    it >= currentVehicleOdometer - 500.0 && it <= currentVehicleOdometer + 50_000.0
                }
            plausible.minByOrNull { abs(it - currentVehicleOdometer) } ?: candidates.maxOrNull()
        }
        else -> candidates.maxOrNull()
    }

    private fun parseNumber(raw: String): Double? = raw.trim().replace(",", ".").replace(" ", "").toDoubleOrNull()
}
