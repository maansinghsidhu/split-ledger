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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.splitledger.AppContainer
import io.appfactory.splitledger.ui.screens.auth.AuthScreen
import io.appfactory.splitledger.ui.screens.budgets.BudgetsVaultScreen
import io.appfactory.splitledger.ui.screens.budgets.BudgetsVaultViewModel
import io.appfactory.splitledger.ui.screens.ledger.LedgerScreen
import io.appfactory.splitledger.ui.screens.ledger.LedgerViewModel
import io.appfactory.splitledger.ui.screens.settings.PrivacyPolicySheet
import io.appfactory.splitledger.ui.screens.settings.SettingsAuthAction
import io.appfactory.splitledger.ui.screens.settings.SettingsScreen
import io.appfactory.splitledger.ui.screens.settings.SettingsViewModel
import io.appfactory.splitledger.ui.screens.settings.TermsOfServiceSheet
import io.appfactory.splitledger.ui.screens.settings.clearStatusMessage
import io.appfactory.splitledger.ui.screens.split.SplitScanScreen
import io.appfactory.splitledger.ui.screens.split.SplitScanViewModel
import io.appfactory.splitledger.ui.screens.subscription.SubscriptionScreen

const val AUTH_ROUTE = "auth"
const val SUBSCRIPTION_ROUTE = "subscription"

private val TOP_LEVEL_ROUTES = SplitLedgerDestination.entries.map { it.route }.toSet()

@Composable
fun AppRoot(
    appContainer: AppContainer? = null,
    isExpandedWidth: Boolean = false,
    initialDestination: SplitLedgerDestination = SplitLedgerDestination.LEDGER,
    launchAddExpenseOnStart: Boolean = false,
    pendingSharedUri: Uri? = null,
    pendingSharedError: String? = null,
    onConsumedSharedUri: () -> Unit = {},
    onConsumedSharedError: () -> Unit = {},
    onConsumedLaunchEvent: () -> Unit = {},
    onConsumedAddExpense: () -> Unit = {},
    launchEventToken: Int = 0,
    addExpenseEventToken: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = remember(appContainer) { appContainer ?: AppContainer(context.applicationContext) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val openAddExpenseTrigger =
        when {
            addExpenseEventToken > 0 -> addExpenseEventToken
            launchAddExpenseOnStart -> 1
            else -> 0
        }

    LaunchedEffect(pendingSharedError) {
        val msg = pendingSharedError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onConsumedSharedError()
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
        onConsumedLaunchEvent = onConsumedLaunchEvent,
        onConsumedAddExpense = onConsumedAddExpense,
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
    onConsumedLaunchEvent: () -> Unit,
    onConsumedAddExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: SplitLedgerDestination.LEDGER.route
    val showChromeNavigation = currentRoute in TOP_LEVEL_ROUTES

    val navigateTo: (SplitLedgerDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openSubscription: () -> Unit = {
        navController.navigate(SUBSCRIPTION_ROUTE) { launchSingleTop = true }
    }
    val openAuth: () -> Unit = {
        navController.navigate(AUTH_ROUTE) { launchSingleTop = true }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isExpandedWidth && showChromeNavigation) {
                SplitLedgerBottomBar(currentRoute = currentRoute, onNavigate = navigateTo)
            }
        },
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (isExpandedWidth && showChromeNavigation) {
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
                    onConsumedLaunchEvent = onConsumedLaunchEvent,
                    onConsumedAddExpense = onConsumedAddExpense,
                    navigateTo = navigateTo,
                    onOpenSubscription = openSubscription,
                    onOpenAuth = openAuth,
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
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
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
            val label = stringResource(dest.labelRes)
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.icon,
                        contentDescription = label,
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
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
    onConsumedLaunchEvent: () -> Unit,
    onConsumedAddExpense: () -> Unit,
    navigateTo: (SplitLedgerDestination) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAuth: () -> Unit,
) {
    val vms = rememberSplitLedgerViewModels(container)
    val settingsState by vms.settingsVm.uiState.collectAsStateWithLifecycle()
    var showPrivacySheet by rememberSaveable { mutableStateOf(false) }
    var showTermsSheet by rememberSaveable { mutableStateOf(false) }

    if (showPrivacySheet) {
        PrivacyPolicySheet(
            isFossFlavor = settingsState.isFossFlavor,
            onDismiss = { showPrivacySheet = false },
        )
    }
    if (showTermsSheet) {
        TermsOfServiceSheet(onDismiss = { showTermsSheet = false })
    }

    NavHost(navController = navController, startDestination = SplitLedgerDestination.LEDGER.route) {
        composable(SplitLedgerDestination.LEDGER.route) {
            LedgerScreen(
                viewModel = vms.ledgerVm,
                isExpandedWidth = isExpandedWidth,
                openAddExpenseTrigger = openAddExpenseTrigger,
                onConsumedAddExpense = onConsumedAddExpense,
                snackbarHostState = snackbarHostState,
                onNavigateToScanner = { navigateTo(SplitLedgerDestination.SCAN_SPLIT) },
                onNavigateToSettings = {
                    if (settingsState.isFossFlavor) {
                        navigateTo(SplitLedgerDestination.SETTINGS)
                    } else {
                        onOpenAuth()
                    }
                },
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
                onOpenProPreviewSheet = onOpenSubscription,
            )
        }
        composable(SplitLedgerDestination.BUDGETS.route) {
            BudgetsVaultScreen(
                viewModel = vms.budgetsVm,
                snackbarHostState = snackbarHostState,
                onOpenProPreviewSheet = onOpenSubscription,
            )
        }
        composable(SplitLedgerDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = vms.settingsVm,
                snackbarHostState = snackbarHostState,
                onOpenProPreviewSheet = onOpenSubscription,
                onOpenAuthScreen = onOpenAuth,
                onOpenPrivacyPolicy = { showPrivacySheet = true },
                onOpenTermsOfService = { showTermsSheet = true },
            )
        }
        registerSecondaryRoutes(
            navController = navController,
            settingsVm = vms.settingsVm,
            onShowPrivacySheet = { showPrivacySheet = true },
            onShowTermsSheet = { showTermsSheet = true },
        )
    }

    AppLaunchNavigationEffect(
        navController = navController,
        initialDestination = initialDestination,
        pendingSharedUri = pendingSharedUri,
        launchEventToken = launchEventToken,
        onConsumedLaunchEvent = onConsumedLaunchEvent,
    )
}

@Composable
private fun AppLaunchNavigationEffect(
    navController: NavHostController,
    initialDestination: SplitLedgerDestination,
    pendingSharedUri: Uri?,
    launchEventToken: Int,
    onConsumedLaunchEvent: () -> Unit,
) {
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
            if (launchEventToken > 0) {
                onConsumedLaunchEvent()
            }
        }
    }
}

