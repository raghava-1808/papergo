package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.data.PaprGoRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.resetAuthSession
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactVerificationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MerchantScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PrintStudioScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShopsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.CardWhite
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PaprGoTheme
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PaprGoViewModel
import com.example.ui.viewmodel.PrintAiViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class CustomerTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    SHOPS("shops", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    PRINT("print", Icons.Filled.Print, Icons.Outlined.Print),
    ORDERS("orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    PROFILE("profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            PaprGoTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("paprgo_onboarding_prefs", Context.MODE_PRIVATE)
    }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var resetCompleted by remember {
        mutableStateOf(prefs.getBoolean("reset_contact_history_v3", false))
    }

    LaunchedEffect(Unit) {
        val credManager = CredentialManager.create(context)
        if (!prefs.getBoolean("reset_contact_history_v3", false)) {
            resetAuthSession(credManager)
            prefs.edit()
                .putBoolean("reset_contact_history_v3", true)
                .putBoolean("onboarding_completed_v3", false)
                .apply()
            resetCompleted = true
        } else if (auth.currentUser == null && prefs.getBoolean("onboarding_completed_v3", false)) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    Crossfade(
        targetState = (showSplash || !resetCompleted) to currentUser,
        animationSpec = tween(durationMillis = 350),
        label = "app_root_transition"
    ) { (isSplash, user) ->
        if (isSplash) {
            SplashScreen(onSplashComplete = { showSplash = false })
        } else if (user == null) {
            AuthScreen(onAuthSuccess = {})
        } else {
            val uid = user.uid
            key(uid) {
                val viewModel: PaprGoViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            PaprGoViewModel(PaprGoRepository(db), uid)
                        }
                    }
                )
                PaprGoMainShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun PaprGoMainShell(viewModel: PaprGoViewModel) {
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val addressesState by viewModel.addresses.collectAsStateWithLifecycle()
    val ordersState by viewModel.orders.collectAsStateWithLifecycle()
    val favouritesState by viewModel.favourites.collectAsStateWithLifecycle()
    val machinesState by viewModel.machines.collectAsStateWithLifecycle()
    val racksState by viewModel.racks.collectAsStateWithLifecycle()
    val ticketsState by viewModel.supportTickets.collectAsStateWithLifecycle()
    val deletionLogsState by viewModel.deletionLogs.collectAsStateWithLifecycle()
    val myMerchantShopsState by viewModel.myMerchantShops.collectAsStateWithLifecycle()
    val allShops by viewModel.allShops.collectAsStateWithLifecycle()
    val filteredShops by viewModel.filteredShops.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val printSpec by viewModel.printSpec.collectAsStateWithLifecycle()
    val selectedShopId by viewModel.selectedShopId.collectAsStateWithLifecycle()
    val workspaceMode by viewModel.workspaceMode.collectAsStateWithLifecycle()

    var currentTabName by rememberSaveable { mutableStateOf(CustomerTab.HOME.name) }
    var selectedOrderId by rememberSaveable { mutableStateOf<String?>(null) }
    val currentTab = CustomerTab.entries.firstOrNull { it.name == currentTabName } ?: CustomerTab.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val favourites = (favouritesState as? UiState.Success)?.data ?: emptyList()
    val favIds = favourites.map { it.shopId }.toSet()
    val machines = (machinesState as? UiState.Success)?.data ?: emptyList()
    val racks = (racksState as? UiState.Success)?.data ?: emptyList()
    val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()
    val deletionLogs = (deletionLogsState as? UiState.Success)?.data ?: emptyList()
    val myMerchantShops = (myMerchantShopsState as? UiState.Success)?.data ?: emptyList()
    val profile = (profileState as? UiState.Success)?.data
    val userName = profile?.fullName ?: "PaprGo User"
    val subscriptionPlan = profile?.subscriptionPlan ?: "FREE"

    val shellContext = LocalContext.current
    val onboardingPrefs = remember(shellContext) {
        shellContext.applicationContext.getSharedPreferences("paprgo_onboarding_prefs", Context.MODE_PRIVATE)
    }
    var remoteHistoryCleared by remember(viewModel.currentUserId) {
        mutableStateOf(onboardingPrefs.getBoolean("wiped_remote_contact_v3_${viewModel.currentUserId}", false))
    }
    LaunchedEffect(viewModel.currentUserId) {
        if (!remoteHistoryCleared) {
            viewModel.wipePreviousContactHistory {
                onboardingPrefs.edit()
                    .putBoolean("wiped_remote_contact_v3_${viewModel.currentUserId}", true)
                    .apply()
                remoteHistoryCleared = true
            }
        }
    }

    if (!remoteHistoryCleared || profileState is UiState.Loading || (profileState is UiState.Success && profile == null)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NavyPrimary)
        }
        return
    }

    val needsContactVerification = profile != null && (
        profile.email.isBlank() ||
            profile.phone.isBlank() ||
            (!profile.emailVerified && !profile.phoneVerified)
        )
    if (needsContactVerification) {
        ContactVerificationScreen(
            profile = profile,
            onCompleteVerification = { email, emailVerified, phone, phoneVerified ->
                viewModel.completeContactVerification(
                    email = email,
                    emailVerified = emailVerified,
                    phone = phone,
                    phoneVerified = phoneVerified,
                    onComplete = {
                        onboardingPrefs.edit().putBoolean("onboarding_completed_v3", true).apply()
                    }
                )
            }
        )
        return
    }

    val tabLabel: (CustomerTab) -> String = { tab ->
        when (tab) {
            CustomerTab.HOME -> strings.navHome
            CustomerTab.SHOPS -> strings.navShops
            CustomerTab.PRINT -> strings.navPrint
            CustomerTab.ORDERS -> strings.navOrders
            CustomerTab.PROFILE -> strings.navProfile
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = SurfaceBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (workspaceMode == WorkspaceMode.CUSTOMER) {
                BoxWithConstraints {
                    if (maxWidth < 720.dp) {
                        NavigationBar(
                            containerColor = CardWhite,
                            tonalElevation = 4.dp
                        ) {
                            CustomerTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab != CustomerTab.ORDERS) selectedOrderId = null
                                        currentTabName = tab.name
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NavyPrimary,
                                        selectedTextColor = NavyPrimary,
                                        indicatorColor = ActionOrangeSoft,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val useRail = workspaceMode == WorkspaceMode.CUSTOMER && maxWidth >= 720.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CardWhite
                    ) {
                        CustomerTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab != CustomerTab.ORDERS) selectedOrderId = null
                                    currentTabName = tab.name
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyPrimary,
                                    selectedTextColor = NavyPrimary,
                                    indicatorColor = ActionOrangeSoft
                                )
                            )
                        }
                    }
                }

                when (workspaceMode) {
                    WorkspaceMode.MERCHANT -> {
                        MerchantScreen(
                            orders = orders,
                            machines = machines,
                            racks = racks,
                            myShops = myMerchantShops,
                            onUpdateOrderStatus = viewModel::updateOrderStatus,
                            onAddMachine = viewModel::addMerchantMachine,
                            onToggleMachineStatus = viewModel::toggleMachineStatus,
                            onAddRack = viewModel::addRackCompartment,
                            onUpdateRackStatus = viewModel::updateRackStatus,
                            onRegisterShop = viewModel::registerMerchantShop,
                            onExitMerchantMode = { viewModel.setWorkspaceMode(WorkspaceMode.CUSTOMER) }
                        )
                    }
                    WorkspaceMode.ADMIN -> {
                        AdminScreen(
                            shops = allShops,
                            orders = orders,
                            tickets = tickets,
                            deletionLogs = deletionLogs,
                            onVerifyShop = viewModel::verifyShopAsAdmin,
                            onExitAdminMode = { viewModel.setWorkspaceMode(WorkspaceMode.CUSTOMER) }
                        )
                    }
                    WorkspaceMode.CUSTOMER -> {
                        when (currentTab) {
                            CustomerTab.HOME -> {
                                HomeScreen(
                                    strings = strings,
                                    userName = userName,
                                    subscriptionPlan = subscriptionPlan,
                                    location = location,
                                    shops = filteredShops,
                                    favouriteShopIds = favIds,
                                    savedAddresses = addresses,
                                    recentOrders = orders,
                                    onLocationSelected = viewModel::setLocation,
                                    onSearchQuery = { q ->
                                        viewModel.updateFilter { it.copy(query = q) }
                                        currentTabName = CustomerTab.SHOPS.name
                                    },
                                    onServiceSelected = { svc ->
                                        viewModel.updateFilter { it.copy(serviceFilter = svc) }
                                        currentTabName = CustomerTab.SHOPS.name
                                    },
                                    onShopClick = { shop ->
                                        viewModel.selectShop(shop.id)
                                        currentTabName = CustomerTab.PRINT.name
                                    },
                                    onToggleFavourite = viewModel::toggleFavourite,
                                    onQuickUploadClick = { currentTabName = CustomerTab.PRINT.name },
                                    onOrderClick = { order ->
                                        selectedOrderId = order.id
                                        currentTabName = CustomerTab.ORDERS.name
                                    },
                                    onOpenSupport = { currentTabName = CustomerTab.PROFILE.name },
                                    onOpenProfile = { currentTabName = CustomerTab.PROFILE.name }
                                )
                            }
                            CustomerTab.SHOPS -> {
                                ShopsScreen(
                                    location = location,
                                    filterState = filterState,
                                    shops = filteredShops,
                                    favouriteShopIds = favIds,
                                    onUpdateFilter = viewModel::updateFilter,
                                    onToggleFavourite = viewModel::toggleFavourite,
                                    onPrintAtShop = { shop ->
                                        viewModel.selectShop(shop.id)
                                        currentTabName = CustomerTab.PRINT.name
                                    }
                                )
                            }
                            CustomerTab.PRINT -> {
                                val aiViewModel: PrintAiViewModel = viewModel()
                                PrintStudioScreen(
                                    strings = strings,
                                    shops = allShops,
                                    selectedShopId = selectedShopId,
                                    spec = printSpec,
                                    subscriptionPlan = subscriptionPlan,
                                    aiViewModel = aiViewModel,
                                    onSelectShop = viewModel::selectShop,
                                    onUpdateSpec = viewModel::updatePrintSpec,
                                    onPlaceOrder = viewModel::placePrintOrder,
                                    onOrderPlacedNavigate = { created ->
                                        selectedOrderId = created.id
                                        currentTabName = CustomerTab.ORDERS.name
                                    }
                                )
                            }
                            CustomerTab.ORDERS -> {
                                OrdersScreen(
                                    ordersState = ordersState,
                                    selectedOrderId = selectedOrderId,
                                    onSelectOrder = { selectedOrderId = it },
                                    onCancelOrder = { order ->
                                        viewModel.updateOrderStatus(order, "CANCELLED", null, "Cancelled by customer")
                                    },
                                    onTriggerDeletion = viewModel::trigger30MinDocumentDeletion,
                                    onSubmitReview = viewModel::submitShopReview,
                                    onReorder = { shopId, spec ->
                                        viewModel.selectShop(shopId)
                                        viewModel.updatePrintSpec { spec }
                                        currentTabName = CustomerTab.PRINT.name
                                    },
                                    onGoToUpload = { currentTabName = CustomerTab.PRINT.name }
                                )
                            }
                            CustomerTab.PROFILE -> {
                                ProfileScreen(
                                    profileState = profileState,
                                    addresses = addresses,
                                    favourites = favourites,
                                    tickets = tickets,
                                    deletionLogs = deletionLogs,
                                    workspaceMode = workspaceMode,
                                    onSwitchWorkspaceMode = viewModel::setWorkspaceMode,
                                    onSetLanguage = viewModel::setLanguage,
                                    onVerifyPhone = viewModel::verifyPhoneNumber,
                                    onUpdateSubscription = viewModel::updateSubscriptionPlan,
                                    onSaveAddress = viewModel::saveAddress,
                                    onDeleteAddress = viewModel::deleteAddress,
                                    onSubmitSupportTicket = viewModel::submitSupportTicket
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
