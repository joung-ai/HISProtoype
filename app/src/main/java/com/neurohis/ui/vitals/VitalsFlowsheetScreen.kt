package com.neurohis.ui.vitals

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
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
import com.neurohis.bluetooth.*
import com.neurohis.ui.theme.AlertLevel
import com.neurohis.ui.theme.BedsideAlertColors
import com.neurohis.ui.theme.BedsideDimensions
import com.neurohis.ui.theme.BedsideModeButton
import com.neurohis.ui.theme.getAlertBackgroundColor
import com.neurohis.ui.theme.getAlertTextColor
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Vitals Flowsheet Screen - Primary home for nursing staff
 *
 * Features:
 * - Patient grid showing assigned ward patients
 * - Quick vitals entry with large touch targets
 * - Bedside mode toggle for high-contrast display
 * - Real-time vital sign alerts
 */
@Composable
fun VitalsFlowsheetScreen(
    viewModel: VitalsFlowsheetViewModel = hiltViewModel(),
    bluetoothViewModel: BluetoothVitalsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val patients by viewModel.assignedPatients.collectAsState()

    // Bluetooth states
    val connectionState by bluetoothViewModel.connectionState.collectAsState()
    val isScanning by bluetoothViewModel.isScanning.collectAsState()
    val hasPermissions by bluetoothViewModel.hasPermissions.collectAsState()
    val discoveredDevices by bluetoothViewModel.discoveredDevices.collectAsState()
    val connectedDevice by bluetoothViewModel.connectedDevice.collectAsState()
    val latestReading by bluetoothViewModel.latestReading.collectAsState()
    val bluetoothError by bluetoothViewModel.error.collectAsState()

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.all { it }) {
            bluetoothViewModel.onPermissionsGranted()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header with quick actions
        FlowsheetHeader(
            bedsideMode = uiState.bedsideMode,
            onToggleBedsideMode = { viewModel.toggleBedsideMode() },
            onRefresh = { viewModel.refreshPatients() },
            patientCount = patients.size
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Patient grid
        if (patients.isEmpty()) {
            EmptyPatientList()
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (uiState.bedsideMode) 350.dp else 300.dp),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(patients, key = { it.patientId }) { patient ->
                    PatientVitalsCard(
                        patient = patient,
                        isBedsideMode = uiState.bedsideMode,
                        onRecordVitals = { viewModel.startVitalsEntry(patient.patientId) },
                        onViewHistory = { viewModel.viewVitalsHistory(patient.patientId) }
                    )
                }
            }
        }
    }

    // Vitals entry dialog with Bluetooth integration
    if (uiState.showVitalsEntryDialog) {
        VitalsEntryDialog(
            patientName = uiState.selectedPatientName,
            onDismiss = { viewModel.dismissVitalsEntry() },
            onSave = { vitals -> viewModel.saveVitals(vitals) },
            // Bluetooth props
            connectionState = connectionState,
            isScanning = isScanning,
            hasPermissions = hasPermissions,
            discoveredDevices = discoveredDevices,
            connectedDevice = connectedDevice,
            latestReading = latestReading,
            bluetoothError = bluetoothError,
            onRequestPermissions = {
                permissionLauncher.launch(bluetoothViewModel.getRequiredPermissions())
            },
            onStartScan = { bluetoothViewModel.startScan() },
            onStopScan = { bluetoothViewModel.stopScan() },
            onConnect = { bluetoothViewModel.connect(it) },
            onDisconnect = { bluetoothViewModel.disconnect() },
            onClearError = { bluetoothViewModel.clearError() }
        )
    }
}

