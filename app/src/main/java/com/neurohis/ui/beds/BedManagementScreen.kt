package com.neurohis.ui.beds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors

/**
 * Bed Management Screen
 * 
 * Visual bed board for ADT (Admit/Discharge/Transfer):
 * - Ward overview with bed grid
 * - Bed status indicators
 * - Quick admit/discharge/transfer actions
 * - Occupancy statistics
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedManagementScreen(
    modifier: Modifier = Modifier
) {
    var selectedWard by remember { mutableStateOf("Ward 3B") }
    var selectedBed by remember { mutableStateOf<Bed?>(null) }
    var showAdtDialog by remember { mutableStateOf(false) }
    
    // Mock bed data
    val beds = remember { getSampleBeds() }
    
    // Calculate stats
    val occupiedBeds = beds.count { it.status == BedStatus.OCCUPIED }
    val totalBeds = beds.size
    val occupancyRate = (occupiedBeds.toFloat() / totalBeds * 100).toInt()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Bed Management")
                        Text(
                            text = selectedWard,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Switch ward */ }) {
                        Icon(Icons.Default.SwapHoriz, "Switch Ward")
                    }
                    IconButton(onClick = { /* Refresh */ }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdtDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(Icons.Default.PersonAdd, "Admit Patient")
            }
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Occupancy Stats Bar
            OccupancyStatsBar(
                occupied = occupiedBeds,
                total = totalBeds,
                occupancyRate = occupancyRate,
                modifier = Modifier.padding(16.dp)
            )
            
            // Bed Status Legend
            BedStatusLegend(modifier = Modifier.padding(horizontal = 16.dp))
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Bed Grid
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(beds) { bed ->
                    BedCard(
                        bed = bed,
                        isSelected = selectedBed == bed,
                        onClick = { selectedBed = bed }
                    )
                }
            }
        }
    }
    
    // ADT Dialog
    if (showAdtDialog) {
        AdtActionDialog(
            onDismiss = { showAdtDialog = false },
            onAdmit = { showAdtDialog = false },
            onDischarge = { showAdtDialog = false },
            onTransfer = { showAdtDialog = false }
        )
    }
    
    // Selected Bed Detail Sheet
    selectedBed?.let { bed ->
        if (bed.status == BedStatus.OCCUPIED) {
            BedDetailBottomSheet(
                bed = bed,
                onDismiss = { selectedBed = null },
                onDischarge = { selectedBed = null },
                onTransfer = { selectedBed = null }
            )
        }
    }
}

@Composable
private fun OccupancyStatsBar(
    occupied: Int,
    total: Int,
    occupancyRate: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(value = total.toString(), label = "Total Beds")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            StatItem(value = occupied.toString(), label = "Occupied")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            StatItem(value = (total - occupied).toString(), label = "Available")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            StatItem(
                value = "$occupancyRate%",
                label = "Occupancy",
                valueColor = when {
                    occupancyRate >= 90 -> ClinicalColors.Critical
                    occupancyRate >= 75 -> ClinicalColors.Warning
                    else -> ClinicalColors.Success
                }
            )
        }
    }
}

