package com.neurohis.ui.billing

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

/**
 * Charge Capture Screen
 * 
 * Automatic charge capture from clinical activities:
 * - Auto-captured charges from orders, procedures, medications
 * - Manual charge entry
 * - Charge review and validation
 * - CPT/HCPCS code lookup
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargeCaptureScreen(
    encounterId: String = "demo",
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    val charges = remember { getSampleCharges() }
    
    // Calculate totals
    val pendingCharges = charges.filter { it.status == ChargeStatus.PENDING }
    val approvedCharges = charges.filter { it.status == ChargeStatus.APPROVED }
    val totalPending = pendingCharges.sumOf { it.amount }
    val totalApproved = approvedCharges.sumOf { it.amount }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Charge Capture")
                        Text(
                            text = "Encounter: ENC-2026-0042",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { /* Add manual charge */ }) {
                        Icon(Icons.Default.Add, "Add Charge")
                    }
                    IconButton(onClick = { /* Export */ }) {
                        Icon(Icons.Default.FileDownload, "Export")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { /* Submit for billing */ },
                containerColor = ClinicalColors.Success,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Send, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit to Billing")
            }
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Summary Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ChargeSummaryCard(
                    title = "Pending Review",
                    count = pendingCharges.size,
                    amount = totalPending,
                    color = ClinicalColors.Warning,
                    modifier = Modifier.weight(1f)
                )
                ChargeSummaryCard(
                    title = "Approved",
                    count = approvedCharges.size,
                    amount = totalApproved,
                    color = ClinicalColors.Success,
                    modifier = Modifier.weight(1f)
                )
                ChargeSummaryCard(
                    title = "Total Est.",
                    count = charges.size,
                    amount = totalPending + totalApproved,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            
            // Tabs
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("All Charges") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Pending (${pendingCharges.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Approved (${approvedCharges.size})") }
                )
            }
            
            // Charges List
            val displayCharges = when (selectedTab) {
                1 -> pendingCharges
                2 -> approvedCharges
                else -> charges
            }
            
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayCharges) { charge ->
                    ChargeCard(
                        charge = charge,
                        onApprove = { /* Approve charge */ },
                        onEdit = { /* Edit charge */ },
                        onDelete = { /* Delete charge */ }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChargeSummaryCard(
    title: String,
    count: Int,
    amount: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.1f),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$count items",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "₱${String.format("%,.2f", amount)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun ChargeCard(
    charge: Charge,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(charge.status.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = charge.type.icon,
                    contentDescription = null,
                    tint = charge.status.color,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Charge details
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = charge.description,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "₱${String.format("%,.2f", charge.amount)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "${charge.cptCode} • ${charge.type.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Text(
                    text = "Qty: ${charge.quantity} • ${charge.capturedAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                // Source badge
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (charge.isAutoCapture) 
                            ClinicalColors.Info.copy(alpha = 0.2f) 
                        else 
                            MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (charge.isAutoCapture) "Auto-captured" else "Manual",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = if (charge.isAutoCapture) ClinicalColors.Info else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = charge.status.color.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = charge.status.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = charge.status.color
                        )
                    }
                }
            }
            
            // Actions
            if (charge.status == ChargeStatus.PENDING) {
                Column {
                    IconButton(onClick = onApprove) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Approve",
                            tint = ClinicalColors.Success
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// Data classes
data class Charge(
    val id: String,
    val type: ChargeType,
    val cptCode: String,
    val description: String,
    val quantity: Int,
    val amount: Double,
    val status: ChargeStatus,
    val isAutoCapture: Boolean,
    val capturedAt: String,
    val sourceOrderId: String? = null
)

enum class ChargeType(val displayName: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    PROCEDURE(displayName = "Procedure", icon = Icons.Default.LocalHospital),
    LAB(displayName = "Laboratory", icon = Icons.Default.Science),
    IMAGING(displayName = "Imaging", icon = Icons.Default.CameraAlt),
    MEDICATION(displayName = "Medication", icon = Icons.Default.Medication),
    ROOM(displayName = "Room & Board", icon = Icons.Default.Hotel),
    SUPPLY(displayName = "Supplies", icon = Icons.Default.Inventory),
    OTHER(displayName = "Other", icon = Icons.Default.MoreHoriz)
}

enum class ChargeStatus(val displayName: String, val color: Color) {
    PENDING("Pending", Color(0xFFFFA726)),
    APPROVED("Approved", Color(0xFF4CAF50)),
    DENIED("Denied", Color(0xFFE53935)),
    BILLED("Billed", Color(0xFF2196F3))
}

fun getSampleCharges(): List<Charge> = listOf(
    Charge("1", ChargeType.LAB, "80053", "Comprehensive Metabolic Panel", 1, 1250.00, ChargeStatus.APPROVED, true, "08:32"),
    Charge("2", ChargeType.LAB, "85025", "Complete Blood Count (CBC)", 1, 450.00, ChargeStatus.APPROVED, true, "08:32"),
    Charge("3", ChargeType.IMAGING, "71046", "Chest X-Ray, 2 Views", 1, 850.00, ChargeStatus.PENDING, true, "09:15"),
    Charge("4", ChargeType.PROCEDURE, "93000", "Electrocardiogram (ECG)", 1, 650.00, ChargeStatus.PENDING, true, "09:45"),
    Charge("5", ChargeType.LAB, "84484", "Troponin I", 1, 1800.00, ChargeStatus.PENDING, true, "10:00"),
    Charge("6", ChargeType.MEDICATION, "J0290", "Aspirin 325mg IV", 1, 150.00, ChargeStatus.APPROVED, true, "08:45"),
    Charge("7", ChargeType.MEDICATION, "J2270", "Morphine Sulfate 2mg IV", 1, 280.00, ChargeStatus.PENDING, true, "11:30"),
    Charge("8", ChargeType.ROOM, "99223", "Hospital Admission - High Complexity", 1, 5500.00, ChargeStatus.APPROVED, false, "08:30"),
    Charge("9", ChargeType.SUPPLY, "A4206", "IV Catheter Kit", 1, 350.00, ChargeStatus.APPROVED, true, "08:35")
)
