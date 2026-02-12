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
import com.neurohis.ui.admin.AdminHubScreen
import com.neurohis.ui.billing.BillingHubScreen
import com.neurohis.ui.clinical.ClinicalHubScreen
import com.neurohis.ui.cockpit.CockpitScreen
import com.neurohis.ui.components.ConnectionStatus
import com.neurohis.ui.components.OfflineStatusBar
import com.neurohis.ui.components.OfflineStatusState
import com.neurohis.ui.components.SyncStatus
import com.neurohis.ui.dashboard.RoleDashboardScreen
import com.neurohis.ui.navigation.Screen
import com.neurohis.ui.vitals.VitalsFlowsheetScreen
import com.neurohis.ui.vitals.TriageScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for NeuroHIS App to access session state and sync status
 */
@HiltViewModel
class NeuroHISAppViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val syncRepository: SyncRepository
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

    init {
        observeSyncStatus()
    }

    private fun observeSyncStatus() {
        viewModelScope.launch {
            pendingSyncCount.collect { count ->
                _syncStatusState.value = _syncStatusState.value.copy(
                    pendingRecordCount = count,
                    syncStatus = if (count > 0) SyncStatus.PENDING else SyncStatus.IDLE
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
    var isNavRailExpanded by remember { mutableStateOf(false) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Determine role and permissions from session state
    val (currentRole, permissions, visibleScreens, homeScreen) = remember(sessionState) {
        when (val state = sessionState) {
            is SessionState.Active -> {
                val role = state.role
                val perms = state.permissions
                val screens = Screen.getScreensForRole(role, perms)
                val home = Screen.getHomeScreenForRole(role)
                RoleContext(role, perms, screens, home)
            }
            else -> {
                // Default to admin-level access for development/test state
                val defaultRole = ClinicalRole.ADMIN
                val defaultPerms = RolePermissions.getPermissions(defaultRole)
                val screens = Screen.getScreensForRole(defaultRole, defaultPerms)
                val home = Screen.getHomeScreenForRole(defaultRole)
                RoleContext(defaultRole, defaultPerms, screens, home)
            }
        }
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
            }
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
                    onNavigateToPatients = { navController.navigate(Screen.Outpatient.route) },
                    onNavigateToMAR = { navController.navigate(Screen.VitalsFlowsheet.route) }, // TODO: MAR screen
                    onNavigateToOrders = { navController.navigate(Screen.Laboratory.route) }, // TODO: Orders screen
                    onNavigateToCanvas = { navController.navigate(Screen.Clinical.route) },
                    onNavigateToPrescribing = { navController.navigate(Screen.Clinical.route) }, // Clinical has prescribing tab
                    onNavigateToResults = { navController.navigate(Screen.Laboratory.route) },
                    onNavigateToSchedule = { navController.navigate(Screen.Outpatient.route) },
                    onNavigateToSignatures = { navController.navigate(Screen.Clinical.route) }
                )
            }

            // ========== NURSE SCREENS ==========
            composable(Screen.VitalsFlowsheet.route) {
                VitalsFlowsheetScreen()
            }
            composable(Screen.Triage.route) {
                TriageScreen()
            }

            // ========== SHARED CLINICAL SCREENS ==========
            composable(Screen.Inpatient.route) {
                CockpitScreen(module = "Inpatient")
            }
            composable(Screen.Outpatient.route) {
                CockpitScreen(module = "Outpatient")
            }
            composable(Screen.Clinical.route) {
                ClinicalHubScreen()
            }
            composable(Screen.Laboratory.route) {
                CockpitScreen(module = "Laboratory")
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
    onNavigate: (Screen) -> Unit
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

            Divider(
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
