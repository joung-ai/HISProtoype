package com.neurohis.ui.vitals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.bluetooth.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Bluetooth Vitals Panel
 * Bridges the BluetoothVitalsService with the UI
 */
@HiltViewModel
class BluetoothVitalsViewModel @Inject constructor(
    private val bluetoothVitalsService: BluetoothVitalsService
) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = bluetoothVitalsService.connectionState
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = bluetoothVitalsService.discoveredDevices
    val latestReading: StateFlow<VitalReading?> = bluetoothVitalsService.latestReading
    val connectedDevice: StateFlow<DiscoveredDevice?> = bluetoothVitalsService.connectedDevice
    val isScanning: StateFlow<Boolean> = bluetoothVitalsService.isScanning
    val error: StateFlow<String?> = bluetoothVitalsService.error
    val readingHistory: StateFlow<List<VitalReading>> = bluetoothVitalsService.readingHistory

    private val _hasPermissions = MutableStateFlow(bluetoothVitalsService.hasRequiredPermissions())
    val hasPermissions: StateFlow<Boolean> = _hasPermissions.asStateFlow()

    fun checkPermissions() {
        _hasPermissions.value = bluetoothVitalsService.hasRequiredPermissions()
    }

    fun onPermissionsGranted() {
        _hasPermissions.value = true
    }

    fun startScan() {
        if (_hasPermissions.value) {
            bluetoothVitalsService.startScan()
        }
    }

    fun stopScan() {
        bluetoothVitalsService.stopScan()
    }

    fun connect(device: DiscoveredDevice) {
        bluetoothVitalsService.connect(device)
    }

    fun disconnect() {
        bluetoothVitalsService.disconnect()
    }

    fun clearError() {
        bluetoothVitalsService.clearError()
    }

    fun isBluetoothAvailable(): Boolean {
        return bluetoothVitalsService.isBluetoothAvailable()
    }

    fun getRequiredPermissions(): Array<String> {
        return bluetoothVitalsService.getRequiredPermissions()
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothVitalsService.disconnect()
        bluetoothVitalsService.stopScan()
    }
}

/**
 * Extension function to convert VitalReading to a map for form population
 */
fun VitalReading.toFormValues(): Map<String, String> {
    return when (this) {
        is VitalReading.BloodPressure -> mapOf(
            "systolic" to systolic.toString(),
            "diastolic" to diastolic.toString(),
            "map" to (meanArterialPressure?.toString() ?: "")
        )
        is VitalReading.PulseOximetry -> mapOf(
            "spo2" to spo2.toString(),
            "pulseRate" to pulseRate.toString()
        )
        is VitalReading.HeartRate -> mapOf(
            "heartRate" to bpm.toString()
        )
        is VitalReading.Temperature -> mapOf(
            "temperature" to String.format("%.1f", celsius)
        )
        is VitalReading.BloodGlucose -> mapOf(
            "bloodGlucose" to mgDl.toString()
        )
    }
}

/**
 * Extension function to get the vital type string for database
 */
fun VitalReading.getVitalType(): String {
    return when (this) {
        is VitalReading.BloodPressure -> "BLOOD_PRESSURE"
        is VitalReading.PulseOximetry -> "OXYGEN_SATURATION"
        is VitalReading.HeartRate -> "HEART_RATE"
        is VitalReading.Temperature -> "TEMPERATURE"
        is VitalReading.BloodGlucose -> "BLOOD_GLUCOSE"
    }
}

/**
 * Extension to get LOINC code for the vital type
 */
fun VitalReading.getLoincCode(): String {
    return when (this) {
        is VitalReading.BloodPressure -> "85354-9" // Blood pressure panel
        is VitalReading.PulseOximetry -> "59408-5" // Oxygen saturation
        is VitalReading.HeartRate -> "8867-4" // Heart rate
        is VitalReading.Temperature -> "8310-5" // Body temperature
        is VitalReading.BloodGlucose -> "2345-7" // Glucose
    }
}
