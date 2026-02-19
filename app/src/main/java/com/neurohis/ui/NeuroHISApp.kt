package com.neurohis.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.neurohis.data.repository.SyncRepository
import com.neurohis.security.ClinicalRole
import com.neurohis.security.Permission
import com.neurohis.security.RolePermissions
import com.neurohis.security.SessionManager
import com.neurohis.security.SessionState
import com.neurohis.security.AuthRepository
import com.neurohis.sync.NetworkMonitor
import com.neurohis.ui.admin.AdminHubScreen
import com.neurohis.ui.auth.LoginScreen
import com.neurohis.ui.auth.LoginViewModel
import com.neurohis.ui.billing.BillingHubScreen
import com.neurohis.ui.clinical.ClinicalHubScreen
import com.neurohis.ui.cockpit.CockpitScreen
import com.neurohis.ui.components.ConnectionStatus
import com.neurohis.ui.components.OfflineStatusBar
import com.neurohis.ui.components.OfflineStatusState
import com.neurohis.ui.components.SyncStatus
import com.neurohis.ui.dashboard.RoleDashboardScreen
import com.neurohis.ui.laboratory.LaboratoryScreen
import com.neurohis.ui.navigation.ClinicalRoute
import com.neurohis.ui.navigation.PatientRoute
import com.neurohis.ui.navigation.Screen
import com.neurohis.ui.patients.PatientDetailScreen
import com.neurohis.ui.patients.PatientListScreen
import com.neurohis.ui.patients.PatientRegistrationScreen
import com.neurohis.ui.vitals.VitalsFlowsheetScreen
import com.neurohis.ui.vitals.TriageScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for NeuroHIS App to access session state and sync status
 */
@HiltViewModel
class NeuroHISAppViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val syncRepository: SyncRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = sessionManager.sessionState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SessionState.LoggedOut
        )

    /**
     * Pending sync count from SyncRepository
     */
    val pendingSyncCount: StateFlow<Int> = syncRepository.getTotalPendingSyncCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    /**
     * Sync status state for OfflineStatusBar
     */
    private val _syncStatusState = MutableStateFlow(OfflineStatusState())
    val syncStatusState: StateFlow<OfflineStatusState> = _syncStatusState.asStateFlow()

    /**
     * Real-time network connectivity from ConnectivityManager
     */
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = networkMonitor.isCurrentlyOnline()
        )

    init {
        observeConnectivityAndSync()
    }

    private fun observeConnectivityAndSync() {
        viewModelScope.launch {
            combine(isOnline, pendingSyncCount) { online, count ->
                Pair(online, count)
            }.collect { (online, count) ->
                _syncStatusState.value = _syncStatusState.value.copy(
                    connectionStatus = if (online) ConnectionStatus.ONLINE else ConnectionStatus.OFFLINE,
                    pendingRecordCount = count,
                    syncStatus = when {
                        _syncStatusState.value.syncStatus == SyncStatus.SYNCING -> SyncStatus.SYNCING
                        _syncStatusState.value.syncStatus == SyncStatus.FAILED -> SyncStatus.FAILED
                        count > 0 -> SyncStatus.PENDING
                        else -> SyncStatus.IDLE
                    }
                )
            }
        }
    }

    /**
     * Trigger manual sync
     */
    fun triggerSync() {
        viewModelScope.launch {
            _syncStatusState.value = _syncStatusState.value.copy(
                syncStatus = SyncStatus.SYNCING
            )
            try {
                syncRepository.performFullSync()
                _syncStatusState.value = _syncStatusState.value.copy(
                    syncStatus = SyncStatus.SUCCESS
                )
            } catch (e: Exception) {
                _syncStatusState.value = _syncStatusState.value.copy(
                    syncStatus = SyncStatus.FAILED,
                    errorMessage = e.message
                )
            }
        }
    }

    /**
     * Retry failed sync
     */
    fun retrySync() {
        viewModelScope.launch {
            syncRepository.resetFailedSyncItems()
            triggerSync()
        }
    }

    /**
     * Logout current user
     */
    fun logout() {
        viewModelScope.launch {
            sessionManager.logout()
        }
    }
}

/**
 * NeuroHIS Main App Composable
 *
 * Implements the "Clinician Ecosystem" layout with role-based navigation:
 * - NURSE → Vitals Flowsheet as home
 * - DOCTOR → Clinical (Infinite Canvas) as home
 * - ADMIN → All screens visible
 * - Collapsible navigation rail on the left
 * - Main content area with three-panel cockpit
 */