private fun NavGraphBuilder.registerSecondaryRoutes(
    navController: NavHostController,
    settingsVm: SettingsViewModel,
    onShowPrivacySheet: () -> Unit,
    onShowTermsSheet: () -> Unit,
) {
    composable(AUTH_ROUTE) {
        val secondarySettingsState by settingsVm.uiState.collectAsStateWithLifecycle()
        AuthScreen(
            authState = secondarySettingsState.authState,
            capabilities = secondarySettingsState.authCapabilities,
            isFossFlavor = secondarySettingsState.isFossFlavor,
            authBusy = secondarySettingsState.authBusy,
            authErrorMessage = secondarySettingsState.authErrorMessage,
            statusMessage = secondarySettingsState.statusMessage,
            statusText = secondarySettingsState.statusText,
            onClearStatus = settingsVm::clearStatusMessage,
            onClearAuthError = { settingsVm.onAuthAction(SettingsAuthAction.ClearAuthError) },
            onGoogleSignIn = { activity ->
                settingsVm.onAuthAction(SettingsAuthAction.SignInGoogle(activity))
            },
            onEmailSignIn = { email, password ->
                settingsVm.onAuthAction(SettingsAuthAction.SignInEmail(email, password))
            },
            onCreateAccount = { name, email, password ->
                settingsVm.onAuthAction(SettingsAuthAction.CreateAccount(name, email, password))
            },
            onSendPasswordReset = { email ->
                settingsVm.onAuthAction(SettingsAuthAction.SendPasswordReset(email))
            },
            onActivateLocalProfile = { name, email ->
                settingsVm.onAuthAction(SettingsAuthAction.SignInPreview(name, email))
            },
            onSignOut = { settingsVm.onAuthAction(SettingsAuthAction.SignOut) },
            onContinueOffline = { navController.popBackStack() },
        )
    }
    composable(SUBSCRIPTION_ROUTE) {
        val secondarySettingsState by settingsVm.uiState.collectAsStateWithLifecycle()
        SubscriptionScreen(
            currentTier = secondarySettingsState.tier,
            isBillingLive = secondarySettingsState.isBillingLive,
            isFossFlavor = secondarySettingsState.isFossFlavor,
            statusMessage = secondarySettingsState.statusMessage,
            statusText = secondarySettingsState.statusText,
            onClearStatus = settingsVm::clearStatusMessage,
            onSelectUpgradePlan = settingsVm::selectUpgradePlan,
            onTogglePreviewPro = settingsVm::toggleProPreview,
            onRestorePurchases = settingsVm::refreshPurchases,
            onOpenPrivacyPolicy = onShowPrivacySheet,
            onOpenTerms = onShowTermsSheet,
            onBack = { navController.popBackStack() },
        )
    }
}
