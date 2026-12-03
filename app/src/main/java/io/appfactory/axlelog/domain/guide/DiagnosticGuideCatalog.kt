package io.appfactory.axlelog.domain.guide

import androidx.annotation.StringRes
import io.appfactory.axlelog.R

enum class GuideSeverity(val label: String, val safeToDriveSummary: String) {
    CRITICAL_STOP("PULL OVER NOW", "Stop safely as soon as possible and shut off engine."),
    CAUTION_SERVICE("SERVICE SOON", "Safe to finish essential trip carefully; diagnose soon."),
    INFO("ADVISORY", "System active or minor reminder; safe to drive."),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            CRITICAL_STOP -> R.string.severity_critical_stop
            CAUTION_SERVICE -> R.string.severity_caution_service
            INFO -> R.string.severity_info
        }

    @get:StringRes
    val safeToDriveSummaryRes: Int
        get() = when (this) {
            CRITICAL_STOP -> R.string.severity_critical_stop_summary
            CAUTION_SERVICE -> R.string.severity_caution_service_summary
            INFO -> R.string.severity_info_summary
        }
}

enum class WarningSymbolKind {
    OIL_CAN,
    COOLANT_TEMP,
    BATTERY_ALT,
    BRAKE_EXCLAMATION,
    CHECK_ENGINE,
    ABS_RING,
    TPMS_TIRE,
    AIRBAG_SRS,
    STEERING_WHEEL,
    TRACTION_SKID,
    EV_HIGH_VOLTAGE,
    LOW_FUEL_PUMP,
    DPF_EXHAUST,
    WASHER_JET,
}

data class WarningLightEntry(
    val id: String,
    val name: String,
    val severity: GuideSeverity,
    val symbolKind: WarningSymbolKind,
    val meaning: String,
    val roadsideAction: String,
    val commonCauses: List<String>,
) {
    @get:StringRes
    val nameRes: Int
        get() = WARNING_LIGHT_RES_MAP.getValue(id).nameRes

    @get:StringRes
    val meaningRes: Int
        get() = WARNING_LIGHT_RES_MAP.getValue(id).meaningRes

    @get:StringRes
    val roadsideActionRes: Int
        get() = WARNING_LIGHT_RES_MAP.getValue(id).actionRes

    val commonCausesRes: List<Int>
        get() = WARNING_LIGHT_RES_MAP.getValue(id).causesRes
}

data class ObdCodeEntry(
    val code: String,
    val system: String,
    val title: String,
    val severity: GuideSeverity,
    val symptoms: String,
    val commonCauses: List<String>,
    val quickCheck: String,
) {
    @get:StringRes
    val systemRes: Int
        get() = OBD_SYSTEM_RES_MAP.getValue(system)

    @get:StringRes
    val titleRes: Int
        get() = OBD_CODE_RES_MAP.getValue(code).titleRes

    @get:StringRes
    val symptomsRes: Int
        get() = OBD_CODE_RES_MAP.getValue(code).symptomsRes

    @get:StringRes
    val quickCheckRes: Int
        get() = OBD_CODE_RES_MAP.getValue(code).checkRes
}

private data class WarningLightRes(
    @StringRes val nameRes: Int,
    @StringRes val meaningRes: Int,
    @StringRes val actionRes: Int,
    val causesRes: List<Int>,
)

private data class ObdCodeRes(
    @StringRes val titleRes: Int,
    @StringRes val symptomsRes: Int,
    @StringRes val checkRes: Int,
)

