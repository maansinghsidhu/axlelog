package io.appfactory.axlelog.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.axlelog.R
import io.appfactory.axlelog.domain.engine.VinDecodeResult
import io.appfactory.axlelog.domain.guide.DiagnosticGuideCatalog
import io.appfactory.axlelog.domain.guide.GuideSeverity
import io.appfactory.axlelog.domain.guide.ObdCodeEntry
import io.appfactory.axlelog.domain.guide.WarningLightEntry
import io.appfactory.axlelog.domain.model.ServiceIntervalRule

sealed interface UiText {
    data class Plain(val text: String) : UiText

    data class Res(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }

    data class ErrorDetail(
        @StringRes val prefixRes: Int,
        val detail: String?,
        @StringRes val fallbackRes: Int = R.string.msg_err_unexpected,
    ) : UiText

    fun resolve(context: Context): String = when (this) {
        is Plain -> text
        is Res -> resolveRes(context, resId, args)
        is ErrorDetail -> {
            val prefix = context.getString(prefixRes)
            val suffix = detail?.takeIf { it.isNotBlank() } ?: context.getString(fallbackRes)
            "$prefix: $suffix"
        }
    }

    private fun resolveRes(context: Context, @StringRes resId: Int, rawArgs: List<Any>): String {
        if (rawArgs.isEmpty()) return context.getString(resId)
        val resolvedArgs =
            rawArgs.map { arg ->
                if (arg is UiText) arg.resolve(context) else arg
            }.toTypedArray()
        return context.getString(resId, *resolvedArgs)
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val DEFAULT_RULE_TITLE_RES: Map<String, Int> =
    mapOf(
        "Engine Oil & Filter" to R.string.rule_title_oil,
        "Tire Rotation & Tread" to R.string.rule_title_tires,
        "Air & Cabin Filters" to R.string.rule_title_filters,
        "Cabin HEPA Filter" to R.string.rule_title_cabin_hepa,
        "Brake Pads & Fluid" to R.string.rule_title_brakes,
        "12V Auxiliary Battery" to R.string.rule_title_battery,
        "Annual Safety Inspection" to R.string.rule_title_inspection,
    )

fun ServiceIntervalRule.localizedTitle(context: Context): String {
    val resId = DEFAULT_RULE_TITLE_RES[title]
    return if (resId != null) context.getString(resId) else title
}

@Composable
fun ServiceIntervalRule.localizedTitle(): String {
    val resId = DEFAULT_RULE_TITLE_RES[title]
    return if (resId != null) stringResource(resId) else title
}

private val VIN_COUNTRY_RES: Map<String, Int> =
    mapOf(
        "United States" to R.string.vin_country_us,
        "Canada" to R.string.vin_country_ca,
        "Mexico" to R.string.vin_country_mx,
        "Japan" to R.string.vin_country_jp,
        "South Korea" to R.string.vin_country_kr,
        "China" to R.string.vin_country_cn,
        "Germany" to R.string.vin_country_de,
        "United Kingdom" to R.string.vin_country_uk,
        "France" to R.string.vin_country_fr,
        "Italy" to R.string.vin_country_it,
        "Spain" to R.string.vin_country_es,
        "Sweden" to R.string.vin_country_se,
        "Czechia" to R.string.vin_country_cz,
        "India" to R.string.vin_country_in,
        "Australia / New Zealand" to R.string.vin_country_au_nz,
        "Brazil / South America" to R.string.vin_country_br_sa,
        "South America" to R.string.vin_region_sa,
        "North America" to R.string.vin_region_na,
        "Asia" to R.string.vin_region_asia,
        "Southeast Asia" to R.string.vin_region_se_asia,
        "Europe" to R.string.vin_region_europe,
        "Central Europe" to R.string.vin_region_central_eu,
        "Northern Europe" to R.string.vin_region_north_eu,
        "Southern Europe" to R.string.vin_region_south_eu,
        "Unknown" to R.string.vin_origin_unknown,
    )

@Composable
fun VinDecodeResult.localizedManufacturer(): String = when {
    wmi.length < 3 -> stringResource(R.string.vin_enter_3_chars)
    manufacturer.startsWith("WMI ") && manufacturer.endsWith("(Unlisted Maker)") ->
        stringResource(R.string.vin_wmi_unlisted, wmi)
    else -> manufacturer
}

@Composable
fun VinDecodeResult.localizedCountry(): String {
    val mapped = VIN_COUNTRY_RES[countryOrRegion]
    return when {
        mapped != null -> stringResource(mapped)
        countryOrRegion.startsWith("Global WMI (") && wmi.isNotEmpty() ->
            stringResource(R.string.vin_origin_global, wmi.first().toString())
        else -> countryOrRegion
    }
}

@Composable
fun VinDecodeResult.localizedErrors(): List<String> {
    val clean = normalizedVin
    val out = mutableListOf<String>()
    if (clean.length != 17) {
        out += stringResource(R.string.vin_err_length, clean.length)
    }
    val forbidden = clean.filter { it == 'I' || it == 'O' || it == 'Q' }.toSet()
    if (forbidden.isNotEmpty()) {
        out += stringResource(R.string.vin_err_forbidden_letters, forbidden.joinToString(", "))
    }
    val nonAlnum = clean.filterNot { it in 'A'..'Z' || it in '0'..'9' }.toSet()
    if (nonAlnum.isNotEmpty()) {
        out += stringResource(R.string.vin_err_invalid_symbols, nonAlnum.joinToString(", "))
    }
    if (isFormatValid && isNorthAmericanCheckDigitRequired && !isCheckDigitValid) {
        out +=
            stringResource(
                R.string.vin_err_check_digit,
                expectedCheckDigit?.toString().orEmpty(),
                actualCheckDigit?.toString().orEmpty(),
            )
    }
    return out
}

fun filterLightsLocalized(context: Context, query: String, severity: GuideSeverity?): List<WarningLightEntry> {
    val q = query.trim().lowercase()
    return DiagnosticGuideCatalog.warningLights.filter { entry ->
        val matchesSeverity = severity == null || entry.severity == severity
        if (!matchesSeverity) return@filter false
        if (q.isEmpty()) return@filter true
        entry.name.lowercase().contains(q) ||
            entry.meaning.lowercase().contains(q) ||
            entry.commonCauses.any { it.lowercase().contains(q) } ||
            context.getString(entry.nameRes).lowercase().contains(q) ||
            context.getString(entry.meaningRes).lowercase().contains(q) ||
            entry.commonCausesRes.any { context.getString(it).lowercase().contains(q) }
    }
}

fun filterObdCodesLocalized(context: Context, query: String, severity: GuideSeverity?): List<ObdCodeEntry> {
    val q = query.trim().lowercase()
    return DiagnosticGuideCatalog.obdCodes.filter { entry ->
        val matchesSeverity = severity == null || entry.severity == severity
        if (!matchesSeverity) return@filter false
        if (q.isEmpty()) return@filter true
        entry.code.lowercase().contains(q) ||
            entry.title.lowercase().contains(q) ||
            entry.system.lowercase().contains(q) ||
            entry.symptoms.lowercase().contains(q) ||
            entry.commonCauses.any { it.lowercase().contains(q) } ||
            context.getString(entry.titleRes).lowercase().contains(q) ||
            context.getString(entry.systemRes).lowercase().contains(q) ||
            context.getString(entry.symptomsRes).lowercase().contains(q)
    }
}
