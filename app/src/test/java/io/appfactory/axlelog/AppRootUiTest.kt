package io.appfactory.axlelog

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import io.appfactory.axlelog.platform.AppTier
import io.appfactory.axlelog.ui.AppRoot
import io.appfactory.axlelog.ui.theme.AxleLogTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@Config(qualifiers = "w412dp-h915dp")
@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context, useInMemoryDb = true)
        runBlocking {
            container.preferencesRepository.setActiveVehicleId(null)
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            container.preferencesRepository.setActiveVehicleId(null)
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
        }
        container.database.close()
    }

    @Test
    fun appRoot_displaysEmptyLandingState() {
        composeRule.setContent {
            AxleLogTheme {
                AppRoot(container = container)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("AxleLog").assertIsDisplayed()
        composeRule.onNodeWithText("Add Your First Vehicle").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Load Demo Garage (Outback + EV)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun appRoot_loadsDemoGarage_andNavigatesAllTabs() {
        composeRule.setContent {
            AxleLogTheme {
                AppRoot(container = container)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Load Demo Garage (Outback + EV)").performScrollTo().performClick()
        ShadowLooper.idleMainLooper()
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("2019 Outback 2.5i").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("2019 Outback 2.5i").onFirst().assertIsDisplayed()
        scrollListToText("Service-Wear Gauges")
        composeRule.onNodeWithText("Service-Wear Gauges").assertIsDisplayed()

        // Navigate to Logbook
        composeRule.onNodeWithText("Logbook").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("6 fill-ups · 3 services").assertIsDisplayed()

        // Navigate to Guide -> verify VIN Decoder & OBD-II P0420 search
        composeRule.onNodeWithText("Guide").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2019 Subaru Outback").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("VALID ISO-3779 CHECK DIGIT").assertIsDisplayed()

        composeRule.onNodeWithText("OBD-II Codes").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).performTextInput("P0420")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("P0420 · Emissions").assertIsDisplayed()
        composeRule.onNodeWithText("Catalyst Efficiency Below Threshold (B1)").assertIsDisplayed()

        // Navigate to Garage -> expand Developer & Tier Preview -> verify Free Core <-> Pro Preview switch
        composeRule.onNodeWithText("Garage").performClick()
        composeRule.waitForIdle()
        expandDeveloperPreviewAndSelect("Pro Preview")
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("PRO").onFirst().assertIsDisplayed()

        composeRule.onNodeWithText("Free Core").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun appRoot_subscriptionScreenAndLegalDialogs_renderCleanly() {
        composeRule.setContent {
            AxleLogTheme {
                AppRoot(container = container)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Garage").performClick()
        composeRule.waitForIdle()

        scrollListToText("View Plans & Compare Free vs Pro")
        composeRule.onNodeWithText("View Plans & Compare Free vs Pro").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("AxleLog Plans").assertIsDisplayed()
        composeRule.onNodeWithText("Free Core vs AxleLog Pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Annual Garage").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Offline-First Storage").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Back to Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Garage & Settings").assertIsDisplayed()
    }

    @Test
    fun appRoot_coldStartActionLogFuel_opensLogFillUpNotAddVehicle() {
        runBlocking { container.repository.loadSampleGarage() }
        composeRule.setContent {
            AxleLogTheme {
                AppRoot(launchAction = MainActivity.ACTION_LOG_FUEL, container = container)
            }
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("Log Fill-Up").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Log Fill-Up").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Add Vehicle").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun fuelEntrySheet_enteringNanIntoCostAndVolume_showsValidationErrorWithoutCrashing() {
        runBlocking { container.repository.loadSampleGarage() }
        composeRule.setContent {
            AxleLogTheme {
                AppRoot(container = container)
            }
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("+ Fill-Up").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("+ Fill-Up").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("Log Fill-Up").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Volume (gal)").performScrollTo().performTextReplacement("NaN")
        composeRule.onNodeWithText("Total (USD)").performScrollTo().performTextReplacement("NaN")
        composeRule.onNodeWithText("Save Fill-Up").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Enter a volume greater than 0.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Volume (gal)").performScrollTo().performTextReplacement("12.5")
        composeRule.onNodeWithText("Save Fill-Up").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Enter a valid non-negative cost.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun ocrScanner_proPreviewDemoLcdBench_appliesExtractedFieldsIntoFillUpSheet() {
        runBlocking { container.repository.loadSampleGarage() }
        composeRule.setContent {
            AxleLogTheme {
                AppRoot(container = container)
            }
        }
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("2019 Outback 2.5i").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Garage").performClick()
        composeRule.waitForIdle()
        expandDeveloperPreviewAndSelect("Pro Preview")
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cluster").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Scan odometer or pump").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("Odometer & Pump OCR").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Amber Instrument Odometer")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("Apply Extracted Fields").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Apply Extracted Fields")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText("Log Fill-Up").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction() and hasText("66745")).assertIsDisplayed()
    }

    private fun scrollListToText(text: String) {
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .onFirst()
            .performScrollToNode(hasText(text))
    }

    private fun expandDeveloperPreviewAndSelect(tierButtonText: String) {
        scrollListToText("Developer & Tier Preview")
        composeRule.onNodeWithText("Developer & Tier Preview").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText(tierButtonText).fetchSemanticsNodes().isNotEmpty()
        }
        scrollListToText(tierButtonText)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(tierButtonText).performSemanticsAction(SemanticsActions.OnClick)
    }
}
