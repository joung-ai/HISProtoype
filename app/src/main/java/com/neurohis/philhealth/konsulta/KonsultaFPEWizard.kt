package com.neurohis.philhealth.konsulta

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors

/**
 * KonsultaFPEWizard: Multi-step wizard for First Patient Encounter.
 * 
 * Captures mandatory PhilHealth Konsulta fields per Circular 2023-0012.
 */
@Composable
fun KonsultaFPEWizard(
    patientId: String,
    philHealthPin: String,
    onComplete: (FPERecord) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStep by remember { mutableIntStateOf(0) }
    var fpeRecord by remember { 
        mutableStateOf(FPERecord(
            patientId = patientId,
            philHealthPin = philHealthPin
        ))
    }
    
    val steps = listOf(
        "Lifestyle" to Icons.Default.LocalBar,
        "Family History" to Icons.Default.Groups,
        "Measurements" to Icons.Default.MonitorWeight,
        "Review" to Icons.Default.Checklist
    )
    
    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.HealthAndSafety,
                        null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Konsulta First Patient Encounter",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Progress indicator
                LinearProgressIndicator(
                    progress = { (currentStep + 1f) / steps.size },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Step indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    steps.forEachIndexed { index, (name, icon) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                icon,
                                null,
                                tint = if (index <= currentStep) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (index <= currentStep) 
                                    MaterialTheme.colorScheme.primary 
                                else 
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
        
        // Step content
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            when (currentStep) {
                0 -> LifestyleStep(
                    record = fpeRecord,
                    onUpdate = { fpeRecord = it }
                )
                1 -> FamilyHistoryStep(
                    record = fpeRecord,
                    onUpdate = { fpeRecord = it }
                )
                2 -> MeasurementsStep(
                    record = fpeRecord,
                    onUpdate = { fpeRecord = it }
                )
                3 -> ReviewStep(record = fpeRecord)
            }
        }
        
        // Navigation buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (currentStep > 0) {
                OutlinedButton(
                    onClick = { currentStep-- },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ArrowBack, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back")
                }
            } else {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
            }
            
            Button(
                onClick = {
                    if (currentStep < steps.lastIndex) {
                        currentStep++
                    } else {
                        onComplete(fpeRecord.copy(status = FPEStatus.COMPLETE))
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = when (currentStep) {
                    2 -> fpeRecord.weight != null && fpeRecord.height != null
                    3 -> fpeRecord.isComplete
                    else -> true
                }
            ) {
                Text(if (currentStep == steps.lastIndex) "Submit to PhilHealth" else "Next")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    if (currentStep == steps.lastIndex) Icons.Default.CloudUpload else Icons.Default.ArrowForward,
                    null
                )
            }
        }
    }
}

@Composable
private fun LifestyleStep(
    record: FPERecord,
    onUpdate: (FPERecord) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Lifestyle Assessment",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        // Smoking History
        Text("Smoking History", style = MaterialTheme.typography.labelLarge)
        SmokingHistory.entries.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = record.smokingHistory == option,
                    onClick = { onUpdate(record.copy(smokingHistory = option)) }
                )
                Text(option.displayName)
            }
        }
        
        // Packs per day (if current smoker)
        AnimatedVisibility(visible = record.smokingHistory == SmokingHistory.CURRENT_SMOKER) {
            OutlinedTextField(
                value = record.packsPerDay?.toString() ?: "",
                onValueChange = { 
                    onUpdate(record.copy(packsPerDay = it.toIntOrNull()))
                },
                label = { Text("Packs per day") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        
        HorizontalDivider()
        
        // Alcohol Intake
        Text("Alcohol Intake", style = MaterialTheme.typography.labelLarge)
        AlcoholIntake.entries.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                RadioButton(
                    selected = record.alcoholIntake == option,
                    onClick = { onUpdate(record.copy(alcoholIntake = option)) }
                )
                Text(option.displayName)
            }
        }
    }
}

