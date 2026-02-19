package com.neurohis.ui.laboratory

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.data.local.entity.PatientEntity
import com.neurohis.ui.theme.ClinicalColors
import java.time.format.DateTimeFormatter

/**
 * Laboratory Screen - Lab order entry, result viewing, abnormal flagging.
 *
 * Features:
 * - Filter chips: All / Pending / Final / Abnormal / Critical
 * - Lab result cards with reference range bars
 * - Color-coded interpretation (Normal/High/Low/Critical)
 * - Lab order creation dialog
 * - Philippine clinical reference ranges
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaboratoryScreen(
    viewModel: LaboratoryViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val results by viewModel.filteredResults.collectAsState()
    val summary by viewModel.labSummary.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize()) {
        // Error banner
        uiState.errorMessage?.let { error ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Laboratory",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${summary.total} results • ${summary.pending} pending",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Button(
                onClick = { viewModel.showOrderDialog() },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Order")
            }
        }

        // Summary chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (summary.abnormal > 0) {
                SummaryChip(count = summary.abnormal, label = "Abnormal", color = ClinicalColors.Warning)
            }
            if (summary.critical > 0) {
                SummaryChip(count = summary.critical, label = "Critical", color = ClinicalColors.Critical)
            }
        }

        // Filter tabs
        ScrollableTabRow(
            selectedTabIndex = LabFilter.entries.indexOf(selectedFilter),
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 16.dp,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            LabFilter.entries.forEach { filter ->
                Tab(
                    selected = selectedFilter == filter,
                    onClick = { viewModel.setFilter(filter) },
                    text = {
                        val count = when (filter) {
                            LabFilter.ALL -> summary.total
                            LabFilter.PENDING -> summary.pending
                            LabFilter.FINAL -> summary.total - summary.pending
                            LabFilter.ABNORMAL -> summary.abnormal
                            LabFilter.CRITICAL -> summary.critical
                        }
                        Text("${filter.displayName} ($count)")
                    }
                )
            }
        }

        // Results list
        if (results.isEmpty()) {
            EmptyLabState(
                isFiltered = selectedFilter != LabFilter.ALL,
                isLoading = uiState.isLoading,
                onLoadDemo = { viewModel.createDemoLabResults() }
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(results, key = { it.observation.id }) { item ->
                    LabResultCard(item = item)
                }
            }
        }
    }

    // New order dialog
    if (uiState.showOrderDialog) {
        val patients by viewModel.allPatients.collectAsState()
        NewLabOrderDialog(
            patients = patients,
            onDismiss = { viewModel.hideOrderDialog() },
            onOrder = { patientId, code, name ->
                viewModel.createLabOrder(
                    patientId = patientId,
                    encounterId = null,
                    testCode = code,
                    testName = name
                )
            }
        )
    }
}

@Composable
private fun LabResultCard(item: LabResultWithPatient) {
    val obs = item.observation
    val patient = item.patient

    val interpretationColor = when (obs.interpretation) {
        "CRITICAL" -> ClinicalColors.Critical
        "HIGH" -> ClinicalColors.Warning
        "LOW" -> Color(0xFF2196F3)
        "NORMAL" -> ClinicalColors.Success
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusColor = when (obs.status) {
        "FINAL" -> ClinicalColors.Success
        "PRELIMINARY" -> ClinicalColors.Warning
        "REGISTERED" -> Color(0xFF9E9E9E)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val isCritical = obs.interpretation == "CRITICAL"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isCritical) {
            ClinicalColors.Critical.copy(alpha = 0.05f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (isCritical) 0.dp else 2.dp,
        border = if (isCritical) {
            androidx.compose.foundation.BorderStroke(2.dp, ClinicalColors.Critical.copy(alpha = 0.3f))
        } else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top row: test name + value
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isCritical) {
                            Icon(
                                Icons.Default.Warning,
                                null,
                                tint = ClinicalColors.Critical,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(end = 4.dp)
                            )
                        }
                        Text(
                            text = obs.codeDisplay,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${patient.givenName} ${patient.familyName} • ${patient.mrn}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                // Value display
                if (obs.valueNumber != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = formatLabValue(obs.valueNumber),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = interpretationColor
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = obs.valueUnit ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        obs.interpretation?.let {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = interpretationColor.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = it,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = interpretationColor
                                )
                            }
                        }
                    }
                } else {
                    // Pending result
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = obs.status,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Reference range bar
            if (obs.referenceRangeLow != null && obs.referenceRangeHigh != null) {
                ReferenceRangeBar(
                    value = obs.valueNumber,
                    low = obs.referenceRangeLow,
                    high = obs.referenceRangeHigh,
                    interpretationColor = interpretationColor
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Reference: ${formatLabValue(obs.referenceRangeLow)} - ${formatLabValue(obs.referenceRangeHigh)} ${obs.valueUnit ?: ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            Spacer(Modifier.height(6.dp))

            // Bottom metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.AccessTime,
                        null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                    Text(
                        text = obs.effectiveDateTime.format(DateTimeFormatter.ofPattern("MMM d, HH:mm")),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // LOINC code
                    Text(
                        text = "LOINC: ${obs.code}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

/**
 * Visual reference range bar showing where the result falls.
 */
