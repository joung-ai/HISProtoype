package com.neurohis.ui.vitals

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.neurohis.bluetooth.*
import kotlinx.coroutines.delay

/**
 * Main Bluetooth Vitals Panel
 * Shows connection status, device list, and received readings
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothVitalsPanel(
    viewModel: BluetoothVitalsViewModel = hiltViewModel(),
    onReadingReceived: (VitalReading) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val connectionState by viewModel.connectionState.collectAsState()
    val discoveredDevices by viewModel.discoveredDevices.collectAsState()
    val latestReading by viewModel.latestReading.collectAsState()
    val connectedDevice by viewModel.connectedDevice.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val error by viewModel.error.collectAsState()
    val hasPermissions by viewModel.hasPermissions.collectAsState()

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            viewModel.onPermissionsGranted()
        }
    }

    // Forward readings to parent
    LaunchedEffect(latestReading) {
        latestReading?.let { onReadingReceived(it) }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = null,
                        tint = when (connectionState) {
                            ConnectionState.CONNECTED -> Color(0xFF4CAF50)
                            ConnectionState.CONNECTING -> Color(0xFFFFA726)
                            ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Bluetooth Vitals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Connection status chip
                ConnectionStatusChip(
                    state = connectionState,
                    deviceName = connectedDevice?.name
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Error message
            error?.let {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Error,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearError() }) {
                            Icon(Icons.Default.Close, "Dismiss")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Permission request
            if (!hasPermissions) {
                PermissionRequestCard(
                    onRequestPermissions = {
                        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            arrayOf(
                                Manifest.permission.BLUETOOTH_SCAN,
                                Manifest.permission.BLUETOOTH_CONNECT
                            )
                        } else {
                            arrayOf(
                                Manifest.permission.BLUETOOTH,
                                Manifest.permission.BLUETOOTH_ADMIN,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        }
                        permissionLauncher.launch(permissions)
                    }
                )
            } else {
                // Main content based on connection state
                when (connectionState) {
                    ConnectionState.DISCONNECTED -> {
                        if (isScanning) {
                            ScanningIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        // Device list or scan button
                        if (discoveredDevices.isEmpty() && !isScanning) {
                            EmptyDeviceList(onScan = { viewModel.startScan() })
                        } else {
                            DeviceList(
                                devices = discoveredDevices,
                                isScanning = isScanning,
                                onDeviceClick = { viewModel.connect(it) },
                                onScanClick = { viewModel.startScan() },
                                onStopScan = { viewModel.stopScan() }
                            )
                        }
                    }

                    ConnectionState.CONNECTING -> {
                        ConnectingIndicator(deviceName = connectedDevice?.name ?: "device")
                    }

                    ConnectionState.CONNECTED -> {
                        ConnectedDeviceCard(
                            device = connectedDevice,
                            latestReading = latestReading,
                            onDisconnect = { viewModel.disconnect() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusChip(
    state: ConnectionState,
    deviceName: String?
) {
    val (color, text) = when (state) {
        ConnectionState.CONNECTED -> Color(0xFF4CAF50) to "Connected"
        ConnectionState.CONNECTING -> Color(0xFFFFA726) to "Connecting..."
        ConnectionState.DISCONNECTED -> Color(0xFF9E9E9E) to "Disconnected"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (state == ConnectionState.CONNECTED && deviceName != null) {
                    deviceName.take(15)
                } else {
                    text
                },
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PermissionRequestCard(onRequestPermissions: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.BluetoothSearching,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Bluetooth Permission Required",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "To connect to medical devices, please grant Bluetooth permissions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRequestPermissions) {
                Icon(Icons.Default.Bluetooth, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Grant Permission")
            }
        }
    }
}

@Composable
private fun ScanningIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "scan")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.BluetoothSearching,
            contentDescription = null,
            modifier = Modifier
                .size(24.dp)
                .rotate(rotation),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Scanning for medical devices...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun EmptyDeviceList(onScan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.BluetoothDisabled,
            contentDescription = null,
            modifier = Modifier
                .size(64.dp)
                .alpha(0.5f),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No devices found",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Turn on your BP monitor, pulse oximeter, or other medical device",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        FilledTonalButton(onClick = onScan) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Scan for Devices")
        }
    }
}

@Composable
private fun DeviceList(
    devices: List<DiscoveredDevice>,
    isScanning: Boolean,
    onDeviceClick: (DiscoveredDevice) -> Unit,
    onScanClick: () -> Unit,
    onStopScan: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Available Devices (${devices.size})",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = if (isScanning) onStopScan else onScanClick
            ) {
                if (isScanning) {
                    Text("Stop Scan")
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Scan")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        devices.forEach { device ->
            DeviceCard(
                device = device,
                onClick = { onDeviceClick(device) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DeviceCard(
    device: DiscoveredDevice,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Device type icon
            Surface(
                shape = CircleShape,
                color = getDeviceColor(device.type).copy(alpha = 0.15f)
            ) {
                Icon(
                    imageVector = getDeviceIcon(device.type),
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .padding(10.dp),
                    tint = getDeviceColor(device.type)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = device.type.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Signal strength
            SignalStrength(rssi = device.rssi)

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Connect",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SignalStrength(rssi: Int) {
    val strength = when {
        rssi >= -50 -> 4
        rssi >= -60 -> 3
        rssi >= -70 -> 2
        rssi >= -80 -> 1
        else -> 0
    }

    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(4) { index ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(8.dp + (index * 4).dp)
                    .background(
                        color = if (index < strength)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

@Composable
private fun ConnectingIndicator(deviceName: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Connecting to $deviceName...",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ConnectedDeviceCard(
    device: DiscoveredDevice?,
    latestReading: VitalReading?,
    onDisconnect: () -> Unit
) {
    Column {
        // Connected device info
        Surface(
            color = Color(0xFF4CAF50).copy(alpha = 0.1f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device?.name ?: "Connected Device",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Receiving readings...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Disconnect")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Latest reading display
        latestReading?.let { reading ->
            LatestReadingCard(reading = reading)
        } ?: run {
            Text(
                text = "Waiting for reading from device...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LatestReadingCard(reading: VitalReading) {
    val (icon, color, label, value, unit) = when (reading) {
        is VitalReading.BloodPressure -> listOf(
            Icons.Default.Favorite,
            Color(0xFFE53935),
            "Blood Pressure",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.PulseOximetry -> listOf(
            Icons.Default.Air,
            Color(0xFF2196F3),
            "Oxygen Saturation",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.HeartRate -> listOf(
            Icons.Default.MonitorHeart,
            Color(0xFFE91E63),
            "Heart Rate",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.Temperature -> listOf(
            Icons.Default.Thermostat,
            Color(0xFFFFA726),
            "Temperature",
            reading.toDisplayValue(),
            reading.toUnit()
        )
        is VitalReading.BloodGlucose -> listOf(
            Icons.Default.WaterDrop,
            Color(0xFF9C27B0),
            "Blood Glucose",
            reading.toDisplayValue(),
            reading.toUnit()
        )
    }

    Surface(
        color = (color as Color).copy(alpha = 0.1f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = color.copy(alpha = 0.2f)
            ) {
                Icon(
                    imageVector = icon as ImageVector,
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .padding(12.dp),
                    tint = color
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label as String,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value as String,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(
                        text = unit as String,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }

            // Animated pulse indicator
            PulseIndicator(color = color)
        }
    }
}

@Composable
private fun PulseIndicator(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .size((12 * scale).dp)
            .alpha(alpha)
            .background(color, CircleShape)
    )
}

private fun getDeviceIcon(type: VitalDeviceType): ImageVector {
    return when (type) {
        VitalDeviceType.BLOOD_PRESSURE -> Icons.Default.Favorite
        VitalDeviceType.PULSE_OXIMETER -> Icons.Default.Air
        VitalDeviceType.HEART_RATE -> Icons.Default.MonitorHeart
        VitalDeviceType.THERMOMETER -> Icons.Default.Thermostat
        VitalDeviceType.GLUCOMETER -> Icons.Default.WaterDrop
        VitalDeviceType.UNKNOWN -> Icons.Default.Bluetooth
    }
}

private fun getDeviceColor(type: VitalDeviceType): Color {
    return when (type) {
        VitalDeviceType.BLOOD_PRESSURE -> Color(0xFFE53935)
        VitalDeviceType.PULSE_OXIMETER -> Color(0xFF2196F3)
        VitalDeviceType.HEART_RATE -> Color(0xFFE91E63)
        VitalDeviceType.THERMOMETER -> Color(0xFFFFA726)
        VitalDeviceType.GLUCOMETER -> Color(0xFF9C27B0)
        VitalDeviceType.UNKNOWN -> Color(0xFF607D8B)
    }
}