private val WARNING_LIGHT_RES_MAP: Map<String, WarningLightRes> =
    mapOf(
        "oil_pressure" to WarningLightRes(
            R.string.wl_oil_pressure_name,
            R.string.wl_oil_pressure_meaning,
            R.string.wl_oil_pressure_action,
            listOf(
                R.string.wl_oil_pressure_cause_1,
                R.string.wl_oil_pressure_cause_2,
                R.string.wl_oil_pressure_cause_3,
            ),
        ),
        "coolant_temp" to WarningLightRes(
            R.string.wl_coolant_temp_name,
            R.string.wl_coolant_temp_meaning,
            R.string.wl_coolant_temp_action,
            listOf(
                R.string.wl_coolant_temp_cause_1,
                R.string.wl_coolant_temp_cause_2,
                R.string.wl_coolant_temp_cause_3,
            ),
        ),
        "brake_fluid" to WarningLightRes(
            R.string.wl_brake_fluid_name,
            R.string.wl_brake_fluid_meaning,
            R.string.wl_brake_fluid_action,
            listOf(
                R.string.wl_brake_fluid_cause_1,
                R.string.wl_brake_fluid_cause_2,
                R.string.wl_brake_fluid_cause_3,
            ),
        ),
        "charging_alt" to WarningLightRes(
            R.string.wl_charging_alt_name,
            R.string.wl_charging_alt_meaning,
            R.string.wl_charging_alt_action,
            listOf(
                R.string.wl_charging_alt_cause_1,
                R.string.wl_charging_alt_cause_2,
                R.string.wl_charging_alt_cause_3,
            ),
        ),
        "ev_isolation" to WarningLightRes(
            R.string.wl_ev_isolation_name,
            R.string.wl_ev_isolation_meaning,
            R.string.wl_ev_isolation_action,
            listOf(
                R.string.wl_ev_isolation_cause_1,
                R.string.wl_ev_isolation_cause_2,
                R.string.wl_ev_isolation_cause_3,
            ),
        ),
        "mil_flashing" to WarningLightRes(
            R.string.wl_mil_flashing_name,
            R.string.wl_mil_flashing_meaning,
            R.string.wl_mil_flashing_action,
            listOf(
                R.string.wl_mil_flashing_cause_1,
                R.string.wl_mil_flashing_cause_2,
                R.string.wl_mil_flashing_cause_3,
            ),
        ),
        "mil_steady" to WarningLightRes(
            R.string.wl_mil_steady_name,
            R.string.wl_mil_steady_meaning,
            R.string.wl_mil_steady_action,
            listOf(
                R.string.wl_mil_steady_cause_1,
                R.string.wl_mil_steady_cause_2,
                R.string.wl_mil_steady_cause_3,
            ),
        ),
        "srs_airbag" to WarningLightRes(
            R.string.wl_srs_airbag_name,
            R.string.wl_srs_airbag_meaning,
            R.string.wl_srs_airbag_action,
            listOf(
                R.string.wl_srs_airbag_cause_1,
                R.string.wl_srs_airbag_cause_2,
                R.string.wl_srs_airbag_cause_3,
            ),
        ),
        "eps_steering" to WarningLightRes(
            R.string.wl_eps_steering_name,
            R.string.wl_eps_steering_meaning,
            R.string.wl_eps_steering_action,
            listOf(
                R.string.wl_eps_steering_cause_1,
                R.string.wl_eps_steering_cause_2,
                R.string.wl_eps_steering_cause_3,
            ),
        ),
        "abs_fault" to WarningLightRes(
            R.string.wl_abs_fault_name,
            R.string.wl_abs_fault_meaning,
            R.string.wl_abs_fault_action,
            listOf(
                R.string.wl_abs_fault_cause_1,
                R.string.wl_abs_fault_cause_2,
                R.string.wl_abs_fault_cause_3,
            ),
        ),
        "tpms_tire" to WarningLightRes(
            R.string.wl_tpms_tire_name,
            R.string.wl_tpms_tire_meaning,
            R.string.wl_tpms_tire_action,
            listOf(
                R.string.wl_tpms_tire_cause_1,
                R.string.wl_tpms_tire_cause_2,
                R.string.wl_tpms_tire_cause_3,
            ),
        ),
        "esc_traction" to WarningLightRes(
            R.string.wl_esc_traction_name,
            R.string.wl_esc_traction_meaning,
            R.string.wl_esc_traction_action,
            listOf(
                R.string.wl_esc_traction_cause_1,
                R.string.wl_esc_traction_cause_2,
                R.string.wl_esc_traction_cause_3,
            ),
        ),
        "dpf_regen" to WarningLightRes(
            R.string.wl_dpf_regen_name,
            R.string.wl_dpf_regen_meaning,
            R.string.wl_dpf_regen_action,
            listOf(
                R.string.wl_dpf_regen_cause_1,
                R.string.wl_dpf_regen_cause_2,
                R.string.wl_dpf_regen_cause_3,
            ),
        ),
        "low_fuel" to WarningLightRes(
            R.string.wl_low_fuel_name,
            R.string.wl_low_fuel_meaning,
            R.string.wl_low_fuel_action,
            listOf(R.string.wl_low_fuel_cause_1),
        ),
        "washer_fluid" to WarningLightRes(
            R.string.wl_washer_fluid_name,
            R.string.wl_washer_fluid_meaning,
            R.string.wl_washer_fluid_action,
            listOf(R.string.wl_washer_fluid_cause_1),
        ),
    )

