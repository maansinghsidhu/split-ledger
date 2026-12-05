package io.appfactory.splitledger

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.appfactory.splitledger.data.preferences.AppThemeMode
import io.appfactory.splitledger.data.preferences.UserSettings
import io.appfactory.splitledger.platform.AppLocaleManager
import io.appfactory.splitledger.platform.ReceiptBitmapUtils
import io.appfactory.splitledger.ui.AppRoot
import io.appfactory.splitledger.ui.SplitLedgerDestination
import io.appfactory.splitledger.ui.theme.SplitLedgerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import android.graphics.Color as AndroidColor

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer
    private var launchDestination by mutableStateOf(SplitLedgerDestination.LEDGER)
    private var launchAddExpense by mutableStateOf(false)
    private var launchEventToken by mutableIntStateOf(0)
    private var addExpenseEventToken by mutableIntStateOf(0)
    private var pendingSharedUri by mutableStateOf<Uri?>(null)
    private var pendingIncomingUri by mutableStateOf<Uri?>(null)
    private var pendingSharedError by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = (application as SplitLedgerApplication).appContainer
        if (savedInstanceState != null) {
            restoreSavedLaunchState(savedInstanceState)
        } else {
            handleIncomingIntent(intent)
        }
        enableEdgeToEdge()

        setContent {
            val settings by appContainer.preferencesRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = UserSettings())
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass
            val isExpanded = widthSizeClass != WindowWidthSizeClass.Compact
            val systemDark = isSystemInDarkTheme()
            val darkTheme =
                when (settings.themeMode) {
                    AppThemeMode.SYSTEM -> systemDark
                    AppThemeMode.LIGHT -> false
                    AppThemeMode.DARK -> true
                }

            LaunchedEffect(darkTheme) {
                val barStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            SplitLedgerTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
                hapticsEnabled = settings.hapticsEnabled,
            ) {
                AppRoot(
                    appContainer = appContainer,
                    isExpandedWidth = isExpanded,
                    initialDestination = launchDestination,
                    launchAddExpenseOnStart = launchAddExpense,
                    pendingSharedUri = pendingSharedUri,
                    pendingSharedError = pendingSharedError,
                    onConsumedSharedUri = { pendingSharedUri = null },
                    onConsumedSharedError = { pendingSharedError = null },
                    onConsumedLaunchEvent = {
                        launchEventToken = 0
                        launchDestination = SplitLedgerDestination.LEDGER
                    },
                    onConsumedAddExpense = {
                        launchAddExpense = false
                        addExpenseEventToken = 0
                    },
                    launchEventToken = launchEventToken,
                    addExpenseEventToken = addExpenseEventToken,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_LAUNCH_DEST, launchDestination.name)
        outState.putBoolean(KEY_LAUNCH_ADD, launchAddExpense)
        outState.putInt(KEY_LAUNCH_TOKEN, launchEventToken)
        outState.putInt(KEY_ADD_TOKEN, addExpenseEventToken)
        pendingSharedUri?.let { outState.putString(KEY_SHARED_URI, it.toString()) }
        pendingIncomingUri?.let { outState.putString(KEY_PENDING_INCOMING_URI, it.toString()) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun restoreSavedLaunchState(savedState: Bundle) {
        val destName = savedState.getString(KEY_LAUNCH_DEST)
        launchDestination =
            SplitLedgerDestination.entries.firstOrNull { it.name == destName }
                ?: SplitLedgerDestination.LEDGER
        launchAddExpense = savedState.getBoolean(KEY_LAUNCH_ADD, false)
        launchEventToken = savedState.getInt(KEY_LAUNCH_TOKEN, 0)
        addExpenseEventToken = savedState.getInt(KEY_ADD_TOKEN, 0)
        pendingSharedUri = savedState.getString(KEY_SHARED_URI)?.let(Uri::parse)
        savedState.getString(KEY_PENDING_INCOMING_URI)?.let(Uri::parse)?.let { startSharedUriCopy(it) }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND) {
            val sharedUri =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            if (sharedUri != null) {
                startSharedUriCopy(sharedUri)
                intent.action = Intent.ACTION_MAIN
                intent.removeExtra(Intent.EXTRA_STREAM)
                return
            }
        }

        when (intent.getStringExtra(EXTRA_LAUNCH_MODE)) {
            MODE_SCAN_RECEIPT -> {
                launchDestination = SplitLedgerDestination.SCAN_SPLIT
                launchEventToken++
            }
            MODE_ADD_EXPENSE -> {
                launchDestination = SplitLedgerDestination.LEDGER
                launchAddExpense = true
                launchEventToken++
                addExpenseEventToken++
            }
            MODE_SETTLE -> {
                launchDestination = SplitLedgerDestination.LEDGER
                launchEventToken++
            }
            MODE_SETTINGS -> {
                launchDestination = SplitLedgerDestination.SETTINGS
                launchEventToken++
            }
        }
        intent.removeExtra(EXTRA_LAUNCH_MODE)
    }

    private fun startSharedUriCopy(sharedUri: Uri) {
        pendingIncomingUri = sharedUri
        val appContext = applicationContext
        lifecycleScope.launch {
            val safeUri =
                withContext(Dispatchers.IO) {
                    copySharedUriToCache(appContext, sharedUri)
                }
            pendingIncomingUri = null
            if (safeUri != null) {
                pendingSharedUri = safeUri
                launchDestination = SplitLedgerDestination.SCAN_SPLIT
                launchEventToken++
            } else {
                pendingSharedError = getString(R.string.error_shared_receipt_too_large)
            }
        }
    }

    private fun copySharedUriToCache(
        appContext: Context,
        uri: Uri,
    ): Uri? = runCatching {
        val mime = appContext.contentResolver.getType(uri)?.lowercase().orEmpty()
        val isPdf = mime.contains("pdf") || uri.toString().lowercase().endsWith(".pdf")
        val ext = if (isPdf) "pdf" else "jpg"
        val dir = File(appContext.cacheDir, "shared").apply { mkdirs() }
        ReceiptBitmapUtils.pruneOldFiles(dir)
        val outFile = File(dir, "shared-${System.currentTimeMillis()}-${sharedFileSeq.incrementAndGet()}.$ext")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(8 * 1024)
            var copied = 0
            FileOutputStream(outFile).use { output ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    copied += read
                    if (copied > MAX_SHARED_BYTES) {
                        outFile.delete()
                        return@runCatching null
                    }
                    output.write(buffer, 0, read)
                }
            }
        } ?: return@runCatching null
        Uri.fromFile(outFile)
    }.getOrNull()

    companion object {
        const val EXTRA_LAUNCH_MODE = "extra_launch_mode"
        const val MODE_SCAN_RECEIPT = "scan_receipt"
        const val MODE_ADD_EXPENSE = "add_expense"
        const val MODE_SETTLE = "settle"
        const val MODE_SETTINGS = "settings"
        private const val MAX_SHARED_BYTES = 25 * 1024 * 1024
        private const val KEY_LAUNCH_DEST = "state_launch_dest"
        private const val KEY_LAUNCH_ADD = "state_launch_add"
        private const val KEY_LAUNCH_TOKEN = "state_launch_token"
        private const val KEY_ADD_TOKEN = "state_add_token"
        private const val KEY_SHARED_URI = "state_shared_uri"
        private const val KEY_PENDING_INCOMING_URI = "state_pending_incoming_uri"
        private val sharedFileSeq = AtomicInteger(0)
    }
}
