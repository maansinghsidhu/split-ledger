package io.appfactory.splitledger

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.platform.AuthResult
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.platform.AuthUser
import io.appfactory.splitledger.platform.PlayCloudLedgerSyncRepository
import io.appfactory.splitledger.platform.PlayCredentialAccountRepository
import io.appfactory.splitledger.platform.PlayReceiptOcrEngine
import io.appfactory.splitledger.platform.SampleReceiptRenderer
import io.appfactory.splitledger.ui.screens.settings.SettingsScreen
import io.appfactory.splitledger.ui.screens.settings.SettingsViewModel
import io.appfactory.splitledger.ui.theme.SplitLedgerTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PlayFlavorBehaviorTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
    }

    @After
    fun tearDown() {
        container.database.close()
    }

    @Test
    fun playCredentialAccountRepository_fallsBackToLocalOAuthPreviewAndTracksSync() = runBlocking {
        val repo = PlayCredentialAccountRepository(context)
        assertTrue(repo.capabilities.supportsGoogleSignIn)

        val result = repo.signInWithGoogle(null)
        assertTrue(result is AuthResult.Success)
        val signedIn = repo.authState.value as AuthState.SignedIn
        assertEquals("Alex Rivera", signedIn.user.displayName)
        assertTrue(signedIn.user.isPreviewMode)

        repo.updateSyncTimestamp("Synced 3 expenses")
        val updated = repo.authState.value as AuthState.SignedIn
        assertNotNull(updated.lastSyncedAtMs)
        assertEquals("Synced 3 expenses", updated.lastSyncSummary)

        repo.signOut()
        assertEquals(AuthState.SignedOut, repo.authState.value)
    }

    @Test
    fun settingsScreen_googleSignInSyncAndSignOutFlow_updatesUiState() {
        val viewModel =
            SettingsViewModel(
                repository = container.ledgerRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                cloudSyncRepository = container.cloudSyncRepository,
            )

        composeRule.setContent {
            SplitLedgerTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                SettingsScreen(
                    viewModel = viewModel,
                    snackbarHostState = snackbarHostState,
                    onOpenProPreviewSheet = {},
                )
            }
        }

        waitForText("Sign in with Google")
        composeRule.onNodeWithText("Sign in with Google").performScrollTo().performClick()

        waitForText("Alex Rivera")
        composeRule.onNodeWithText("Alex Rivera").assertIsDisplayed()
        composeRule.onNodeWithText("Sync Snapshot").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sign Out").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Sync Snapshot").performClick()
        waitForText("Last snapshot:", substring = true)
        composeRule.onNodeWithText("Last snapshot:", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Sign Out").performScrollTo().performClick()
        waitForText("Sign in with Google")
        composeRule.onNodeWithText("Sign in with Google").assertIsDisplayed()
    }

    @Test
    fun playReceiptOcrEngine_and_cloudSyncRepository_workInPreviewFallback() = runBlocking {
        val engine = PlayReceiptOcrEngine()
        assertEquals("ML Kit Text Recognition v2", engine.engineDisplayName)

        val bitmap = SampleReceiptRenderer.renderBitmap(DemoReceiptId.TRADER_JOES)
        val ocrResult = engine.recognizeBitmap(bitmap, demoHint = DemoReceiptId.TRADER_JOES)
        assertEquals("ML Kit Text Recognition v2", ocrResult.engineName)
        assertTrue(ocrResult.lines.isNotEmpty())
        assertTrue(ocrResult.rawText.contains("TRADER JOE'S"))

        val syncRepo = PlayCloudLedgerSyncRepository(context)
        val previewUser =
            AuthUser(
                id = "preview-alex",
                displayName = "Alex Rivera",
                email = "alex.rivera@gmail.com",
                initials = "AR",
                isPreviewMode = true,
                providerLabel = "Google OAuth Preview",
            )
        val payload = """{"schemaVersion":1,"expenses":[]}"""
        val syncResult =
            syncRepo.syncSnapshot(
                authState = AuthState.SignedIn(previewUser),
                backupJson = payload,
                expenseCount = 5,
                groupCount = 1,
            )

        assertTrue(syncResult.isSuccess)
        val res = syncResult.getOrThrow()
        assertTrue(res.destinationLabel.contains("Local OAuth Preview"))
        val previewFile = File(context.filesDir, "snapshots/play-preview-snapshot.json")
        assertTrue(previewFile.exists())
        assertEquals(payload, previewFile.readText())
    }

    private fun waitForText(
        text: String,
        substring: Boolean = false,
    ) {
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