private val OBD_SYSTEM_RES_MAP: Map<String, Int> =
    mapOf(
        "Air/Fuel" to R.string.obd_sys_air_fuel,
        "Cooling" to R.string.obd_sys_cooling,
        "Fuel Trim" to R.string.obd_sys_fuel_trim,
        "Ignition" to R.string.obd_sys_ignition,
        "Timing" to R.string.obd_sys_timing,
        "Emissions" to R.string.obd_sys_emissions,
        "EVAP" to R.string.obd_sys_evap,
        "Drivetrain" to R.string.obd_sys_drivetrain,
        "Idle" to R.string.obd_sys_idle,
        "Electrical" to R.string.obd_sys_electrical,
        "Transmission" to R.string.obd_sys_transmission,
        "Hybrid/EV" to R.string.obd_sys_hybrid_ev,
        "Diesel" to R.string.obd_sys_diesel,
        "Throttle" to R.string.obd_sys_throttle,
        "Chassis/ABS" to R.string.obd_sys_chassis_abs,
        "Network" to R.string.obd_sys_network,
    )

private val OBD_CODE_RES_MAP: Map<String, ObdCodeRes> =
    mapOf(
        "P0101" to ObdCodeRes(R.string.obd_p0101_title, R.string.obd_p0101_symptoms, R.string.obd_p0101_check),
        "P0113" to ObdCodeRes(R.string.obd_p0113_title, R.string.obd_p0113_symptoms, R.string.obd_p0113_check),
        "P0128" to ObdCodeRes(R.string.obd_p0128_title, R.string.obd_p0128_symptoms, R.string.obd_p0128_check),
        "P0171" to ObdCodeRes(R.string.obd_p0171_title, R.string.obd_p0171_symptoms, R.string.obd_p0171_check),
        "P0172" to ObdCodeRes(R.string.obd_p0172_title, R.string.obd_p0172_symptoms, R.string.obd_p0172_check),
        "P0174" to ObdCodeRes(R.string.obd_p0174_title, R.string.obd_p0174_symptoms, R.string.obd_p0174_check),
        "P0300" to ObdCodeRes(R.string.obd_p0300_title, R.string.obd_p0300_symptoms, R.string.obd_p0300_check),
        "P0301" to ObdCodeRes(R.string.obd_p0301_title, R.string.obd_p0301_symptoms, R.string.obd_p0301_check),
        "P0302" to ObdCodeRes(R.string.obd_p0302_title, R.string.obd_p0302_symptoms, R.string.obd_p0302_check),
        "P0303" to ObdCodeRes(R.string.obd_p0303_title, R.string.obd_p0303_symptoms, R.string.obd_p0303_check),
        "P0304" to ObdCodeRes(R.string.obd_p0304_title, R.string.obd_p0304_symptoms, R.string.obd_p0304_check),
        "P0325" to ObdCodeRes(R.string.obd_p0325_title, R.string.obd_p0325_symptoms, R.string.obd_p0325_check),
        "P0335" to ObdCodeRes(R.string.obd_p0335_title, R.string.obd_p0335_symptoms, R.string.obd_p0335_check),
        "P0340" to ObdCodeRes(R.string.obd_p0340_title, R.string.obd_p0340_symptoms, R.string.obd_p0340_check),
        "P0401" to ObdCodeRes(R.string.obd_p0401_title, R.string.obd_p0401_symptoms, R.string.obd_p0401_check),
        "P0420" to ObdCodeRes(R.string.obd_p0420_title, R.string.obd_p0420_symptoms, R.string.obd_p0420_check),
        "P0430" to ObdCodeRes(R.string.obd_p0430_title, R.string.obd_p0430_symptoms, R.string.obd_p0430_check),
        "P0440" to ObdCodeRes(R.string.obd_p0440_title, R.string.obd_p0440_symptoms, R.string.obd_p0440_check),
        "P0442" to ObdCodeRes(R.string.obd_p0442_title, R.string.obd_p0442_symptoms, R.string.obd_p0442_check),
        "P0455" to ObdCodeRes(R.string.obd_p0455_title, R.string.obd_p0455_symptoms, R.string.obd_p0455_check),
        "P0456" to ObdCodeRes(R.string.obd_p0456_title, R.string.obd_p0456_symptoms, R.string.obd_p0456_check),
        "P0500" to ObdCodeRes(R.string.obd_p0500_title, R.string.obd_p0500_symptoms, R.string.obd_p0500_check),
        "P0505" to ObdCodeRes(R.string.obd_p0505_title, R.string.obd_p0505_symptoms, R.string.obd_p0505_check),
        "P0562" to ObdCodeRes(R.string.obd_p0562_title, R.string.obd_p0562_symptoms, R.string.obd_p0562_check),
        "P0700" to ObdCodeRes(R.string.obd_p0700_title, R.string.obd_p0700_symptoms, R.string.obd_p0700_check),
        "P0715" to ObdCodeRes(R.string.obd_p0715_title, R.string.obd_p0715_symptoms, R.string.obd_p0715_check),
        "P0740" to ObdCodeRes(R.string.obd_p0740_title, R.string.obd_p0740_symptoms, R.string.obd_p0740_check),
        "P0A80" to ObdCodeRes(R.string.obd_p0a80_title, R.string.obd_p0a80_symptoms, R.string.obd_p0a80_check),
        "P2002" to ObdCodeRes(R.string.obd_p2002_title, R.string.obd_p2002_symptoms, R.string.obd_p2002_check),
        "P2135" to ObdCodeRes(R.string.obd_p2135_title, R.string.obd_p2135_symptoms, R.string.obd_p2135_check),
        "P2187" to ObdCodeRes(R.string.obd_p2187_title, R.string.obd_p2187_symptoms, R.string.obd_p2187_check),
        "C0035" to ObdCodeRes(R.string.obd_c0035_title, R.string.obd_c0035_symptoms, R.string.obd_c0035_check),
        "U0100" to ObdCodeRes(R.string.obd_u0100_title, R.string.obd_u0100_symptoms, R.string.obd_u0100_check),
    )

