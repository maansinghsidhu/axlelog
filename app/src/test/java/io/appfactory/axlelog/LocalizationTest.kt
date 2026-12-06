package io.appfactory.axlelog

import android.content.Context
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.appfactory.axlelog.platform.AppLocaleManager
import io.appfactory.axlelog.ui.filterLightsLocalized
import io.appfactory.axlelog.ui.filterObdCodesLocalized
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31])
class LocalizationTest {
    private val appContext: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun supportedLocalesContainAllThirteenLanguages() {
        val tags = AppLocaleManager.supportedLocales.map { it.languageTag }
        assertEquals(
            listOf("en", "es", "pt-BR", "fr", "de", "it", "ja", "ko", "zh-CN", "hi", "id", "tr", "ar"),
            tags,
        )
    }

    @Test
    fun normalizeSupportedTagHandlesLegacyIndonesianAndRegionFallbacks() {
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in"))
        assertEquals("id", AppLocaleManager.normalizeSupportedTag("in-ID"))
        assertEquals("pt-BR", AppLocaleManager.normalizeSupportedTag("pt"))
        assertEquals("zh-CN", AppLocaleManager.normalizeSupportedTag("zh_Hans_CN"))
        assertEquals("ar", AppLocaleManager.normalizeSupportedTag("ar-SA"))
        assertEquals("", AppLocaleManager.normalizeSupportedTag("xx-UNKNOWN"))
    }

    @Test
    fun arabicLocaleEnablesRtlLayoutDirectionAndLoadsTranslatedStrings() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val arContext = AppLocaleManager.createLocalizedContext(appContext, "ar")

        assertEquals(View.LAYOUT_DIRECTION_RTL, arContext.resources.configuration.layoutDirection)
        val enGarage = enContext.getString(R.string.nav_garage)
        val arGarage = arContext.getString(R.string.nav_garage)
        assertTrue(arGarage.isNotBlank())
        assertNotEquals(enGarage, arGarage)
    }

    @Test
    fun allTwelveTargetLocalesResolveCoreStringsWithoutFormatErrors() {
        val enContext = AppLocaleManager.createLocalizedContext(appContext, "en")
        val enSettingsTitle = enContext.getString(R.string.settings_title)
        val enLangTitle = enContext.getString(R.string.settings_language_title)
        for (locale in AppLocaleManager.supportedLocales.filter { it.languageTag != "en" }) {
            val localized = AppLocaleManager.createLocalizedContext(appContext, locale.languageTag)
            val appName = localized.getString(R.string.app_name)
            val garageTitle = localized.getString(R.string.nav_garage)
            val settingsTitle = localized.getString(R.string.settings_title)
            val langTitle = localized.getString(R.string.settings_language_title)
            assertFalse("Blank app_name for ${locale.languageTag}", appName.isBlank())
            assertFalse("Blank nav_garage for ${locale.languageTag}", garageTitle.isBlank())
            assertFalse("Blank settings_title for ${locale.languageTag}", settingsTitle.isBlank())
            assertFalse("Blank settings_language_title for ${locale.languageTag}", langTitle.isBlank())
            assertNotEquals("Untranslated settings_title for ${locale.languageTag}", enSettingsTitle, settingsTitle)
            assertNotEquals("Untranslated settings_language_title for ${locale.languageTag}", enLangTitle, langTitle)
            assertFalse(
                "Blank rule_title_oil for ${locale.languageTag}",
                localized.getString(R.string.rule_title_oil).isBlank(),
            )
            assertFalse(
                "Blank msg_fuel_logged for ${locale.languageTag}",
                localized.getString(R.string.msg_fuel_logged, 66500).isBlank(),
            )
            assertFalse(
                "Blank vin_err_length for ${locale.languageTag}",
                localized.getString(R.string.vin_err_length, 0).isBlank(),
            )
        }
    }

    @Test
    fun guideLocalizedSearch_matchesNonEnglishQueries() {
        val deContext = AppLocaleManager.createLocalizedContext(appContext, "de")
        val deLights = filterLightsLocalized(deContext, "Öl", null)
        assertTrue(deLights.any { it.id == "oil_pressure" })

        val esContext = AppLocaleManager.createLocalizedContext(appContext, "es")
        val esObd = filterObdCodesLocalized(esContext, "catalizador", null)
        assertTrue(esObd.any { it.code == "P0420" })
    }
}
