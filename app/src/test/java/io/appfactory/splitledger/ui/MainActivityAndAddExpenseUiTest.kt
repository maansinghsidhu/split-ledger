package io.appfactory.splitledger.ui

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.MainActivity
import io.appfactory.splitledger.domain.model.ExpenseRecord
import io.appfactory.splitledger.domain.model.LedgerGroup
import io.appfactory.splitledger.domain.model.LedgerMember
import io.appfactory.splitledger.domain.model.SplitMode
import io.appfactory.splitledger.ui.screens.ledger.AddExpenseBottomSheet
import io.appfactory.splitledger.ui.theme.SplitLedgerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityAndAddExpenseUiTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun addExpenseBottomSheet_blocksNegativeAmountsAndSavesExactPercentageSplit() {
        val group = LedgerGroup(id = 1L, name = "Weekend Crew", baseCurrency = "USD", createdAtMs = 1_700_000_000_000L)
        val members =
            listOf(
                LedgerMember(id = 1L, groupId = 1L, name = "You", colorHex = 0xFF0052FF, isSelf = true),
                LedgerMember(id = 2L, groupId = 1L, name = "Maya", colorHex = 0xFF0E7C5B),
                LedgerMember(id = 3L, groupId = 1L, name = "Sam", colorHex = 0xFFD97706),
            )
        var savedRecord: ExpenseRecord? = null

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    SplitLedgerTheme {
                        AddExpenseBottomSheet(
                            activeGroup = group,
                            isPersonal = false,
                            members = members,
                            defaultCurrency = "USD",
                            onDismiss = {},
                            onSaveExpense = { savedRecord = it },
                        )
                    }
                }
            }

            composeRule.onNode(isDialog()).performTouchInput { swipeUp() }
            composeRule.onNodeWithText("Title or Merchant").performScrollTo().performTextInput("Bistro Dinner")
            composeRule.onNodeWithText("Subtotal (USD)").performScrollTo().performTextInput("80.00")
            composeRule.onNodeWithText("Tax").performScrollTo().performTextReplacement("-5.00")
            composeRule.onNodeWithText("Save Expense")
                .performScrollTo()
                .performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Amounts, tax, service, and tip cannot be negative.")
                .performScrollTo()
                .assertIsDisplayed()
            assertNull(savedRecord)

            composeRule.onNodeWithText("Tax").performScrollTo().performTextReplacement("10.00")
            composeRule.onNodeWithText("Tip").performScrollTo().performTextReplacement("10.01")
            composeRule.onNodeWithText("$100.01").performScrollTo().assertIsDisplayed()

            composeRule.onNodeWithText("Percent")
                .performScrollTo()
                .performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText("%").onFirst().performScrollTo().assertTextContains("34")
            composeRule.onAllNodesWithText("%").onLast().performScrollTo().assertTextContains("33")
            composeRule.onNodeWithText("Save Expense")
                .performScrollTo()
                .performSemanticsAction(SemanticsActions.OnClick)
            composeRule.waitForIdle()

            val record = savedRecord
            assertNotNull(record)
            assertEquals(8000L, record?.subtotalMinor)
            assertEquals(1000L, record?.taxMinor)
            assertEquals(1001L, record?.tipMinor)
            assertEquals(10001L, record?.totalMinor)
            assertEquals(SplitMode.PERCENTAGE, record?.splitMode)
            assertEquals(10001L, record?.shares?.sumOf { it.amountMinor })
        }
    }

    @Test
    fun mainActivity_launchModeScanReceipt_navigatesToScannerAndSurvivesRecreation() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_LAUNCH_MODE, MainActivity.MODE_SCAN_RECEIPT)
            }

        ActivityScenario.launch<MainActivity>(launchIntent).use { scenario ->
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Scan & Tap-to-Claim").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Scan & Tap-to-Claim").assertIsDisplayed()
            scenario.onActivity { activity ->
                assertFalse(activity.intent.hasExtra(MainActivity.EXTRA_LAUNCH_MODE))
            }

            scenario.recreate()
            composeRule.waitUntil(5_000) {
                composeRule.onAllNodesWithText("Scan & Tap-to-Claim").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Scan & Tap-to-Claim").assertIsDisplayed()
        }
    }
}
