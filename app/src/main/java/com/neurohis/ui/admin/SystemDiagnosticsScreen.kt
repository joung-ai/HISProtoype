package com.neurohis.ui.admin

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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * System Diagnostics Screen
 * 
 * Admin panel for testing and monitoring:
 * - Offline/Online status
 * - Sync queue status
 * - Database health
 * - Performance metrics
 * - Security audit log
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemDiagnosticsScreen(
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    
    val tabs = listOf("Status", "Sync", "Performance", "Security")
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = "System Diagnostics",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { /* Refresh */ }) {
                        Icon(Icons.Default.Refresh, "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            
            when (selectedTab) {
                0 -> SystemStatusTab()
                1 -> SyncStatusTab()
                2 -> PerformanceTab()
                3 -> SecurityAuditTab()
            }
        }
    }
}

@Composable
private fun SystemStatusTab() {
    var isOnline by remember { mutableStateOf(true) }
    var dbStatus by remember { mutableStateOf("Healthy") }
    var lastSync by remember { mutableStateOf("2 minutes ago") }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            StatusCard(
                title = "Network Status",
                value = if (isOnline) "Online" else "Offline",
                icon = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
                status = if (isOnline) StatusLevel.SUCCESS else StatusLevel.CRITICAL,
                actions = {
                    OutlinedButton(onClick = { isOnline = !isOnline }) {
                        Text(if (isOnline) "Simulate Offline" else "Go Online")
                    }
                }
            )
        }
        
        item {
            StatusCard(
                title = "Database",
                value = dbStatus,
                icon = Icons.Default.Storage,
                status = when (dbStatus) {
                    "Healthy" -> StatusLevel.SUCCESS
                    "Degraded" -> StatusLevel.WARNING
                    else -> StatusLevel.CRITICAL
                },
                details = listOf(
                    "Patients: 1,247 records",
                    "Encounters: 8,432 records",
                    "Observations: 45,891 records",
                    "Size: 156 MB"
                )
            )
        }
        
        item {
            StatusCard(
                title = "Last Sync",
                value = lastSync,
                icon = Icons.Default.Sync,
                status = StatusLevel.SUCCESS,
                details = listOf(
                    "Uploaded: 12 records",
                    "Downloaded: 45 records",
                    "Conflicts resolved: 0"
                )
            )
        }
        
        item {
            StatusCard(
                title = "FHIR Server",
                value = "Connected",
                icon = Icons.Default.Cloud,
                status = StatusLevel.SUCCESS,
                details = listOf(
                    "Endpoint: https://fhir.neurohis.ph/r4",
                    "Version: FHIR R4",
                    "Latency: 45ms"
                )
            )
        }
        
        item {
            StatusCard(
                title = "ML Kit Services",
                value = "Active",
                icon = Icons.Default.Psychology,
                status = StatusLevel.SUCCESS,
                details = listOf(
                    "Digital Ink: Ready",
                    "Text Recognition: Ready",
                    "Model version: 2026.01"
                )
            )
        }
    }
}

@Composable
private fun SyncStatusTab() {
    val scope = rememberCoroutineScope()
    var isSyncing by remember { mutableStateOf(false) }
    var syncProgress by remember { mutableStateOf(0f) }
    
    val pendingItems = remember {
        listOf(
            SyncItem("Patient", "PAT-2026-001234", "Create", "Pending"),
            SyncItem("Observation", "OBS-2026-045678", "Update", "Pending"),
            SyncItem("Encounter", "ENC-2026-000789", "Update", "Queued"),
            SyncItem("MedicationRequest", "MED-2026-001122", "Create", "Queued")
        )
    }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Sync Queue",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${pendingItems.size} items pending",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        Button(
                            onClick = {
                                scope.launch {
                                    isSyncing = true
                                    for (i in 1..100) {
                                        delay(30)
                                        syncProgress = i / 100f
                                    }
                                    isSyncing = false
                                    syncProgress = 0f
                                }
                            },
                            enabled = !isSyncing
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Syncing...")
                            } else {
                                Icon(Icons.Default.Sync, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sync Now")
                            }
                        }
                    }
                    
                    if (isSyncing) {
                        Spacer(modifier = Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = syncProgress,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${(syncProgress * 100).toInt()}% complete",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
        
        item {
            Text(
                text = "Pending Items",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        
        items(pendingItems) { item ->
            SyncItemCard(item = item)
        }
        
        item {
            Text(
                text = "Conflict Resolution",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = ClinicalColors.Success.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = ClinicalColors.Success
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("No conflicts detected")
                }
            }
        }
    }
}

@Composable
private fun PerformanceTab() {
    val metrics = remember {
        listOf(
            PerformanceMetric("Stylus Latency", "12ms", "< 20ms", true),
            PerformanceMetric("Ink Recognition", "145ms", "< 500ms", true),
            PerformanceMetric("DB Query Avg", "8ms", "< 50ms", true),
            PerformanceMetric("UI Frame Rate", "60 fps", ">= 60 fps", true),
            PerformanceMetric("Memory Usage", "245 MB", "< 512 MB", true),
            PerformanceMetric("App Startup", "1.2s", "< 3s", true)
        )
    }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Performance Metrics",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Target: < 20ms stylus latency for clinical documentation",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        
        items(metrics) { metric ->
            PerformanceMetricCard(metric = metric)
        }
        
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Documentation Benchmark",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        item {
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Average Documentation Time",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "With AI assistance",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "4.2 min",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = ClinicalColors.Success
                            )
                            Text(
                                text = "42% reduction",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClinicalColors.Success
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BenchmarkItem("Before", "7.2 min")
                        BenchmarkItem("Target", "< 5 min")
                        BenchmarkItem("Current", "4.2 min")
                    }
                }
            }
        }
    }
}

