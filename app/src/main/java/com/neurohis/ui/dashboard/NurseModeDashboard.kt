package com.neurohis.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.security.SessionState
import com.neurohis.ui.theme.AlertLevel

/**
 * Nurse Mode Dashboard
 *
 * Optimized for nursing workflows:
 * - Active patients overview
 * - Triage queue
 * - MAR (Medication Administration Record)
 * - Quick vitals entry
 *
 * Layout: 2-column grid of large tappable tiles
 */
@Composable
fun NurseModeDashboard(
    viewModel: DashboardViewModel,
    onNavigateToVitals: () -> Unit,
    onNavigateToTriage: () -> Unit,
    onNavigateToPatients: () -> Unit,
    onNavigateToMAR: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToSyncStatus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val dashboardState by viewModel.dashboardState.collectAsState()
    val sessionState by viewModel.sessionState.collectAsState()

    val userName = when (val state = sessionState) {
        is SessionState.Active -> state.userName
        else -> "Nurse"
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isPortrait = maxHeight > maxWidth

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(DashboardDimensions.ContentPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            DashboardHeader(
                greeting = "Good ${getTimeOfDay()}",
                userName = userName,
                subtitle = "Nurse Station Dashboard"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Alert Banner (if critical items)
            if (dashboardState.criticalVitalsCount > 0) {
                AlertBanner(
                    message = "${dashboardState.criticalVitalsCount} patient(s) with critical vitals",
                    alertLevel = AlertLevel.CRITICAL
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Main Tiles Grid
            DashboardGrid {
                if (isPortrait) {
                    // Portrait: single-column full-width tiles
                    DashboardTile(
                        title = "Active Patients",
                        icon = Icons.Default.People,
                        onClick = onNavigateToPatients,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.activePatientCount,
                        alertLevel = if (dashboardState.activePatientCount > 10) AlertLevel.HIGH else null
                    ) {
                        Text(
                            text = "${dashboardState.activePatientCount}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Triage Queue",
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        onClick = onNavigateToTriage,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.triageQueueCount,
                        alertLevel = when {
                            dashboardState.triageQueueCount > 5 -> AlertLevel.CRITICAL
                            dashboardState.triageQueueCount > 2 -> AlertLevel.HIGH
                            else -> null
                        }
                    ) {
                        Text(
                            text = "${dashboardState.triageQueueCount} waiting",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Pending Orders",
                        icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.pendingOrdersCount,
                        alertLevel = if (dashboardState.pendingOrdersCount > 0) AlertLevel.MODERATE else null
                    ) {
                        Text(
                            text = "${dashboardState.pendingOrdersCount} orders",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Critical Vitals",
                        icon = Icons.Default.Warning,
                        onClick = onNavigateToVitals,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.criticalVitalsCount,
                        alertLevel = if (dashboardState.criticalVitalsCount > 0) AlertLevel.CRITICAL else AlertLevel.LOW
                    ) {
                        Text(
                            text = if (dashboardState.criticalVitalsCount == 0) "All stable" else "${dashboardState.criticalVitalsCount} alerts",
                            fontSize = 16.sp,
                            color = if (dashboardState.criticalVitalsCount == 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Record Vitals",
                        icon = Icons.Default.MonitorHeart,
                        onClick = onNavigateToVitals,
                        modifier = Modifier.fillMaxWidth(),
                        subtitle = "Quick vitals entry"
                    )

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "MAR",
                        icon = Icons.Default.LocalPharmacy,
                        onClick = onNavigateToMAR,
                        modifier = Modifier.fillMaxWidth(),
                        subtitle = "Medication Admin"
                    )
                } else {
                    // Landscape: 2-column tile rows
                    TileRow {
                        DashboardTile(
                            title = "Active Patients",
                            icon = Icons.Default.People,
                            onClick = onNavigateToPatients,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.activePatientCount,
                            alertLevel = if (dashboardState.activePatientCount > 10) AlertLevel.HIGH else null
                        ) {
                            Text(
                                text = "${dashboardState.activePatientCount}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                        DashboardTile(
                            title = "Triage Queue",
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            onClick = onNavigateToTriage,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.triageQueueCount,
                            alertLevel = when {
                                dashboardState.triageQueueCount > 5 -> AlertLevel.CRITICAL
                                dashboardState.triageQueueCount > 2 -> AlertLevel.HIGH
                                else -> null
                            }
                        ) {
                            Text(
                                text = "${dashboardState.triageQueueCount} waiting",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    TileRow {
                        DashboardTile(
                            title = "Pending Orders",
                            icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                            onClick = onNavigateToOrders,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.pendingOrdersCount,
                            alertLevel = if (dashboardState.pendingOrdersCount > 0) AlertLevel.MODERATE else null
                        ) {
                            Text(
                                text = "${dashboardState.pendingOrdersCount} orders",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                        DashboardTile(
                            title = "Critical Vitals",
                            icon = Icons.Default.Warning,
                            onClick = onNavigateToVitals,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.criticalVitalsCount,
                            alertLevel = if (dashboardState.criticalVitalsCount > 0) AlertLevel.CRITICAL else AlertLevel.LOW
                        ) {
                            Text(
                                text = if (dashboardState.criticalVitalsCount == 0) "All stable" else "${dashboardState.criticalVitalsCount} alerts",
                                fontSize = 16.sp,
                                color = if (dashboardState.criticalVitalsCount == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    TileRow {
                        DashboardTile(
                            title = "Record Vitals",
                            icon = Icons.Default.MonitorHeart,
                            onClick = onNavigateToVitals,
                            modifier = Modifier.weight(1f),
                            subtitle = "Quick vitals entry"
                        )

                        Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                        DashboardTile(
                            title = "MAR",
                            icon = Icons.Default.LocalPharmacy,
                            onClick = onNavigateToMAR,
                            modifier = Modifier.weight(1f),
                            subtitle = "Medication Admin"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Actions Section
            DashboardSectionHeader(title = "Quick Actions")

            Spacer(modifier = Modifier.height(12.dp))

            if (isPortrait) {
                // Portrait: 2x2 grid for quick actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Vitals",
                        icon = Icons.Default.Favorite,
                        onClick = onNavigateToVitals,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Triage",
                        icon = Icons.Default.Speed,
                        onClick = onNavigateToTriage,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Orders",
                        icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "MAR",
                        icon = Icons.Default.LocalPharmacy,
                        onClick = onNavigateToMAR,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                // Landscape: 4 in a row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Vitals",
                        icon = Icons.Default.Favorite,
                        onClick = onNavigateToVitals,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Triage",
                        icon = Icons.Default.Speed,
                        onClick = onNavigateToTriage,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Orders",
                        icon = Icons.AutoMirrored.Filled.PlaylistAddCheck,
                        onClick = onNavigateToOrders,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "MAR",
                        icon = Icons.Default.LocalPharmacy,
                        onClick = onNavigateToMAR,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sync Status
            DashboardSectionHeader(title = "Sync Status")

            Spacer(modifier = Modifier.height(8.dp))

            SyncStatusCard(
                pendingSyncCount = dashboardState.pendingSyncCount,
                isSyncing = dashboardState.isSyncing,
                onSyncClick = { viewModel.triggerSync() },
                onRetryClick = { viewModel.retryFailedSync() },
                onNavigateToSyncStatus = onNavigateToSyncStatus
            )
        }
    }
}

@Composable
private fun DashboardHeader(
    greeting: String,
    userName: String,
    subtitle: String
) {
    Column {
        Text(
            text = "$greeting, $userName",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AlertBanner(
    message: String,
    alertLevel: AlertLevel
) {
    val backgroundColor = when (alertLevel) {
        AlertLevel.CRITICAL -> MaterialTheme.colorScheme.errorContainer
        AlertLevel.HIGH -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.primaryContainer
    }

    val textColor = when (alertLevel) {
        AlertLevel.CRITICAL, AlertLevel.HIGH -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        StatusBadge(
            text = message,
            alertLevel = alertLevel
        )
    }
}

private fun getTimeOfDay(): String {
    val hour = java.time.LocalTime.now().hour
    return when {
        hour < 12 -> "morning"
        hour < 17 -> "afternoon"
        else -> "evening"
    }
}