package com.neurohis.ui.sync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.ui.theme.ClinicalColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncStatusScreen(
    onBack: () -> Unit,
    viewModel: SyncStatusViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val pendingCount by viewModel.pendingSyncCount.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sync Status", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshStatus() }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val isPortrait = maxHeight > maxWidth

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Error banner
                item {
                    AnimatedVisibility(visible = uiState.error != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = ClinicalColors.CriticalContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ErrorOutline, null, tint = ClinicalColors.Critical, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(uiState.error ?: "", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.dismissError() }) { Text("Dismiss") }
                            }
                        }
                    }
                }

                // Verify result banner
                item {
                    AnimatedVisibility(visible = uiState.verifyResult != null) {
                        val result = uiState.verifyResult
                        val bgColor = if (result?.verified == true)
                            MaterialTheme.colorScheme.primaryContainer
                        else ClinicalColors.CriticalContainer
                        val icon = if (result?.verified == true) Icons.Default.CheckCircle else Icons.Default.Cancel

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = bgColor
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(result?.message ?: "", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.dismissVerifyResult() }) { Text("OK") }
                            }
                        }
                    }
                }

                // Network + Status header
                item {
                    NetworkStatusCard(isOnline = isOnline, isSyncing = uiState.isSyncing)
                }

                // Queue summary
                item {
                    QueueSummaryCard(
                        queueStatus = uiState.queueStatus,
                        pendingTransmissionCount = uiState.pendingTransmissionCount,
                        totalPending = pendingCount,
                        isLoading = uiState.isLoading
                    )
                }

                // Action buttons
                item {
                    ActionButtonsRow(
                        isSyncing = uiState.isSyncing,
                        isOnline = isOnline,
                        hasPending = pendingCount > 0,
                        onSyncNow = { viewModel.triggerSync() },
                        onRetryFailed = { viewModel.retryFailed() }
                    )
                }

                // Sync result (after manual trigger)
                if (uiState.lastSyncResult != null) {
                    item {
                        SyncResultCard(result = uiState.lastSyncResult!!)
                    }
                }

                // Recent transmissions header
                if (uiState.recentTransmissions.isNotEmpty()) {
                    item {
                        Text(
                            "Recent Transmissions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(uiState.recentTransmissions) { transmission ->
                        TransmissionCard(
                            info = transmission,
                            isVerifying = uiState.verifyingEncounterId == transmission.encounterId,
                            onVerify = { viewModel.verifyChecksum(transmission.encounterId) }
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun NetworkStatusCard(isOnline: Boolean, isSyncing: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOnline)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isOnline) "Online" else "Offline",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isSyncing) "Sync in progress..."
                    else if (isOnline) "Ready to sync"
                    else "Data stored locally, will sync when connected",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }
    }
}

@Composable
private fun QueueSummaryCard(
    queueStatus: com.neurohis.data.repository.SyncQueueStatus,
    pendingTransmissionCount: Int,
    totalPending: Int,
    isLoading: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Sync Queue",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (totalPending > 0)
                            MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            "$totalPending pending",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            QueueRow("Patients", queueStatus.pendingPatients, Icons.Default.Person)
            QueueRow("Encounters", queueStatus.pendingEncounters, Icons.Default.LocalHospital)
            QueueRow("Observations", queueStatus.pendingObservations, Icons.Default.MonitorHeart)
            QueueRow("Medications", queueStatus.pendingMedications, Icons.Default.Medication)
            QueueRow("Clinical Notes", queueStatus.pendingNotes, Icons.Default.Description)

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            QueueRow("Awaiting Transmission", pendingTransmissionCount, Icons.Default.CloudUpload)
        }
    }
}

@Composable
private fun QueueRow(label: String, count: Int, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (count > 0)
                MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                count.toString(),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ActionButtonsRow(
    isSyncing: Boolean,
    isOnline: Boolean,
    hasPending: Boolean,
    onSyncNow: () -> Unit,
    onRetryFailed: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onSyncNow,
            enabled = !isSyncing && isOnline,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Syncing...")
            } else {
                Icon(Icons.Default.CloudUpload, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sync Now")
            }
        }

        OutlinedButton(
            onClick = onRetryFailed,
            enabled = !isSyncing,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Replay, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Retry Failed")
        }
    }
}

@Composable
private fun SyncResultCard(result: com.neurohis.sync.SyncResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (result.success)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (result.success) Icons.Default.CheckCircle else Icons.Default.Warning,
                    null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (result.success) "Sync Completed" else "Sync Completed with Errors",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Pushed: ${result.pushed}", style = MaterialTheme.typography.bodySmall)
            Text("Pulled: ${result.pulled}", style = MaterialTheme.typography.bodySmall)
            Text("Audit Logs: ${result.auditLogsSynced}", style = MaterialTheme.typography.bodySmall)
            if (result.conflicts > 0) {
                Text("Conflicts: ${result.conflicts}", style = MaterialTheme.typography.bodySmall, color = ClinicalColors.Critical)
            }
            if (result.error != null) {
                Spacer(Modifier.height(4.dp))
                Text("Error: ${result.error}", style = MaterialTheme.typography.bodySmall, color = ClinicalColors.Critical)
            }
        }
    }
}

@Composable
private fun TransmissionCard(
    info: TransmissionInfo,
    isVerifying: Boolean,
    onVerify: () -> Unit
) {
    val statusColor = when (info.transmissionStatus) {
        "TRANSMITTED" -> MaterialTheme.colorScheme.primary
        "LOCKED" -> MaterialTheme.colorScheme.tertiary
        "PENDING_TRANSMISSION" -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    info.patientName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "MRN: ${info.patientMrn} | ${info.encounterType}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (info.transmittedAt != null) {
                    Text(
                        info.transmittedAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Status chip
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = statusColor.copy(alpha = 0.15f)
            ) {
                Text(
                    info.transmissionStatus.replace("_", " "),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }

            Spacer(Modifier.width(8.dp))

            // Verify button
            if (info.transmissionStatus == "TRANSMITTED" || info.transmissionStatus == "LOCKED") {
                IconButton(
                    onClick = onVerify,
                    enabled = !isVerifying
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.VerifiedUser, "Verify", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