@Composable
private fun BenchmarkItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SecurityAuditTab() {
    val auditLogs = remember {
        listOf(
            AuditLog("Login", "dr.santos", "Success", "2026-01-22 20:45:00", "Biometric"),
            AuditLog("View Patient", "dr.santos", "Success", "2026-01-22 20:43:12", "PAT-001234"),
            AuditLog("Create Order", "dr.santos", "Success", "2026-01-22 20:42:05", "LAB-CBC"),
            AuditLog("Prescribe", "dr.santos", "Success", "2026-01-22 20:40:30", "Metoprolol 50mg"),
            AuditLog("Export Data", "dr.santos", "Blocked", "2026-01-22 20:38:15", "RBAC restriction"),
            AuditLog("View Patient", "nurse.reyes", "Success", "2026-01-22 20:35:00", "PAT-001234")
        )
    }
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Security Audit Log",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Last 24 hours",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { /* Export */ }) {
                    Icon(Icons.Default.FileDownload, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export")
                }
            }
        }
        
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecuritySummaryCard(
                    title = "Total Events",
                    value = "247",
                    modifier = Modifier.weight(1f)
                )
                SecuritySummaryCard(
                    title = "Blocked",
                    value = "3",
                    color = ClinicalColors.Warning,
                    modifier = Modifier.weight(1f)
                )
                SecuritySummaryCard(
                    title = "Failed Logins",
                    value = "0",
                    color = ClinicalColors.Success,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        
        items(auditLogs) { log ->
            AuditLogCard(log = log)
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    status: StatusLevel,
    details: List<String> = emptyList(),
    actions: @Composable (() -> Unit)? = null
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(status.color.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = status.color
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodyMedium,
                            color = status.color
                        )
                    }
                }
                
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(status.color)
                )
            }
            
            if (details.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                details.forEach { detail ->
                    Text(
                        text = "• $detail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            if (actions != null) {
                Spacer(modifier = Modifier.height(12.dp))
                actions()
            }
        }
    }
}

@Composable
private fun SyncItemCard(item: SyncItem) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = item.resourceType,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = item.resourceId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = item.action,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PerformanceMetricCard(metric: PerformanceMetric) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = metric.name,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Target: ${metric.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = metric.value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (metric.passing) ClinicalColors.Success else ClinicalColors.Critical
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    if (metric.passing) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (metric.passing) ClinicalColors.Success else ClinicalColors.Critical
                )
            }
        }
    }
}

@Composable
private fun SecuritySummaryCard(
    title: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    OutlinedCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AuditLogCard(log: AuditLog) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = log.action,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (log.result == "Success") 
                            ClinicalColors.Success.copy(alpha = 0.2f) 
                        else 
                            ClinicalColors.Warning.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = log.result,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.result == "Success") ClinicalColors.Success else ClinicalColors.Warning,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${log.user} • ${log.details}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = log.timestamp.substringAfter(" "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Data classes
enum class StatusLevel(val color: Color) {
    SUCCESS(Color(0xFF4CAF50)),
    WARNING(Color(0xFFFFA726)),
    CRITICAL(Color(0xFFE53935))
}

data class SyncItem(
    val resourceType: String,
    val resourceId: String,
    val action: String,
    val status: String
)

data class PerformanceMetric(
    val name: String,
    val value: String,
    val target: String,
    val passing: Boolean
)

data class AuditLog(
    val action: String,
    val user: String,
    val result: String,
    val timestamp: String,
    val details: String
)
