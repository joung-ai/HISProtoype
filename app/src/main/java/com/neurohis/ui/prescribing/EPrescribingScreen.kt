package com.neurohis.ui.prescribing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors
import com.neurohis.philhealth.pndf.*

/**
 * e-Prescribing Screen
 * 
 * Electronic prescription with:
 * - Medication search with formulary checks
 * - Drug interaction alerts
 * - Dosage calculator
 * - Sig (directions) builder
 * - Pharmacy routing
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EPrescribingScreen(
    patientId: String = "demo",
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMedication by remember { mutableStateOf<Medication?>(null) }
    var showDrugInteractionAlert by remember { mutableStateOf(false) }
    var prescriptionList by remember { mutableStateOf(listOf<Prescription>()) }
    
    // PNDF State
    var selectedPNDFDrug by remember { mutableStateOf<PNDFDrug?>(null) }
    var showNonPNDFWarning by remember { mutableStateOf(false) }
    var nonPNDFDrugName by remember { mutableStateOf("") }
    var pndfAlternative by remember { mutableStateOf<PNDFDrug?>(null) }
    var isPNDFSearching by remember { mutableStateOf(false) }
    
    // Mock current medications for interaction checking
    val currentMedications = remember {
        listOf("Aspirin 325mg", "Lisinopril 10mg", "Metformin 500mg")
    }
    
    // PNDF mock search results
    val pndfSearchResults = remember(searchQuery) {
        if (searchQuery.length >= 2) {
            PNDFSampleData.drugs.mapNotNull { drug ->
                val matchesBrand = drug.brandEquivalents.any { 
                    it.contains(searchQuery, ignoreCase = true) 
                }
                val matchesGeneric = drug.genericName.contains(searchQuery, ignoreCase = true)
                
                when {
                    matchesGeneric -> DrugSearchResult(
                        drug = drug,
                        matchType = MatchType.GENERIC_DIRECT,
                        isPNDF = true,
                        displayName = drug.genericName,
                        subtitle = drug.strengthForms.firstOrNull()
                    )
                    matchesBrand -> DrugSearchResult(
                        drug = drug,
                        matchType = MatchType.BRAND_TO_GENERIC,
                        isPNDF = true,
                        displayName = drug.genericName,
                        subtitle = "Brand: ${drug.brandEquivalents.find { it.contains(searchQuery, ignoreCase = true) }}",
                        matchedBrand = drug.brandEquivalents.find { it.contains(searchQuery, ignoreCase = true) }
                    )
                    else -> null
                }
            }
        } else emptyList()
    }
    
    // Old search (for non-PNDF fallback)
    val searchResults = remember(searchQuery) {
        if (searchQuery.length >= 2) {
            getMedicationCatalog().filter { 
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.genericName.contains(searchQuery, ignoreCase = true)
            }
        } else emptyList()
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("e-Prescribing")
                        Text(
                            text = "Patient: John Doe (MRN-2026-001234)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Badge(
                        containerColor = if (prescriptionList.isNotEmpty()) ClinicalColors.Success else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text("${prescriptionList.size}")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = { /* View cart */ }) {
                        Icon(Icons.Default.ShoppingCart, "Prescription Cart")
                    }
                }
            )
        },
        floatingActionButton = {
            if (prescriptionList.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { /* Send to pharmacy */ },
                    containerColor = ClinicalColors.Success,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Send, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send to Pharmacy (${prescriptionList.size})")
                }
            }
        }
    ) { padding ->
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Medication Search with PNDF Integration
            Column(modifier = Modifier.weight(0.5f)) {
                // PNDF Drug Search
                PNDFDrugSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    onDrugSelected = { drug ->
                        selectedPNDFDrug = drug
                        if (drug != null) {
                            // Convert PNDF drug to internal Medication format
                            selectedMedication = Medication(
                                id = drug.pndfCode,
                                name = drug.genericName,
                                genericName = drug.genericName,
                                doseForms = drug.strengthForms.joinToString(", "),
                                defaultDosage = drug.strengthForms.firstOrNull() ?: "",
                                formularyStatus = FormularyStatus.PREFERRED
                            )
                        }
                    },
                    searchResults = pndfSearchResults,
                    isLoading = isPNDFSearching
                )
                
                // Non-PNDF Warning Banner
                if (showNonPNDFWarning) {
                    Spacer(modifier = Modifier.height(12.dp))
                    NonPNDFWarningBanner(
                        drugName = nonPNDFDrugName,
                        suggestedAlternative = pndfAlternative,
                        onSwitchToGeneric = {
                            pndfAlternative?.let { alt ->
                                selectedPNDFDrug = alt
                                selectedMedication = Medication(
                                    id = alt.pndfCode,
                                    name = alt.genericName,
                                    genericName = alt.genericName,
                                    doseForms = alt.strengthForms.joinToString(", "),
                                    defaultDosage = alt.strengthForms.firstOrNull() ?: "",
                                    formularyStatus = FormularyStatus.PREFERRED
                                )
                            }
                            showNonPNDFWarning = false
                        },
                        onKeepBrand = { showNonPNDFWarning = false }
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Current Medications Warning
                CurrentMedicationsCard(medications = currentMedications)
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // PNDF Info Card
                if (pndfSearchResults.isNotEmpty()) {
                    Surface(
                        color = ClinicalColors.SuccessContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                null,
                                tint = ClinicalColors.Success,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${pndfSearchResults.size} PNDF-reimbursable drugs found",
                                style = MaterialTheme.typography.labelMedium,
                                color = ClinicalColors.Success
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
                
                // Fallback to non-PNDF search results
                if (searchResults.isNotEmpty() && pndfSearchResults.isEmpty()) {
                    Text(
                        text = "Search Results (${searchResults.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(searchResults) { medication ->
                            MedicationCard(
                                medication = medication,
                                isSelected = selectedMedication == medication,
                                onClick = { 
                                    selectedMedication = medication
                                    // Check for interactions
                                    if (medication.hasInteraction) {
                                        showDrugInteractionAlert = true
                                    }
                                }
                            )
                        }
                    }
                } else if (searchQuery.length >= 2) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No medications found",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Medication,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Search for medications",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            
            // Right: Prescription Details
            Surface(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                tonalElevation = 1.dp
            ) {
                if (selectedMedication != null) {
                    PrescriptionBuilder(
                        medication = selectedMedication!!,
                        onAddToPrescription = { prescription ->
                            prescriptionList = prescriptionList + prescription
                            selectedMedication = null
                            searchQuery = ""
                        },
                        onCancel = { selectedMedication = null }
                    )
                } else {
                    // Prescription Queue
                    PrescriptionQueue(
                        prescriptions = prescriptionList,
                        onRemove = { prescription ->
                            prescriptionList = prescriptionList.filter { it.id != prescription.id }
                        }
                    )
                }
            }
        }
    }
    
    // Drug Interaction Alert Dialog
    if (showDrugInteractionAlert && selectedMedication != null) {
        DrugInteractionAlert(
            medication = selectedMedication!!,
            currentMedications = currentMedications,
            onDismiss = { showDrugInteractionAlert = false },
            onProceed = { showDrugInteractionAlert = false }
        )
    }
}

@Composable
private fun CurrentMedicationsCard(medications: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = ClinicalColors.Warning.copy(alpha = 0.1f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = ClinicalColors.Warning,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Current Medications",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalColors.Warning
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            medications.forEach { med ->
                Text(
                    text = "• $med",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MedicationCard(
    medication: Medication,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        border = if (isSelected) 
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else 
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = medication.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (medication.hasInteraction) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = ClinicalColors.Critical.copy(alpha = 0.2f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = ClinicalColors.Critical,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Interaction",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClinicalColors.Critical
                                )
                            }
                        }
                    }
                }
                Text(
                    text = medication.genericName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormularyBadge(status = medication.formularyStatus)
                    Text(
                        text = medication.doseForms,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FormularyBadge(status: FormularyStatus) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = status.color.copy(alpha = 0.2f)
    ) {
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = status.color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun PrescriptionBuilder(
    medication: Medication,
    onAddToPrescription: (Prescription) -> Unit,
    onCancel: () -> Unit
) {
    var dosage by remember { mutableStateOf(medication.defaultDosage) }
    var frequency by remember { mutableStateOf("Once daily") }
    var duration by remember { mutableStateOf("30 days") }
    var quantity by remember { mutableStateOf("30") }
    var refills by remember { mutableStateOf("0") }
    var instructions by remember { mutableStateOf("") }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Prescribe: ${medication.name}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = medication.genericName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Dosage
        OutlinedTextField(
            value = dosage,
            onValueChange = { dosage = it },
            label = { Text("Dosage") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Frequency
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = frequency,
                onValueChange = { frequency = it },
                label = { Text("Frequency") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = duration,
                onValueChange = { duration = it },
                label = { Text("Duration") },
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Quantity & Refills
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = quantity,
                onValueChange = { quantity = it },
                label = { Text("Quantity") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = refills,
                onValueChange = { refills = it },
                label = { Text("Refills") },
                modifier = Modifier.weight(1f)
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Special Instructions
        OutlinedTextField(
            value = instructions,
            onValueChange = { instructions = it },
            label = { Text("Special Instructions") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Action Buttons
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
                onClick = {
                    val prescription = Prescription(
                        id = System.currentTimeMillis().toString(),
                        medication = medication,
                        dosage = dosage,
                        frequency = frequency,
                        duration = duration,
                        quantity = quantity.toIntOrNull() ?: 30,
                        refills = refills.toIntOrNull() ?: 0,
                        instructions = instructions
                    )
                    onAddToPrescription(prescription)
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add to Rx")
            }
        }
    }
}

@Composable
private fun PrescriptionQueue(
    prescriptions: List<Prescription>,
    onRemove: (Prescription) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Prescription Queue (${prescriptions.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (prescriptions.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Receipt,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No prescriptions yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Search and select medications to prescribe",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(prescriptions) { prescription ->
                    PrescriptionItem(
                        prescription = prescription,
                        onRemove = { onRemove(prescription) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PrescriptionItem(
    prescription: Prescription,
    onRemove: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prescription.medication.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${prescription.dosage} • ${prescription.frequency}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Qty: ${prescription.quantity} • Refills: ${prescription.refills}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = ClinicalColors.Critical
                )
            }
        }
    }
}

@Composable
private fun DrugInteractionAlert(
    medication: Medication,
    currentMedications: List<String>,
    onDismiss: () -> Unit,
    onProceed: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = ClinicalColors.Critical,
                modifier = Modifier.size(48.dp)
            )
        },
        title = { Text("Drug Interaction Alert") },
        text = {
            Column {
                Text("${medication.name} may interact with:")
                Spacer(modifier = Modifier.height(8.dp))
                currentMedications.filter { it.contains("Aspirin") || it.contains("Lisinopril") }.forEach { med ->
                    Text(
                        text = "• $med",
                        fontWeight = FontWeight.Bold,
                        color = ClinicalColors.Critical
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Please review the interaction details before proceeding.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onProceed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClinicalColors.Warning
                )
            ) {
                Text("Proceed Anyway")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Data classes
data class Medication(
    val id: String,
    val name: String,
    val genericName: String,
    val doseForms: String,
    val defaultDosage: String,
    val formularyStatus: FormularyStatus,
    val hasInteraction: Boolean = false
)

data class Prescription(
    val id: String,
    val medication: Medication,
    val dosage: String,
    val frequency: String,
    val duration: String,
    val quantity: Int,
    val refills: Int,
    val instructions: String
)

enum class FormularyStatus(val displayName: String, val color: Color) {
    PREFERRED("Preferred", Color(0xFF4CAF50)),
    COVERED("Covered", Color(0xFF2196F3)),
    PRIOR_AUTH("Prior Auth", Color(0xFFFFA726)),
    NOT_COVERED("Not Covered", Color(0xFFE53935))
}

fun getMedicationCatalog(): List<Medication> = listOf(
    Medication("1", "Metoprolol Succinate ER", "Metoprolol", "25mg, 50mg, 100mg tabs", "50mg", FormularyStatus.PREFERRED, hasInteraction = true),
    Medication("2", "Amlodipine Besylate", "Amlodipine", "2.5mg, 5mg, 10mg tabs", "5mg", FormularyStatus.PREFERRED),
    Medication("3", "Atorvastatin Calcium", "Atorvastatin", "10mg, 20mg, 40mg tabs", "20mg", FormularyStatus.PREFERRED),
    Medication("4", "Omeprazole DR", "Omeprazole", "20mg, 40mg caps", "20mg", FormularyStatus.COVERED),
    Medication("5", "Losartan Potassium", "Losartan", "25mg, 50mg, 100mg tabs", "50mg", FormularyStatus.PREFERRED),
    Medication("6", "Gabapentin", "Gabapentin", "100mg, 300mg, 400mg caps", "300mg", FormularyStatus.COVERED),
    Medication("7", "Prednisone", "Prednisone", "5mg, 10mg, 20mg tabs", "10mg", FormularyStatus.COVERED, hasInteraction = true),
    Medication("8", "Tramadol HCl", "Tramadol", "50mg tabs", "50mg", FormularyStatus.PRIOR_AUTH),
    Medication("9", "Clopidogrel Bisulfate", "Clopidogrel", "75mg tabs", "75mg", FormularyStatus.PREFERRED, hasInteraction = true),
    Medication("10", "Pantoprazole Sodium", "Pantoprazole", "20mg, 40mg tabs", "40mg", FormularyStatus.COVERED)
)
