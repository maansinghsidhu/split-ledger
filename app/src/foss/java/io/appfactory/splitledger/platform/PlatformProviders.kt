package io.appfactory.splitledger.platform

import android.content.Context

object PlatformProviders {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        val appContext = context.applicationContext
        return FossLocalAccountRepository(appContext)
    }

    fun createCloudSyncRepository(context: Context): CloudLedgerSyncRepository {
        val appContext = context.applicationContext
        return FossCloudLedgerSyncRepository(appContext)
    }

    fun createReceiptOcrEngine(): ReceiptOcrEngine = FossReceiptOcrEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
