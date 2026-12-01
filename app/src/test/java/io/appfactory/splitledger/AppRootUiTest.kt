package io.appfactory.splitledger

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.AppRoot
import io.appfactory.splitledger.ui.theme.SplitLedgerTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer
    private val verticalScrollableMatcher =
        SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context, inMemoryDb = true)
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
        }
        container.database.close()
    }

    @Test
    fun freeTier_launchesWithoutLoginWall_andLoadsAndSettlesSampleTrip() {
        composeRule.setContent {
            SplitLedgerTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("FREE TIER").assertIsDisplayed()

        scrollVerticalListTo(hasText("Load Sample Tokyo Trip Ledger"))
        composeRule.onNodeWithText("Load Sample Tokyo Trip Ledger").performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("SIMPLIFIED SETTLEMENTS (3)").fetchSemanticsNodes().isNotEmpty()
        }
        scrollVerticalListTo(hasText("Tokyo Autumn Trip (USD)"))
        composeRule.onNodeWithText("Tokyo Autumn Trip (USD)").assertIsDisplayed()

        scrollVerticalListTo(hasText("Yokocho Ramen House", substring = true))
        composeRule.onNodeWithText("Yokocho Ramen House", substring = true).assertIsDisplayed()

        scrollVerticalListTo(hasText("SIMPLIFIED SETTLEMENTS", substring = true))
        val initialSettleCount = composeRule.onAllNodesWithText("Settle").fetchSemanticsNodes().size
        check(initialSettleCount > 0) { "Expected at least one Settle button after loading sample trip" }

        composeRule.onAllNodesWithText("Settle").onFirst().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Settle").fetchSemanticsNodes().size < initialSettleCount
        }
    }

    @Test
    fun proPreview_tapToClaimVisualOverlay_updatesTotalsAndSavesExpense() {
        composeRule.setContent {
            SplitLedgerTheme {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Settings").performClick()
        waitForText("ACCOUNT, PLANS & BACKUPS")

        scrollVerticalListTo(hasText("Developer / Preview Tools"))
        composeRule.onNodeWithText("Developer / Preview Tools").performClick()
        waitForText("Preview Mode (Free <-> Pro)")

        scrollVerticalListTo(hasText("Preview Mode (Free <-> Pro)"))
        composeRule.onNode(hasText("Preview Mode (Free <-> Pro)") and isToggleable()).performClick()
        composeRule.onAllNodes(verticalScrollableMatcher).onFirst().performScrollToIndex(0)
        waitForText("PRO VISION")
        composeRule.onNodeWithText("PRO VISION").assertIsDisplayed()

        composeRule.onNodeWithText("Scan").performClick()
        waitForText("Bistro Ramen & Izakaya")
        composeRule.onNodeWithText("Bistro Ramen & Izakaya").performScrollTo().performClick()

        waitForText("Extracted ", substring = true)
        composeRule.waitUntil(6_000) {
            composeRule.onAllNodesWithText("Extracted ", substring = true).fetchSemanticsNodes().isEmpty()
        }
        scrollVerticalListTo(hasText("TAP-TO-CLAIM RECEIPT OVERLAY"))
        composeRule.onNodeWithText("TAP-TO-CLAIM RECEIPT OVERLAY").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Claim receipt item 1", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Active diner Maya").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Claim receipt item 1", substring = true)
            .performScrollTo()
            .performTouchInput { click(Offset(centerX, 4f)) }

        waitForText("Items $34.00", substring = true)
        composeRule.onNodeWithText("Items $34.00", substring = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Split Unclaimed").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save to", substring = true).performScrollTo().performClick()
        waitForText("Weekend Crew (USD)")
        scrollVerticalListTo(hasText("Ramen House", substring = true))
        composeRule.onNodeWithText("Ramen House", substring = true).assertIsDisplayed()
    }

    @Test
    fun darkTheme_and_budgetsTab_rendersCleanly() {
        composeRule.setContent {
            SplitLedgerTheme(darkTheme = true) {
                AppRoot(appContainer = container)
            }
        }

        waitForText("FREE TIER")
        composeRule.onNodeWithText("Budgets").performClick()

        waitForText("Monthly Budgets & Vault")
        composeRule.onNodeWithText("Monthly Budgets & Vault").assertIsDisplayed()
        waitForText("Dining & Coffee", substring = true)
        scrollVerticalListTo(hasText("OFFLINE MULTI-CURRENCY CONVERTER", substring = true))
        composeRule.onNodeWithText("OFFLINE MULTI-CURRENCY CONVERTER", substring = true).assertIsDisplayed()
    }

    private fun scrollVerticalListTo(matcher: SemanticsMatcher) {
        composeRule.onAllNodes(verticalScrollableMatcher).onFirst().performScrollToNode(matcher)
    }

    private fun waitForText(
        text: String,
        substring: Boolean = false,
    ) {
        try {
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            throw AssertionError(
                "Timed out waiting for '$text' (substring=$substring). Tree:\n" +
                    composeRule.onRoot().printToString(),
                e,
            )
        }
    }
}