@Composable
private fun FlowsheetHeader(
    bedsideMode: Boolean,
    onToggleBedsideMode: () -> Unit,
    onRefresh: () -> Unit,
    patientCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Vitals Flowsheet",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$patientCount patients assigned",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Refresh button
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, "Refresh")
            }

            // Bedside mode toggle
            BedsideModeButton(
                text = if (bedsideMode) "Standard" else "Bedside",
                onClick = onToggleBedsideMode,
                icon = Icons.Default.TouchApp,
                containerColor = if (bedsideMode) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

@Composable
private fun EmptyPatientList() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            )
            Text(
                text = "No patients assigned",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text = "Patients will appear here when assigned to your ward",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
private fun PatientVitalsCard(
    patient: PatientVitalsSummary,
    isBedsideMode: Boolean,
    onRecordVitals: () -> Unit,
    onViewHistory: () -> Unit
) {
    val alertLevel = patient.getOverallAlertLevel()
    val cardBackground = if (alertLevel == AlertLevel.CRITICAL || alertLevel == AlertLevel.HIGH) {
        getAlertBackgroundColor(alertLevel)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isBedsideMode) BedsideDimensions.CardMinHeight + 50.dp else BedsideDimensions.CardMinHeight),
        shape = RoundedCornerShape(BedsideDimensions.CardCornerRadius),
        color = cardBackground,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Patient info row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Alert indicator
                    if (alertLevel == AlertLevel.CRITICAL || alertLevel == AlertLevel.HIGH) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(getAlertTextColor(alertLevel))
                        )
                    }

                    Column {
                        Text(
                            text = patient.patientName,
                            style = if (isBedsideMode) {
                                MaterialTheme.typography.titleLarge
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Room ${patient.roomNumber} | Bed ${patient.bedNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }

                // Last recorded time
                patient.lastVitalsTime?.let { time ->
                    Text(
                        text = formatTimeAgo(time),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Vitals summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                VitalChip(
                    label = "BP",
                    value = patient.lastBp ?: "--/--",
                    alertLevel = patient.bpAlertLevel,
                    isBedsideMode = isBedsideMode
                )
                VitalChip(
                    label = "HR",
                    value = patient.lastHr?.toString() ?: "--",
                    alertLevel = patient.hrAlertLevel,
                    isBedsideMode = isBedsideMode
                )
                VitalChip(
                    label = "Temp",
                    value = patient.lastTemp?.let { "%.1f".format(it) } ?: "--",
                    alertLevel = patient.tempAlertLevel,
                    isBedsideMode = isBedsideMode
                )
                VitalChip(
                    label = "SpO2",
                    value = patient.lastSpO2?.let { "$it%" } ?: "--",
                    alertLevel = patient.spO2AlertLevel,
                    isBedsideMode = isBedsideMode
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRecordVitals,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = if (isBedsideMode) 56.dp else 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(if (isBedsideMode) 24.dp else 20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Record Vitals",
                        fontSize = if (isBedsideMode) BedsideDimensions.TextSizeNormal else BedsideDimensions.TextSizeSmall
                    )
                }

                OutlinedButton(
                    onClick = onViewHistory,
                    modifier = Modifier.heightIn(min = if (isBedsideMode) 56.dp else 48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        Icons.Default.MonitorHeart,
                        contentDescription = null,
                        modifier = Modifier.size(if (isBedsideMode) 24.dp else 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VitalChip(
    label: String,
    value: String,
    alertLevel: AlertLevel?,
    isBedsideMode: Boolean
) {
    val backgroundColor = alertLevel?.let { getAlertBackgroundColor(it) }
        ?: MaterialTheme.colorScheme.surfaceVariant
    val textColor = alertLevel?.let { getAlertTextColor(it) }
        ?: MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (isBedsideMode) 12.dp else 8.dp,
                vertical = if (isBedsideMode) 8.dp else 4.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f)
            )
            Text(
                text = value,
                style = if (isBedsideMode) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
private fun VitalsEntryDialog(
    patientName: String,
    onDismiss: () -> Unit,
    onSave: (VitalsEntryData) -> Unit,
    patientDateOfBirth: LocalDate? = null,
    patientIsMale: Boolean = true,
    // Bluetooth integration
    connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    isScanning: Boolean = false,
    hasPermissions: Boolean = false,
    discoveredDevices: List<DiscoveredDevice> = emptyList(),
    connectedDevice: DiscoveredDevice? = null,
    latestReading: VitalReading? = null,
    bluetoothError: String? = null,
    onRequestPermissions: () -> Unit = {},
    onStartScan: () -> Unit = {},
    onStopScan: () -> Unit = {},
    onConnect: (DiscoveredDevice) -> Unit = {},
    onDisconnect: () -> Unit = {},
    onClearError: () -> Unit = {}
) {
    var temperature by remember { mutableStateOf("") }
    var heartRate by remember { mutableStateOf("") }
    var systolic by remember { mutableStateOf("") }
    var diastolic by remember { mutableStateOf("") }
    var respiratoryRate by remember { mutableStateOf("") }
    var oxygenSaturation by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }

    // Track which fields were auto-filled by Bluetooth
    var autoFilledFields by remember { mutableStateOf(setOf<String>()) }

    // Check if pediatric patient (< 5 years)
    val isPediatric = patientDateOfBirth?.let { dob ->
        java.time.Period.between(dob, LocalDate.now()).years < 5
    } ?: false

    // Auto-populate fields from Bluetooth reading
    fun handleBluetoothReading(reading: VitalReading) {
        when (reading) {
            is VitalReading.BloodPressure -> {
                systolic = reading.systolic.toString()
                diastolic = reading.diastolic.toString()
                autoFilledFields = autoFilledFields + "systolic" + "diastolic"
            }
            is VitalReading.PulseOximetry -> {
                oxygenSaturation = reading.spo2.toString()
                heartRate = reading.pulseRate.toString()
                autoFilledFields = autoFilledFields + "oxygenSaturation" + "heartRate"
            }
            is VitalReading.HeartRate -> {
                heartRate = reading.bpm.toString()
                autoFilledFields = autoFilledFields + "heartRate"
            }
            is VitalReading.Temperature -> {
                temperature = String.format("%.1f", reading.celsius)
                autoFilledFields = autoFilledFields + "temperature"
            }
            is VitalReading.BloodGlucose -> {
                // Blood glucose is not a standard vital in this form
                // Could be added if needed
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Record Vitals - $patientName")
                // Bluetooth status chip
                ConnectionStatusChip(
                    connectionState = connectionState,
                    deviceName = connectedDevice?.name
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .heightIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Bluetooth Vitals Panel
                BluetoothVitalsPanel(
                    connectionState = connectionState,
                    isScanning = isScanning,
                    hasPermissions = hasPermissions,
                    discoveredDevices = discoveredDevices,
                    connectedDevice = connectedDevice,
                    latestReading = latestReading,
                    error = bluetoothError,
                    onRequestPermissions = onRequestPermissions,
                    onStartScan = onStartScan,
                    onStopScan = onStopScan,
                    onConnect = onConnect,
                    onDisconnect = onDisconnect,
                    onClearError = onClearError,
                    onReadingReceived = { handleBluetoothReading(it) }
                )

                HorizontalDivider()

                // Temperature - highlight if auto-filled
                VitalInputField(
                    value = temperature,
                    onValueChange = {
                        temperature = it
                        autoFilledFields = autoFilledFields - "temperature"
                    },
                    label = "Temperature (C)",
                    isAutoFilled = "temperature" in autoFilledFields
                )

                // Heart Rate
                VitalInputField(
                    value = heartRate,
                    onValueChange = {
                        heartRate = it
                        autoFilledFields = autoFilledFields - "heartRate"
                    },
                    label = "Heart Rate (bpm)",
                    isAutoFilled = "heartRate" in autoFilledFields
                )

                // Blood Pressure
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VitalInputField(
                        value = systolic,
                        onValueChange = {
                            systolic = it
                            autoFilledFields = autoFilledFields - "systolic"
                        },
                        label = "Systolic",
                        isAutoFilled = "systolic" in autoFilledFields,
                        modifier = Modifier.weight(1f)
                    )
                    VitalInputField(
                        value = diastolic,
                        onValueChange = {
                            diastolic = it
                            autoFilledFields = autoFilledFields - "diastolic"
                        },
                        label = "Diastolic",
                        isAutoFilled = "diastolic" in autoFilledFields,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Respiratory Rate
                VitalInputField(
                    value = respiratoryRate,
                    onValueChange = { respiratoryRate = it },
                    label = "Respiratory Rate (/min)",
                    isAutoFilled = false
                )

                // Oxygen Saturation
                VitalInputField(
                    value = oxygenSaturation,
                    onValueChange = {
                        oxygenSaturation = it
                        autoFilledFields = autoFilledFields - "oxygenSaturation"
                    },
                    label = "SpO2 (%)",
                    isAutoFilled = "oxygenSaturation" in autoFilledFields
                )

                // Weight and Height (with Z-Score for pediatrics)
                HorizontalDivider()

                Text(
                    text = "Anthropometrics",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("Weight (kg)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("Height (cm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                // Z-Score Panel for pediatric patients
                if (isPediatric && patientDateOfBirth != null) {
                    val weightKg = weight.toDoubleOrNull()
                    val heightCm = height.toDoubleOrNull()

                    if (weightKg != null || heightCm != null) {
                        ZScorePanel(
                            weightKg = weightKg,
                            heightCm = heightCm,
                            dateOfBirth = patientDateOfBirth,
                            isMale = patientIsMale
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        VitalsEntryData(
                            temperature = temperature.toDoubleOrNull(),
                            heartRate = heartRate.toIntOrNull(),
                            systolic = systolic.toIntOrNull(),
                            diastolic = diastolic.toIntOrNull(),
                            respiratoryRate = respiratoryRate.toIntOrNull(),
                            oxygenSaturation = oxygenSaturation.toIntOrNull(),
                            weightKg = weight.toDoubleOrNull(),
                            heightCm = height.toDoubleOrNull()
                        )
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save Vitals")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Input field with auto-fill indicator
 */
@Composable
private fun VitalInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isAutoFilled: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        trailingIcon = if (isAutoFilled) {
            {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = "Auto-filled from Bluetooth",
                    tint = Color(0xFF2196F3),
                    modifier = Modifier.size(20.dp)
                )
            }
        } else null,
        colors = if (isAutoFilled) {
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF2196F3),
                unfocusedBorderColor = Color(0xFF2196F3).copy(alpha = 0.5f)
            )
        } else {
            OutlinedTextFieldDefaults.colors()
        }
    )
}

// Helper function to format time ago
private fun formatTimeAgo(time: LocalDateTime): String {
    val now = LocalDateTime.now()
    val minutes = java.time.Duration.between(time, now).toMinutes()

    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 1440 -> "${minutes / 60}h ago"
        else -> "${minutes / 1440}d ago"
    }
}

// Data classes
data class PatientVitalsSummary(
    val patientId: String,
    val patientName: String,
    val roomNumber: String,
    val bedNumber: String,
    val lastVitalsTime: LocalDateTime? = null,
    val lastBp: String? = null,
    val lastHr: Int? = null,
    val lastTemp: Double? = null,
    val lastSpO2: Int? = null,
    val bpAlertLevel: AlertLevel? = null,
    val hrAlertLevel: AlertLevel? = null,
    val tempAlertLevel: AlertLevel? = null,
    val spO2AlertLevel: AlertLevel? = null
) {
    fun getOverallAlertLevel(): AlertLevel {
        val alerts = listOfNotNull(bpAlertLevel, hrAlertLevel, tempAlertLevel, spO2AlertLevel)
        return when {
            alerts.any { it == AlertLevel.CRITICAL } -> AlertLevel.CRITICAL
            alerts.any { it == AlertLevel.HIGH } -> AlertLevel.HIGH
            alerts.any { it == AlertLevel.MODERATE } -> AlertLevel.MODERATE
            else -> AlertLevel.LOW
        }
    }
}

data class VitalsEntryData(
    val temperature: Double? = null,
    val heartRate: Int? = null,
    val systolic: Int? = null,
    val diastolic: Int? = null,
    val respiratoryRate: Int? = null,
    val oxygenSaturation: Int? = null,
    val weightKg: Double? = null,
    val heightCm: Double? = null
)
