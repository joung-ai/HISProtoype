package com.neurohis.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bluetooth Vitals Service
 *
 * Connects to Bluetooth Low Energy (BLE) medical devices:
 * - Blood Pressure Monitors (GATT 0x1810)
 * - Pulse Oximeters (GATT 0x1822)
 * - Heart Rate Monitors (GATT 0x180D)
 * - Thermometers (GATT 0x1809)
 *
 * Automatically parses readings and emits them via StateFlow.
 */
@Singleton
class BluetoothVitalsService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "BluetoothVitals"
        private const val SCAN_TIMEOUT_MS = 30000L // 30 seconds

        // Standard Bluetooth GATT Service UUIDs for medical devices
        val BLOOD_PRESSURE_SERVICE: UUID = UUID.fromString("00001810-0000-1000-8000-00805f9b34fb")
        val PULSE_OXIMETER_SERVICE: UUID = UUID.fromString("00001822-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEALTH_THERMOMETER_SERVICE: UUID = UUID.fromString("00001809-0000-1000-8000-00805f9b34fb")
        val GLUCOSE_SERVICE: UUID = UUID.fromString("00001808-0000-1000-8000-00805f9b34fb")

        // Characteristic UUIDs
        val BP_MEASUREMENT_CHAR: UUID = UUID.fromString("00002a35-0000-1000-8000-00805f9b34fb")
        val SPO2_MEASUREMENT_CHAR: UUID = UUID.fromString("00002a5f-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_CHAR: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val TEMPERATURE_MEASUREMENT_CHAR: UUID = UUID.fromString("00002a1c-0000-1000-8000-00805f9b34fb")
        val GLUCOSE_MEASUREMENT_CHAR: UUID = UUID.fromString("00002a18-0000-1000-8000-00805f9b34fb")

        // Client Characteristic Configuration Descriptor (for notifications)
        val CCC_DESCRIPTOR: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter = bluetoothManager?.adapter
    private var bluetoothScanner: BluetoothLeScanner? = null
    private var connectedGatt: BluetoothGatt? = null
    private val handler = Handler(Looper.getMainLooper())

    // State flows for UI observation
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _latestReading = MutableStateFlow<VitalReading?>(null)
    val latestReading: StateFlow<VitalReading?> = _latestReading.asStateFlow()

    private val _connectedDevice = MutableStateFlow<DiscoveredDevice?>(null)
    val connectedDevice: StateFlow<DiscoveredDevice?> = _connectedDevice.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Callback history for all readings
    private val _readingHistory = MutableStateFlow<List<VitalReading>>(emptyList())
    val readingHistory: StateFlow<List<VitalReading>> = _readingHistory.asStateFlow()

    /**
     * Check if Bluetooth is available and enabled
     */
    fun isBluetoothAvailable(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    /**
     * Check if required permissions are granted
     */
    fun hasRequiredPermissions(): Boolean {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            listOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }

        return permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Get required permissions list for requesting
     */
    fun getRequiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
    }

    /**
     * Start scanning for medical BLE devices
     */
    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasRequiredPermissions()) {
            _error.value = "Bluetooth permissions not granted"
            return
        }

        if (!isBluetoothAvailable()) {
            _error.value = "Bluetooth is not enabled"
            return
        }

        bluetoothScanner = bluetoothAdapter?.bluetoothLeScanner
        if (bluetoothScanner == null) {
            _error.value = "BLE scanner not available"
            return
        }

        // Clear previous results
        _discoveredDevices.value = emptyList()
        _isScanning.value = true
        _error.value = null

        // Filter for medical device services
        val filters = listOf(
            ScanFilter.Builder().setServiceUuid(android.os.ParcelUuid(BLOOD_PRESSURE_SERVICE)).build(),
            ScanFilter.Builder().setServiceUuid(android.os.ParcelUuid(PULSE_OXIMETER_SERVICE)).build(),
            ScanFilter.Builder().setServiceUuid(android.os.ParcelUuid(HEART_RATE_SERVICE)).build(),
            ScanFilter.Builder().setServiceUuid(android.os.ParcelUuid(HEALTH_THERMOMETER_SERVICE)).build(),
            ScanFilter.Builder().setServiceUuid(android.os.ParcelUuid(GLUCOSE_SERVICE)).build()
        )

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            // Start scan with filters (or without to find all devices)
            bluetoothScanner?.startScan(null, settings, scanCallback)
            Log.d(TAG, "BLE scan started")

            // Stop scan after timeout
            handler.postDelayed({
                stopScan()
            }, SCAN_TIMEOUT_MS)

        } catch (e: Exception) {
            Log.e(TAG, "Scan start failed", e)
            _error.value = "Failed to start scan: ${e.message}"
            _isScanning.value = false
        }
    }

    /**
     * Stop BLE scanning
     */
    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (_isScanning.value) {
            try {
                bluetoothScanner?.stopScan(scanCallback)
                Log.d(TAG, "BLE scan stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Scan stop failed", e)
            }
            _isScanning.value = false
        }
    }

    /**
     * Connect to a discovered device
     */
    @SuppressLint("MissingPermission")
    fun connect(device: DiscoveredDevice) {
        if (!hasRequiredPermissions()) {
            _error.value = "Bluetooth permissions not granted"
            return
        }

        stopScan()
        _connectionState.value = ConnectionState.CONNECTING

        try {
            val bluetoothDevice = bluetoothAdapter?.getRemoteDevice(device.address)
            connectedGatt = bluetoothDevice?.connectGatt(context, false, gattCallback)
            Log.d(TAG, "Connecting to ${device.name}")
        } catch (e: Exception) {
            Log.e(TAG, "Connection failed", e)
            _error.value = "Failed to connect: ${e.message}"
            _connectionState.value = ConnectionState.DISCONNECTED
        }
    }

    /**
     * Disconnect from current device
     */
    @SuppressLint("MissingPermission")
    fun disconnect() {
        try {
            connectedGatt?.disconnect()
            connectedGatt?.close()
            connectedGatt = null
            _connectedDevice.value = null
            _connectionState.value = ConnectionState.DISCONNECTED
            Log.d(TAG, "Disconnected")
        } catch (e: Exception) {
            Log.e(TAG, "Disconnect failed", e)
        }
    }

    /**
     * Clear error state
     */
    fun clearError() {
        _error.value = null
    }

    // ==================== SCAN CALLBACK ====================

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val deviceName = device.name ?: "Unknown Device"
            val deviceAddress = device.address

            // Determine device type from advertised services
            val serviceUuids = result.scanRecord?.serviceUuids?.map { it.uuid } ?: emptyList()
            val deviceType = when {
                serviceUuids.contains(BLOOD_PRESSURE_SERVICE) -> VitalDeviceType.BLOOD_PRESSURE
                serviceUuids.contains(PULSE_OXIMETER_SERVICE) -> VitalDeviceType.PULSE_OXIMETER
                serviceUuids.contains(HEART_RATE_SERVICE) -> VitalDeviceType.HEART_RATE
                serviceUuids.contains(HEALTH_THERMOMETER_SERVICE) -> VitalDeviceType.THERMOMETER
                serviceUuids.contains(GLUCOSE_SERVICE) -> VitalDeviceType.GLUCOMETER
                else -> VitalDeviceType.UNKNOWN
            }

            val discoveredDevice = DiscoveredDevice(
                name = deviceName,
                address = deviceAddress,
                type = deviceType,
                rssi = result.rssi
            )

            // Add to list if not already present
            val currentList = _discoveredDevices.value.toMutableList()
            if (currentList.none { it.address == deviceAddress }) {
                currentList.add(discoveredDevice)
                _discoveredDevices.value = currentList
                Log.d(TAG, "Discovered: $deviceName ($deviceAddress) - Type: $deviceType")
            }
        }

        override fun onScanFailed(errorCode: Int) {
            val errorMessage = when (errorCode) {
                SCAN_FAILED_ALREADY_STARTED -> "Scan already started"
                SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "App registration failed"
                SCAN_FAILED_INTERNAL_ERROR -> "Internal error"
                SCAN_FAILED_FEATURE_UNSUPPORTED -> "BLE not supported"
                else -> "Unknown error ($errorCode)"
            }
            Log.e(TAG, "Scan failed: $errorMessage")
            _error.value = "Scan failed: $errorMessage"
            _isScanning.value = false
        }
    }

    // ==================== GATT CALLBACK ====================

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected to GATT server")
                    _connectionState.value = ConnectionState.CONNECTED

                    // Update connected device info
                    val device = _discoveredDevices.value.find { it.address == gatt.device.address }
                    _connectedDevice.value = device

                    // Discover services
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected from GATT server")
                    _connectionState.value = ConnectionState.DISCONNECTED
                    _connectedDevice.value = null
                    connectedGatt?.close()
                    connectedGatt = null
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Services discovered")

                // Subscribe to notifications for each supported service
                gatt.services.forEach { service ->
                    when (service.uuid) {
                        BLOOD_PRESSURE_SERVICE -> enableNotifications(gatt, service, BP_MEASUREMENT_CHAR)
                        PULSE_OXIMETER_SERVICE -> enableNotifications(gatt, service, SPO2_MEASUREMENT_CHAR)
                        HEART_RATE_SERVICE -> enableNotifications(gatt, service, HEART_RATE_MEASUREMENT_CHAR)
                        HEALTH_THERMOMETER_SERVICE -> enableNotifications(gatt, service, TEMPERATURE_MEASUREMENT_CHAR)
                        GLUCOSE_SERVICE -> enableNotifications(gatt, service, GLUCOSE_MEASUREMENT_CHAR)
                    }
                }
            } else {
                Log.e(TAG, "Service discovery failed: $status")
                _error.value = "Failed to discover device services"
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            // Parse the reading based on characteristic UUID
            val reading = when (characteristic.uuid) {
                BP_MEASUREMENT_CHAR -> parseBloodPressure(value)
                SPO2_MEASUREMENT_CHAR -> parsePulseOximeter(value)
                HEART_RATE_MEASUREMENT_CHAR -> parseHeartRate(value)
                TEMPERATURE_MEASUREMENT_CHAR -> parseTemperature(value)
                GLUCOSE_MEASUREMENT_CHAR -> parseGlucose(value)
                else -> null
            }

            reading?.let {
                Log.d(TAG, "Received reading: $it")
                _latestReading.value = it

                // Add to history
                val history = _readingHistory.value.toMutableList()
                history.add(0, it) // Add to front
                if (history.size > 100) history.removeLast() // Limit history
                _readingHistory.value = history
            }
        }

        // Legacy callback for older API levels
        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            characteristic.value?.let { value ->
                onCharacteristicChanged(gatt, characteristic, value)
            }
        }
    }

    // ==================== HELPER METHODS ====================

    @SuppressLint("MissingPermission")
    private fun enableNotifications(
        gatt: BluetoothGatt,
        service: BluetoothGattService,
        characteristicUuid: UUID
    ) {
        val characteristic = service.getCharacteristic(characteristicUuid) ?: return

        gatt.setCharacteristicNotification(characteristic, true)

        val descriptor = characteristic.getDescriptor(CCC_DESCRIPTOR)
        descriptor?.let {
            it.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            gatt.writeDescriptor(it)
            Log.d(TAG, "Enabled notifications for ${characteristicUuid}")
        }
    }

    // ==================== PARSERS FOR GATT PROFILES ====================

    /**
     * Parse Blood Pressure Measurement (IEEE 11073-10407)
     * Format: Flags (1) + Systolic (SFLOAT) + Diastolic (SFLOAT) + MAP (SFLOAT) + optional fields
     */
    private fun parseBloodPressure(value: ByteArray): VitalReading? {
        if (value.size < 7) return null

        try {
            val flags = value[0].toInt()
            val unitMmHg = (flags and 0x01) == 0 // 0 = mmHg, 1 = kPa

            // Parse SFLOAT values (IEEE 11073 format)
            val systolic = parseSFloat(value, 1)
            val diastolic = parseSFloat(value, 3)
            val map = parseSFloat(value, 5)

            // Convert if needed
            val systolicMmHg = if (unitMmHg) systolic else systolic * 7.50062f
            val diastolicMmHg = if (unitMmHg) diastolic else diastolic * 7.50062f

            return VitalReading.BloodPressure(
                systolic = systolicMmHg.toInt(),
                diastolic = diastolicMmHg.toInt(),
                meanArterialPressure = map.toInt(),
                timestamp = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "BP parse error", e)
            return null
        }
    }

    /**
     * Parse Pulse Oximeter Measurement
     * Format: Flags + SpO2 (SFLOAT) + Pulse Rate (SFLOAT)
     */
    private fun parsePulseOximeter(value: ByteArray): VitalReading? {
        if (value.size < 5) return null

        try {
            val spo2 = parseSFloat(value, 1)
            val pulseRate = parseSFloat(value, 3)

            return VitalReading.PulseOximetry(
                spo2 = spo2.toInt(),
                pulseRate = pulseRate.toInt(),
                timestamp = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "SpO2 parse error", e)
            return null
        }
    }

    /**
     * Parse Heart Rate Measurement
     * Format: Flags + HR (uint8 or uint16 based on flag)
     */
    private fun parseHeartRate(value: ByteArray): VitalReading? {
        if (value.size < 2) return null

        try {
            val flags = value[0].toInt()
            val is16Bit = (flags and 0x01) == 1

            val heartRate = if (is16Bit && value.size >= 3) {
                (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
            } else {
                value[1].toInt() and 0xFF
            }

            return VitalReading.HeartRate(
                bpm = heartRate,
                timestamp = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "HR parse error", e)
            return null
        }
    }

    /**
     * Parse Temperature Measurement (IEEE 11073-10408)
     * Format: Flags + Temperature (FLOAT) + optional timestamp
     */
    private fun parseTemperature(value: ByteArray): VitalReading? {
        if (value.size < 5) return null

        try {
            val flags = value[0].toInt()
            val isFahrenheit = (flags and 0x01) == 1

            // Parse IEEE 11073 FLOAT (4 bytes)
            val temp = parseFloat(value, 1)

            // Convert to Celsius if needed
            val tempCelsius = if (isFahrenheit) (temp - 32) * 5 / 9 else temp

            return VitalReading.Temperature(
                celsius = tempCelsius,
                timestamp = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Temp parse error", e)
            return null
        }
    }

    /**
     * Parse Glucose Measurement
     */
    private fun parseGlucose(value: ByteArray): VitalReading? {
        if (value.size < 10) return null

        try {
            // Simplified parsing - actual format is more complex
            val glucoseConcentration = parseSFloat(value, 9)

            return VitalReading.BloodGlucose(
                mgDl = glucoseConcentration.toInt(),
                timestamp = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.e(TAG, "Glucose parse error", e)
            return null
        }
    }

    /**
     * Parse IEEE 11073 SFLOAT (2 bytes: 4-bit exponent + 12-bit mantissa)
     */
    private fun parseSFloat(data: ByteArray, offset: Int): Float {
        val b0 = data[offset].toInt() and 0xFF
        val b1 = data[offset + 1].toInt() and 0xFF
        val value = b0 or (b1 shl 8)

        var mantissa = value and 0x0FFF
        var exponent = (value shr 12) and 0x0F

        if (mantissa >= 0x0800) mantissa = mantissa - 0x1000 // Two's complement
        if (exponent >= 0x08) exponent = exponent - 0x10 // Two's complement

        return mantissa * Math.pow(10.0, exponent.toDouble()).toFloat()
    }

    /**
     * Parse IEEE 11073 FLOAT (4 bytes: 8-bit exponent + 24-bit mantissa)
     */
    private fun parseFloat(data: ByteArray, offset: Int): Float {
        val b0 = data[offset].toInt() and 0xFF
        val b1 = data[offset + 1].toInt() and 0xFF
        val b2 = data[offset + 2].toInt() and 0xFF
        val b3 = data[offset + 3].toInt() and 0xFF

        var mantissa = b0 or (b1 shl 8) or (b2 shl 16)
        val exponent = b3

        if (mantissa >= 0x800000) mantissa = mantissa - 0x1000000 // Two's complement
        val exp = if (exponent >= 0x80) exponent - 0x100 else exponent

        return mantissa * Math.pow(10.0, exp.toDouble()).toFloat()
    }
}

// ==================== DATA CLASSES ====================

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

enum class VitalDeviceType(val displayName: String, val icon: String) {
    BLOOD_PRESSURE("Blood Pressure Monitor", "favorite"),
    PULSE_OXIMETER("Pulse Oximeter", "air"),
    HEART_RATE("Heart Rate Monitor", "monitor_heart"),
    THERMOMETER("Thermometer", "thermostat"),
    GLUCOMETER("Glucometer", "water_drop"),
    UNKNOWN("Unknown Device", "bluetooth")
}

data class DiscoveredDevice(
    val name: String,
    val address: String,
    val type: VitalDeviceType,
    val rssi: Int
)

sealed class VitalReading(open val timestamp: Long) {
    data class BloodPressure(
        val systolic: Int,
        val diastolic: Int,
        val meanArterialPressure: Int? = null,
        override val timestamp: Long
    ) : VitalReading(timestamp) {
        override fun toString() = "$systolic/$diastolic mmHg"
        fun toDisplayValue() = "$systolic/$diastolic"
        fun toUnit() = "mmHg"
    }

    data class PulseOximetry(
        val spo2: Int,
        val pulseRate: Int,
        override val timestamp: Long
    ) : VitalReading(timestamp) {
        override fun toString() = "SpO2: $spo2%, PR: $pulseRate bpm"
        fun toDisplayValue() = "$spo2"
        fun toUnit() = "%"
    }

    data class HeartRate(
        val bpm: Int,
        override val timestamp: Long
    ) : VitalReading(timestamp) {
        override fun toString() = "$bpm bpm"
        fun toDisplayValue() = "$bpm"
        fun toUnit() = "bpm"
    }

    data class Temperature(
        val celsius: Float,
        override val timestamp: Long
    ) : VitalReading(timestamp) {
        override fun toString() = String.format("%.1f°C", celsius)
        fun toDisplayValue() = String.format("%.1f", celsius)
        fun toUnit() = "°C"
    }

    data class BloodGlucose(
        val mgDl: Int,
        override val timestamp: Long
    ) : VitalReading(timestamp) {
        override fun toString() = "$mgDl mg/dL"
        fun toDisplayValue() = "$mgDl"
        fun toUnit() = "mg/dL"
    }
}
