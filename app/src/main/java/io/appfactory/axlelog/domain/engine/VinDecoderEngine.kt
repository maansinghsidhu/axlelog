package io.appfactory.axlelog.domain.engine

/**
 * Decoded ISO-3779 Vehicle Identification Number result.
 */
data class VinDecodeResult(
    val normalizedVin: String,
    val isFormatValid: Boolean,
    val isNorthAmericanCheckDigitRequired: Boolean,
    val isCheckDigitValid: Boolean,
    val expectedCheckDigit: Char?,
    val actualCheckDigit: Char?,
    val wmi: String,
    val vds: String,
    val vis: String,
    val manufacturer: String,
    val countryOrRegion: String,
    val modelYear: Int?,
    val assemblyPlantCode: Char?,
    val serialNumber: String,
    val validationErrors: List<String>,
)

/**
 * 100% offline ISO-3779 / 49 CFR Part 565 VIN Decoder.
 * Validates 17-char character set, computes check digit math (position 9),
 * resolves WMI manufacturer & origin country, and disambiguates model year cycles.
 */
object VinDecoderEngine {
    private const val YEAR_ORDER = "ABCDEFGHJKLMNPRSTVWXY123456789"
    private val weights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)

    private val transliteration: Map<Char, Int> =
        mapOf(
            'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
            'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9,
            'S' to 2, 'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9,
        )

    private val wmiManufacturers: Map<String, String> =
        mapOf(
            "1FA" to "Ford Motor Co. (USA)", "1FB" to "Ford Motor Co. Bus (USA)",
            "1FC" to "Ford Motor Co. Chassis (USA)", "1FD" to "Ford Incomplete Vehicle (USA)",
            "1FM" to "Ford SUV / MPV (USA)", "1FT" to "Ford Truck (USA)",
            "1G1" to "Chevrolet (USA)", "1G2" to "Pontiac (USA)", "1G3" to "Oldsmobile (USA)",
            "1G4" to "Buick (USA)", "1G6" to "Cadillac (USA)", "1GC" to "Chevrolet Truck (USA)",
            "1GK" to "GMC SUV / MPV (USA)", "1GT" to "GMC Truck (USA)",
            "1HD" to "Harley-Davidson (USA)", "1HG" to "Honda (USA)",
            "1J4" to "Jeep (USA)", "1C4" to "Chrysler / Jeep / Ram (USA)",
            "1C6" to "Ram Truck (USA)", "1N4" to "Nissan (USA)",
            "1N6" to "Nissan Truck (USA)", "1VW" to "Volkswagen (USA)", "1YV" to "Mazda (USA)",
            "2C3" to "Chrysler (Canada)", "2FA" to "Ford (Canada)", "2FM" to "Ford SUV (Canada)",
            "2G1" to "Chevrolet (Canada)", "2HG" to "Honda (Canada)", "2HK" to "Honda SUV (Canada)",
            "2T1" to "Toyota (Canada)", "2T3" to "Toyota RAV4 (Canada)",
            "3FA" to "Ford (Mexico)", "3G1" to "Chevrolet (Mexico)", "3HG" to "Honda (Mexico)",
            "3MZ" to "Mazda (Mexico)", "3N1" to "Nissan (Mexico)",
            "3TM" to "Toyota Tacoma (Mexico)", "3VW" to "Volkswagen (Mexico)",
            "4S3" to "Subaru (USA - SIA)", "4S4" to "Subaru SUV / Crossover (USA)",
            "4T1" to "Toyota Camry / Avalon (USA)", "4T3" to "Toyota SUV (USA)",
            "4T4" to "Toyota (USA)", "5FN" to "Honda Odyssey / Pilot (USA)",
            "5J6" to "Honda CR-V (USA)", "5LM" to "Lincoln (USA)",
            "5N1" to "Nissan SUV (USA)", "5NM" to "Hyundai (USA)",
            "5NP" to "Hyundai Sonata / Elantra (USA)", "5TD" to "Toyota Sienna / Highlander (USA)",
            "5TF" to "Toyota Tundra (USA)", "5UX" to "BMW X-Series (USA)",
            "5XY" to "Kia (USA)", "5YJ" to "Tesla (USA - Fremont)",
            "7JR" to "Volvo (USA)", "7PD" to "Rivian (USA)", "7SA" to "Tesla Model X/Y (USA)",
            "JA3" to "Mitsubishi (Japan)", "JA4" to "Mitsubishi SUV (Japan)",
            "JF1" to "Subaru Passenger (Japan)", "JF2" to "Subaru SUV / Forester (Japan)",
            "JHM" to "Honda (Japan)", "JM1" to "Mazda (Japan)", "JM3" to "Mazda SUV (Japan)",
            "JN1" to "Nissan (Japan)", "JN8" to "Nissan SUV / Infiniti (Japan)",
            "JS1" to "Suzuki Motorcycle (Japan)", "JS2" to "Suzuki Auto (Japan)",
            "JT2" to "Toyota (Japan)", "JTD" to "Toyota Prius / Hybrid (Japan)",
            "JTE" to "Toyota 4Runner / Land Cruiser (Japan)", "JTH" to "Lexus (Japan)",
            "JTJ" to "Lexus SUV (Japan)", "JTM" to "Toyota RAV4 (Japan)",
            "JY1" to "Yamaha (Japan)", "JYA" to "Yamaha Motorcycle (Japan)",
            "JKA" to "Kawasaki (Japan)", "KM8" to "Hyundai SUV / EV (South Korea)",
            "KMH" to "Hyundai (South Korea)", "KMT" to "Genesis (South Korea)",
            "KNA" to "Kia (South Korea)", "KND" to "Kia SUV / EV (South Korea)",
            "KNM" to "Renault Korea (South Korea)", "LRW" to "Tesla (China - Shanghai)",
            "LVS" to "Ford Changan (China)", "SAL" to "Land Rover (UK)",
            "SAJ" to "Jaguar (UK)", "SCC" to "Lotus (UK)", "SMT" to "Triumph Motorcycles (UK)",
            "TRU" to "Audi (Hungary)", "VF1" to "Renault (France)",
            "VF3" to "Peugeot (France)", "VF7" to "Citroen (France)",
            "VSS" to "SEAT / Cupra (Spain)", "WAU" to "Audi (Germany)",
            "WBA" to "BMW (Germany)", "WBS" to "BMW M Motorsport (Germany)",
            "WBY" to "BMW i Electric (Germany)", "WDB" to "Mercedes-Benz (Germany)",
            "WDD" to "Mercedes-Benz (Germany)", "W1K" to "Mercedes-Benz (Germany)",
            "W1N" to "Mercedes-Benz SUV (Germany)", "WMW" to "MINI (Germany / UK)",
            "WP0" to "Porsche (Germany)", "WP1" to "Porsche SUV (Germany)",
            "WVG" to "Volkswagen SUV (Germany)", "WVW" to "Volkswagen (Germany)",
            "YV1" to "Volvo Cars (Sweden)", "YV4" to "Volvo SUV (Sweden)",
            "YS3" to "Saab / Polestar Legacy (Sweden)", "ZAM" to "Maserati (Italy)",
            "ZAR" to "Alfa Romeo (Italy)", "ZDM" to "Ducati Motorcycles (Italy)",
            "ZFA" to "Fiat (Italy)", "ZFF" to "Ferrari (Italy)",
            "ZHW" to "Lamborghini (Italy)", "TMB" to "Skoda (Czechia)",
        )

    private val twoCharManufacturers: Map<String, String> =
        mapOf(
            "1F" to "Ford Motor Company", "2F" to "Ford Motor Company", "3F" to "Ford Motor Company",
            "1G" to "General Motors", "2G" to "General Motors", "3G" to "General Motors",
            "1H" to "Honda Motor Co.", "2H" to "Honda Motor Co.", "JH" to "Honda Motor Co.",
            "4T" to "Toyota / Lexus", "5T" to "Toyota / Lexus", "JT" to "Toyota / Lexus",
            "4S" to "Subaru Corporation", "JF" to "Subaru Corporation",
            "KM" to "Hyundai Motor Group", "KN" to "Kia Corporation",
            "WB" to "BMW Group", "WD" to "Mercedes-Benz", "W1" to "Mercedes-Benz",
            "WV" to "Volkswagen AG", "WA" to "Audi AG", "WP" to "Porsche AG",
            "YV" to "Volvo Cars",
        )

    private val countryPrefixes: Map<Char, String> =
        mapOf(
            '1' to "United States", '4' to "United States", '5' to "United States", '7' to "United States",
            '2' to "Canada", '6' to "Australia / New Zealand", '8' to "South America",
            '9' to "Brazil / South America", 'J' to "Japan", 'L' to "China", 'W' to "Germany",
        )

    fun decode(rawInput: String): VinDecodeResult {
        val clean = rawInput.uppercase().replace(Regex("[\\s-]"), "")
        val errors = collectFormatErrors(clean)
        val wmi = clean.take(3)
        val vds = if (clean.length >= 9) clean.substring(3, 9) else ""
        val vis = if (clean.length == 17) clean.substring(9, 17) else ""
        val naRequired = clean.firstOrNull() in setOf('1', '2', '3', '4', '5', '7')
        val isFormatValid = errors.isEmpty()

        val expectedCheck = if (isFormatValid) computeCheckDigit(clean) else null
        val actualCheck = clean.getOrNull(8)
        val checkOk = expectedCheck != null && actualCheck == expectedCheck
        if (isFormatValid && naRequired && !checkOk) {
            errors += "Check digit mismatch at pos 9: expected '$expectedCheck', got '$actualCheck'."
        }

        return VinDecodeResult(
            normalizedVin = clean,
            isFormatValid = isFormatValid,
            isNorthAmericanCheckDigitRequired = naRequired,
            isCheckDigitValid = checkOk,
            expectedCheckDigit = expectedCheck,
            actualCheckDigit = actualCheck,
            wmi = wmi,
            vds = vds,
            vis = vis,
            manufacturer = resolveManufacturer(wmi),
            countryOrRegion = resolveCountry(wmi),
            modelYear = if (clean.length >= 10) resolveModelYear(clean[9], clean[6]) else null,
            assemblyPlantCode = clean.getOrNull(10),
            serialNumber = if (clean.length == 17) clean.substring(11) else "",
            validationErrors = errors,
        )
    }

    private fun collectFormatErrors(clean: String): MutableList<String> {
        val errors = mutableListOf<String>()
        if (clean.length != 17) {
            errors += "VIN must be 17 characters (found ${clean.length})."
        }
        val forbidden = clean.filter { it == 'I' || it == 'O' || it == 'Q' }.toSet()
        if (forbidden.isNotEmpty()) {
            errors += "Forbidden ISO-3779 letters present: ${forbidden.joinToString(", ")}."
        }
        val nonAlnum = clean.filterNot { it in 'A'..'Z' || it in '0'..'9' }.toSet()
        if (nonAlnum.isNotEmpty()) {
            errors += "Invalid symbols: ${nonAlnum.joinToString(", ")}."
        }
        return errors
    }

    fun computeCheckDigit(vin17: String): Char? {
        if (vin17.length != 17) return null
        var sum = 0
        var valid = true
        for (i in 0 until 17) {
            val ch = vin17[i]
            val value = if (ch in '0'..'9') ch - '0' else transliteration[ch]
            if (value == null) {
                valid = false
                break
            }
            sum += value * weights[i]
        }
        return if (!valid) {
            null
        } else {
            val rem = sum % 11
            if (rem == 10) 'X' else ('0' + rem)
        }
    }

    private fun resolveModelYear(yearCode: Char, pos7: Char): Int? {
        val idx = YEAR_ORDER.indexOf(yearCode)
        return if (idx < 0) {
            null
        } else {
            val baseYear = if (pos7 in 'A'..'Z') 2010 else 1980
            baseYear + idx
        }
    }

    private fun resolveManufacturer(wmi: String): String = when {
        wmi.length < 3 -> "Enter 3+ chars to identify WMI"
        wmiManufacturers.containsKey(wmi) -> wmiManufacturers.getValue(wmi)
        else -> twoCharManufacturers[wmi.take(2)] ?: "WMI $wmi (Unlisted Maker)"
    }

    private fun resolveCountry(wmi: String): String {
        val c1 = wmi.getOrNull(0) ?: return "Unknown"
        val c2 = wmi.getOrNull(1) ?: ' '
        return countryPrefixes[c1] ?: resolveSubregionalCountry(c1, c2)
    }

    private fun resolveSubregionalCountry(c1: Char, c2: Char): String {
        val rule = regionalCountryRules[c1]
        return rule?.invoke(c2) ?: "Global WMI ($c1)"
    }

    private val regionalCountryRules: Map<Char, (Char) -> String> =
        mapOf(
            '3' to { c2 -> if (c2 in 'A'..'W') "Mexico" else "North America" },
            'K' to { c2 -> if (c2 in 'L'..'R') "South Korea" else "Asia" },
            'M' to { c2 -> if (c2 in 'A'..'E') "India" else "Southeast Asia" },
            'S' to { c2 -> if (c2 in 'A'..'M') "United Kingdom" else "Europe" },
            'T' to { c2 -> if (c2 in 'M'..'P') "Czechia" else "Central Europe" },
            'V' to ::resolveWestEuropeCountry,
            'Y' to { c2 -> if (c2 in 'S'..'W') "Sweden" else "Northern Europe" },
            'Z' to { c2 -> if (c2 in 'A'..'R') "Italy" else "Southern Europe" },
        )

    private fun resolveWestEuropeCountry(c2: Char): String = when {
        c2 in 'F'..'R' -> "France"
        c2 in 'S'..'W' -> "Spain"
        else -> "Europe"
    }

    val sampleVins: List<Pair<String, String>> =
        listOf(
            "4S4BSANC1K3214567" to "2019 Subaru Outback",
            "KM8KRDAF2PU148920" to "2023 Hyundai Ioniq 5",
            "1FTFW1E5XNFA00112" to "2022 Ford F-150",
        )
}