@Composable
private fun ReferenceRangeBar(
    value: Double?,
    low: Double,
    high: Double,
    interpretationColor: Color
) {
    val range = high - low
    val extendedLow = low - range * 0.3
    val extendedHigh = high + range * 0.3
    val totalRange = extendedHigh - extendedLow

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        // Normal range highlight
        val normalStart = ((low - extendedLow) / totalRange).toFloat().coerceIn(0f, 1f)
        val normalEnd = ((high - extendedLow) / totalRange).toFloat().coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(normalEnd)
                .padding(start = (normalStart * 100).dp.coerceAtMost(200.dp))
                .clip(RoundedCornerShape(4.dp))
                .background(ClinicalColors.Success.copy(alpha = 0.3f))
        )

        // Value indicator
        if (value != null) {
            val valuePosition = ((value - extendedLow) / totalRange).toFloat().coerceIn(0.02f, 0.98f)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(valuePosition)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(interpretationColor)
                )
            }
        }
    }
}

@Composable
private fun EmptyLabState(
    isFiltered: Boolean,
    isLoading: Boolean,
    onLoadDemo: () -> Unit
) {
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
                        Icons.Default.Biotech,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
            Text(
                text = if (isFiltered) "No results match filter" else "No lab results",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            if (!isFiltered) {
                TextButton(
                    onClick = onLoadDemo,
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Load Demo Lab Results")
                }
            }
        }
    }
}

@Composable
private fun SummaryChip(count: Int, label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

/**
 * Common lab tests available for ordering (Philippine clinical labs).
 */
private val commonLabTests = listOf(
    "6690-2" to "Complete Blood Count (CBC)",
    "2345-7" to "Glucose, Fasting",
    "2160-0" to "Creatinine",
    "3094-0" to "Blood Urea Nitrogen (BUN)",
    "2823-3" to "Potassium",
    "2951-2" to "Sodium",
    "1742-6" to "ALT/SGPT",
    "1920-8" to "AST/SGOT",
    "1975-2" to "Total Bilirubin",
    "2093-3" to "Total Cholesterol",
    "33762-6" to "Troponin I",
    "14979-9" to "aPTT",
    "5902-2" to "PT/INR",
    "5767-9" to "Urinalysis",
    "2085-9" to "HDL Cholesterol",
    "18262-6" to "LDL Cholesterol",
    "2571-8" to "Triglycerides",
    "4548-4" to "HbA1c",
    "3016-3" to "TSH",
    "14682-9" to "Serum Creatinine (eGFR)"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewLabOrderDialog(
    patients: List<PatientEntity>,
    onDismiss: () -> Unit,
    onOrder: (patientId: String, code: String, name: String) -> Unit
) {
    var selectedPatient by remember { mutableStateOf<PatientEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredTests = remember(searchQuery) {
        if (searchQuery.isBlank()) commonLabTests
        else commonLabTests.filter { (_, name) ->
            name.contains(searchQuery, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (selectedPatient == null) "Select Patient"
                else "Order for ${selectedPatient!!.givenName} ${selectedPatient!!.familyName}"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (selectedPatient == null) {
                    // Step 1: Patient picker
                    if (patients.isEmpty()) {
                        Text(
                            text = "No patients found. Register a patient first or load demo data.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 350.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(patients) { patient ->
                                Surface(
                                    onClick = { selectedPatient = patient },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            null,
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${patient.givenName} ${patient.familyName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = patient.mrn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                            )
                                        }
                                        Icon(
                                            Icons.Default.ChevronRight,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Step 2: Test picker
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search tests") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredTests) { (code, name) ->
                            Surface(
                                onClick = { onOrder(selectedPatient!!.id, code, name) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Biotech,
                                        null,
                                        modifier = Modifier.size(20.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "LOINC: $code",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        )
                                    }
                                    Icon(
                                        Icons.Default.Add,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (selectedPatient != null) {
                TextButton(onClick = { selectedPatient = null }) {
                    Text("Back")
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

private fun formatLabValue(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format("%.2f", value)
    }
}
