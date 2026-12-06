package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.RotatingQrEngine
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.data.repository.GymAiRepository
import com.example.data.repository.GymRepository
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.components.CopperSurfaceCard
import com.example.ui.components.DigitalInvoiceDialog
import com.example.ui.screens.AiAndMapsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.PassAndPlansScreen
import com.example.ui.screens.TrainAndFuelScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.GymverseTheme
import com.example.ui.viewmodel.GymViewModel
import com.example.ui.viewmodel.WorkspaceBundle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
)

private const val ROUTE_HOME = "home"
private const val ROUTE_PASS = "pass"
private const val ROUTE_TRAIN = "train"
private const val ROUTE_AI = "ai"
private const val ROUTE_WORKSPACE = "workspace"

private val navDestinations = listOf(
    NavDestination(ROUTE_HOME, R.string.nav_home, Icons.Default.Home, "nav_home"),
    NavDestination(ROUTE_PASS, R.string.nav_pass, Icons.Default.QrCode2, "nav_pass"),
    NavDestination(ROUTE_TRAIN, R.string.nav_train, Icons.Default.FitnessCenter, "nav_train"),
    NavDestination(ROUTE_AI, R.string.nav_ai, Icons.Default.AutoAwesome, "nav_ai"),
    NavDestination(ROUTE_WORKSPACE, R.string.nav_workspace, Icons.Default.AdminPanelSettings, "nav_workspace"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase & App Check synchronously before any Firebase SDK or ViewModel call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            LaunchedEffect(Unit) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope,
                )
            }

            val signedInUser = currentUser
            if (signedInUser == null) {
                GymverseTheme(darkTheme = true) {
                    AuthScreen(onAuthSuccess = {})
                }
            } else {
                key(signedInUser.uid) {
                    val appContext = context.applicationContext
                    val gymViewModel: GymViewModel = viewModel(
                        key = signedInUser.uid,
                        factory = viewModelFactory {
                            initializer {
                                GymViewModel(
                                    repository = GymRepository(appContext),
                                    aiRepository = GymAiRepository(),
                                    currentUserId = signedInUser.uid,
                                    displayName = signedInUser.displayName ?: "Member",
                                    email = signedInUser.email ?: "",
                                )
                            }
                        },
                    )
                    AuthenticatedGymApp(
                        userId = signedInUser.uid,
                        viewModel = gymViewModel,
                        onSignOut = {
                            signOut(credentialManager = credentialManager, scope = scope)
                        },
                    )
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
private fun AuthenticatedGymApp(
    userId: String,
    viewModel: GymViewModel,
    onSignOut: () -> Unit,
) {
    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val latestReceipt by viewModel.latestReceipt.collectAsStateWithLifecycle()
    val deepPlannerState by viewModel.deepPlannerState.collectAsStateWithLifecycle()
    val mapsSearchState by viewModel.mapsSearchState.collectAsStateWithLifecycle()
    val visionState by viewModel.visionState.collectAsStateWithLifecycle()
    val ownerInsightsState by viewModel.ownerInsightsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val bundle = (workspaceState as? UiState.Success<WorkspaceBundle>)?.data
    val darkTheme = bundle?.profile?.darkThemeEnabled ?: true

    GymverseTheme(darkTheme = darkTheme) {
        val snackbarHostState = remember { SnackbarHostState() }
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

        LaunchedEffect(actionBanner) {
            actionBanner?.let { banner ->
                snackbarHostState.showSnackbar(banner.message)
                viewModel.dismissBanner()
            }
        }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(Modifier.height(12.dp))
                            navDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when (val state = workspaceState) {
                            UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        "Loading Gymverse workspace...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            is UiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CopperSurfaceCard(modifier = Modifier.widthIn(max = 500.dp)) {
                                        Text(
                                            "Workspace Unavailable",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(Modifier.height(12.dp))
                                        Button(onClick = onSignOut) {
                                            Text(stringResource(R.string.sign_out))
                                        }
                                    }
                                }
                            }

                            is UiState.Success -> {
                                val data = state.data
                                NavHost(
                                    navController = navController,
                                    startDestination = ROUTE_HOME,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 960.dp)
                                        .fillMaxHeight(),
                                ) {
                                    composable(ROUTE_HOME) {
                                        CustomerHomeScreen(
                                            bundle = data,
                                            onSelectTenant = viewModel::selectTenant,
                                            onSelectBranch = viewModel::selectBranch,
                                            onNavigateToPass = { navigateTopLevel(ROUTE_PASS) },
                                            onNavigateToTrain = { navigateTopLevel(ROUTE_TRAIN) },
                                            onNavigateToAi = { navigateTopLevel(ROUTE_AI) },
                                            onSubmitSupport = { category, title, message, rating ->
                                                val tId = data.activeTenant?.id ?: return@CustomerHomeScreen
                                                viewModel.submitSupport(tId, category, title, message, rating)
                                            },
                                        )
                                    }

                                    composable(ROUTE_PASS) {
                                        PassAndPlansScreen(
                                            bundle = data,
                                            userId = userId,
                                            isBusy = isBusy,
                                            onQrCheckIn = { payload ->
                                                val tenant = data.activeTenant ?: return@PassAndPlansScreen
                                                val branch = data.activeBranch ?: return@PassAndPlansScreen
                                                viewModel.performQrCheckIn(
                                                    qrPayload = payload,
                                                    tenantId = tenant.id,
                                                    branch = branch,
                                                    membership = data.activeMembership,
                                                    recentAttendance = data.attendance,
                                                    method = "QR_PASS",
                                                )
                                            },
                                            onCheckOut = viewModel::checkOut,
                                            onCheckoutPlan = { plan, coupon, method, simulateFail ->
                                                val tenant = data.activeTenant ?: return@PassAndPlansScreen
                                                val branch = data.activeBranch ?: return@PassAndPlansScreen
                                                viewModel.checkoutWithRazorpaySandbox(
                                                    tenant = tenant,
                                                    branch = branch,
                                                    plan = plan,
                                                    couponCode = coupon,
                                                    paymentMethod = method,
                                                    simulateFailure = simulateFail,
                                                    existingActiveMembership = data.activeMembership,
                                                )
                                            },
                                            onUpdateMembershipStatus = viewModel::updateMembershipStatus,
                                            onRefundPayment = viewModel::refundPayment,
                                        )
                                    }

                                    composable(ROUTE_TRAIN) {
                                        TrainAndFuelScreen(
                                            bundle = data,
                                            onBookSession = { session ->
                                                viewModel.bookSession(session, data.bookings)
                                            },
                                            onCancelBooking = viewModel::cancelBooking,
                                            onLogWorkout = viewModel::logWorkout,
                                            onLogNutrition = viewModel::logNutrition,
                                        )
                                    }

                                    composable(ROUTE_AI) {
                                        AiAndMapsScreen(
                                            bundle = data,
                                            deepPlannerState = deepPlannerState,
                                            mapsSearchState = mapsSearchState,
                                            visionState = visionState,
                                            onRunDeepPlanner = { prompt ->
                                                viewModel.runDeepWorkoutNutritionPlanner(prompt, data)
                                            },
                                            onRunMapsSearch = viewModel::runMapsFitnessSearch,
                                            onAnalyzePhoto = viewModel::analyzePhoto,
                                        )
                                    }

                                    composable(ROUTE_WORKSPACE) {
                                        WorkspaceScreen(
                                            bundle = data,
                                            ownerInsightsState = ownerInsightsState,
                                            isBusy = isBusy,
                                            onSwitchRole = viewModel::switchRole,
                                            onToggleTheme = viewModel::toggleDarkTheme,
                                            onSelectTenant = viewModel::selectTenant,
                                            onCreateTenant = viewModel::createTenant,
                                            onCreateBranch = { name, addr, city, hours, cap, mgr ->
                                                val tId = data.activeTenant?.id ?: return@WorkspaceScreen
                                                viewModel.createBranch(tId, name, addr, city, hours, cap, mgr)
                                            },
                                            onCreatePlan = { name, tier, price, days, multi, desc ->
                                                val tId = data.activeTenant?.id ?: return@WorkspaceScreen
                                                viewModel.createPlan(tId, name, tier, price, days, multi, desc)
                                            },
                                            onAddStaff = { fullName, roleTitle, specialty ->
                                                val tId = data.activeTenant?.id ?: return@WorkspaceScreen
                                                val br = data.activeBranch ?: return@WorkspaceScreen
                                                viewModel.addStaff(tId, fullName, roleTitle, br.id, br.name, specialty)
                                            },
                                            onAddMember = { fullName, phone, planName ->
                                                val tId = data.activeTenant?.id ?: return@WorkspaceScreen
                                                val br = data.activeBranch ?: return@WorkspaceScreen
                                                viewModel.addTenantMember(tId, fullName, phone, br.id, br.name, planName)
                                            },
                                            onUpdateTenantStatusAndTier = viewModel::updateTenantStatusAndTier,
                                            onManualReceptionCheckIn = {
                                                val tenant = data.activeTenant ?: return@WorkspaceScreen
                                                val branch = data.activeBranch ?: return@WorkspaceScreen
                                                val token = RotatingQrEngine.currentToken(userId, tenant.id, branch.id)
                                                viewModel.performQrCheckIn(
                                                    qrPayload = token.payload,
                                                    tenantId = tenant.id,
                                                    branch = branch,
                                                    membership = data.activeMembership,
                                                    recentAttendance = data.attendance,
                                                    method = "MANUAL_RECEPTION",
                                                )
                                            },
                                            onRunOwnerInsights = { q ->
                                                viewModel.runOwnerOpsInsights(data, q)
                                            },
                                            onSignOut = onSignOut,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            latestReceipt?.let { receipt ->
                DigitalInvoiceDialog(
                    receipt = receipt,
                    onDismiss = viewModel::dismissReceipt,
                )
            }
        }
    }
}
