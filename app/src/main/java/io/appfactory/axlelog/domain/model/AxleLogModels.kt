package io.appfactory.axlelog.domain.model

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.axlelog.R
import kotlinx.serialization.Serializable

/**
 * Vehicle body class aligned with tenant-isolated Firestore schema enums.
 */
@Serializable
enum class VehicleType(val firestoreValue: String, val label: String) {
    CAR("car", "Sedan / Coupe"),
    SUV("suv", "SUV / Crossover"),
    TRUCK("truck", "Pickup Truck"),
    MOTORCYCLE("motorcycle", "Motorcycle"),
    VAN("van", "Van / Camper"),
    EV("ev", "Battery EV"),
    HYBRID("hybrid", "Hybrid / PHEV"),
    OTHER("other", "Other"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            CAR -> R.string.vehicle_type_car
            SUV -> R.string.vehicle_type_suv
            TRUCK -> R.string.vehicle_type_truck
            MOTORCYCLE -> R.string.vehicle_type_motorcycle
            VAN -> R.string.vehicle_type_van
            EV -> R.string.vehicle_type_ev
            HYBRID -> R.string.vehicle_type_hybrid
            OTHER -> R.string.vehicle_type_other
        }

    companion object {
        fun fromString(raw: String): VehicleType = entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true) || it.firestoreValue.equals(raw, ignoreCase = true)
        } ?: CAR
    }
}

/**
 * Primary energy source aligned with tenant-isolated Firestore schema enums.
 */
@Serializable
enum class FuelType(val firestoreValue: String, val label: String, val defaultVolumeUnit: VolumeUnit) {
    GASOLINE("gasoline", "Gasoline", VolumeUnit.GAL_US),
    DIESEL("diesel", "Diesel", VolumeUnit.LITERS),
    ELECTRIC("electric", "Electric (EV)", VolumeUnit.KWH),
    HYBRID("hybrid", "Hybrid", VolumeUnit.GAL_US),
    LPG("lpg", "LPG", VolumeUnit.LITERS),
    CNG("cng", "CNG", VolumeUnit.LITERS),
    OTHER("other", "Other", VolumeUnit.LITERS),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            GASOLINE -> R.string.fuel_type_gasoline
            DIESEL -> R.string.fuel_type_diesel
            ELECTRIC -> R.string.fuel_type_electric
            HYBRID -> R.string.fuel_type_hybrid
            LPG -> R.string.fuel_type_lpg
            CNG -> R.string.fuel_type_cng
            OTHER -> R.string.fuel_type_other
        }

    companion object {
        fun fromString(raw: String): FuelType = entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true) || it.firestoreValue.equals(raw, ignoreCase = true)
        } ?: GASOLINE
    }
}

@Serializable
enum class OdometerUnit(val firestoreValue: String, val shortLabel: String) {
    KM("km", "km"),
    MI("mi", "mi"),
    ;

    @get:StringRes
    val shortLabelRes: Int
        get() = when (this) {
            KM -> R.string.unit_odo_km
            MI -> R.string.unit_odo_mi
        }

    companion object {
        fun fromString(raw: String): OdometerUnit = entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true) || it.firestoreValue.equals(raw, ignoreCase = true)
        } ?: MI
    }
}

@Serializable
enum class VolumeUnit(val firestoreValue: String, val shortLabel: String) {
    LITERS("L", "L"),
    GAL_US("gal_us", "gal"),
    GAL_UK("gal_uk", "UK gal"),
    KWH("kWh", "kWh"),
    ;

    @get:StringRes
    val shortLabelRes: Int
        get() = when (this) {
            LITERS -> R.string.unit_vol_liters
            GAL_US -> R.string.unit_vol_gal_us
            GAL_UK -> R.string.unit_vol_gal_uk
            KWH -> R.string.unit_vol_kwh
        }

