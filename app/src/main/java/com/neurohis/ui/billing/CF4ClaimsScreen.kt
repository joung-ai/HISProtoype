package com.neurohis.ui.billing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.philhealth.cf4.ClaimStatus
import com.neurohis.philhealth.cf4.ClaimType
import com.neurohis.philhealth.cf4.PendingClaim
import com.neurohis.ui.theme.ClinicalColors

/**
 * CF4 Claims Screen
 *
 * PhilHealth Claim Form 4 management:
 * - View all pending/synced claims from PendingClaimDao (real data)
 * - Generate CF4 from completed encounters
 * - Approve claims with revenue alerts
 * - Track sync status and PhilHealth tracking numbers
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CF4ClaimsScreen(
    viewModel: BillingViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val allClaims by viewModel.allClaims.collectAsState()
    val claimSummary by viewModel.claimSummary.collectAsState()
    val billableEncounters by viewModel.billableEncounters.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    var selectedFilter by remember { mutableStateOf(CF4Filter.ALL) }
    var showGenerateDialog by remember { mutableStateOf(false) }
    var showXmlPreview by remember { mutableStateOf<PendingClaim?>(null) }

    val filteredClaims = when (selectedFilter) {
        CF4Filter.ALL -> allClaims
        CF4Filter.NEEDS_REVIEW -> allClaims.filter { it.status == ClaimStatus.PENDING_VALIDATION }
        CF4Filter.PENDING_SYNC -> allClaims.filter { it.status in listOf(ClaimStatus.PENDING_SYNC, ClaimStatus.SYNCING) }
        CF4Filter.SYNCED -> allClaims.filter { it.status == ClaimStatus.SYNCED }
        CF4Filter.FAILED -> allClaims.filter { it.status in listOf(ClaimStatus.FAILED, ClaimStatus.REJECTED) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("PhilHealth CF4 Claims")
                        Text(
                            text = "${claimSummary.total} claims • ₱${String.format("%,.0f", claimSummary.totalAmount)} total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showGenerateDialog = true }) {
                        Icon(Icons.Default.Add, "Generate CF4")
                    }
                }
            )
        },
        floatingActionButton = {
            if (claimSummary.pendingSync > 0) {
                ExtendedFloatingActionButton(
                    onClick = { /* Trigger bulk sync */ },
                    containerColor = ClinicalColors.Info,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.CloudUpload, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync ${claimSummary.pendingSync} Claims")
                }
            }
        }
    ) { padding ->
        if (allClaims.isEmpty() && !uiState.isGenerating) {
            // Empty state
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No PhilHealth Claims",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Generate CF4 claims from completed encounters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = { viewModel.createDemoClaims() }) {
                            Icon(Icons.Default.Science, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Load Demo Claims")
                        }
                        Button(onClick = { showGenerateDialog = true }) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate CF4")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary chips
                item {
                    ClaimSummaryRow(claimSummary)
                }

                // Filter chips
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CF4Filter.entries) { filter ->
                            val count = when (filter) {
                                CF4Filter.ALL -> allClaims.size
                                CF4Filter.NEEDS_REVIEW -> claimSummary.pendingValidation
                                CF4Filter.PENDING_SYNC -> claimSummary.pendingSync
                                CF4Filter.SYNCED -> claimSummary.synced
                                CF4Filter.FAILED -> claimSummary.failed + claimSummary.rejected
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text("${filter.displayName} ($count)") },
                                leadingIcon = if (selectedFilter == filter) {
                                    { Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }

                // Loading indicator
                if (uiState.isGenerating) {
                    item {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                // Claims list
                items(filteredClaims, key = { it.id }) { claim ->
                    CF4ClaimCard(
                        claim = claim,
                        onApprove = { viewModel.approveClaim(claim.id) },
                        onViewXml = { showXmlPreview = claim }
                    )
                }
            }
        }
    }

    // Error snackbar
    uiState.generationError?.let { error ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissError() },
            icon = { Icon(Icons.Default.Error, null, tint = ClinicalColors.Critical) },
            title = { Text("Error") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissError() }) {
                    Text("OK")
                }
            }
        )
    }

    // Generation success dialog
    uiState.lastGeneratedClaimId?.let { claimId ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissGenerationResult() },
            icon = { Icon(Icons.Default.CheckCircle, null, tint = ClinicalColors.Success) },
            title = { Text("CF4 Generated") },
            text = {
                Column {
                    Text("Claim ID: $claimId")
                    if (uiState.revenueAlerts > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ClinicalColors.Warning.copy(alpha = 0.1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, null, tint = ClinicalColors.Warning, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "${uiState.revenueAlerts} revenue alert(s) detected. Review before submission.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    uiState.lastXmlPreview?.let { preview ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("XML Preview:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = preview,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(8.dp),
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissGenerationResult() }) {
                    Text("OK")
                }
            }
        )
    }

    // Generate CF4 dialog - pick encounter
    if (showGenerateDialog) {
        GenerateCF4Dialog(
            encounters = billableEncounters,
            onGenerate = { encounterId ->
                viewModel.generateCF4(encounterId)
                showGenerateDialog = false
            },
            onDismiss = { showGenerateDialog = false }
        )
    }

    // XML Preview dialog
    showXmlPreview?.let { claim ->
        AlertDialog(
            onDismissRequest = { showXmlPreview = null },
            title = {
                Text("CF4 XML — ${claim.trackingNumber ?: "Claim #${claim.id}"}")
            },
            text = {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.heightIn(max = 400.dp)
                ) {
                    Text(
                        text = claim.xmlContent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showXmlPreview = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ClaimSummaryRow(summary: ClaimSummaryData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ClaimKpiChip(
            label = "Synced",
            value = "₱${String.format("%,.0f", summary.syncedAmount)}",
            count = summary.synced,
            color = ClinicalColors.Success,
            modifier = Modifier.weight(1f)
        )
        ClaimKpiChip(
            label = "Pending",
            value = "₱${String.format("%,.0f", summary.totalAmount - summary.syncedAmount)}",
            count = summary.pendingSync + summary.pendingValidation,
            color = ClinicalColors.Warning,
            modifier = Modifier.weight(1f)
        )
        ClaimKpiChip(
            label = "Failed",
            value = "${summary.failed + summary.rejected}",
            count = summary.failed + summary.rejected,
            color = ClinicalColors.Critical,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ClaimKpiChip(
    label: String,
    value: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.1f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = "$count claim(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CF4ClaimCard(
    claim: PendingClaim,
    onApprove: () -> Unit,
    onViewXml: () -> Unit
) {
    val statusColor = when (claim.status) {
        ClaimStatus.SYNCED -> ClinicalColors.Success
        ClaimStatus.PENDING_SYNC, ClaimStatus.SYNCING -> ClinicalColors.Info
        ClaimStatus.PENDING_VALIDATION, ClaimStatus.DRAFT -> ClinicalColors.Warning
        ClaimStatus.FAILED -> ClinicalColors.Critical
        ClaimStatus.REJECTED -> Color(0xFF880E4F)
        ClaimStatus.VALIDATED -> ClinicalColors.Success
    }

    val statusIcon = when (claim.status) {
        ClaimStatus.SYNCED -> Icons.Default.CloudDone
        ClaimStatus.PENDING_SYNC -> Icons.Default.CloudUpload
        ClaimStatus.SYNCING -> Icons.Default.Sync
        ClaimStatus.PENDING_VALIDATION -> Icons.Default.RateReview
        ClaimStatus.FAILED -> Icons.Default.CloudOff
        ClaimStatus.REJECTED -> Icons.Default.Cancel
        ClaimStatus.DRAFT -> Icons.Default.Edit
        ClaimStatus.VALIDATED -> Icons.Default.Verified
    }

    val isCritical = claim.status in listOf(ClaimStatus.PENDING_VALIDATION, ClaimStatus.FAILED)

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCritical) Modifier.border(
                    1.dp,
                    statusColor.copy(alpha = 0.5f),
                    MaterialTheme.shapes.medium
                ) else Modifier
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = claim.trackingNumber ?: "Claim #${claim.id}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "PIN: ${claim.philHealthPin}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "₱${String.format("%,.2f", claim.totalAmount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Status and metadata row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status chip
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = claim.status.name.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Claim type chip
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = claim.claimType.name,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Revenue alerts badge
                if (claim.revenueAlerts > 0 && !claim.isValidated) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = ClinicalColors.Warning.copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, null, tint = ClinicalColors.Warning, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${claim.revenueAlerts} alert(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClinicalColors.Warning
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Date
                Text(
                    text = claim.createdAt.toLocalDate().toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Error message
            claim.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ClinicalColors.Critical.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Error, null, tint = ClinicalColors.Critical, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = ClinicalColors.Critical
                        )
                    }
                }
            }

            // Synced info
            claim.syncedAt?.let { syncedAt ->
                claim.trackingNumber?.let { tracking ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = ClinicalColors.Success.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CloudDone, null, tint = ClinicalColors.Success, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Synced: $tracking (${syncedAt.toLocalDate()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = ClinicalColors.Success
                            )
                        }
                    }
                }
            }

            // Action buttons
            if (claim.status == ClaimStatus.PENDING_VALIDATION || claim.status == ClaimStatus.FAILED) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onViewXml,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("View XML")
                    }

                    if (claim.status == ClaimStatus.PENDING_VALIDATION) {
                        Button(
                            onClick = onApprove,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClinicalColors.Success
                            )
                        ) {
                            Icon(Icons.Default.Verified, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Approve & Queue")
                        }
                    }

                    if (claim.status == ClaimStatus.FAILED) {
                        Button(
                            onClick = { /* Retry sync */ },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry Sync")
                        }
                    }
                }
            } else {
                // View XML for synced claims too
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onViewXml) {
                    Icon(Icons.Default.Code, null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("View XML", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun GenerateCF4Dialog(
    encounters: List<BillableEncounter>,
    onGenerate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generate PhilHealth CF4") },
        text = {
            if (encounters.isEmpty()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Info,
                        null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No billable encounters found.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Complete or finish encounters to generate claims.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 400.dp)
                ) {
                    items(encounters) { billable ->
                        EncounterPickerCard(
                            billable = billable,
                            onClick = { onGenerate(billable.encounter.id) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EncounterPickerCard(
    billable: BillableEncounter,
    onClick: () -> Unit
) {
    val enc = billable.encounter
    val pat = billable.patient

    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        enabled = !billable.hasExistingClaim
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${pat.givenName} ${pat.familyName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${pat.mrn} • ${enc.encounterClass} • ${enc.status}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                enc.chiefComplaint?.let { cc ->
                    Text(
                        text = cc,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (billable.hasExistingClaim) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = ClinicalColors.Success.copy(alpha = 0.15f)
                ) {
                    Text(
                        "Claimed",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClinicalColors.Success,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                Icon(
                    Icons.Default.ChevronRight,
                    null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class CF4Filter(val displayName: String) {
    ALL("All"),
    NEEDS_REVIEW("Needs Review"),
    PENDING_SYNC("Pending Sync"),
    SYNCED("Synced"),
    FAILED("Failed")
}
