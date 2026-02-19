package com.neurohis.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.security.ClinicalRole
import com.neurohis.ui.theme.AlertLevel

/**
 * Role-Adaptive Dashboard Screen
 *
 * Routes to the appropriate dashboard based on the user's clinical role:
 * - Nurses (RN, LPN, MA, NP) → NurseModeDashboard
 * - Physicians (Attending, Fellow, Resident, Intern, PA) → DoctorModeDashboard
 * - Other roles → Default view or redirect
 *
 * This is the primary home screen for the HISTablet application.
 */
@Composable
fun RoleDashboardScreen(
    onNavigateToVitals: () -> Unit,
    onNavigateToTriage: () -> Unit,
    onNavigateToPatients: () -> Unit,
    onNavigateToMAR: () -> Unit,
    onNavigateToOrders: () -> Unit,
    onNavigateToCanvas: () -> Unit,
    onNavigateToPrescribing: () -> Unit,
    onNavigateToResults: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToSignatures: () -> Unit,
    onNavigateToSyncStatus: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val currentRole by viewModel.currentRole.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when {
            isLoading -> {
                LoadingState()
            }
            currentRole == null -> {
                NotAuthenticatedState()
            }
            else -> {
                when (currentRole) {
                    // Nurse Mode
                    ClinicalRole.REGISTERED_NURSE,
                    ClinicalRole.LICENSED_PRACTICAL_NURSE,
                    ClinicalRole.MEDICAL_ASSISTANT,
                    ClinicalRole.NURSE_PRACTITIONER -> {
                        NurseModeDashboard(
                            viewModel = viewModel,
                            onNavigateToVitals = onNavigateToVitals,
                            onNavigateToTriage = onNavigateToTriage,
                            onNavigateToPatients = onNavigateToPatients,
                            onNavigateToMAR = onNavigateToMAR,
                            onNavigateToOrders = onNavigateToOrders,
                            onNavigateToSyncStatus = onNavigateToSyncStatus,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Doctor Mode
                    ClinicalRole.ATTENDING,
                    ClinicalRole.FELLOW,
                    ClinicalRole.RESIDENT,
                    ClinicalRole.INTERN,
                    ClinicalRole.PHYSICIAN_ASSISTANT -> {
                        DoctorModeDashboard(
                            viewModel = viewModel,
                            onNavigateToCanvas = onNavigateToCanvas,
                            onNavigateToPrescribing = onNavigateToPrescribing,
                            onNavigateToPatients = onNavigateToPatients,
                            onNavigateToResults = onNavigateToResults,
                            onNavigateToSchedule = onNavigateToSchedule,
                            onNavigateToSignatures = onNavigateToSignatures,
                            onNavigateToSyncStatus = onNavigateToSyncStatus,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Lab/Radiology Staff - Show patient list
                    ClinicalRole.LAB_TECHNICIAN,
                    ClinicalRole.RADIOLOGY_TECHNICIAN -> {
                        LabTechDashboard(
                            onNavigateToPatients = onNavigateToPatients,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Pharmacist - Show prescribing
                    ClinicalRole.PHARMACIST -> {
                        PharmacistDashboard(
                            onNavigateToPrescribing = onNavigateToPrescribing,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Admin and others - Default view
                    else -> {
                        DefaultDashboard(
                            role = currentRole!!,
                            onNavigateToPatients = onNavigateToPatients,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun NotAuthenticatedState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Please log in to continue",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Lab Technician Dashboard
 *
 * Optimized for laboratory workflows:
 * - Pending specimens
 * - Results to upload
 * - Patient lookup
 * - Quality control
 */
@Composable
private fun LabTechDashboard(
    onNavigateToPatients: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(DashboardDimensions.ContentPadding)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Column {
            Text(
                text = "Good ${getTimeOfDayForLab()}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Laboratory Dashboard",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Main Tiles Grid
        DashboardGrid {
            // Row 1: Pending Specimens + Results to Upload
            TileRow {
                DashboardTile(
                    title = "Pending Specimens",
                    icon = Icons.Default.Biotech,
                    onClick = { /* Navigate to specimens */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 12, // Placeholder
                    alertLevel = AlertLevel.MODERATE
                ) {
                    Text(
                        text = "12",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "Results to Upload",
                    icon = Icons.Default.Upload,
                    onClick = { /* Navigate to results upload */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 5
                ) {
                    Text(
                        text = "5 pending",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

            // Row 2: Patient Lookup + Completed Today
            TileRow {
                DashboardTile(
                    title = "Patient Lookup",
                    icon = Icons.Default.People,
                    onClick = onNavigateToPatients,
                    modifier = Modifier.weight(1f),
                    subtitle = "Search patients"
                )

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "Completed Today",
                    icon = Icons.Default.CheckCircle,
                    onClick = { /* Navigate to completed */ },
                    modifier = Modifier.weight(1f),
                    alertLevel = AlertLevel.LOW
                ) {
                    Text(
                        text = "24 tests",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

            // Row 3: Critical Results + QC Status
            TileRow {
                DashboardTile(
                    title = "Critical Results",
                    icon = Icons.Default.Warning,
                    onClick = { /* Navigate to critical */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 2,
                    alertLevel = AlertLevel.CRITICAL
                ) {
                    Text(
                        text = "2 require attention",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "QC Status",
                    icon = Icons.Default.Verified,
                    onClick = { /* Navigate to QC */ },
                    modifier = Modifier.weight(1f),
                    alertLevel = AlertLevel.LOW
                ) {
                    StatusBadge(
                        text = "All Passed",
                        alertLevel = AlertLevel.LOW
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Quick Actions
        DashboardSectionHeader(title = "Quick Actions")

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionTile(
                title = "Specimens",
                icon = Icons.Default.Biotech,
                onClick = { /* Specimens */ },
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Upload",
                icon = Icons.Default.Upload,
                onClick = { /* Upload */ },
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Patients",
                icon = Icons.Default.People,
                onClick = onNavigateToPatients,
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "QC",
                icon = Icons.Default.Science,
                onClick = { /* QC */ },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Pharmacist Dashboard
 *
 * Optimized for pharmacy workflows:
 * - Pending prescriptions
 * - Verification queue
 * - Drug interactions
 * - PNDF compliance
 */
@Composable
private fun PharmacistDashboard(
    onNavigateToPrescribing: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(DashboardDimensions.ContentPadding)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Column {
            Text(
                text = "Good ${getTimeOfDayForLab()}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Pharmacy Dashboard",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Main Tiles Grid
        DashboardGrid {
            // Row 1: Pending Verification + Dispensing Queue
            TileRow {
                DashboardTile(
                    title = "Pending Verification",
                    icon = Icons.Default.Pending,
                    onClick = { /* Navigate to verification */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 8,
                    alertLevel = AlertLevel.MODERATE
                ) {
                    Text(
                        text = "8",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "Ready to Dispense",
                    icon = Icons.Default.LocalPharmacy,
                    onClick = { /* Navigate to dispensing */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 15
                ) {
                    Text(
                        text = "15 orders",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

            // Row 2: Drug Interactions + PNDF Search
            TileRow {
                DashboardTile(
                    title = "Interaction Alerts",
                    icon = Icons.Default.Warning,
                    onClick = { /* Navigate to interactions */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 3,
                    alertLevel = AlertLevel.HIGH
                ) {
                    Text(
                        text = "3 require review",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "PNDF Formulary",
                    icon = Icons.Default.MedicalServices,
                    onClick = onNavigateToPrescribing,
                    modifier = Modifier.weight(1f),
                    subtitle = "Drug search"
                ) {
                    StatusBadge(
                        text = "PhilHealth",
                        alertLevel = AlertLevel.INFO
                    )
                }
            }

            Spacer(modifier = Modifier.height(DashboardDimensions.GridSpacing))

            // Row 3: Verified Today + Low Stock
            TileRow {
                DashboardTile(
                    title = "Verified Today",
                    icon = Icons.Default.CheckCircle,
                    onClick = { /* Navigate to verified */ },
                    modifier = Modifier.weight(1f),
                    alertLevel = AlertLevel.LOW
                ) {
                    Text(
                        text = "42 prescriptions",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "Low Stock Alerts",
                    icon = Icons.Default.Warning,
                    onClick = { /* Navigate to inventory */ },
                    modifier = Modifier.weight(1f),
                    badgeCount = 7,
                    alertLevel = AlertLevel.MODERATE
                ) {
                    Text(
                        text = "7 items",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Quick Actions
        DashboardSectionHeader(title = "Quick Actions")

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickActionTile(
                title = "Verify",
                icon = Icons.Default.Verified,
                onClick = { /* Verify */ },
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Dispense",
                icon = Icons.Default.LocalPharmacy,
                onClick = { /* Dispense */ },
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "PNDF",
                icon = Icons.Default.MedicalServices,
                onClick = onNavigateToPrescribing,
                modifier = Modifier.weight(1f)
            )
            QuickActionTile(
                title = "Inventory",
                icon = Icons.Default.Science,
                onClick = { /* Inventory */ },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Default Dashboard for other roles
 */
@Composable
private fun DefaultDashboard(
    role: ClinicalRole,
    onNavigateToPatients: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(DashboardDimensions.ContentPadding)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Column {
            Text(
                text = "Welcome",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = role.name.replace("_", " ").lowercase()
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Basic tiles for non-specialized roles
        DashboardGrid {
            TileRow {
                DashboardTile(
                    title = "Patient Directory",
                    icon = Icons.Default.People,
                    onClick = onNavigateToPatients,
                    modifier = Modifier.weight(1f),
                    subtitle = "View all patients"
                )

                Spacer(modifier = Modifier.width(DashboardDimensions.GridSpacing))

                DashboardTile(
                    title = "Quick Access",
                    icon = Icons.Default.MedicalServices,
                    onClick = { /* Navigate to quick access */ },
                    modifier = Modifier.weight(1f),
                    subtitle = "Common actions"
                )
            }
        }
    }
}

private fun getTimeOfDayForLab(): String {
    val hour = java.time.LocalTime.now().hour
    return when {
        hour < 12 -> "morning"
        hour < 17 -> "afternoon"
        else -> "evening"
    }
}