    companion object {
        fun fromString(raw: String): VolumeUnit = entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true) ||
                it.firestoreValue.equals(raw, ignoreCase = true) ||
                it.shortLabel.equals(raw, ignoreCase = true)
        } ?: GAL_US
    }
}

@Serializable
enum class EconomyDisplayUnit(val label: String, val higherIsBetter: Boolean, val isElectric: Boolean) {
    MPG_US("MPG (US)", higherIsBetter = true, isElectric = false),
    MPG_UK("MPG (UK)", higherIsBetter = true, isElectric = false),
    L_PER_100KM("L/100km", higherIsBetter = false, isElectric = false),
    KM_PER_L("km/L", higherIsBetter = true, isElectric = false),
    MI_PER_KWH("mi/kWh", higherIsBetter = true, isElectric = true),
    KWH_PER_100KM("kWh/100km", higherIsBetter = false, isElectric = true),
    WH_PER_KM("Wh/km", higherIsBetter = false, isElectric = true),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            MPG_US -> R.string.eco_mpg_us
            MPG_UK -> R.string.eco_mpg_uk
            L_PER_100KM -> R.string.eco_l_per_100km
            KM_PER_L -> R.string.eco_km_per_l
            MI_PER_KWH -> R.string.eco_mi_per_kwh
            KWH_PER_100KM -> R.string.eco_kwh_per_100km
            WH_PER_KM -> R.string.eco_wh_per_km
        }

    companion object {
        fun defaultFor(fuelType: FuelType, odometerUnit: OdometerUnit): EconomyDisplayUnit = when {
            fuelType == FuelType.ELECTRIC && odometerUnit == OdometerUnit.MI -> MI_PER_KWH
            fuelType == FuelType.ELECTRIC -> KWH_PER_100KM
            odometerUnit == OdometerUnit.MI -> MPG_US
            else -> L_PER_100KM
        }
    }
}

@Serializable
enum class ServiceType(val firestoreValue: String, val label: String, val shortBadge: String) {
    OIL_CHANGE("oil_change", "Oil & Filter", "OIL"),
    TIRES("tires", "Tires & Rotation", "TIRE"),
    BRAKES("brakes", "Brakes & Pads", "BRAKE"),
    BATTERY("battery", "12V / HV Battery", "BATT"),
    INSPECTION("inspection", "Inspection", "INSP"),
    FILTERS("filters", "Air & Cabin Filters", "FILT"),
    FLUIDS("fluids", "Coolant / Trans Fluid", "FLUID"),
    REPAIR("repair", "Repair", "REPR"),
    OTHER("other", "Other", "MISC"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            OIL_CHANGE -> R.string.service_type_oil_change
            TIRES -> R.string.service_type_tires
            BRAKES -> R.string.service_type_brakes
            BATTERY -> R.string.service_type_battery
            INSPECTION -> R.string.service_type_inspection
            FILTERS -> R.string.service_type_filters
            FLUIDS -> R.string.service_type_fluids
            REPAIR -> R.string.service_type_repair
            OTHER -> R.string.service_type_other
        }

    @get:StringRes
    val shortBadgeRes: Int
        get() = when (this) {
            OIL_CHANGE -> R.string.service_badge_oil
            TIRES -> R.string.service_badge_tires
            BRAKES -> R.string.service_badge_brakes
            BATTERY -> R.string.service_badge_battery
            INSPECTION -> R.string.service_badge_inspection
            FILTERS -> R.string.service_badge_filters
            FLUIDS -> R.string.service_badge_fluids
            REPAIR -> R.string.service_badge_repair
            OTHER -> R.string.service_badge_other
        }

    companion object {
        fun fromString(raw: String): ServiceType = entries.firstOrNull {
            it.name.equals(raw, ignoreCase = true) || it.firestoreValue.equals(raw, ignoreCase = true)
        } ?: OTHER
    }
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Carbon Dark"),
    LIGHT("Manual Paper"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.theme_system
            DARK -> R.string.theme_dark
            LIGHT -> R.string.theme_light
        }
}