@Composable
private fun FamilyHistoryStep(
    record: FPERecord,
    onUpdate: (FPERecord) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Family History",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Text(
            "Select all conditions that apply to first-degree relatives (parents, siblings, children):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        FamilyHistoryCheckbox("Diabetes Mellitus", record.familyHistoryDiabetes) {
            onUpdate(record.copy(familyHistoryDiabetes = it))
        }
        
        FamilyHistoryCheckbox("Hypertension", record.familyHistoryHypertension) {
            onUpdate(record.copy(familyHistoryHypertension = it))
        }
        
        FamilyHistoryCheckbox("Cancer", record.familyHistoryCancer) {
            onUpdate(record.copy(familyHistoryCancer = it))
        }
        
        FamilyHistoryCheckbox("Heart Disease", record.familyHistoryHeartDisease) {
            onUpdate(record.copy(familyHistoryHeartDisease = it))
        }
        
        FamilyHistoryCheckbox("Stroke", record.familyHistoryStroke) {
            onUpdate(record.copy(familyHistoryStroke = it))
        }
        
        FamilyHistoryCheckbox("Kidney Disease", record.familyHistoryKidneyDisease) {
            onUpdate(record.copy(familyHistoryKidneyDisease = it))
        }
        
        FamilyHistoryCheckbox("Asthma/COPD", record.familyHistoryAsthma) {
            onUpdate(record.copy(familyHistoryAsthma = it))
        }
    }
}

@Composable
private fun FamilyHistoryCheckbox(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun MeasurementsStep(
    record: FPERecord,
    onUpdate: (FPERecord) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Anthropometrics & Vitals",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = record.weight?.toString() ?: "",
                onValueChange = { onUpdate(record.copy(weight = it.toFloatOrNull())) },
                label = { Text("Weight (kg)") },
                modifier = Modifier.weight(1f)
            )
            
            OutlinedTextField(
                value = record.height?.toString() ?: "",
                onValueChange = { onUpdate(record.copy(height = it.toFloatOrNull())) },
                label = { Text("Height (cm)") },
                modifier = Modifier.weight(1f)
            )
        }
        
        // BMI display
        record.bmi?.let { bmi ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when (record.bmiCategory) {
                        BMICategory.NORMAL -> ClinicalColors.SuccessContainer
                        BMICategory.UNDERWEIGHT -> ClinicalColors.InfoContainer
                        else -> ClinicalColors.WarningContainer
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "BMI: ${String.format("%.1f", bmi)}",
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        record.bmiCategory?.displayName ?: "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        HorizontalDivider()
        
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(
                value = record.systolicBP?.toString() ?: "",
                onValueChange = { onUpdate(record.copy(systolicBP = it.toIntOrNull())) },
                label = { Text("Systolic BP") },
                modifier = Modifier.weight(1f)
            )
            
            OutlinedTextField(
                value = record.diastolicBP?.toString() ?: "",
                onValueChange = { onUpdate(record.copy(diastolicBP = it.toIntOrNull())) },
                label = { Text("Diastolic BP") },
                modifier = Modifier.weight(1f)
            )
        }
        
        OutlinedTextField(
            value = record.bloodGlucose?.toString() ?: "",
            onValueChange = { onUpdate(record.copy(bloodGlucose = it.toFloatOrNull())) },
            label = { Text("Fasting Blood Glucose (mg/dL)") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ReviewStep(record: FPERecord) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Review FPE Data",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                ReviewRow("Smoking", record.smokingHistory.displayName)
                ReviewRow("Alcohol", record.alcoholIntake.displayName)
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                ReviewRow("Family Hx DM", if (record.familyHistoryDiabetes) "Yes" else "No")
                ReviewRow("Family Hx HTN", if (record.familyHistoryHypertension) "Yes" else "No")
                ReviewRow("Family Hx Cancer", if (record.familyHistoryCancer) "Yes" else "No")
                
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                
                ReviewRow("Weight", "${record.weight ?: "-"} kg")
                ReviewRow("Height", "${record.height ?: "-"} cm")
                ReviewRow("BMI", record.bmi?.let { String.format("%.1f", it) } ?: "-")
                ReviewRow("BP", "${record.systolicBP ?: "-"}/${record.diastolicBP ?: "-"} mmHg")
            }
        }
        
        if (!record.isComplete) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ClinicalColors.WarningContainer)
            ) {
                Row(modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Default.Warning, null, tint = ClinicalColors.Warning)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Please complete all required fields before submission.")
                }
            }
        }
    }
}

@Composable
private fun ReviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}