/**
 * 100% offline Dashboard Warning Light & SAE J2012 Generic OBD-II P-Code Field Guide.
 */
object DiagnosticGuideCatalog {
    val warningLights: List<WarningLightEntry> =
        listOf(
            WarningLightEntry(
                id = "oil_pressure",
                name = "Engine Oil Pressure Low",
                severity = GuideSeverity.CRITICAL_STOP,
                symbolKind = WarningSymbolKind.OIL_CAN,
                meaning = "Oil circulation pressure dropped below safe lubrication threshold.",
                roadsideAction = "Pull over immediately, shut off ignition, wait 3 min, check dipstick.",
                commonCauses = listOf("Critically low oil", "Oil pump failure", "Pressure sender fault"),
            ),
            WarningLightEntry(
                id = "coolant_temp",
                name = "Coolant Over-Temperature",
                severity = GuideSeverity.CRITICAL_STOP,
                symbolKind = WarningSymbolKind.COOLANT_TEMP,
                meaning = "Engine coolant overheating (>115°C / 240°F); risk of cylinder head warp.",
                roadsideAction = "AC off, cabin heat max, pull over safely; NEVER open hot radiator cap.",
                commonCauses = listOf("Burst coolant hose", "Stuck closed thermostat", "Fan failure"),
            ),
            WarningLightEntry(
                id = "brake_fluid",
                name = "Brake System / Low Fluid",
                severity = GuideSeverity.CRITICAL_STOP,
                symbolKind = WarningSymbolKind.BRAKE_EXCLAMATION,
                meaning = "Parking brake engaged OR hydraulic brake fluid/pressure critically low.",
                roadsideAction = "Verify handbrake released; if lit, test pedal carefully and stop.",
                commonCauses = listOf("Brake line/caliper leak", "Worn pads", "ABS modulator fault"),
            ),
            WarningLightEntry(
                id = "charging_alt",
                name = "Charging / 12V Alternator Fault",
                severity = GuideSeverity.CRITICAL_STOP,
                symbolKind = WarningSymbolKind.BATTERY_ALT,
                meaning = "Alternator or DC-DC converter is not charging 12V; engine will stall.",
                roadsideAction = "Turn off AC/heated seats and drive straight to a safe spot or shop.",
                commonCauses = listOf("Failed alternator", "Snapped serpentine belt", "Corroded terminal"),
            ),
            WarningLightEntry(
                id = "ev_isolation",
                name = "EV High-Voltage / Power Limit",
                severity = GuideSeverity.CRITICAL_STOP,
                symbolKind = WarningSymbolKind.EV_HIGH_VOLTAGE,
                meaning = "HV isolation fault or inverter thermal limit ('Turtle Mode').",
                roadsideAction = "Exit highway promptly; car may refuse restart once shifted to Park.",
                commonCauses = listOf("HV coolant loop fault", "Contactor/isolation leak", "12V aux sag"),
            ),
            WarningLightEntry(
                id = "mil_flashing",
                name = "Check Engine (Flashing)",
                severity = GuideSeverity.CRITICAL_STOP,
                symbolKind = WarningSymbolKind.CHECK_ENGINE,
                meaning = "Active misfire dumping raw fuel into the catalytic converter.",
                roadsideAction = "Ease off throttle and pull over; continued driving ruins the cat.",
                commonCauses = listOf("Dead ignition coil", "Fouled spark plug", "Stuck fuel injector"),
            ),
            WarningLightEntry(
                id = "mil_steady",
                name = "Check Engine (Steady)",
                severity = GuideSeverity.CAUTION_SERVICE,
                symbolKind = WarningSymbolKind.CHECK_ENGINE,
                meaning = "Emissions or powertrain fault stored in ECU (OBD-II DTC active).",
                roadsideAction = "Check gas cap seal; safe to drive calmly if smooth; scan OBD-II.",
                commonCauses = listOf("Loose gas cap (P0455)", "O2 sensor / cat (P0420)", "MAF / EVAP valve"),
            ),
            WarningLightEntry(
                id = "srs_airbag",
                name = "SRS Airbag Fault",
                severity = GuideSeverity.CAUTION_SERVICE,
                symbolKind = WarningSymbolKind.AIRBAG_SRS,
                meaning = "Airbags or pretensioners may not deploy during a collision.",
                roadsideAction = "Drivable to repair shop; restraint protection degraded until scanned.",
                commonCauses = listOf("Under-seat plug loose", "Steering clock-spring", "Low 12V history"),
            ),
            WarningLightEntry(
                id = "eps_steering",
                name = "Electric Power Steering Fault",
                severity = GuideSeverity.CAUTION_SERVICE,
                symbolKind = WarningSymbolKind.STEERING_WHEEL,
                meaning = "Steering assist offline; wheel feels heavy at parking speeds.",
                roadsideAction = "Pull over, restart after 30s to reset EPS; grip wheel with both hands.",
                commonCauses = listOf("Weak 12V battery", "Steering angle drift", "EPS motor overheat"),
            ),
            WarningLightEntry(
                id = "abs_fault",
                name = "ABS Anti-Lock Braking",
                severity = GuideSeverity.CAUTION_SERVICE,
                symbolKind = WarningSymbolKind.ABS_RING,
                meaning = "Hydraulic brakes still work, but anti-lock pulsing is offline.",
                roadsideAction = "Leave extra stopping gap on wet roads; inspect wheel speed sensors.",
                commonCauses = listOf("Frayed wheel sensor", "Damaged tone ring", "Low battery voltage"),
            ),
            WarningLightEntry(
                id = "tpms_tire",
                name = "Tire Pressure Low (TPMS)",
                severity = GuideSeverity.CAUTION_SERVICE,
                symbolKind = WarningSymbolKind.TPMS_TIRE,
                meaning = "Tire pressure >=25% under cold spec, or sensor battery died.",
                roadsideAction = "Check all 4 tires + spare with gauge; blinking then solid = dead sensor.",
                commonCauses = listOf("Slow nail puncture", "Cold weather drop", "Aged TPMS battery"),
            ),
            WarningLightEntry(
                id = "esc_traction",
                name = "Traction / Stability Control",
                severity = GuideSeverity.INFO,
                symbolKind = WarningSymbolKind.TRACTION_SKID,
                meaning = "Flashing = actively correcting slip. Steady = ESC off or sensor fault.",
                roadsideAction = "Ease off throttle on slick surfaces; avoid sharp moves if steady.",
                commonCauses = listOf("Wet/gravel wheel spin", "Steering calibration", "ABS sensor"),
            ),
            WarningLightEntry(
                id = "dpf_regen",
                name = "Diesel DPF Soot Filter",
                severity = GuideSeverity.CAUTION_SERVICE,
                symbolKind = WarningSymbolKind.DPF_EXHAUST,
                meaning = "Diesel particulate filter needs a highway burn-off regeneration.",
                roadsideAction = "Drive 20–30 min steadily >45 mph / 70 km/h; avoid extended idling.",
                commonCauses = listOf("Frequent short city trips", "Exhaust pressure hose", "Low EGT"),
            ),
            WarningLightEntry(
                id = "low_fuel",
                name = "Low Fuel / Low SOC Reserve",
                severity = GuideSeverity.INFO,
                symbolKind = WarningSymbolKind.LOW_FUEL_PUMP,
                meaning = "Roughly 10–15% fuel or HV battery reserve remaining.",
                roadsideAction = "Refuel soon so the in-tank pump stays submerged and cooled.",
                commonCauses = listOf("Reserve tank reached"),
            ),
            WarningLightEntry(
                id = "washer_fluid",
                name = "Washer Fluid Low",
                severity = GuideSeverity.INFO,
                symbolKind = WarningSymbolKind.WASHER_JET,
                meaning = "Windshield washer reservoir is low.",
                roadsideAction = "Top up with rated washer fluid (winter de-icer in cold climates).",
                commonCauses = listOf("Empty reservoir"),
            ),
        )

