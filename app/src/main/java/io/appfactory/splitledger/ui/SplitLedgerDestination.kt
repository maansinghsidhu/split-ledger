package io.appfactory.splitledger.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.splitledger.R

enum class SplitLedgerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    LEDGER("ledger", "Ledger", Icons.Outlined.ReceiptLong, Icons.Filled.ReceiptLong),
    SCAN_SPLIT("scan_split", "Scan", Icons.Outlined.DocumentScanner, Icons.Filled.DocumentScanner),
    BUDGETS("budgets", "Budgets", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
    SETTINGS("settings", "Settings", Icons.Outlined.Tune, Icons.Filled.Tune),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LEDGER -> R.string.nav_ledger
                SCAN_SPLIT -> R.string.nav_scan
                BUDGETS -> R.string.nav_budgets
                SETTINGS -> R.string.nav_settings
            }
}
