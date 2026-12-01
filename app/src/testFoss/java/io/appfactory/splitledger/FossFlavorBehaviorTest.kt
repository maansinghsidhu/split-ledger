package io.appfactory.splitledger

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import io.appfactory.splitledger.domain.ocr.DemoReceiptId
import io.appfactory.splitledger.platform.AuthProviderKind
import io.appfactory.splitledger.platform.AuthResult
import io.appfactory.splitledger.platform.AuthState
import io.appfactory.splitledger.platform.FossCloudLedgerSyncRepository
import io.appfactory.splitledger.platform.FossLocalAccountRepository
import io.appfactory.splitledger.platform.FossReceiptOcrEngine
import io.appfactory.splitledger.platform.SampleReceiptRenderer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class FossFlavorBehaviorTest {
    @Test
    fun fossLocalAccountRepository_hasNoGoogleSignIn_andManagesLocalProfileState() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val accountRepo = FossLocalAccountRepository(context)

        assertFalse(accountRepo.capabilities.supportsGoogleSignIn)
        assertFalse(accountRepo.capabilities.supportsEmailPasswordAuth)
        assertFalse(accountRepo.capabilities.supportsCloudSync)
        assertFalse(accountRepo.capabilities.supportsAccountDeletion)
        assertFalse(accountRepo.capabilities.isLiveGoogleFirebaseConfigured)
        assertEquals(AuthState.SignedOut, accountRepo.authState.value)

        assertTrue(accountRepo.signInWithEmail("user@example.com", "secret123") is AuthResult.Error)
        assertTrue(accountRepo.createAccountWithEmail("User", "user@example.com", "secret123") is AuthResult.Error)
        assertTrue(accountRepo.sendPasswordResetEmail("user@example.com").isFailure)
        assertTrue(accountRepo.reauthenticateWithGoogle(null) is AuthResult.Error)
        assertTrue(accountRepo.reauthenticateWithPassword("secret123") is AuthResult.Error)
        assertEquals(AuthState.SignedOut, accountRepo.authState.value)

        val googleFallback = accountRepo.signInWithGoogle(null)
        assertTrue(googleFallback is AuthResult.Success)
        val localGoogleUser = (googleFallback as AuthResult.Success).user
        assertEquals("foss-local", localGoogleUser.id)
        assertEquals(AuthProviderKind.FOSS_LOCAL, localGoogleUser.providerKind)
        assertFalse(localGoogleUser.isPreviewMode)
        accountRepo.signOut()
        assertEquals(AuthState.SignedOut, accountRepo.authState.value)

        val result = accountRepo.signInPreview("FOSS Tester", "foss@device.local")
        assertTrue(result is AuthResult.Success)
        val signedIn = accountRepo.authState.value as AuthState.SignedIn
        assertEquals("FOSS Tester", signedIn.user.displayName)
        assertEquals("foss@device.local", signedIn.user.email)

        accountRepo.signOut()
        assertEquals(AuthState.SignedOut, accountRepo.authState.value)
    }

    @Test
    fun fossReceiptOcrEngine_recognizesDemoAndBlankBitmapsCleanly() = runBlocking {
        val engine = FossReceiptOcrEngine()
        assertEquals("FOSS Local Row OCR", engine.engineDisplayName)

        val demoBitmap = SampleReceiptRenderer.renderBitmap(DemoReceiptId.BISTRO_RAMEN)
        val demoResult = engine.recognizeBitmap(demoBitmap, demoHint = DemoReceiptId.BISTRO_RAMEN)
        assertEquals("FOSS Local Row OCR", demoResult.engineName)
        assertTrue(demoResult.lines.isNotEmpty())
        assertTrue(demoResult.rawText.contains("YOKOCHO RAMEN HOUSE"))

        val blankBitmap = Bitmap.createBitmap(200, 300, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        val blankResult = engine.recognizeBitmap(blankBitmap, demoHint = null)
        assertEquals("FOSS Local Row OCR", blankResult.engineName)
        assertTrue(blankResult.lines.isEmpty())
        assertEquals(0f, blankResult.confidence)
    }

    @Test
    fun fossCloudLedgerSyncRepository_writesLocalSnapshotFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val syncRepo = FossCloudLedgerSyncRepository(context)
        val payload = """{"schemaVersion":1,"expenses":[]}"""

        val result =
            syncRepo.syncSnapshot(
                authState = AuthState.SignedOut,
                backupJson = payload,
                expenseCount = 4,
                groupCount = 2,
            )

        assertTrue(result.isSuccess)
        val syncResult = result.getOrThrow()
        assertEquals("splitledger-latest-snapshot.json", syncResult.destinationLabel)
        assertTrue(syncResult.summary.contains("4 expenses"))

        val snapshotFile = File(context.filesDir, "snapshots/splitledger-latest-snapshot.json")
        assertTrue(snapshotFile.exists())
        assertEquals(payload, snapshotFile.readText())
    }
}