    val obdCodes: List<ObdCodeEntry> =
        listOf(
            ObdCodeEntry(
                "P0101",
                "Air/Fuel",
                "Mass Air Flow (MAF) Range/Performance",
                GuideSeverity.CAUTION_SERVICE,
                "Hesitation, rough idle, drop in MPG",
                listOf("Dirty MAF hot-wire", "Torn intake boot", "Clogged air filter"),
                "Inspect intake clamps & clean MAF with MAF-safe spray.",
            ),
            ObdCodeEntry(
                "P0113",
                "Air/Fuel",
                "Intake Air Temp (IAT) Sensor High Input",
                GuideSeverity.CAUTION_SERVICE,
                "Hard cold starts, rich fuel trim",
                listOf("Unplugged IAT connector", "Broken harness"),
                "Check airbox sensor plug is clicked home.",
            ),
            ObdCodeEntry(
                "P0128",
                "Cooling",
                "Coolant Thermostat Below Regulating Temp",
                GuideSeverity.CAUTION_SERVICE,
                "Slow cabin warm-up, lower highway MPG",
                listOf("Thermostat stuck open", "Lazy coolant sensor"),
                "Check upper radiator hose during warm-up; replace thermostat.",
            ),
            ObdCodeEntry(
                "P0171",
                "Fuel Trim",
                "System Too Lean (Bank 1)",
                GuideSeverity.CAUTION_SERVICE,
                "Surging idle, lean stumble, MPG shift",
                listOf("Vacuum leak", "Torn PCV valve", "Dirty MAF"),
                "Listen for hissing vacuum hoses around intake manifold.",
            ),
            ObdCodeEntry(
                "P0172",
                "Fuel Trim",
                "System Too Rich (Bank 1)",
                GuideSeverity.CAUTION_SERVICE,
                "Fuel smell, poor MPG, dark exhaust soot",
                listOf("Leaking injector", "Purge valve stuck", "Coolant sensor"),
                "Check short/long fuel trims and oil dipstick for fuel smell.",
            ),
            ObdCodeEntry(
                "P0174",
                "Fuel Trim",
                "System Too Lean (Bank 2)",
                GuideSeverity.CAUTION_SERVICE,
                "Rough idle on V6/V8 engines",
                listOf("Plenum gasket leak", "Cracked PCV hose"),
                "Inspect shared air ducting & smoke-test intake.",
            ),
            ObdCodeEntry(
                "P0300",
                "Ignition",
                "Random / Multiple Cylinder Misfire",
                GuideSeverity.CRITICAL_STOP,
                "Shaking idle, flashing CEL, power loss",
                listOf("Worn spark plugs", "Vacuum leak", "Low fuel pressure"),
                "Stop driving if CEL flashes; inspect coils & intake vacuum.",
            ),
            ObdCodeEntry(
                "P0301",
                "Ignition",
                "Cylinder 1 Misfire Detected",
                GuideSeverity.CAUTION_SERVICE,
                "Vibration under load, rough idle",
                listOf("Faulty coil #1", "Fouled spark plug #1", "Injector #1"),
                "Swap coil #1 with #2 to see if misfire moves to P0302.",
            ),
            ObdCodeEntry(
                "P0302",
                "Ignition",
                "Cylinder 2 Misfire Detected",
                GuideSeverity.CAUTION_SERVICE,
                "Rough idle, sluggish acceleration",
                listOf("Coil pack #2", "Spark plug #2", "Compression loss"),
                "Swap coil #2 with adjacent cylinder to isolate.",
            ),
            ObdCodeEntry(
                "P0303",
                "Ignition",
                "Cylinder 3 Misfire Detected",
                GuideSeverity.CAUTION_SERVICE,
                "Vibration at idle, fuel odor",
                listOf("Coil pack #3", "Spark plug #3", "Injector #3"),
                "Inspect coil boot for carbon tracking or oil in well.",
            ),
            ObdCodeEntry(
                "P0304",
                "Ignition",
                "Cylinder 4 Misfire Detected",
                GuideSeverity.CAUTION_SERVICE,
                "Engine stumble, reduced MPG",
                listOf("Coil pack #4", "Spark plug #4", "Wiring harness"),
                "Verify coil connector lock tab & plug gap.",
            ),
            ObdCodeEntry(
                "P0325",
                "Ignition",
                "Knock Sensor 1 Circuit Malfunction",
                GuideSeverity.CAUTION_SERVICE,
                "Pulled timing, sluggish power, lower MPG",
                listOf("Failed knock sensor", "Rodent-chewed wire"),
                "Inspect knock sensor pigtail resistance & wiring.",
            ),
            ObdCodeEntry(
                "P0335",
                "Timing",
                "Crankshaft Position Sensor A Circuit",
                GuideSeverity.CRITICAL_STOP,
                "Crank no-start or sudden stall",
                listOf("Failed crank sensor", "Corroded plug", "Reluctor damage"),
                "Check crank sensor connector near bellhousing/pulley.",
            ),
            ObdCodeEntry(
                "P0340",
                "Timing",
                "Camshaft Position Sensor A Circuit",
                GuideSeverity.CAUTION_SERVICE,
                "Long crank, limp mode, stall",
                listOf("Cam sensor failure", "Low engine oil VVT lag"),
                "Check engine oil level immediately; inspect cam sensor plug.",
            ),
            ObdCodeEntry(
                "P0401",
                "Emissions",
                "EGR Flow Insufficient Detected",
                GuideSeverity.CAUTION_SERVICE,
                "Spark knock under light throttle",
                listOf("Carbon-clogged EGR ports", "Stuck EGR valve"),
                "Clean EGR passages and verify valve actuation.",
            ),
            ObdCodeEntry(
                "P0420",
                "Emissions",
                "Catalyst Efficiency Below Threshold (B1)",
                GuideSeverity.CAUTION_SERVICE,
                "Usually none; occasional sulfur smell",
                listOf("Exhaust leak before O2", "Aged catalytic converter"),
                "Inspect exhaust flex-pipe for leaks before replacing cat.",
            ),
            ObdCodeEntry(
                "P0430",
                "Emissions",
                "Catalyst Efficiency Below Threshold (B2)",
                GuideSeverity.CAUTION_SERVICE,
                "CEL steady, failed emissions check",
                listOf("Bank 2 exhaust leak", "Degraded cat converter"),
                "Compare upstream vs downstream O2 sensor waveforms.",
            ),
            ObdCodeEntry(
                "P0440",
                "EVAP",
                "Evaporative Emission Control Fault",
                GuideSeverity.INFO,
                "Fuel vapor smell, steady CEL",
                listOf("Loose gas cap", "Cracked EVAP vapor hose"),
                "Tighten fuel cap seal; clear code and retest.",
            ),
            ObdCodeEntry(
                "P0442",
                "EVAP",
                "EVAP System Small Leak Detected",
                GuideSeverity.INFO,
                "No drivability symptoms",
                listOf("Weathered gas cap gasket", "Pinched canister hose"),
                "Replace gas cap O-ring or cap; inspect purge valve.",
            ),
            ObdCodeEntry(
                "P0455",
                "EVAP",
                "EVAP System Large Leak Detected",
                GuideSeverity.INFO,
                "Fuel odor near rear wheel, steady CEL",
                listOf("Missing/loose fuel cap", "Stuck-open vent valve"),
                "Re-seat gas cap until it clicks; inspect filler neck.",
            ),
            ObdCodeEntry(
                "P0456",
                "EVAP",
                "EVAP System Very Small Leak (0.020 in)",
                GuideSeverity.INFO,
                "No symptoms; recurring CEL",
                listOf("Micro-crack in cap seal", "Purge solenoid seep"),
                "Clean fuel filler rim & cap rubber seal.",
            ),
            ObdCodeEntry(
                "P0500",
                "Drivetrain",
                "Vehicle Speed Sensor (VSS) Malfunction",
                GuideSeverity.CAUTION_SERVICE,
                "Dead speedometer, harsh shifting, ABS light",
                listOf("Wheel speed / output sensor", "Broken wire"),
                "Inspect wheel hub ABS connectors and trans sensor.",
            ),
            ObdCodeEntry(
                "P0505",
                "Idle",
                "Idle Air Control System Malfunction",
                GuideSeverity.CAUTION_SERVICE,
                "Surging or stalling at stoplights",
                listOf("Carbon on throttle plate", "Vacuum leak"),
                "Clean throttle body bore with throttle-body cleaner.",
            ),
            ObdCodeEntry(
                "P0562",
                "Electrical",
                "System Voltage Low",
                GuideSeverity.CAUTION_SERVICE,
                "Dim lights, erratic gauges, ghost codes",
                listOf("Dying 12V battery", "Weak alternator", "Ground strap"),
                "Load-test 12V battery (12.6V static / 13.8-14.4V running).",
            ),
            ObdCodeEntry(
                "P0700",
                "Transmission",
                "Transmission Control System Fault",
                GuideSeverity.CAUTION_SERVICE,
                "Limp-home gear lock, delayed shifts",
                listOf("TCM stored sub-code", "Solenoid or fluid issue"),
                "Read TCM-specific P07xx sub-codes & check ATF level.",
            ),
            ObdCodeEntry(
                "P0715",
                "Transmission",
                "Input / Turbine Speed Sensor Circuit",
                GuideSeverity.CAUTION_SERVICE,
                "Harsh shifts, slip, stuck in 2nd/3rd",
                listOf("Speed sensor failure", "Metal debris on sensor"),
                "Inspect trans speed sensor plug and fluid condition.",
            ),
            ObdCodeEntry(
                "P0740",
                "Transmission",
                "Torque Converter Clutch (TCC) Circuit",
                GuideSeverity.CAUTION_SERVICE,
                "Higher highway RPM & lower MPG",
                listOf("TCC solenoid sticking", "Degraded ATF"),
                "Inspect ATF color/level; test TCC lockup solenoid.",
            ),
            ObdCodeEntry(
                "P0A80",
                "Hybrid/EV",
                "Replace Hybrid Battery Pack",
                GuideSeverity.CAUTION_SERVICE,
                "Engine runs constantly, bars drop fast, poor MPG",
                listOf("Weak cell block in HV pack", "Blocked HV cooling fan"),
                "Clean clogged hybrid battery cooling intake filter first!",
            ),
            ObdCodeEntry(
                "P2002",
                "Diesel",
                "Particulate Trap Efficiency Below Threshold",
                GuideSeverity.CAUTION_SERVICE,
                "Limp mode, frequent regens, soot",
                listOf("Cracked DPF substrate", "Split pressure hose"),
                "Inspect silicone DPF pressure sensor hoses for splits.",
            ),
            ObdCodeEntry(
                "P2135",
                "Throttle",
                "Throttle/Pedal Position Correlation",
                GuideSeverity.CRITICAL_STOP,
                "Sudden reduced engine power / limp mode",
                listOf("TPS sensor failure", "Corroded throttle plug"),
                "Cycle ignition to test recovery; clean throttle connector.",
            ),
            ObdCodeEntry(
                "P2187",
                "Fuel Trim",
                "System Too Lean at Idle (Bank 1)",
                GuideSeverity.CAUTION_SERVICE,
                "Rough idle that smooths at highway speed",
                listOf("PCV diaphragm tear", "Oil filler cap gasket leak"),
                "Check PCV valve suction & dipstick O-ring seal.",
            ),
            ObdCodeEntry(
                "C0035",
                "Chassis/ABS",
                "Left Front Wheel Speed Sensor Circuit",
                GuideSeverity.CAUTION_SERVICE,
                "ABS + Traction lights lit",
                listOf("Frayed wheel sensor wire", "Debris on tone hub"),
                "Inspect LF wheel well harness behind brake rotor.",
            ),
            ObdCodeEntry(
                "U0100",
                "Network",
                "Lost Communication With ECM/PCM",
                GuideSeverity.CRITICAL_STOP,
                "No-start or cluster warning cascade",
                listOf("Blown ECU fuse", "Weak 12V battery", "CAN ground"),
                "Check battery terminals & main engine-bay fuses.",
            ),
        )

    fun filterLights(query: String, severity: GuideSeverity?): List<WarningLightEntry> {
        val q = query.trim().lowercase()
        return warningLights.filter { entry ->
            (severity == null || entry.severity == severity) &&
                (
                    q.isEmpty() ||
                        entry.name.lowercase().contains(q) ||
                        entry.meaning.lowercase().contains(q) ||
                        entry.commonCauses.any { it.lowercase().contains(q) }
                    )
        }
    }

    fun filterObdCodes(query: String, severity: GuideSeverity?): List<ObdCodeEntry> {
        val q = query.trim().lowercase()
        return obdCodes.filter { entry ->
            (severity == null || entry.severity == severity) &&
                (
                    q.isEmpty() ||
                        entry.code.lowercase().contains(q) ||
                        entry.title.lowercase().contains(q) ||
                        entry.system.lowercase().contains(q) ||
                        entry.symptoms.lowercase().contains(q) ||
                        entry.commonCauses.any { it.lowercase().contains(q) }
                    )
        }
    }
}
