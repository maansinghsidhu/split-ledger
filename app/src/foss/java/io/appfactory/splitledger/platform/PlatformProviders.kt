package io.appfactory.splitledger.platform

import android.content.Context

object PlatformProviders {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository =
        FossLocalAccountRepository(context.applicationContext)

    fun createCloudSyncRepository(context: Context): CloudLedgerSyncRepository =
        FossCloudLedgerSyncRepository(context.applicationContext)

    fun createReceiptOcrEngine(): ReceiptOcrEngine = FossReceiptOcrEngine()
}