@Composable
fun NeuroHISApp(
    navController: NavHostController = rememberNavController(),
    viewModel: NeuroHISAppViewModel = hiltViewModel()
) {
    val sessionState by viewModel.sessionState.collectAsState()
    val syncStatusState by viewModel.syncStatusState.collectAsState()

    // Show LoginScreen when not authenticated
    when (sessionState) {
        is SessionState.Active -> {
            AuthenticatedApp(
                sessionState = sessionState as SessionState.Active,
                syncStatusState = syncStatusState,
                navController = navController,
                viewModel = viewModel
            )
        }
        else -> {
            // Show login screen for LoggedOut, Expired, IdleLocked
            val loginViewModel: LoginViewModel = hiltViewModel()
            val loginUiState by loginViewModel.uiState.collectAsState()

            LoginScreen(
                onLogin = { username, password -> loginViewModel.login(username, password) },
                onBiometricLogin = { /* TODO: Biometric re-auth */ },
                isBiometricAvailable = false,
                isLoading = loginUiState.isLoading,
                errorMessage = loginUiState.errorMessage,
                onDemoLogin = { role -> loginViewModel.demoLogin(role) }
            )
        }
    }
}

/**
 * Main authenticated app content - shown only after successful login
 */
@Composable
private fun AuthenticatedApp(
    sessionState: SessionState.Active,
    syncStatusState: OfflineStatusState,
    navController: NavHostController,
    viewModel: NeuroHISAppViewModel
) {
    var isNavRailExpanded by remember { mutableStateOf(false) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val (currentRole, permissions, visibleScreens, homeScreen) = remember(sessionState) {
        val role = sessionState.role
        val perms = sessionState.permissions
        val screens = Screen.getScreensForRole(role, perms)
        val home = Screen.getHomeScreenForRole(role)
        RoleContext(role, perms, screens, home)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sync Status Bar at the top
        OfflineStatusBar(
            state = syncStatusState,
            onRetrySync = { viewModel.retrySync() }
        )

        // Main content row
        Row(modifier = Modifier.weight(1f)) {
        // Global Navigation Rail - filtered by role
        NavigationRail(
            isExpanded = isNavRailExpanded,
            onExpandToggle = { isNavRailExpanded = !isNavRailExpanded },
            currentRoute = currentRoute,
            visibleScreens = visibleScreens,
            currentRole = currentRole,
            onNavigate = { screen ->
                navController.navigate(screen.route) {
                    popUpTo(navController.graph.startDestinationId) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            onLogout = { viewModel.logout() }
        )

        // Main Content Area - role-based start destination
        NavHost(
            navController = navController,
            startDestination = homeScreen.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp)
        ) {
            // ========== ROLE-ADAPTIVE DASHBOARD ==========
            composable(Screen.Dashboard.route) {
                RoleDashboardScreen(
                    onNavigateToVitals = { navController.navigate(Screen.VitalsFlowsheet.route) },
                    onNavigateToTriage = { navController.navigate(Screen.Triage.route) },
                    onNavigateToPatients = { navController.navigate(PatientRoute.List.route) },
                    onNavigateToMAR = { navController.navigate(Screen.VitalsFlowsheet.route) }, // TODO: MAR screen
                    onNavigateToOrders = { navController.navigate(Screen.Laboratory.route) }, // TODO: Orders screen
                    onNavigateToCanvas = { navController.navigate(Screen.Clinical.route) },
                    onNavigateToPrescribing = { navController.navigate(Screen.Clinical.route) }, // Clinical has prescribing tab
                    onNavigateToResults = { navController.navigate(Screen.Laboratory.route) },
                    onNavigateToSchedule = { navController.navigate(Screen.Outpatient.route) },
                    onNavigateToSignatures = { navController.navigate(Screen.Clinical.route) },
                    onNavigateToSyncStatus = { navController.navigate("sync_status") }
                )
            }

            // ========== SYNC STATUS ==========
            composable("sync_status") {
                com.neurohis.ui.sync.SyncStatusScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            // ========== NURSE SCREENS ==========
            composable(Screen.VitalsFlowsheet.route) {
                VitalsFlowsheetScreen()
            }
            composable(Screen.Triage.route) {
                TriageScreen()
            }

            // ========== PATIENT LIST ==========
            composable(PatientRoute.List.route) {
                PatientListScreen(
                    onPatientClick = { patientId ->
                        navController.navigate(PatientRoute.Detail.createRoute(patientId))
                    },
                    onNewPatientClick = {
                        navController.navigate(PatientRoute.Register.route)
                    }
                )
            }

            // ========== PATIENT REGISTRATION ==========
            composable(PatientRoute.Register.route) {
                PatientRegistrationScreen(
                    onBack = { navController.popBackStack() },
                    onPatientSaved = { patientId ->
                        navController.navigate(PatientRoute.Detail.createRoute(patientId)) {
                            popUpTo(PatientRoute.List.route)
                        }
                    }
                )
            }

            // ========== PATIENT DETAIL ==========
            composable(
                route = PatientRoute.Detail.route,
                arguments = listOf(
                    androidx.navigation.navArgument("patientId") {
                        type = androidx.navigation.NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val patientId = backStackEntry.arguments?.getString("patientId") ?: ""
                PatientDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEncounterClick = { encounterId ->
                        navController.navigate(ClinicalRoute.Cockpit.createRoute(encounterId, patientId))
                    }
                )
            }

            // ========== SHARED CLINICAL SCREENS ==========
            composable(Screen.Inpatient.route) {
                CockpitScreen(module = "Inpatient")
            }
            composable(Screen.Outpatient.route) {
                CockpitScreen(module = "Outpatient")
            }
            composable(Screen.Clinical.route) {
                ClinicalHubScreen(
                    onOpenEncounter = { encounterId, patientId ->
                        navController.navigate(ClinicalRoute.Cockpit.createRoute(encounterId, patientId))
                    }
                )
            }

            // ========== CLINICAL COCKPIT (Encounter Workspace) ==========
            composable(
                route = ClinicalRoute.Cockpit.route,
                arguments = listOf(
                    androidx.navigation.navArgument("encounterId") {
                        type = androidx.navigation.NavType.StringType
                    },
                    androidx.navigation.navArgument("patientId") {
                        type = androidx.navigation.NavType.StringType
                    }
                )
            ) { backStackEntry ->
                val module = backStackEntry.arguments?.getString("encounterId")?.let {
                    "Clinical"
                } ?: "Clinical"
                CockpitScreen(module = module)
            }

            composable(Screen.Laboratory.route) {
                LaboratoryScreen()
            }

            // ========== RESTRICTED SCREENS ==========
            composable(Screen.Billing.route) {
                BillingHubScreen()
            }
            composable(Screen.Admin.route) {
                AdminHubScreen()
            }
        }
        } // Close Row
    } // Close Column
}

/**
 * Data class to hold role context for navigation
 */
private data class RoleContext(
    val role: ClinicalRole,
    val permissions: Set<Permission>,
    val visibleScreens: List<Screen>,
    val homeScreen: Screen
)

/**
 * Collapsible Navigation Rail
 *
 * Provides high-level module switching. Collapses to icons only,
 * expands to show labels on tap. Now filters screens by role.
 */
@Composable
private fun NavigationRail(
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    currentRoute: String?,
    visibleScreens: List<Screen>,
    currentRole: ClinicalRole,
    onNavigate: (Screen) -> Unit,
    onLogout: () -> Unit
) {
    val railWidth = if (isExpanded) 180.dp else 72.dp

    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(railWidth),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Logo / Collapse Toggle
            IconButton(
                onClick = onExpandToggle,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Role indicator when expanded
            if (isExpanded) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = currentRole.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth(),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Navigation Items - FILTERED BY ROLE
            visibleScreens.forEach { screen ->
                NavigationRailItem(
                    screen = screen,
                    isSelected = currentRoute == screen.route,
                    isExpanded = isExpanded,
                    onClick = { onNavigate(screen) }
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth(),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Logout Button
            NavigationRailItem(
                screen = Screen.Logout,
                isSelected = false,
                isExpanded = isExpanded,
                onClick = onLogout
            )
            
            Spacer(modifier = Modifier.height(8.dp))

            // Version indicator at bottom
            if (isExpanded) {
                Text(
                    text = "v1.0.0-input",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun NavigationRailItem(
    screen: Screen,
    isSelected: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    }

    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = screen.icon,
            contentDescription = screen.title,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )

        AnimatedVisibility(
            visible = isExpanded,
            enter = slideInHorizontally(),
            exit = slideOutHorizontally()
        ) {
            Text(
                text = screen.title,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}
