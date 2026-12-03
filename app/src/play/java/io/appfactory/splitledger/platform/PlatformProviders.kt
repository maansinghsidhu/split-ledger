package io.appfactory.splitledger.platform

import android.content.Context

object PlatformProviders {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        val appContext = context.applicationContext
        return PlayCredentialAccountRepository(appContext)
    }

    fun createCloudSyncRepository(context: Context): CloudLedgerSyncRepository {
        val appContext = context.applicationContext
        return PlayCloudLedgerSyncRepository(appContext)
    }

    fun createReceiptOcrEngine(): ReceiptOcrEngine = PlayReceiptOcrEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
