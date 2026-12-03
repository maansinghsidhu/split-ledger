package io.appfactory.splitledger

import android.content.Context
import io.appfactory.splitledger.data.local.SplitLedgerDatabase
import io.appfactory.splitledger.data.preferences.UserPreferencesRepository
import io.appfactory.splitledger.data.repository.LedgerRepository
import io.appfactory.splitledger.platform.AccountAuthRepository
import io.appfactory.splitledger.platform.CloudLedgerSyncRepository
import io.appfactory.splitledger.platform.EntitlementRepository
import io.appfactory.splitledger.platform.InAppReviewHelper
import io.appfactory.splitledger.platform.LocalPreviewEntitlementRepository
import io.appfactory.splitledger.platform.PlatformProviders
import io.appfactory.splitledger.platform.ReceiptOcrEngine

/**
 * Lightweight manual dependency injection container for SplitLedger.
 * Avoids Hilt/Dagger build overhead while keeping tests trivially swappable.
 */
class AppContainer(
    context: Context,
    inMemoryDb: Boolean = false,
) {
    private val appContext = context.applicationContext

    val database: SplitLedgerDatabase =
        if (inMemoryDb) {
            SplitLedgerDatabase.createInMemory(appContext)
        } else {
            SplitLedgerDatabase.getInstance(appContext)
        }

    val preferencesRepository: UserPreferencesRepository =
        UserPreferencesRepository(appContext)

    val ledgerRepository: LedgerRepository =
        LedgerRepository(
            context = appContext,
            dao = database.dao(),
            preferences = preferencesRepository,
        )

    val entitlementRepository: EntitlementRepository =
        LocalPreviewEntitlementRepository(appContext)

    val accountAuthRepository: AccountAuthRepository =
        PlatformProviders.createAccountAuthRepository(appContext)

    val cloudSyncRepository: CloudLedgerSyncRepository =
        PlatformProviders.createCloudSyncRepository(appContext)

    val receiptOcrEngine: ReceiptOcrEngine =
        PlatformProviders.createReceiptOcrEngine()

    val inAppReviewHelper: InAppReviewHelper =
        PlatformProviders.createInAppReviewHelper()
}
