package io.appfactory.splitledger.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.splitledger.AppContainer
import io.appfactory.splitledger.platform.AppTier
import io.appfactory.splitledger.ui.components.ProPreviewBottomSheet
import io.appfactory.splitledger.ui.screens.budgets.BudgetsVaultScreen
import io.appfactory.splitledger.ui.screens.budgets.BudgetsVaultViewModel
import io.appfactory.splitledger.ui.screens.ledger.LedgerScreen
import io.appfactory.splitledger.ui.screens.ledger.LedgerViewModel
import io.appfactory.splitledger.ui.screens.settings.SettingsScreen
import io.appfactory.splitledger.ui.screens.settings.SettingsViewModel
import io.appfactory.splitledger.ui.screens.split.SplitScanScreen
import io.appfactory.splitledger.ui.screens.split.SplitScanViewModel
import kotlinx.coroutines.launch

@Composable
fun AppRoot(
    appContainer: AppContainer? = null,
    isExpandedWidth: Boolean = false,
    initialDestination: SplitLedgerDestination = SplitLedgerDestination.LEDGER,
    launchAddExpenseOnStart: Boolean = false,
    pendingSharedUri: Uri? = null,
    onConsumedSharedUri: () -> Unit = {},
    launchEventToken: Int = 0,
    addExpenseEventToken: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = remember(appContainer) { appContainer ?: AppContainer(context.applicationContext) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val currentTier by container.entitlementRepository.tier.collectAsStateWithLifecycle()
    var showProSheet by rememberSaveable { mutableStateOf(false) }
    val openAddExpenseTrigger =
        if (addExpenseEventToken > 0) {
            addExpenseEventToken
        } else if (launchAddExpenseOnStart) {
            1
        } else {
            0
        }

    if (showProSheet) {
        ProPreviewBottomSheet(
            currentTier = currentTier,
            isBillingLive = container.entitlementRepository.isBillingLive,
            onToggleTier = { nextTier: AppTier ->
                scope.launch { container.entitlementRepository.setPreviewTier(nextTier) }
            },
            onDismiss = { showProSheet = false },
        )
    }

    AppScaffoldContent(
        container = container,
        navController = navController,
        snackbarHostState = snackbarHostState,
        isExpandedWidth = isExpandedWidth,
        initialDestination = initialDestination,
        launchEventToken = launchEventToken,
        openAddExpenseTrigger = openAddExpenseTrigger,
        pendingSharedUri = pendingSharedUri,
        onConsumedSharedUri = onConsumedSharedUri,
        onOpenProSheet = { showProSheet = true },
        modifier = modifier,
    )
}

@Composable
private fun AppScaffoldContent(
    container: AppContainer,
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    isExpandedWidth: Boolean,
    initialDestination: SplitLedgerDestination,
    launchEventToken: Int,
    openAddExpenseTrigger: Int,
    pendingSharedUri: Uri?,
    onConsumedSharedUri: () -> Unit,
    onOpenProSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: SplitLedgerDestination.LEDGER.route
    val navigateTo: (SplitLedgerDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isExpandedWidth) {
                SplitLedgerBottomBar(currentRoute = currentRoute, onNavigate = navigateTo)
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (isExpandedWidth) {
                SplitLedgerNavRail(currentRoute = currentRoute, onNavigate = navigateTo)
            }
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                AppNavHostBody(
                    container = container,
                    navController = navController,
                    snackbarHostState = snackbarHostState,
                    isExpandedWidth = isExpandedWidth,
                    initialDestination = initialDestination,
                    launchEventToken = launchEventToken,
                    openAddExpenseTrigger = openAddExpenseTrigger,
                    pendingSharedUri = pendingSharedUri,
                    onConsumedSharedUri = onConsumedSharedUri,
                    navigateTo = navigateTo,
                    onOpenProSheet = onOpenProSheet,
                )
            }
        }
    }
}

