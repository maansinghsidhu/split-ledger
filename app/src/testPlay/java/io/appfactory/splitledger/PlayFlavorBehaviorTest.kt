package io.appfactory.splitledger

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.platform.AccountAuthCapabilities
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.platform.AuthResult
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.platform.AuthUser
import io.appfactory.splitledger.platform.DeleteAccountResult
import io.appfactory.splitledger.platform.PlayCloudLedgerSyncRepository
import io.appfactory.splitledger.platform.PlayCredentialAccountRepository
import io.appfactory.splitledger.platform.PlayReceiptOcrEngine
import io.appfactory.splitledger.platform.SampleReceiptRenderer
import io.appfactory.splitledger.ui.screens.auth.AuthScreen
import io.appfactory.splitledger.ui.screens.settings.SettingsScreen
import io.appfactory.splitledger.ui.screens.settings.SettingsViewModel
import io.appfactory.splitledger.ui.screens.subscription.SubscriptionScreen
import io.appfactory.splitledger.ui.theme.SplitLedgerTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        runBlocking { container.accountAuthRepository.signOut() }
        container.database.close()
    }

    @Test
    fun buildConfig_exposesIsolatedTenantAndDatabaseIds() {
        assertEquals("split-ledger-ewli6", BuildConfig.FIREBASE_TENANT_ID)
        assertEquals("split-ledger", BuildConfig.FIRESTORE_DATABASE_ID)
    }

    @Test
    fun playCredentialAccountRepository_fallsBackToLocalOAuthPreviewAndTracksSync() = runBlocking {
        val repo = PlayCredentialAccountRepository(context)
        assertTrue(repo.capabilities.supportsGoogleSignIn)
        assertTrue(repo.capabilities.supportsEmailPasswordAuth)
        assertTrue(repo.capabilities.supportsCloudSync)
        assertTrue(repo.capabilities.supportsAccountDeletion)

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
    fun playCredentialAccountRepository_staleSessionBlocksCloudDeleteUntilReauthenticated() = runBlocking {
        val repo = PlayCredentialAccountRepository(context)
        val syncRepo = PlayCloudLedgerSyncRepository(context)
        assertTrue(repo.signInWithGoogle(null) is AuthResult.Success)

        val payload = """{"schemaVersion":1,"expenses":[]}"""
        assertTrue(syncRepo.syncSnapshot(repo.authState.value, payload, 1, 1).isSuccess)
        val previewFile = File(context.filesDir, "snapshots/play-preview-snapshot.json")
        assertTrue(previewFile.exists())

        repo.simulateStaleSessionForTest(true)
        var cloudDeleteInvoked = false
        val staleResult =
            repo.deleteAccount { uid ->
                cloudDeleteInvoked = true
                syncRepo.deleteCloudBackup(uid)
            }
        assertTrue(staleResult is DeleteAccountResult.RequiresRecentLogin)
        assertFalse(cloudDeleteInvoked)
        assertTrue(previewFile.exists())
        assertTrue(repo.authState.value is AuthState.SignedIn)

        val reauthResult = repo.reauthenticateWithGoogle(null)
        assertTrue(reauthResult is AuthResult.Success)

        val deleteResult =
            repo.deleteAccount { uid ->
                cloudDeleteInvoked = true
                syncRepo.deleteCloudBackup(uid)
            }
        assertEquals(DeleteAccountResult.Success, deleteResult)
        assertTrue(cloudDeleteInvoked)
        assertFalse(previewFile.exists())
        assertEquals(AuthState.SignedOut, repo.authState.value)
    }

    @Test
    fun settingsScreen_signedOutSignInSyncLogoutAndDeleteAccountFlow() {
        runBlocking {
            container.ledgerRepository.ensureDefaultSpace()
            container.accountAuthRepository.signOut()
        }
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

        waitForText("Sign In or Create Account")
        composeRule.onNodeWithText("Sign In or Create Account").assertIsDisplayed()

        runBlocking { container.accountAuthRepository.signInPreview("Alex Rivera", "alex.rivera@gmail.com") }
        waitForText("Alex Rivera")
        composeRule.onNodeWithText("Sync Now").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Log Out").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Delete Account & Cloud Data").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Sync Now").performScrollTo().performClick()
        waitForText("Last snapshot:", substring = true)

        composeRule.onNodeWithText("Log Out").performScrollTo().performClick()
        waitForText("Log out of SplitLedger Sync?")
        composeRule.onNode(hasText("Log Out") and hasAnyAncestor(isDialog())).performClick()
        scrollListToTop()
        waitForText("Sign In or Create Account")
        composeRule.onNodeWithText("Sign In or Create Account").performScrollTo().assertIsDisplayed()
        runBlocking { assertTrue(container.ledgerRepository.snapshotFlow.first().groups.isNotEmpty()) }

        runBlocking { container.accountAuthRepository.signInPreview("Alex Rivera", "alex.rivera@gmail.com") }
        waitForText("Alex Rivera")
        composeRule.onNodeWithText("Delete Account & Cloud Data").performScrollTo().performClick()
        waitForText("Delete Account & Cloud Backup?")
        composeRule.onNodeWithText("Continue").performClick()
        waitForText("Permanently Delete Account")
        composeRule.onNodeWithText("Delete Forever").performClick()
        scrollListToTop()
        waitForText("Sign In or Create Account")
        composeRule.onNodeWithText("Sign In or Create Account").performScrollTo().assertIsDisplayed()
        runBlocking { assertTrue(container.ledgerRepository.snapshotFlow.first().groups.isNotEmpty()) }
    }

    @Test
    fun authScreen_rendersControlsValidatesInputsAndSupportsOfflineEscape() {
        var offlineClicked = false
        val capabilities =
            AccountAuthCapabilities(
                supportsGoogleSignIn = true,
                supportsEmailPasswordAuth = true,
                supportsCloudSync = true,
                supportsAccountDeletion = true,
                modeTitle = "Cloud Account",
                modeDescription = "Optional cloud sync",
            )

        composeRule.setContent {
            SplitLedgerTheme {
                AuthScreen(
                    authState = AuthState.SignedOut,
                    capabilities = capabilities,
                    isFossFlavor = false,
                    authBusy = false,
                    authErrorMessage = null,
                    statusMessage = null,
                    onClearStatus = {},
                    onClearAuthError = {},
                    onGoogleSignIn = {},
                    onEmailSignIn = { _, _ -> },
                    onCreateAccount = { _, _, _ -> },
                    onSendPasswordReset = {},
                    onActivateLocalProfile = { _, _ -> },
                    onSignOut = {},
                    onContinueOffline = { offlineClicked = true },
                )
            }
        }

        composeRule.onNodeWithText("Continue with Google").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sign In").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Create Account").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Forgot password?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Show password").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Sign In with Email").performScrollTo().performClick()
        composeRule.onNodeWithText("Enter a valid email address.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Email Address").performScrollTo().performTextInput("alex@example.com")
        composeRule.onNodeWithText("Password").performScrollTo().performTextInput("123")
        composeRule.onNodeWithText("Sign In with Email").performScrollTo().performClick()
        composeRule.onNodeWithText("Password must be at least 6 characters.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Show password").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Hide password").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Create Account").performScrollTo().performClick()
        composeRule.onNodeWithText("Full Name").performScrollTo().assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Forgot password?").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithText("Sign In").performScrollTo().performClick()
        composeRule.onNodeWithText("Forgot password?").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Continue Offline (No Account Needed)").performScrollTo().performClick()
        assertTrue(offlineClicked)
    }

    @Test
    fun subscriptionScreen_rendersPlansAndActionsWithoutDebugStrings() {
        composeRule.setContent {
            SplitLedgerTheme {
                SubscriptionScreen(
                    currentTier = AppTier.FREE,
                    isBillingLive = false,
                    isFossFlavor = false,
                    statusMessage = null,
                    onClearStatus = {},
                    onSelectUpgradePlan = {},
                    onTogglePreviewPro = {},
                    onRestorePurchases = {},
                    onOpenPrivacyPolicy = {},
                    onOpenTerms = {},
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Monthly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Yearly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lifetime").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Restore Purchases").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Manage Plan").performScrollTo().assertIsDisplayed()

        assertTrue(
            composeRule.onAllNodesWithText("BILLING_ENABLED", substring = true, ignoreCase = true)
                .fetchSemanticsNodes()
                .isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("pre-console", substring = true, ignoreCase = true)
                .fetchSemanticsNodes()
                .isEmpty(),
        )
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
                providerLabel = "Local Preview",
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
        assertTrue(res.destinationLabel.contains("Local Preview"))
        val previewFile = File(context.filesDir, "snapshots/play-preview-snapshot.json")
        assertTrue(previewFile.exists())
        assertEquals(payload, previewFile.readText())
    }

    private fun scrollListToTop() {
        val scrollableMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onAllNodes(scrollableMatcher).onFirst().performScrollToIndex(0)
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
