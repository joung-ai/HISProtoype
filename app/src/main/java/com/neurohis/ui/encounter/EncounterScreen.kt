package com.neurohis.ui.encounter

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.neurohis.philhealth.konsulta.KonsultaFPEWizard
import com.neurohis.philhealth.konsulta.FPERecord
import com.neurohis.ui.components.LockedRecordBanner
import com.neurohis.ui.components.TransmissionStatusBadge
import com.neurohis.ui.components.TransmissionStatusUI

/**
 * Clinical Encounter Screen
 * 
 * Main screen for viewing and managing OPD/IPD encounters.
 * Features:
 * - OPD/IPD tab switching
 * - Patient encounter header
 * - Timeline view of all clinical events
 * - Quick actions for adding notes, orders, vitals
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EncounterScreen(
    encounterId: String = "ENC-001", // Match Cockpit mock
    modifier: Modifier = Modifier,
    viewModel: com.neurohis.ui.cockpit.CockpitViewModel = androidx.hilt.navigation.compose.hiltViewModel()
) {
    val pagerState = rememberPagerState(initialPage = 0) { 3 }
    val scope = rememberCoroutineScope()
    var fpeCompleted by remember { mutableStateOf(false) }
    var completedFPERecord by remember { mutableStateOf<FPERecord?>(null) }

    // Transmission status - in real app, this would come from the database/viewModel
    var transmissionStatus by remember { mutableStateOf(TransmissionStatusUI.LOCAL) }
    val isRecordLocked = transmissionStatus == TransmissionStatusUI.TRANSMITTED ||
            transmissionStatus == TransmissionStatusUI.LOCKED ||
            transmissionStatus == TransmissionStatusUI.CLAIM_FILED
    
    // Verification Toast Logic
    val uiState by viewModel.uiState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
             android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(uiState.error) {
         uiState.error?.let {
             android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
         }
    }

    // Mock encounter data
    val encounter = remember {
        MockEncounter(
            id = encounterId,
            patientName = "John Doe",
            patientMRN = "MRN-2026-001234",
            patientAge = 45,
            patientGender = "Male",
            encounterType = EncounterType.INPATIENT,
            admissionDate = "Jan 21, 2026 08:30",
            location = "Ward 3B, Bed 12",
            attendingPhysician = "Dr. Michael Chen",
            chiefComplaint = "Chest pain radiating to left arm",
            diagnosis = listOf("Acute Coronary Syndrome", "Hypertension"),
            status = EncounterStatus.IN_PROGRESS
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = encounter.patientName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${encounter.patientMRN} • ${encounter.patientAge}yo ${encounter.patientGender}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    // Transmission status badge
                    TransmissionStatusBadge(
                        status = transmissionStatus,
                        showLabel = false
                    )

                    // Quick action buttons - disabled when locked
                    IconButton(
                        onClick = { /* Add vitals */ },
                        enabled = !isRecordLocked
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            "Add Vitals",
                            tint = if (isRecordLocked)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { /* Add order */ },
                        enabled = !isRecordLocked
                    ) {
                        Icon(
                            Icons.Default.Assignment,
                            "Add Order",
                            tint = if (isRecordLocked)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            // TRIGGER VERIFICATION
                            android.util.Log.d("NEUROHIS_DEBUG", "UI: Sign Note Button CLICKED in EncounterScreen")
                            viewModel.finalizeNote(encounterId)
                            // After successful sign, update status to pending sync
                            transmissionStatus = TransmissionStatusUI.PENDING
                        },
                        enabled = !isRecordLocked
                    ) {
                        Icon(
                            if (isRecordLocked) Icons.Default.Lock else Icons.Default.Edit,
                            "Sign Note",
                            tint = if (isRecordLocked)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            // Hide FAB when record is locked
            if (!isRecordLocked) {
                FloatingActionButton(
                    onClick = { /* Add new event */ },
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(Icons.Default.Add, "Add Event")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Locked Record Banner - shows when record is transmitted/locked
            LockedRecordBanner(
                status = transmissionStatus,
                transmittedAt = if (isRecordLocked) "Jan 21, 2026 14:30" else null
            )

            // Encounter Header Card
            EncounterHeaderCard(encounter = encounter)
            
            // OPD/IPD Tabs + Konsulta
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = pagerState.currentPage == 0,
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    text = { Text("Timeline") },
                    icon = { Icon(Icons.Default.Timeline, null) }
                )
                Tab(
                    selected = pagerState.currentPage == 1,
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    text = { Text("Summary") },
                    icon = { Icon(Icons.Default.Summarize, null) }
                )
                Tab(
                    selected = pagerState.currentPage == 2,
                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                    text = { Text("Konsulta") },
                    icon = { 
                        BadgedBox(
                            badge = {
                                if (!fpeCompleted) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text("!")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.HealthAndSafety, null)
                        }
                    }
                )
            }
            
            // Pager Content
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> EncounterTimeline(events = getSampleTimeline())
                    1 -> EncounterSummary(encounter = encounter)
                    2 -> {
                        // Konsulta FPE Wizard
                        if (fpeCompleted && completedFPERecord != null) {
                            FPECompletedCard(record = completedFPERecord!!)
                        } else {
                            KonsultaFPEWizard(
                                patientId = encounter.id,
                                philHealthPin = "1234567890-12", // Mock PIN
                                onComplete = { record ->
                                    completedFPERecord = record
                                    fpeCompleted = true
                                },
                                onCancel = { 
                                    scope.launch { pagerState.animateScrollToPage(0) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EncounterHeaderCard(encounter: MockEncounter) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Status and Type Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Encounter Type Badge
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (encounter.encounterType == EncounterType.INPATIENT)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = encounter.encounterType.displayName,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (encounter.encounterType == EncounterType.INPATIENT)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                
                // Status Badge
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = encounter.status.color.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = encounter.status.displayName,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = encounter.status.color
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Chief Complaint
            Text(
                text = "Chief Complaint",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = encounter.chiefComplaint,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Info Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                InfoItem(
                    icon = Icons.Default.LocationOn,
                    label = "Location",
                    value = encounter.location
                )
                InfoItem(
                    icon = Icons.Default.Person,
                    label = "Attending",
                    value = encounter.attendingPhysician
                )
                InfoItem(
                    icon = Icons.Default.Schedule,
                    label = "Admitted",
                    value = encounter.admissionDate
                )
            }
            
            // Diagnoses
            if (encounter.diagnosis.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Working Diagnoses",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    encounter.diagnosis.forEach { dx ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = dx,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(4.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun EncounterSummary(encounter: MockEncounter) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SummarySection(title = "Active Problems") {
                encounter.diagnosis.forEach { dx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("•", modifier = Modifier.padding(end = 8.dp))
                        Text(dx, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        
        item {
            SummarySection(title = "Active Orders") {
                listOf(
                    "CBC, BMP - Pending",
                    "Chest X-Ray - Completed",
                    "ECG - In Progress",
                    "Troponin I - Pending"
                ).forEach { order ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = order.substringBefore(" -"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = order.substringAfter("- "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        item {
            SummarySection(title = "Active Medications") {
                listOf(
                    "Aspirin 325mg PO x1 STAT",
                    "Nitroglycerin 0.4mg SL PRN",
                    "Morphine 2mg IV PRN",
                    "Heparin 5000u IV loading"
                ).forEach { med ->
                    Text(
                        text = "• $med",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummarySection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun FPECompletedCard(record: FPERecord) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = androidx.compose.ui.graphics.Color(0xFF4CAF50).copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color(0xFF4CAF50),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Konsulta FPE Completed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = androidx.compose.ui.graphics.Color(0xFF4CAF50)
                        )
                        Text(
                            text = "First Patient Encounter data submitted to PhilHealth",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        
        item {
            SummarySection(title = "Lifestyle Assessment") {
                Text("Smoking: ${record.smokingHistory.displayName}")
                Text("Alcohol: ${record.alcoholIntake.displayName}")
            }
        }
        
        item {
            SummarySection(title = "Anthropometrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Weight: ${record.weight ?: "-"} kg")
                    Text("Height: ${record.height ?: "-"} cm")
                    Text("BMI: ${record.bmi?.let { String.format("%.1f", it) } ?: "-"}")
                }
                record.bmiCategory?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${it.displayName} - ${it.riskLevel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        
        item {
            SummarySection(title = "Vital Signs") {
                Text("Blood Pressure: ${record.systolicBP ?: "-"}/${record.diastolicBP ?: "-"} mmHg")
                Text("Fasting Blood Glucose: ${record.bloodGlucose ?: "-"} mg/dL")
            }
        }
        
        item {
            SummarySection(title = "Family History") {
                if (record.familyHistoryDiabetes) Text("• Diabetes Mellitus")
                if (record.familyHistoryHypertension) Text("• Hypertension")
                if (record.familyHistoryCancer) Text("• Cancer")
                if (record.familyHistoryHeartDisease) Text("• Heart Disease")
                if (record.familyHistoryStroke) Text("• Stroke")
                if (record.familyHistoryKidneyDisease) Text("• Kidney Disease")
                if (record.familyHistoryAsthma) Text("• Asthma/COPD")
            }
        }
    }
}

// Data classes
data class MockEncounter(
    val id: String,
    val patientName: String,
    val patientMRN: String,
    val patientAge: Int,
    val patientGender: String,
    val encounterType: EncounterType,
    val admissionDate: String,
    val location: String,
    val attendingPhysician: String,
    val chiefComplaint: String,
    val diagnosis: List<String>,
    val status: EncounterStatus
)

enum class EncounterType(val displayName: String) {
    OUTPATIENT("OPD"),
    INPATIENT("IPD"),
    EMERGENCY("ER")
}

enum class EncounterStatus(val displayName: String, val color: androidx.compose.ui.graphics.Color) {
    PLANNED("Planned", androidx.compose.ui.graphics.Color(0xFF9E9E9E)),
    IN_PROGRESS("In Progress", androidx.compose.ui.graphics.Color(0xFF2196F3)),
    ON_HOLD("On Hold", androidx.compose.ui.graphics.Color(0xFFFFA726)),
    COMPLETED("Completed", androidx.compose.ui.graphics.Color(0xFF4CAF50)),
    CANCELLED("Cancelled", androidx.compose.ui.graphics.Color(0xFFE53935))
}