@Serializable
data class Vehicle(
    val id: String,
    val name: String,
    val vehicleType: VehicleType = VehicleType.CAR,
    val make: String = "",
    val model: String = "",
    val modelYear: Int? = null,
    val fuelType: FuelType = FuelType.GASOLINE,
    val odometerUnit: OdometerUnit = OdometerUnit.MI,
    val initialOdometer: Double = 0.0,
    val currentOdometer: Double = 0.0,
    val tankCapacity: Double? = null,
    // Kept strictly local on-device (never uploaded in Play Firestore sync per PII rules).
    val vin: String = "",
    val notes: String = "",
    val archived: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

@Serializable
data class FuelLog(
    val id: String,
    val vehicleId: String,
    val loggedAtMs: Long,
    val odometer: Double,
    val volume: Double,
    val volumeUnit: VolumeUnit,
    val totalCostCents: Int? = null,
    val currencyCode: String = "USD",
    val fullTank: Boolean = true,
    val missedPrevious: Boolean = false,
    val fuelGrade: String = "",
    val notes: String = "",
    val createdAtMs: Long = loggedAtMs,
    val updatedAtMs: Long = loggedAtMs,
)

@Serializable
data class ServiceLog(
    val id: String,
    val vehicleId: String,
    val serviceType: ServiceType,
    val title: String,
    val servicedAtMs: Long,
    val odometer: Double,
    val costCents: Int? = null,
    val currencyCode: String = "USD",
    val nextDueOdometer: Double? = null,
    val nextDueDateYmd: String? = null,
    val notes: String = "",
    val createdAtMs: Long = servicedAtMs,
    val updatedAtMs: Long = servicedAtMs,
)

@Serializable
data class ServiceIntervalRule(
    val id: String,
    val vehicleId: String,
    val serviceType: ServiceType,
    val title: String,
    val intervalDistance: Double?,
    val intervalMonths: Int?,
    val enabled: Boolean = true,
)

enum class IntervalStatus {
    OK,
    DUE_SOON,
    OVERDUE,
}

data class ServiceDueSummary(
    val rule: ServiceIntervalRule,
    val lastService: ServiceLog?,
    val baselineOdometer: Double,
    val baselineAtMs: Long,
    val targetOdometer: Double?,
    val targetDateMs: Long?,
    val remainingDistance: Double?,
    val remainingDays: Long?,
    val wearRatio: Float,
    val status: IntervalStatus,
) {
    fun formatCountdown(unit: OdometerUnit): String {
        val dist = remainingDistance
        val days = remainingDays
        val shortName = rule.serviceType.shortBadge
        return when {
            dist != null && dist <= 0.0 -> "$shortName OVERDUE ${kotlin.math.abs(dist).toInt()} ${unit.shortLabel}"
            days != null && days <= 0L -> "$shortName OVERDUE ${kotlin.math.abs(days)}d"
            dist != null && (days == null || wearRatio >= 0.5f) ->
                "${rule.title.substringBefore(" ")} in ${dist.toInt()} ${unit.shortLabel}"
            days != null -> "${rule.title.substringBefore(" ")} in ${days}d"
            else -> "${rule.title} OK"
        }
    }

    fun formatCountdown(context: Context, unit: OdometerUnit): String {
        val dist = remainingDistance
        val days = remainingDays
        val shortName = context.getString(rule.serviceType.shortBadgeRes)
        val unitLabel = context.getString(unit.shortLabelRes)
        return when {
            dist != null && dist <= 0.0 ->
                context.getString(R.string.countdown_overdue_dist, shortName, kotlin.math.abs(dist).toInt(), unitLabel)
            days != null && days <= 0L ->
                context.getString(R.string.countdown_overdue_days, shortName, kotlin.math.abs(days).toInt())
            dist != null && (days == null || wearRatio >= 0.5f) ->
                context.getString(R.string.countdown_due_dist, rule.title.substringBefore(" "), dist.toInt(), unitLabel)
            days != null ->
                context.getString(R.string.countdown_due_days, rule.title.substringBefore(" "), days.toInt())
            else -> context.getString(R.string.countdown_ok, rule.title)
        }
    }
}

data class FuelEconomySegment(
    val closingLog: FuelLog,
    val distanceDelta: Double,
    val totalVolumeInOriginalUnit: Double,
    val economyValue: Double,
    val economyUnit: EconomyDisplayUnit,
    val costPerDistanceCents: Double?,
    val partialFillCount: Int,
)

data class FuelSummary(
    val segments: List<FuelEconomySegment>,
    val latestEconomy: Double?,
    val averageEconomy: Double?,
    val bestEconomy: Double?,
    val economyUnit: EconomyDisplayUnit,
    val totalDistanceTracked: Double,
    val totalFuelCostCents: Long,
    val costPerDistanceCents: Double?,
    val totalVolumeDispensed: Double,
)

enum class ForecastConfidence {
    LOW,
    MEDIUM,
    HIGH,
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            LOW -> R.string.confidence_low
            MEDIUM -> R.string.confidence_medium
            HIGH -> R.string.confidence_high
        }
}

