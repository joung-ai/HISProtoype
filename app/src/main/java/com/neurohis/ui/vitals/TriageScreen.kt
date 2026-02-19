package com.neurohis.ui.vitals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.ui.theme.ClinicalColors
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Triage Screen - Emergency and Outpatient intake
 *
 * Features:
 * - ESI (Emergency Severity Index) triage levels
 * - Quick patient registration
 * - Chief complaint capture
 * - Waiting queue management
 */
@Composable
fun TriageScreen(
    viewModel: TriageViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val triageQueue by viewModel.triageQueue.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Error snackbar
        uiState.errorMessage?.let { error ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(8.dp),
                color = ClinicalColors.CriticalContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, null, tint = ClinicalColors.Critical, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { viewModel.dismissError() }) { Text("Dismiss") }
                }
            }
        }

        // Header
        TriageHeader(
            queueCount = triageQueue.size,
            onAddPatient = { viewModel.showAddPatientDialog() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Triage level legend
        TriageLevelLegend()

        Spacer(modifier = Modifier.height(16.dp))

        // Queue list
        if (triageQueue.isEmpty()) {
            EmptyTriageQueue(onLoadDemo = { viewModel.createDemoQueue() })
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(triageQueue, key = { it.encounterId }) { patient ->
                    TriagePatientCard(
                        patient = patient,
                        onStartAssessment = { viewModel.startAssessment(patient.encounterId) },
                        onUpdateLevel = { level -> viewModel.updateTriageLevel(patient.encounterId, level) }
                    )
                }
            }
        }
    }

    // Add patient dialog
    if (uiState.showAddPatientDialog) {
        AddTriagePatientDialog(
            onDismiss = { viewModel.hideAddPatientDialog() },
            onAdd = { data -> viewModel.addPatientToQueue(data) }
        )
    }
}

@Composable
private fun TriageHeader(
    queueCount: Int,
    onAddPatient: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Triage Queue",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$queueCount patients waiting",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }

        Button(
            onClick = onAddPatient,
            shape = RoundedCornerShape(12.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Patient")
        }
    }
}

@Composable
private fun TriageLevelLegend() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        TriageLevel.entries.forEach { level ->
            TriageLevelChip(level = level)
        }
    }
}

@Composable
private fun TriageLevelChip(level: TriageLevel) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(level.color)
        )
        Text(
            text = "${level.esiLevel}-${level.displayName}",
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun EmptyTriageQueue(onLoadDemo: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(100.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
            Text(
                text = "No patients in queue",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            TextButton(onClick = onLoadDemo) {
                Text("Load Demo Queue")
            }
        }
    }
}

@Composable
private fun TriagePatientCard(
    patient: TriagePatientData,
    onStartAssessment: () -> Unit,
    onUpdateLevel: (TriageLevel) -> Unit
) {
    var showLevelPicker by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Triage level indicator
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(patient.triageLevel.color)
                    .clickable { showLevelPicker = true },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = patient.triageLevel.esiLevel.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Patient info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = patient.patientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = patient.chiefComplaint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "Waiting ${formatWaitTime(patient.arrivalTime)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Action button
            Button(
                onClick = onStartAssessment,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Assess")
            }
        }
    }

    // Level picker dialog
    if (showLevelPicker) {
        TriageLevelPickerDialog(
            currentLevel = patient.triageLevel,
            onDismiss = { showLevelPicker = false },
            onSelect = { level ->
                onUpdateLevel(level)
                showLevelPicker = false
            }
        )
    }
}

@Composable
private fun TriageLevelPickerDialog(
    currentLevel: TriageLevel,
    onDismiss: () -> Unit,
    onSelect: (TriageLevel) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Triage Level") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TriageLevel.entries.forEach { level ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(level) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (level == currentLevel) {
                            level.color.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (level == currentLevel) {
                            androidx.compose.foundation.BorderStroke(2.dp, level.color)
                        } else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(level.color),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = level.esiLevel.toString(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = level.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = level.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AddTriagePatientDialog(
    onDismiss: () -> Unit,
    onAdd: (NewTriagePatient) -> Unit
) {
    var patientName by remember { mutableStateOf("") }
    var chiefComplaint by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf(TriageLevel.ESI_3) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Patient to Triage") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it },
                    label = { Text("Patient Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = chiefComplaint,
                    onValueChange = { chiefComplaint = it },
                    label = { Text("Chief Complaint") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                Text(
                    text = "Initial Triage Level",
                    style = MaterialTheme.typography.labelMedium
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TriageLevel.entries.forEach { level ->
                        FilterChip(
                            selected = selectedLevel == level,
                            onClick = { selectedLevel = level },
                            label = { Text("${level.esiLevel}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = level.color,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (patientName.isNotBlank() && chiefComplaint.isNotBlank()) {
                        onAdd(NewTriagePatient(patientName, chiefComplaint, selectedLevel))
                    }
                },
                enabled = patientName.isNotBlank() && chiefComplaint.isNotBlank()
            ) {
                Text("Add to Queue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Helper function
private fun formatWaitTime(arrivalTime: LocalDateTime): String {
    val minutes = java.time.Duration.between(arrivalTime, LocalDateTime.now()).toMinutes()
    return when {
        minutes < 1 -> "< 1 min"
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60}h ${minutes % 60}m"
    }
}

// Data classes and enums
enum class TriageLevel(
    val esiLevel: Int,
    val displayName: String,
    val description: String,
    val color: Color
) {
    ESI_1(1, "Resuscitation", "Immediate life-saving intervention", Color(0xFFB71C1C)),
    ESI_2(2, "Emergent", "High risk, confused, severe pain", Color(0xFFE65100)),
    ESI_3(3, "Urgent", "Two or more resources needed", Color(0xFFF9A825)),
    ESI_4(4, "Less Urgent", "One resource needed", Color(0xFF2E7D32)),
    ESI_5(5, "Non-Urgent", "No resources needed", Color(0xFF1565C0))
}

data class TriagePatientData(
    val encounterId: String,
    val patientId: String,
    val patientName: String,
    val chiefComplaint: String,
    val triageLevel: TriageLevel,
    val arrivalTime: LocalDateTime
)

data class NewTriagePatient(
    val patientName: String,
    val chiefComplaint: String,
    val triageLevel: TriageLevel
)
