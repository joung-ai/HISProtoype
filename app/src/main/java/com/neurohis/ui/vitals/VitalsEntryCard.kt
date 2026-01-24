package com.neurohis.ui.vitals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.VitalsColors

/**
 * Vitals Entry Component
 * 
 * Quick vital signs entry with validation and trending.
 */
@Composable
fun VitalsEntryCard(
    onSave: (Map<String, Double>) -> Unit,
    modifier: Modifier = Modifier
) {
    var temperature by remember { mutableStateOf("") }
    var heartRate by remember { mutableStateOf("") }
    var systolic by remember { mutableStateOf("") }
    var diastolic by remember { mutableStateOf("") }
    var respiratoryRate by remember { mutableStateOf("") }
    var oxygenSat by remember { mutableStateOf("") }
    
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Record Vitals",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Temperature
                VitalInputField(
                    value = temperature,
                    onValueChange = { temperature = it },
                    label = "Temp",
                    unit = "°C",
                    icon = Icons.Default.Thermostat,
                    color = VitalsColors.Temperature,
                    modifier = Modifier.weight(1f)
                )
                
                // Heart Rate
                VitalInputField(
                    value = heartRate,
                    onValueChange = { heartRate = it },
                    label = "HR",
                    unit = "bpm",
                    icon = Icons.Default.Favorite,
                    color = VitalsColors.HeartRate,
                    modifier = Modifier.weight(1f)
                )
                
                // Blood Pressure
                Row(modifier = Modifier.weight(1.5f)) {
                    VitalInputField(
                        value = systolic,
                        onValueChange = { systolic = it },
                        label = "BP Sys",
                        unit = "",
                        icon = Icons.Default.Speed,
                        color = VitalsColors.BloodPressure,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "/",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .align(Alignment.CenterVertically)
                    )
                    VitalInputField(
                        value = diastolic,
                        onValueChange = { diastolic = it },
                        label = "Dia",
                        unit = "mmHg",
                        icon = null,
                        color = VitalsColors.BloodPressure,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Respiratory Rate
                VitalInputField(
                    value = respiratoryRate,
                    onValueChange = { respiratoryRate = it },
                    label = "RR",
                    unit = "/min",
                    icon = Icons.Default.Air,
                    color = VitalsColors.RespiratoryRate,
                    modifier = Modifier.weight(1f)
                )
                
                // Oxygen Saturation
                VitalInputField(
                    value = oxygenSat,
                    onValueChange = { oxygenSat = it },
                    label = "SpO2",
                    unit = "%",
                    icon = Icons.Default.Bloodtype,
                    color = VitalsColors.OxygenSat,
                    modifier = Modifier.weight(1f)
                )
                
                // Save button
                Button(
                    onClick = {
                        val vitals = mutableMapOf<String, Double>()
                        temperature.toDoubleOrNull()?.let { vitals["temperature"] = it }
                        heartRate.toDoubleOrNull()?.let { vitals["heartRate"] = it }
                        systolic.toDoubleOrNull()?.let { vitals["systolic"] = it }
                        diastolic.toDoubleOrNull()?.let { vitals["diastolic"] = it }
                        respiratoryRate.toDoubleOrNull()?.let { vitals["respiratoryRate"] = it }
                        oxygenSat.toDoubleOrNull()?.let { vitals["oxygenSat"] = it }
                        onSave(vitals)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save")
                }
            }
        }
    }
}

@Composable
private fun VitalInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    icon: ImageVector?,
    color: Color,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        suffix = { Text(unit, style = MaterialTheme.typography.bodySmall) },
        leadingIcon = icon?.let {
            { 
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = color,
            focusedLabelColor = color
        )
    )
}

/**
 * Vitals display grid with color-coded indicators
 */
@Composable
fun VitalsDisplayGrid(
    vitals: Map<String, VitalValue>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            vitals.forEach { (name, vital) ->
                VitalIndicator(
                    name = name,
                    value = vital.value,
                    unit = vital.unit,
                    status = vital.status,
                    color = vital.color
                )
            }
        }
    }
}

@Composable
private fun VitalIndicator(
    name: String,
    value: String,
    unit: String,
    status: VitalStatus,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when (status) {
                    VitalStatus.NORMAL -> MaterialTheme.colorScheme.onSurface
                    VitalStatus.LOW -> VitalsColors.Low
                    VitalStatus.HIGH -> VitalsColors.High
                    VitalStatus.CRITICAL -> VitalsColors.Critical
                }
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        // Trend indicator
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, RoundedCornerShape(4.dp))
        )
    }
}

data class VitalValue(
    val value: String,
    val unit: String,
    val status: VitalStatus,
    val color: Color
)

enum class VitalStatus {
    NORMAL, LOW, HIGH, CRITICAL
}
