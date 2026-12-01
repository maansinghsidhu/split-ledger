package io.appfactory.splitledger.platform

import android.content.Context

object PlatformProviders {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        return PlayCredentialAccountRepository(context.applicationContext)
    }

    fun createCloudSyncRepository(context: Context): CloudLedgerSyncRepository {
        return PlayCloudLedgerSyncRepository(context.applicationContext)
    }

    fun createReceiptOcrEngine(): ReceiptOcrEngine = PlayReceiptOcrEngine()
}
