package com.neurohis.ui.patients

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.local.entity.ObservationEntity
import com.neurohis.data.local.entity.PatientEntity
import com.neurohis.ui.theme.ClinicalColors
import com.neurohis.ui.theme.VitalsColors
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(
    onBack: () -> Unit,
    onEncounterClick: (String) -> Unit,
    viewModel: PatientDetailViewModel = hiltViewModel()
) {
    val patient by viewModel.patient.collectAsState()
    val encounters by viewModel.encounters.collectAsState()
    val latestVitals by viewModel.latestVitals.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val newEncounterResult by viewModel.newEncounterResult.collectAsState()
    var showNewEncounterDialog by remember { mutableStateOf(false) }

    // Navigate to cockpit when encounter is created
    LaunchedEffect(newEncounterResult?.encounterId) {
        newEncounterResult?.encounterId?.let { encounterId ->
            viewModel.clearNewEncounterResult()
            onEncounterClick(encounterId)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isLoading && patient == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (patient == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Patient not found", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            PatientDetailContent(
                patient = patient!!,
                encounters = encounters,
                latestVitals = latestVitals,
                onBack = onBack,
                onEncounterClick = onEncounterClick
            )

            // FAB - New Encounter
            ExtendedFloatingActionButton(
                onClick = { showNewEncounterDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Encounter", fontWeight = FontWeight.SemiBold)
            }
        }

        // New Encounter Dialog
        if (showNewEncounterDialog && patient != null) {
            NewEncounterDialog(
                patientName = "${patient!!.familyName}, ${patient!!.givenName}",
                isCreating = newEncounterResult?.isCreating == true,
                error = newEncounterResult?.error,
                onDismiss = {
                    showNewEncounterDialog = false
                    viewModel.clearNewEncounterResult()
                },
                onConfirm = { encounterClass, chiefComplaint, room ->
                    viewModel.createEncounter(
                        encounterClass = encounterClass,
                        chiefComplaint = chiefComplaint,
                        roomNumber = room.ifBlank { null }
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PatientDetailContent(
    patient: PatientEntity,
    encounters: List<EncounterEntity>,
    latestVitals: List<ObservationEntity>,
    onBack: () -> Unit,
    onEncounterClick: (String) -> Unit
) {
    val age = patient.birthDate?.let { Period.between(it, LocalDate.now()).years }
    val allergies = patient.allergiesJson
        .removeSurrounding("[", "]")
        .split(",")
        .map { it.trim().removeSurrounding("\"") }
        .filter { it.isNotBlank() }

    // Group vitals by code for latest reading
    val latestByCode = latestVitals
        .sortedByDescending { it.effectiveDateTime }
        .distinctBy { it.code }

    val activeEncounters = encounters.filter {
        it.status in listOf("ARRIVED", "TRIAGED", "IN_PROGRESS")
    }
    val pastEncounters = encounters.filter {
        it.status in listOf("FINISHED", "CANCELLED")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isPortrait = maxHeight > maxWidth

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp) // room for FAB
        ) {
            // ========== HEADER ==========
            item {
                PatientHeader(patient, age, onBack)
            }

            // ========== ALLERGIES ALERT ==========
            if (allergies.isNotEmpty()) {
                item {
                    AllergiesAlert(allergies)
                }
            }

            // ========== DEMOGRAPHICS ==========
            item {
                SectionHeader("Demographics")
                DemographicsCard(patient, age, isPortrait)
            }

            // ========== LATEST VITALS ==========
            if (latestByCode.isNotEmpty()) {
                item {
                    SectionHeader("Latest Vitals")
                    VitalsGrid(latestByCode, isPortrait)
                }
            }

            // ========== ACTIVE ENCOUNTERS ==========
            if (activeEncounters.isNotEmpty()) {
                item { SectionHeader("Active Encounters") }
                items(activeEncounters, key = { it.id }) { encounter ->
                    EncounterCard(encounter, isActive = true, onClick = { onEncounterClick(encounter.id) })
                }
            }

            // ========== ENCOUNTER HISTORY ==========
            if (pastEncounters.isNotEmpty()) {
                item { SectionHeader("Encounter History") }
                items(pastEncounters.take(10), key = { it.id }) { encounter ->
                    EncounterCard(encounter, isActive = false, onClick = { onEncounterClick(encounter.id) })
                }
            }

            // ========== EMPTY STATE ==========
            if (encounters.isEmpty() && latestByCode.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.AutoMirrored.Filled.EventNote,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "No encounters or vitals recorded",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ========== HEADER SECTION ==========

@Composable
private fun PatientHeader(patient: PatientEntity, age: Int?, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        Color.Transparent
                    )
                )
            )
            .padding(16.dp)
    ) {
        Column {
            // Back button
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${patient.givenName.firstOrNull() ?: ""}${patient.familyName.firstOrNull() ?: ""}".uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(Modifier.width(20.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${patient.familyName}, ${patient.givenName}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoChip(Icons.Default.Badge, patient.mrn)
                        age?.let { InfoChip(Icons.Default.Cake, "${it}y") }
                        patient.gender?.let { InfoChip(Icons.Default.Person, it) }
                        patient.bloodType?.let { InfoChip(Icons.Default.Bloodtype, it) }
                    }
                }

                // Sync status
                if (patient.syncStatus == "PENDING") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ClinicalColors.WarningContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CloudUpload, null, Modifier.size(14.dp), tint = ClinicalColors.Warning)
                            Spacer(Modifier.width(4.dp))
                            Text("Unsynced", style = MaterialTheme.typography.labelSmall, color = ClinicalColors.Warning)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon, null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ========== ALLERGIES ==========

@Composable
private fun AllergiesAlert(allergies: List<String>) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = ClinicalColors.CriticalContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, ClinicalColors.Critical.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.WarningAmber,
                contentDescription = "Allergy Alert",
                tint = ClinicalColors.Critical,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Allergies",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalColors.Critical
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    allergies.joinToString(" \u2022 "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

// ========== DEMOGRAPHICS ==========

@Composable
private fun DemographicsCard(patient: PatientEntity, age: Int?, isPortrait: Boolean = false) {
    val addressText = buildString {
        patient.addressLine?.let { append(it) }
        patient.city?.let { if (isNotEmpty()) append(", "); append(it) }
        patient.state?.let { if (isNotEmpty()) append(", "); append(it) }
        patient.postalCode?.let { if (isNotEmpty()) append(" "); append(it) }
    }.ifEmpty { "Not recorded" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isPortrait) {
                // Portrait: single column
                DemoField("Date of Birth", patient.birthDate?.format(DateTimeFormatter.ofPattern("MMM d, yyyy")) ?: "Not recorded")
                Spacer(Modifier.height(12.dp))
                DemoField("Phone", patient.phone ?: "Not recorded")
                Spacer(Modifier.height(12.dp))
                DemoField("Email", patient.email ?: "Not recorded")
                Spacer(Modifier.height(12.dp))
                DemoField("Address", addressText)
                Spacer(Modifier.height(12.dp))
                DemoField("Blood Type", patient.bloodType ?: "Not recorded")
            } else {
                // Landscape: two columns
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        DemoField("Date of Birth", patient.birthDate?.format(DateTimeFormatter.ofPattern("MMM d, yyyy")) ?: "Not recorded")
                        Spacer(Modifier.height(12.dp))
                        DemoField("Phone", patient.phone ?: "Not recorded")
                        Spacer(Modifier.height(12.dp))
                        DemoField("Email", patient.email ?: "Not recorded")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        DemoField("Address", addressText)
                        Spacer(Modifier.height(12.dp))
                        DemoField("Blood Type", patient.bloodType ?: "Not recorded")
                    }
                }
            }

            // Emergency contact
            if (patient.emergencyContactName != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    "Emergency Contact",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                if (isPortrait) {
                    DemoField("Name", patient.emergencyContactName ?: "")
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DemoField("Phone", patient.emergencyContactPhone ?: "", Modifier.weight(1f))
                        DemoField("Relation", patient.emergencyContactRelation ?: "", Modifier.weight(1f))
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DemoField("Name", patient.emergencyContactName ?: "", Modifier.weight(1f))
                        DemoField("Phone", patient.emergencyContactPhone ?: "", Modifier.weight(1f))
                        DemoField("Relation", patient.emergencyContactRelation ?: "", Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ========== VITALS ==========

@Composable
private fun VitalsGrid(vitals: List<ObservationEntity>, isPortrait: Boolean = false) {
    val formatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")
    val columns = if (isPortrait) 2 else 3

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        vitals.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { vital ->
                    VitalCard(
                        vital = vital,
                        timeFormatter = formatter,
                        modifier = Modifier.weight(1f)
                    )
                }
                // Fill empty slots
                repeat(columns - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun VitalCard(
    vital: ObservationEntity,
    timeFormatter: DateTimeFormatter,
    modifier: Modifier = Modifier
) {
    val isCritical = vital.interpretation == "CRITICAL"
    val isAbnormal = vital.interpretation in listOf("HIGH", "LOW", "CRITICAL")

    val borderColor = when (vital.interpretation) {
        "CRITICAL" -> ClinicalColors.Critical
        "HIGH" -> ClinicalColors.Warning
        "LOW" -> ClinicalColors.Info
        else -> Color.Transparent
    }

    val accentColor = when {
        vital.codeDisplay.contains("Heart", true) -> VitalsColors.HeartRate
        vital.codeDisplay.contains("Blood Pressure", true) || vital.codeDisplay.contains("Systolic", true) || vital.codeDisplay.contains("Diastolic", true) -> VitalsColors.BloodPressure
        vital.codeDisplay.contains("Temp", true) -> VitalsColors.Temperature
        vital.codeDisplay.contains("Respiratory", true) -> VitalsColors.RespiratoryRate
        vital.codeDisplay.contains("Oxygen", true) || vital.codeDisplay.contains("SpO2", true) -> VitalsColors.OxygenSat
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCritical)
                ClinicalColors.CriticalContainer.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.surface
        ),
        border = if (isAbnormal) androidx.compose.foundation.BorderStroke(1.5f.dp, borderColor.copy(alpha = 0.5f)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(accentColor, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    vital.codeDisplay,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = vital.valueNumber?.let {
                        if (it == it.toLong().toDouble()) it.toLong().toString() else "%.1f".format(it)
                    } ?: vital.valueString ?: "--",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isCritical) ClinicalColors.Critical else MaterialTheme.colorScheme.onSurface
                )
                vital.valueUnit?.let {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Text(
                vital.effectiveDateTime.format(timeFormatter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

// ========== ENCOUNTERS ==========

@Composable
private fun EncounterCard(
    encounter: EncounterEntity,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")

    val statusColor = when (encounter.status) {
        "ARRIVED" -> ClinicalColors.Info
        "TRIAGED" -> ClinicalColors.Warning
        "IN_PROGRESS" -> ClinicalColors.Success
        "FINISHED" -> MaterialTheme.colorScheme.onSurfaceVariant
        "CANCELLED" -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val classLabel = when (encounter.encounterClass) {
        "AMB" -> "Outpatient"
        "EMER" -> "Emergency"
        "IMP" -> "Inpatient"
        else -> encounter.encounterClass
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 2.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = statusColor.copy(alpha = 0.15f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isActive) Icons.Default.LocalHospital else Icons.AutoMirrored.Filled.EventNote,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        classLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.width(8.dp))

                    // Status badge
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = statusColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            encounter.status.replace("_", " "),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor
                        )
                    }

                    // Triage level
                    encounter.triageLevel?.let { level ->
                        Spacer(Modifier.width(8.dp))
                        val triageColor = when (level) {
                            1 -> ClinicalColors.TriageResuscitation
                            2 -> ClinicalColors.TriageEmergent
                            3 -> ClinicalColors.TriageUrgent
                            4 -> ClinicalColors.TriageLessUrgent
                            else -> ClinicalColors.TriageNonUrgent
                        }
                        Surface(
                            shape = CircleShape,
                            color = triageColor
                        ) {
                            Text(
                                "ESI $level",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                encounter.chiefComplaint?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        encounter.startDateTime.format(formatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    encounter.roomNumber?.let {
                        Text(
                            "Room $it",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "View",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

// ========== HELPERS ==========

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

// ========== NEW ENCOUNTER DIALOG ==========

@Composable
private fun NewEncounterDialog(
    patientName: String,
    isCreating: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (encounterClass: String, chiefComplaint: String, room: String) -> Unit
) {
    var selectedClass by remember { mutableStateOf("AMB") }
    var chiefComplaint by remember { mutableStateOf("") }
    var roomNumber by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        title = {
            Text("New Encounter", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "Patient: $patientName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Encounter class selector
                Text("Encounter Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "AMB" to "Outpatient",
                        "EMER" to "Emergency",
                        "IMP" to "Inpatient"
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = selectedClass == code,
                            onClick = { selectedClass = code },
                            label = { Text(label) },
                            leadingIcon = if (selectedClass == code) {
                                { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }

                // Chief complaint
                OutlinedTextField(
                    value = chiefComplaint,
                    onValueChange = { chiefComplaint = it },
                    label = { Text("Chief Complaint *") },
                    placeholder = { Text("Reason for visit...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )

                // Room number
                OutlinedTextField(
                    value = roomNumber,
                    onValueChange = { roomNumber = it },
                    label = { Text("Room / Bed (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Error
                if (error != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ClinicalColors.CriticalContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, null, tint = ClinicalColors.Critical, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(error, style = MaterialTheme.typography.bodySmall, color = ClinicalColors.Critical)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedClass, chiefComplaint, roomNumber) },
                enabled = chiefComplaint.isNotBlank() && !isCreating,
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isCreating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start Encounter")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isCreating
            ) {
                Text("Cancel")
            }
        }
    )
}