data class DrivingVelocityEstimate(
    val distancePerDay: Double,
    val sampleSpanDays: Double,
    val confidence: ForecastConfidence,
)

data class PredictiveServiceForecast(
    val dueSummary: ServiceDueSummary,
    val projectedDueDateMs: Long?,
    val projectedDaysRemaining: Long?,
    val confidence: ForecastConfidence,
)

enum class AnomalySeverity {
    MODERATE_DROP,
    SEVERE_DROP,
}

data class EconomyAnomaly(
    val segment: FuelEconomySegment,
    val baselineEconomy: Double,
    val percentDrop: Double,
    val severity: AnomalySeverity,
    val suspectedCauses: List<String>,
)

data class VehicleTelemetrySnapshot(
    val vehicle: Vehicle,
    val fuelSummary: FuelSummary,
    val dueSummaries: List<ServiceDueSummary>,
    val velocityEstimate: DrivingVelocityEstimate,
    val predictiveForecasts: List<PredictiveServiceForecast>,
    val anomalies: List<EconomyAnomaly>,
    val totalServiceCostCents: Long,
) {
    val highestUrgencyDue: ServiceDueSummary?
        get() = dueSummaries.maxByOrNull { it.wearRatio }
}

@Serializable
data class OcrParseResult(
    val odometerReading: Double? = null,
    val fuelVolume: Double? = null,
    val volumeUnit: VolumeUnit? = null,
    val totalCostCents: Int? = null,
    val unitPriceCents: Int? = null,
    val confidence: Float = 0f,
    val rawText: String = "",
    val engineName: String = "",
)

object AxleLogBounds {
    const val MAX_ID_CHARS: Int = 128
    const val MAX_NAME_CHARS: Int = 80
    const val MAX_MAKE_MODEL_CHARS: Int = 60
    const val MAX_VIN_CHARS: Int = 32
    const val MAX_TITLE_CHARS: Int = 120
    const val MAX_FUEL_GRADE_CHARS: Int = 64
    const val MAX_CURRENCY_CHARS: Int = 8
    const val MAX_NOTES_CHARS: Int = 2_000
    const val MAX_ODOMETER: Double = 10_000_000.0
    const val MIN_FUEL_VOLUME: Double = 0.001
    const val MAX_FUEL_VOLUME: Double = 100_000.0
    const val MAX_INTERVAL_DISTANCE: Double = 1_000_000.0
    const val MAX_INTERVAL_MONTHS: Int = 600
}

data class AppStatsSummary(
    val totalVehicles: Int,
    val totalFuelLogs: Int,
    val totalServiceLogs: Int,
    val totalDistanceTracked: Double,
    val lastLoggedAtMs: Long?,
)
