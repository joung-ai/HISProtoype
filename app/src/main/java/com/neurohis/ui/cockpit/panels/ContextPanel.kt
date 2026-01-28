package com.neurohis.ui.cockpit.panels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.cockpit.MockPatientContext
import com.neurohis.ui.cockpit.Vital
import com.neurohis.ui.cockpit.VitalStatus
import com.neurohis.ui.theme.ClinicalColors
import com.neurohis.ui.theme.VitalsColors

/**
 * Panel 1: Context & Structure
 * 
 * Displays patient's current status, vitals, active medications,
 * and structured form fields. Tapping a field focuses the center canvas.
 */
@Composable
fun ContextPanel(
    patient: MockPatientContext,
    module: String,
    modifier: Modifier = Modifier,
    onSignNote: () -> Unit = {},
    onOpenKonsulta: () -> Unit = {}
) {
    // Customize content based on module
    val formFields = when(module) {
        "Inpatient" -> listOf("Daily Progress Note", "Vitals Flowsheet", "I/O Record", "Discharge Planning")
        "Outpatient" -> listOf("Reason for Visit", "Medication Reconciliation", "Preventive Care", "Follow-up Plan")
        "Laboratory" -> listOf("Test Requisition", "Specimen Details", "Clinical History", "Critical Value Report")
        else -> listOf("History of Present Illness", "Review of Systems", "Physical Exam", "Assessment & Plan", "Konsulta Profiling")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Patient Header
        item {
            PatientHeader(patient = patient, module = module)
        }
        
        // Chief Complaint / Specimen Info
        item {
            ChiefComplaintCard(complaint = if(module == "Laboratory") "Specimen: Blood (Lavender Top) - 08:30 AM" else patient.chiefComplaint)
        }
        
        // Vitals Grid (Hide for Lab?)
        if (module != "Laboratory") {
            item {
                VitalsSection(vitals = patient.vitals)
            }
        }
        
        // Allergies Alert
        if (patient.allergies.isNotEmpty()) {
            item {
                AllergiesAlert(allergies = patient.allergies)
            }
        }
        
        // Active Medications (Hide for Lab)
        if (module != "Laboratory") {
            item {
                MedicationsSection(medications = patient.activeMedications)
            }
        }
        
        // Structured Form Fields
        item {
            FormFieldsSection(
                formFields = formFields,
                onFieldClick = { field ->
                    when {
                        field == "Konsulta Profiling" -> onOpenKonsulta()
                        field.contains("Note") || field.contains("Plan") -> onSignNote()
                    }
                }
            )
        }
        
        // EXPLICIT Sign Note Button
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { 
                    android.util.Log.d("NEUROHIS_DEBUG", "UI: Sign Note Button CLICKED in ContextPanel")
                    onSignNote() 
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("SIGN & FINALIZE NOTE", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PatientHeader(patient: MockPatientContext, module: String) {
    val contextInfo = when(module) {
        "Inpatient" -> "Admitted: Jan 20 • Room 402-A"
        "Outpatient" -> "Appt: 10:00 AM • Follow-up"
        "Laboratory" -> "Ord: Dr. Smith • Stat"
        else -> "${patient.mrn} • ${patient.age}y ${patient.gender}"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = patient.name.take(2).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = patient.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${patient.mrn} • $contextInfo",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun ChiefComplaintCard(complaint: String) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "CHIEF COMPLAINT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = complaint,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun VitalsSection(vitals: List<Vital>) {
    Column {
        SectionHeader(icon = Icons.Default.MonitorHeart, title = "Vitals")
        Spacer(modifier = Modifier.height(8.dp))
        
        // 2x3 Grid for vitals
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            vitals.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { vital ->
                        VitalCard(
                            vital = vital,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Fill empty space if odd number
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun VitalCard(vital: Vital, modifier: Modifier = Modifier) {
    val statusColor = when (vital.status) {
        VitalStatus.Critical -> ClinicalColors.Critical
        VitalStatus.Elevated -> ClinicalColors.Warning
        VitalStatus.Low -> ClinicalColors.Info
        VitalStatus.Normal -> MaterialTheme.colorScheme.onSurface
    }
    
    // cleaner, outlined look without "gamified" bars
    OutlinedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.outlinedCardColors(
            containerColor = Color.Transparent
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = vital.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                
                
                // Removed "emoji-like" status indicator dot
                // Status is conveyed through text color of the value
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = vital.value,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp), // Slightly smaller than before
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = vital.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AllergiesAlert(allergies: List<String>) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.outlinedCardColors(
            containerColor = ClinicalColors.CriticalContainer.copy(alpha = 0.1f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, ClinicalColors.Critical.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Allergies",
                tint = ClinicalColors.Critical,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "ALLERGIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClinicalColors.Critical,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = allergies.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MedicationsSection(medications: List<String>) {
    Column {
        SectionHeader(icon = Icons.Default.Medication, title = "Active Medications")
        Spacer(modifier = Modifier.height(8.dp))
        
        medications.forEach { med ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Removed decorative dot icon
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = med,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun FormFieldsSection(
    formFields: List<String>,
    onFieldClick: (String) -> Unit
) {
    Column {
        SectionHeader(icon = Icons.Default.Description, title = "Documentation")
        Spacer(modifier = Modifier.height(8.dp))
        
        formFields.forEach { field ->
            FormFieldButton(
                label = field,
                onClick = { onFieldClick(field) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FormFieldButton(
    label: String,
    onClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.outlinedCardColors(
            containerColor = Color.Transparent
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .clickable { 
                    android.widget.Toast.makeText(context, "Opening $label...", android.widget.Toast.LENGTH_SHORT).show()
                    onClick()
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Edit",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
