package io.appfactory.splitledger

import android.app.Application

class SplitLedgerApplication : Application() {
    val appContainer: AppContainer by lazy {
        AppContainer(applicationContext)
    }
}
