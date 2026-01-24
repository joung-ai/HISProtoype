package com.neurohis.ui.triage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Emergency Severity Index (ESI) Triage Screen
 * 
 * 5-level triage system for emergency department.
 */
@Composable
fun TriageScreen(
    patientName: String,
    chiefComplaint: String,
    onTriageComplete: (TriageLevel) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLevel by remember { mutableStateOf<TriageLevel?>(null) }
    var vitalsDone by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Triage Assessment",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = patientName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "Cancel")
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Chief complaint
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ReportProblem,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Chief Complaint",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = chiefComplaint,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // ESI Levels
        Text(
            text = "Select ESI Level",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TriageLevel.entries.forEach { level ->
                TriageLevelCard(
                    level = level,
                    isSelected = selectedLevel == level,
                    onClick = { selectedLevel = level },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Quick assessment checklist
        Text(
            text = "Quick Assessment",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = vitalsDone,
                onCheckedChange = { vitalsDone = it }
            )
            Text("Vitals recorded")
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Notes
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            label = { Text("Triage Notes") },
            placeholder = { Text("Additional observations...") },
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            
            Button(
                onClick = { selectedLevel?.let { onTriageComplete(it) } },
                modifier = Modifier.weight(2f),
                enabled = selectedLevel != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedLevel?.color ?: MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Complete Triage")
            }
        }
    }
}

@Composable
private fun TriageLevelCard(
    level: TriageLevel,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .aspectRatio(0.8f)
            .clickable(onClick = onClick)
            .then(
                if (isSelected) Modifier.border(3.dp, level.color, RoundedCornerShape(12.dp))
                else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) level.color.copy(alpha = 0.2f) 
                else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Level number
            Text(
                text = level.number.toString(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = level.color
            )
            
            // Name
            Text(
                text = level.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = level.color
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Description
            Text(
                text = level.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Response time
            Text(
                text = level.responseTime,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = level.color
            )
        }
    }
}

/**
 * ESI (Emergency Severity Index) Triage Levels
 */
enum class TriageLevel(
    val number: Int,
    val displayName: String,
    val description: String,
    val responseTime: String,
    val color: Color
) {
    RESUSCITATION(
        number = 1,
        displayName = "Resuscitation",
        description = "Life-threatening, immediate intervention required",
        responseTime = "Immediate",
        color = Color(0xFFD32F2F)  // Red
    ),
    EMERGENT(
        number = 2,
        displayName = "Emergent",
        description = "High risk, confused/lethargy, severe pain",
        responseTime = "<10 min",
        color = Color(0xFFF57C00)  // Orange
    ),
    URGENT(
        number = 3,
        displayName = "Urgent",
        description = "2+ resources needed, stable",
        responseTime = "<30 min",
        color = Color(0xFFFBC02D)  // Yellow
    ),
    LESS_URGENT(
        number = 4,
        displayName = "Less Urgent",
        description = "1 resource needed",
        responseTime = "<60 min",
        color = Color(0xFF388E3C)  // Green
    ),
    NON_URGENT(
        number = 5,
        displayName = "Non-Urgent",
        description = "No resources needed",
        responseTime = "<120 min",
        color = Color(0xFF1976D2)  // Blue
    )
}
