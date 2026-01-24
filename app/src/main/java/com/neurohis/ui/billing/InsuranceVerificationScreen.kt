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
 * Insurance Eligibility Verification Screen
 * 
 * Real-time insurance eligibility checking:
 * - Patient insurance information
 * - Coverage verification status
 * - Benefits summary
 * - Pre-authorization requirements
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsuranceVerificationScreen(
    patientId: String = "demo",
    modifier: Modifier = Modifier
) {
    var isVerifying by remember { mutableStateOf(false) }
    
    // Mock patient insurance data
    val insuranceInfo = remember {
        InsuranceInfo(
            patientName = "John Doe",
            patientMRN = "MRN-2026-001234",
            primaryInsurance = Insurance(
                payerId = "PHILHEALTH",
                payerName = "PhilHealth",
                memberId = "01-234567890-1",
                groupNumber = "EMPLOYEE",
                planType = "Universal Health Care",
                effectiveDate = "Jan 1, 2026",
                terminationDate = "Dec 31, 2026",
                status = VerificationStatus.VERIFIED,
                lastVerified = "Jan 22, 2026 15:30"
            ),
            secondaryInsurance = Insurance(
                payerId = "MAXICARE",
                payerName = "Maxicare",
                memberId = "MAX-9876543",
                groupNumber = "CORP-500",
                planType = "Gold Plan",
                effectiveDate = "Jan 1, 2026",
                terminationDate = "Dec 31, 2026",
                status = VerificationStatus.PENDING,
                lastVerified = null
            ),
            benefits = listOf(
                Benefit("Inpatient", "80% coverage", "₱50,000 deductible met"),
                Benefit("Outpatient", "70% coverage", "₱5,000 copay per visit"),
                Benefit("Laboratory", "100% coverage", "Pre-approved"),
                Benefit("Imaging", "80% coverage", "Prior auth required"),
                Benefit("Medications", "50% coverage", "Formulary only"),
                Benefit("Emergency", "100% coverage", "No prior auth needed")
            )
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Insurance Verification") },
                actions = {
                    IconButton(onClick = { isVerifying = true }) {
                        Icon(Icons.Default.Refresh, "Reverify")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Patient Header
            item {
                PatientInsuranceHeader(
                    patientName = insuranceInfo.patientName,
                    patientMRN = insuranceInfo.patientMRN
                )
            }
            
            // Primary Insurance
            item {
                InsuranceCard(
                    title = "Primary Insurance",
                    insurance = insuranceInfo.primaryInsurance,
                    onVerify = { isVerifying = true }
                )
            }
            
            // Secondary Insurance
            insuranceInfo.secondaryInsurance?.let { secondary ->
                item {
                    InsuranceCard(
                        title = "Secondary Insurance",
                        insurance = secondary,
                        onVerify = { isVerifying = true }
                    )
                }
            }
            
            // Benefits Summary
            item {
                BenefitsSummaryCard(benefits = insuranceInfo.benefits)
            }
            
            // Pre-Authorization Alerts
            item {
                PreAuthorizationCard()
            }
        }
    }
    
    // Verification in progress dialog
    if (isVerifying) {
        AlertDialog(
            onDismissRequest = { isVerifying = false },
            icon = { CircularProgressIndicator(modifier = Modifier.size(48.dp)) },
            title = { Text("Verifying Eligibility") },
            text = { Text("Connecting to payer system...") },
            confirmButton = {
                TextButton(onClick = { isVerifying = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PatientInsuranceHeader(
    patientName: String,
    patientMRN: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = patientName.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column {
                Text(
                    text = patientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = patientMRN,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InsuranceCard(
    title: String,
    insurance: Insurance,
    onVerify: () -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = insurance.status.color.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = insurance.status.icon,
                            contentDescription = null,
                            tint = insurance.status.color,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = insurance.status.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = insurance.status.color,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Insurance details grid
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(label = "Payer", value = insurance.payerName)
                    DetailItem(label = "Member ID", value = insurance.memberId)
                    DetailItem(label = "Group #", value = insurance.groupNumber)
                }
                Column(modifier = Modifier.weight(1f)) {
                    DetailItem(label = "Plan Type", value = insurance.planType)
                    DetailItem(label = "Effective", value = insurance.effectiveDate)
                    DetailItem(label = "Terminates", value = insurance.terminationDate)
                }
            }
            
            insurance.lastVerified?.let { lastVerified ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Last verified: $lastVerified",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            if (insurance.status != VerificationStatus.VERIFIED) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onVerify,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Verified, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verify Now")
                }
            }
        }
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BenefitsSummaryCard(benefits: List<Benefit>) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Benefits Summary",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            benefits.forEach { benefit ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = benefit.category,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = benefit.coverage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = ClinicalColors.Success
                        )
                        Text(
                            text = benefit.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (benefit != benefits.last()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreAuthorizationCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = ClinicalColors.Warning.copy(alpha = 0.1f),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.Warning,
                contentDescription = null,
                tint = ClinicalColors.Warning,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = "Pre-Authorization Required",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalColors.Warning
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Imaging procedures require prior authorization from PhilHealth. Please submit form PH-PA-01 before scheduling.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { /* Start pre-auth */ },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("Start Pre-Authorization")
                    Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// Data classes
data class InsuranceInfo(
    val patientName: String,
    val patientMRN: String,
    val primaryInsurance: Insurance,
    val secondaryInsurance: Insurance? = null,
    val benefits: List<Benefit>
)

data class Insurance(
    val payerId: String,
    val payerName: String,
    val memberId: String,
    val groupNumber: String,
    val planType: String,
    val effectiveDate: String,
    val terminationDate: String,
    val status: VerificationStatus,
    val lastVerified: String?
)

data class Benefit(
    val category: String,
    val coverage: String,
    val notes: String
)

enum class VerificationStatus(
    val displayName: String, 
    val color: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    VERIFIED("Verified", Color(0xFF4CAF50), Icons.Default.Verified),
    PENDING("Pending", Color(0xFFFFA726), Icons.Default.Schedule),
    EXPIRED("Expired", Color(0xFFE53935), Icons.Default.Error),
    NOT_FOUND("Not Found", Color(0xFF757575), Icons.Default.Help)
}
