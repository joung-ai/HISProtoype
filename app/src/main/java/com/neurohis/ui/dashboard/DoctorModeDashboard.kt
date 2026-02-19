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
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Verified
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
 * Doctor Mode Dashboard
 *
 * Optimized for physician workflows:
 * - Patient rounding list
 * - Infinite Canvas for SOAP notes
 * - PNDF E-Prescribing
 * - Pending signatures
 * - Results review
 *
 * Layout: 2-column grid of large tappable tiles
 */
@Composable
fun DoctorModeDashboard(
    viewModel: DashboardViewModel,
    onNavigateToCanvas: () -> Unit,
    onNavigateToPrescribing: () -> Unit,
    onNavigateToPatients: () -> Unit,
    onNavigateToResults: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToSignatures: () -> Unit,
    onNavigateToSyncStatus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val dashboardState by viewModel.dashboardState.collectAsState()
    val sessionState by viewModel.sessionState.collectAsState()

    val userName = when (val state = sessionState) {
        is SessionState.Active -> "Dr. ${state.userName}"
        else -> "Doctor"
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
                subtitle = "Physician Dashboard"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Alert Banner (if pending signatures)
            if (dashboardState.pendingSignaturesCount > 0) {
                AlertBanner(
                    message = "${dashboardState.pendingSignaturesCount} note(s) awaiting signature",
                    alertLevel = AlertLevel.MODERATE
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Main Tiles Grid
            DashboardGrid {
                if (isPortrait) {
                    // Portrait: single-column full-width tiles
                    DashboardTile(
                        title = "My Patients",
                        icon = Icons.Default.People,
                        onClick = onNavigateToPatients,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.inProgressEncountersCount,
                        subtitle = "Active encounters"
                    ) {
                        Text(
                            text = "${dashboardState.inProgressEncountersCount}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Pending Signatures",
                        icon = Icons.Default.Verified,
                        onClick = onNavigateToSignatures,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.pendingSignaturesCount,
                        alertLevel = if (dashboardState.pendingSignaturesCount > 0) AlertLevel.MODERATE else AlertLevel.LOW
                    ) {
                        Text(
                            text = if (dashboardState.pendingSignaturesCount == 0) "All signed" else "${dashboardState.pendingSignaturesCount} pending",
                            fontSize = 16.sp,
                            color = if (dashboardState.pendingSignaturesCount == 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Today's Schedule",
                        icon = Icons.Default.DateRange,
                        onClick = onNavigateToSchedule,
                        modifier = Modifier.fillMaxWidth(),
                        subtitle = "Appointments"
                    ) {
                        Text(
                            text = "${dashboardState.scheduledTodayCount} scheduled",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Results to Review",
                        icon = Icons.Default.Science,
                        onClick = onNavigateToResults,
                        modifier = Modifier.fillMaxWidth(),
                        badgeCount = dashboardState.resultsToReviewCount,
                        alertLevel = if (dashboardState.resultsToReviewCount > 0) AlertLevel.INFO else null
                    ) {
                        Text(
                            text = if (dashboardState.resultsToReviewCount == 0) "All reviewed" else "${dashboardState.resultsToReviewCount} new",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "Clinical Notes",
                        icon = Icons.Default.BorderColor,
                        onClick = onNavigateToCanvas,
                        modifier = Modifier.fillMaxWidth(),
                        subtitle = "Infinite Canvas"
                    ) {
                        StatusBadge(
                            text = "SOAP Notes",
                            alertLevel = AlertLevel.INFO
                        )
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    DashboardTile(
                        title = "E-Prescribing",
                        icon = Icons.Default.LocalPharmacy,
                        onClick = onNavigateToPrescribing,
                        modifier = Modifier.fillMaxWidth(),
                        subtitle = "PNDF Formulary"
                    ) {
                        StatusBadge(
                            text = "PhilHealth",
                            alertLevel = AlertLevel.LOW
                        )
                    }
                } else {
                    // Landscape: 2-column tile rows
                    TileRow {
                        DashboardTile(
                            title = "My Patients",
                            icon = Icons.Default.People,
                            onClick = onNavigateToPatients,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.inProgressEncountersCount,
                            subtitle = "Active encounters"
                        ) {
                            Text(
                                text = "${dashboardState.inProgressEncountersCount}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                        DashboardTile(
                            title = "Pending Signatures",
                            icon = Icons.Default.Verified,
                            onClick = onNavigateToSignatures,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.pendingSignaturesCount,
                            alertLevel = if (dashboardState.pendingSignaturesCount > 0) AlertLevel.MODERATE else AlertLevel.LOW
                        ) {
                            Text(
                                text = if (dashboardState.pendingSignaturesCount == 0) "All signed" else "${dashboardState.pendingSignaturesCount} pending",
                                fontSize = 16.sp,
                                color = if (dashboardState.pendingSignaturesCount == 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    TileRow {
                        DashboardTile(
                            title = "Today's Schedule",
                            icon = Icons.Default.DateRange,
                            onClick = onNavigateToSchedule,
                            modifier = Modifier.weight(1f),
                            subtitle = "Appointments"
                        ) {
                            Text(
                                text = "${dashboardState.scheduledTodayCount} scheduled",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                        DashboardTile(
                            title = "Results to Review",
                            icon = Icons.Default.Science,
                            onClick = onNavigateToResults,
                            modifier = Modifier.weight(1f),
                            badgeCount = dashboardState.resultsToReviewCount,
                            alertLevel = if (dashboardState.resultsToReviewCount > 0) AlertLevel.INFO else null
                        ) {
                            Text(
                                text = if (dashboardState.resultsToReviewCount == 0) "All reviewed" else "${dashboardState.resultsToReviewCount} new",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

                    TileRow {
                        DashboardTile(
                            title = "Clinical Notes",
                            icon = Icons.Default.BorderColor,
                            onClick = onNavigateToCanvas,
                            modifier = Modifier.weight(1f),
                            subtitle = "Infinite Canvas"
                        ) {
                            StatusBadge(
                                text = "SOAP Notes",
                                alertLevel = AlertLevel.INFO
                            )
                        }

                        Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                        DashboardTile(
                            title = "E-Prescribing",
                            icon = Icons.Default.LocalPharmacy,
                            onClick = onNavigateToPrescribing,
                            modifier = Modifier.weight(1f),
                            subtitle = "PNDF Formulary"
                        ) {
                            StatusBadge(
                                text = "PhilHealth",
                                alertLevel = AlertLevel.LOW
                            )
                        }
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
                        title = "Canvas",
                        icon = Icons.Default.Edit,
                        onClick = onNavigateToCanvas,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Prescribe",
                        icon = Icons.Default.LocalPharmacy,
                        onClick = onNavigateToPrescribing,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        title = "Results",
                        icon = Icons.Default.Science,
                        onClick = onNavigateToResults,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Tools",
                        icon = Icons.Default.Build,
                        onClick = { /* Clinical tools */ },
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
                        title = "Canvas",
                        icon = Icons.Default.Edit,
                        onClick = onNavigateToCanvas,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Prescribe",
                        icon = Icons.Default.LocalPharmacy,
                        onClick = onNavigateToPrescribing,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Results",
                        icon = Icons.Default.Science,
                        onClick = onNavigateToResults,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Tools",
                        icon = Icons.Default.Build,
                        onClick = { /* Clinical tools */ },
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