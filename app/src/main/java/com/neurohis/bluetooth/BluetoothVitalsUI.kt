package com.neurohis.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Collapsible Bluetooth Vitals Panel for VitalsFlowsheet integration
 */
@Composable
fun BluetoothVitalsPanel(
    connectionState: ConnectionState,
    isScanning: Boolean,
    hasPermissions: Boolean,
    discoveredDevices: List<DiscoveredDevice>,
    connectedDevice: DiscoveredDevice?,
    latestReading: VitalReading?,
    error: String?,
    onRequestPermissions: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnect: (DiscoveredDevice) -> Unit,
    onDisconnect: () -> Unit,
    onClearError: () -> Unit,
    onReadingReceived: (VitalReading) -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    // Trigger callback when a new reading is received
    LaunchedEffect(latestReading) {
        latestReading?.let { onReadingReceived(it) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        tonalElevation = 2.dp
    ) {
        Column {
            // Header row - always visible
            BluetoothPanelHeader(
                connectionState = connectionState,
                connectedDevice = connectedDevice,
                isExpanded = isExpanded,
                onToggle = { isExpanded = !isExpanded }
            )

            // Expandable content
            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    // Error message
                    error?.let {
                        ErrorBanner(
                            message = it,
                            onDismiss = onClearError
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Permission request
                    if (!hasPermissions) {
                        PermissionRequestCard(onRequestPermissions)
                    } else if (connectionState == ConnectionState.CONNECTED) {
                        // Connected device info and latest reading
                        ConnectedDeviceCard(
                            device = connectedDevice,
                            latestReading = latestReading,
                            onDisconnect = onDisconnect
                        )
                    } else {
                        // Scan controls and device list
                        ScanControlsAndDeviceList(
                            isScanning = isScanning,
                            connectionState = connectionState,
                            discoveredDevices = discoveredDevices,
                            onStartScan = onStartScan,
                            onStopScan = onStopScan,
                            onConnect = onConnect
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun BluetoothPanelHeader(
    connectionState: ConnectionState,
    connectedDevice: DiscoveredDevice?,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val statusColor by animateColorAsState(
        targetValue = when (connectionState) {
            ConnectionState.CONNECTED -> Color(0xFF4CAF50)
            ConnectionState.CONNECTING -> Color(0xFFFFA726)
            ConnectionState.DISCONNECTED -> Color(0xFF9E9E9E)
        },
        label = "statusColor"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bluetooth icon with status indicator
            Box {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                        .align(Alignment.BottomEnd)
                )
            }

            Column {
                Text(
                    text = "Bluetooth Vitals",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when (connectionState) {
                        ConnectionState.CONNECTED -> "Connected: ${connectedDevice?.name ?: "Unknown"}"
                        ConnectionState.CONNECTING -> "Connecting..."
                        ConnectionState.DISCONNECTED -> "Tap to connect devices"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = if (isExpanded) "Collapse" else "Expand",
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionRequestCard(onRequestPermissions: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.BluetoothDisabled,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Bluetooth Permission Required",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Grant permission to scan and connect to medical devices",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onRequestPermissions) {
                Text("Grant Permission")
            }
        }
    }
}

@Composable
private fun ScanControlsAndDeviceList(
    isScanning: Boolean,
    connectionState: ConnectionState,
    discoveredDevices: List<DiscoveredDevice>,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnect: (DiscoveredDevice) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Scan button
        Button(
            onClick = { if (isScanning) onStopScan() else onStartScan() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isScanning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        ) {
            if (isScanning) {
                val infiniteTransition = rememberInfiniteTransition(label = "scanRotation")
                val rotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "rotation"
                )
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    modifier = Modifier.rotate(rotation)
                )
                Spacer(Modifier.width(8.dp))
                Text("Stop Scanning")
            } else {
                Icon(Icons.Default.BluetoothSearching, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Scan for Devices")
            }
        }

        // Device list
        if (discoveredDevices.isNotEmpty()) {
            Text(
                text = "Discovered Devices (${discoveredDevices.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            discoveredDevices.forEach { device ->
                DeviceCard(
                    device = device,
                    isConnecting = connectionState == ConnectionState.CONNECTING,
                    onClick = { onConnect(device) }
                )
            }
        } else if (!isScanning) {
            Text(
                text = "No devices found. Tap scan to search.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun DeviceCard(
    device: DiscoveredDevice,
    isConnecting: Boolean,
    onClick: () -> Unit
) {
    val icon = when (device.type) {
        VitalDeviceType.BLOOD_PRESSURE -> Icons.Default.Favorite
        VitalDeviceType.PULSE_OXIMETER -> Icons.Default.Air
        VitalDeviceType.HEART_RATE -> Icons.Default.MonitorHeart
        VitalDeviceType.THERMOMETER -> Icons.Default.Thermostat
        VitalDeviceType.GLUCOMETER -> Icons.Default.WaterDrop
        VitalDeviceType.UNKNOWN -> Icons.Default.Bluetooth
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isConnecting) { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Device type icon
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = device.type.displayName,
                    modifier = Modifier.padding(8.dp).size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = device.type.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Signal strength indicator
            SignalStrengthIndicator(rssi = device.rssi)

            // Connect button
            if (isConnecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Connect",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SignalStrengthIndicator(rssi: Int) {
    val strength = when {
        rssi >= -50 -> 4
        rssi >= -60 -> 3
        rssi >= -70 -> 2
        rssi >= -80 -> 1
        else -> 0
    }

    val color = when {
        rssi >= -60 -> Color(0xFF4CAF50)
        rssi >= -70 -> Color(0xFFFFA726)
        else -> Color(0xFFE53935)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(4) { index ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(((index + 1) * 4).dp)
                    .background(
                        color = if (index < strength) color else color.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
private fun ConnectedDeviceCard(
    device: DiscoveredDevice?,
    latestReading: VitalReading?,
    onDisconnect: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Connected device info
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF4CAF50).copy(alpha = 0.1f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BluetoothConnected,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50)
                    )
                    Column {
                        Text(
                            text = device?.name ?: "Connected Device",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Receiving readings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(onClick = onDisconnect) {
                    Text("Disconnect")
                }
            }
        }

        // Latest reading display
        latestReading?.let { reading ->
            LatestReadingCard(reading = reading)
        }
    }
}

@Composable
private fun LatestReadingCard(reading: VitalReading) {
    val (icon, label, value, unit) = when (reading) {
        is VitalReading.BloodPressure -> Quadruple(
            Icons.Default.Favorite,
            "Blood Pressure",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.PulseOximetry -> Quadruple(
            Icons.Default.Air,
            "SpO2 / Pulse",
            "${reading.spo2}% / ${reading.pulseRate}",
            "bpm"
        )
        is VitalReading.HeartRate -> Quadruple(
            Icons.Default.MonitorHeart,
            "Heart Rate",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.Temperature -> Quadruple(
            Icons.Default.Thermostat,
            "Temperature",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.BloodGlucose -> Quadruple(
            Icons.Default.WaterDrop,
            "Blood Glucose",
            reading.toDisplayValue(),
            reading.toUnit()
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Reading received",
                tint = Color(0xFF4CAF50),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// Helper data class for destructuring
private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * Compact connection status chip
 */
@Composable
fun ConnectionStatusChip(
    connectionState: ConnectionState,
    deviceName: String?,
    modifier: Modifier = Modifier
) {
    val (color, text) = when (connectionState) {
        ConnectionState.CONNECTED -> Color(0xFF4CAF50) to (deviceName ?: "Connected")
        ConnectionState.CONNECTING -> Color(0xFFFFA726) to "Connecting..."
        ConnectionState.DISCONNECTED -> Color(0xFF9E9E9E) to "Disconnected"
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}