@Composable
private fun SplitLedgerBottomBar(
    currentRoute: String,
    onNavigate: (SplitLedgerDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        SplitLedgerDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                        contentDescription = dest.label,
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun SplitLedgerNavRail(
    currentRoute: String,
    onNavigate: (SplitLedgerDestination) -> Unit,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        SplitLedgerDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                        contentDescription = dest.label,
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

private data class SplitLedgerViewModels(
    val ledgerVm: LedgerViewModel,
    val splitVm: SplitScanViewModel,
    val budgetsVm: BudgetsVaultViewModel,
    val settingsVm: SettingsViewModel,
)

@Composable
private fun rememberSplitLedgerViewModels(container: AppContainer): SplitLedgerViewModels {
    val ledgerVm: LedgerViewModel =
        viewModel(
            factory =
            LedgerViewModel.Factory(
                container.ledgerRepository,
                container.entitlementRepository,
                container.accountAuthRepository,
            ),
        )
    val splitVm: SplitScanViewModel =
        viewModel(
            factory =
            SplitScanViewModel.Factory(
                container.ledgerRepository,
                container.entitlementRepository,
                container.receiptOcrEngine,
            ),
        )
    val budgetsVm: BudgetsVaultViewModel =
        viewModel(
            factory =
            BudgetsVaultViewModel.Factory(
                container.ledgerRepository,
                container.entitlementRepository,
                container.receiptOcrEngine,
            ),
        )
    val settingsVm: SettingsViewModel =
        viewModel(
            factory =
            SettingsViewModel.Factory(
                container.ledgerRepository,
                container.entitlementRepository,
                container.accountAuthRepository,
                container.cloudSyncRepository,
            ),
        )
    return SplitLedgerViewModels(ledgerVm, splitVm, budgetsVm, settingsVm)
}

@Composable
private fun AppNavHostBody(
    container: AppContainer,
    navController: NavHostController,
    snackbarHostState: SnackbarHostState,
    isExpandedWidth: Boolean,
    initialDestination: SplitLedgerDestination,
    launchEventToken: Int,
    openAddExpenseTrigger: Int,
    pendingSharedUri: Uri?,
    onConsumedSharedUri: () -> Unit,
    navigateTo: (SplitLedgerDestination) -> Unit,
    onOpenProSheet: () -> Unit,
) {
    val vms = rememberSplitLedgerViewModels(container)

    NavHost(navController = navController, startDestination = SplitLedgerDestination.LEDGER.route) {
        composable(SplitLedgerDestination.LEDGER.route) {
            LedgerScreen(
                viewModel = vms.ledgerVm,
                isExpandedWidth = isExpandedWidth,
                openAddExpenseTrigger = openAddExpenseTrigger,
                snackbarHostState = snackbarHostState,
                onNavigateToScanner = { navigateTo(SplitLedgerDestination.SCAN_SPLIT) },
                onNavigateToSettings = { navigateTo(SplitLedgerDestination.SETTINGS) },
            )
        }
        composable(SplitLedgerDestination.SCAN_SPLIT.route) {
            SplitScanScreen(
                viewModel = vms.splitVm,
                isExpandedWidth = isExpandedWidth,
                pendingSharedUri = pendingSharedUri,
                onConsumedSharedUri = onConsumedSharedUri,
                snackbarHostState = snackbarHostState,
                onSavedToLedger = { navigateTo(SplitLedgerDestination.LEDGER) },
                onOpenProPreviewSheet = onOpenProSheet,
            )
        }
        composable(SplitLedgerDestination.BUDGETS.route) {
            BudgetsVaultScreen(
                viewModel = vms.budgetsVm,
                snackbarHostState = snackbarHostState,
                onOpenProPreviewSheet = onOpenProSheet,
            )
        }
        composable(SplitLedgerDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = vms.settingsVm,
                snackbarHostState = snackbarHostState,
                onOpenProPreviewSheet = onOpenProSheet,
            )
        }
    }

    LaunchedEffect(navController, initialDestination, pendingSharedUri, launchEventToken) {
        val shouldNavigate =
            pendingSharedUri != null ||
                launchEventToken > 0 ||
                initialDestination != SplitLedgerDestination.LEDGER
        if (shouldNavigate) {
            val targetRoute =
                if (pendingSharedUri != null) SplitLedgerDestination.SCAN_SPLIT.route else initialDestination.route
            navController.navigate(targetRoute) {
                popUpTo(SplitLedgerDestination.LEDGER.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
}
