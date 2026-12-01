package io.appfactory.splitledger.platform

import android.content.Context

object PlatformProviders {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository {
        return FossLocalAccountRepository(context.applicationContext)
    }

    fun createCloudSyncRepository(context: Context): CloudLedgerSyncRepository {
        return FossCloudLedgerSyncRepository(context.applicationContext)
    }

    fun createReceiptOcrEngine(): ReceiptOcrEngine = FossReceiptOcrEngine()
}