@Composable
private fun StatItem(
    value: String,
    label: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BedStatusLegend(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BedStatus.entries.forEach { status ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(status.color)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = status.displayName,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun BedCard(
    bed: Bed,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable(onClick = onClick)
            .then(
                if (isSelected) Modifier.border(
                    2.dp,
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.shapes.medium
                ) else Modifier
            ),
        shape = MaterialTheme.shapes.medium,
        color = bed.status.color.copy(alpha = 0.15f),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Bed Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = bed.bedNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = when (bed.status) {
                        BedStatus.AVAILABLE -> Icons.Default.CheckCircle
                        BedStatus.OCCUPIED -> Icons.Default.Person
                        BedStatus.RESERVED -> Icons.Default.Schedule
                        BedStatus.CLEANING -> Icons.Default.CleaningServices
                        BedStatus.MAINTENANCE -> Icons.Default.Build
                    },
                    contentDescription = null,
                    tint = bed.status.color,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            // Patient Info (if occupied)
            if (bed.status == BedStatus.OCCUPIED && bed.patient != null) {
                Column {
                    Text(
                        text = bed.patient.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = bed.patient.diagnosis,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = bed.status.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = bed.status.color
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BedDetailBottomSheet(
    bed: Bed,
    onDismiss: () -> Unit,
    onDischarge: () -> Unit,
    onTransfer: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = "Bed ${bed.bedNumber}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            bed.patient?.let { patient ->
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = patient.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = patient.mrn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Diagnosis: ${patient.diagnosis}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Attending: ${patient.attending}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Admitted: ${patient.admittedDate}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onTransfer,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Transfer")
                }
                
                Button(
                    onClick = onDischarge,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClinicalColors.Success
                    )
                ) {
                    Icon(Icons.Default.Logout, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Discharge")
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun AdtActionDialog(
    onDismiss: () -> Unit,
    onAdmit: () -> Unit,
    onDischarge: () -> Unit,
    onTransfer: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ADT Actions") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdtActionButton(
                    icon = Icons.Default.PersonAdd,
                    text = "Admit Patient",
                    color = ClinicalColors.Success,
                    onClick = onAdmit
                )
                AdtActionButton(
                    icon = Icons.Default.Logout,
                    text = "Discharge Patient",
                    color = ClinicalColors.Info,
                    onClick = onDischarge
                )
                AdtActionButton(
                    icon = Icons.Default.SwapHoriz,
                    text = "Transfer Patient",
                    color = ClinicalColors.Warning,
                    onClick = onTransfer
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AdtActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = color)
            Spacer(modifier = Modifier.width(16.dp))
            Text(text, fontWeight = FontWeight.Medium)
        }
    }
}

// Data classes
data class Bed(
    val id: String,
    val bedNumber: String,
    val ward: String,
    val status: BedStatus,
    val patient: BedPatient? = null
)

data class BedPatient(
    val name: String,
    val mrn: String,
    val diagnosis: String,
    val attending: String,
    val admittedDate: String
)

enum class BedStatus(val displayName: String, val color: Color) {
    AVAILABLE("Available", Color(0xFF4CAF50)),
    OCCUPIED("Occupied", Color(0xFF2196F3)),
    RESERVED("Reserved", Color(0xFFFFA726)),
    CLEANING("Cleaning", Color(0xFF9C27B0)),
    MAINTENANCE("Maintenance", Color(0xFF757575))
}

fun getSampleBeds(): List<Bed> = listOf(
    Bed("1", "3B-01", "Ward 3B", BedStatus.OCCUPIED, BedPatient("John Doe", "MRN-001234", "Acute MI", "Dr. Chen", "Jan 21")),
    Bed("2", "3B-02", "Ward 3B", BedStatus.AVAILABLE),
    Bed("3", "3B-03", "Ward 3B", BedStatus.OCCUPIED, BedPatient("Jane Smith", "MRN-001235", "Pneumonia", "Dr. Lee", "Jan 20")),
    Bed("4", "3B-04", "Ward 3B", BedStatus.CLEANING),
    Bed("5", "3B-05", "Ward 3B", BedStatus.RESERVED),
    Bed("6", "3B-06", "Ward 3B", BedStatus.OCCUPIED, BedPatient("Bob Johnson", "MRN-001236", "CHF Exacerbation", "Dr. Chen", "Jan 19")),
    Bed("7", "3B-07", "Ward 3B", BedStatus.AVAILABLE),
    Bed("8", "3B-08", "Ward 3B", BedStatus.MAINTENANCE),
    Bed("9", "3B-09", "Ward 3B", BedStatus.OCCUPIED, BedPatient("Alice Brown", "MRN-001237", "DKA", "Dr. Patel", "Jan 21")),
    Bed("10", "3B-10", "Ward 3B", BedStatus.AVAILABLE),
    Bed("11", "3B-11", "Ward 3B", BedStatus.OCCUPIED, BedPatient("Charlie Wilson", "MRN-001238", "CVA", "Dr. Lee", "Jan 18")),
    Bed("12", "3B-12", "Ward 3B", BedStatus.AVAILABLE)
)
