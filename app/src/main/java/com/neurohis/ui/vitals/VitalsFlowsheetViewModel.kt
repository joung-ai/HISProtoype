package com.neurohis.ui.vitals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.ObservationEntity
import com.neurohis.data.repository.VitalsRepository
import com.neurohis.data.repository.VitalInput
import com.neurohis.security.SessionManager
import com.neurohis.security.SessionState
import com.neurohis.ui.theme.AlertLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Vitals Flowsheet Screen
 *
 * Manages patient list, vitals entry, and bedside mode state.
 * Uses VitalsRepository for offline-first data operations.
 */
@HiltViewModel
class VitalsFlowsheetViewModel @Inject constructor(
    private val vitalsRepository: VitalsRepository,
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(VitalsFlowsheetUiState())
    val uiState: StateFlow<VitalsFlowsheetUiState> = _uiState.asStateFlow()

    private val _assignedPatients = MutableStateFlow<List<PatientVitalsSummary>>(emptyList())
    val assignedPatients: StateFlow<List<PatientVitalsSummary>> = _assignedPatients.asStateFlow()

    private var selectedPatientId: String? = null

    init {
        loadAssignedPatients()
    }

    /**
     * Load patients assigned to the current user's ward/department
     */
    private fun loadAssignedPatients() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                // Get active encounters (patients currently admitted)
                val activeEncounters = encounterDao.getActiveEncountersList()

                val patientSummaries = activeEncounters.mapNotNull { encounter ->
                    val patient = patientDao.getPatientById(encounter.patientId)
                    patient?.let {
                        // Get latest vitals for this encounter
                        val latestVitals = getLatestVitals(encounter.id)

                        PatientVitalsSummary(
                            patientId = patient.id,
                            patientName = "${patient.givenName} ${patient.familyName}",
                            roomNumber = encounter.locationId ?: "N/A",
                            bedNumber = encounter.bedNumber ?: "N/A",
                            lastVitalsTime = latestVitals?.effectiveDateTime,
                            lastBp = formatBloodPressure(latestVitals),
                            lastHr = latestVitals?.let { getVitalValue(encounter.id, "8867-4")?.toInt() },
                            lastTemp = latestVitals?.let { getVitalValue(encounter.id, "8310-5") },
                            lastSpO2 = latestVitals?.let { getVitalValue(encounter.id, "59408-5")?.toInt() },
                            bpAlertLevel = calculateBpAlert(latestVitals),
                            hrAlertLevel = latestVitals?.let { calculateHrAlert(getVitalValue(encounter.id, "8867-4")?.toInt()) },
                            tempAlertLevel = latestVitals?.let { calculateTempAlert(getVitalValue(encounter.id, "8310-5")) },
                            spO2AlertLevel = latestVitals?.let { calculateSpO2Alert(getVitalValue(encounter.id, "59408-5")?.toInt()) }
                        )
                    }
                }

                _assignedPatients.value = patientSummaries.sortedWith(
                    compareByDescending<PatientVitalsSummary> {
                        it.getOverallAlertLevel() == AlertLevel.CRITICAL
                    }.thenByDescending {
                        it.getOverallAlertLevel() == AlertLevel.HIGH
                    }.thenBy {
                        it.roomNumber
                    }
                )

            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to load patients: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private suspend fun getLatestVitals(encounterId: String): ObservationEntity? {
        val vitals = vitalsRepository.getVitalsForEncounter(encounterId)
        return vitals.maxByOrNull { it.effectiveDateTime }
    }

    private suspend fun getVitalValue(encounterId: String, loincCode: String): Double? {
        val vitals = vitalsRepository.getVitalsForEncounter(encounterId)
        return vitals.filter { it.code == loincCode }
            .maxByOrNull { it.effectiveDateTime }
            ?.valueNumber
    }

    private fun formatBloodPressure(observation: ObservationEntity?): String? {
        // In a real implementation, would query both systolic and diastolic
        return observation?.let { "120/80" } // Placeholder
    }

    /**
     * Toggle bedside mode for high-contrast display
     */
    fun toggleBedsideMode() {
        _uiState.update { it.copy(bedsideMode = !it.bedsideMode) }
    }

    /**
     * Refresh patient list
     */
    fun refreshPatients() {
        loadAssignedPatients()
    }

    /**
     * Start vitals entry for a patient
     */
    fun startVitalsEntry(patientId: String) {
        selectedPatientId = patientId
        val patient = _assignedPatients.value.find { it.patientId == patientId }
        _uiState.update {
            it.copy(
                showVitalsEntryDialog = true,
                selectedPatientName = patient?.patientName ?: "Unknown"
            )
        }
    }

    /**
     * Dismiss vitals entry dialog
     */
    fun dismissVitalsEntry() {
        selectedPatientId = null
        _uiState.update {
            it.copy(
                showVitalsEntryDialog = false,
                selectedPatientName = ""
            )
        }
    }

    /**
     * Save vitals to database using VitalsRepository
     */
    fun saveVitals(vitals: VitalsEntryData) {
        viewModelScope.launch {
            val patientId = selectedPatientId ?: return@launch

            try {
                // Get active encounter for patient
                val encounter = encounterDao.getActiveEncounterForPatient(patientId)
                    ?: return@launch

                // Get performer info from session
                val (performerId, performerName) = getPerformerInfo()

                // Build list of vitals to record
                val vitalInputs = mutableListOf<VitalInput>()

                vitals.temperature?.let {
                    vitalInputs.add(VitalInput(
                        code = "8310-5",
                        codeDisplay = "Body Temperature",
                        value = it,
                        unit = "Cel"
                    ))
                }

                vitals.heartRate?.let {
                    vitalInputs.add(VitalInput(
                        code = "8867-4",
                        codeDisplay = "Heart Rate",
                        value = it.toDouble(),
                        unit = "/min"
                    ))
                }

                vitals.systolic?.let {
                    vitalInputs.add(VitalInput(
                        code = "8480-6",
                        codeDisplay = "Systolic Blood Pressure",
                        value = it.toDouble(),
                        unit = "mm[Hg]"
                    ))
                }

                vitals.diastolic?.let {
                    vitalInputs.add(VitalInput(
                        code = "8462-4",
                        codeDisplay = "Diastolic Blood Pressure",
                        value = it.toDouble(),
                        unit = "mm[Hg]"
                    ))
                }

                vitals.respiratoryRate?.let {
                    vitalInputs.add(VitalInput(
                        code = "9279-1",
                        codeDisplay = "Respiratory Rate",
                        value = it.toDouble(),
                        unit = "/min"
                    ))
                }

                vitals.oxygenSaturation?.let {
                    vitalInputs.add(VitalInput(
                        code = "59408-5",
                        codeDisplay = "Oxygen Saturation",
                        value = it.toDouble(),
                        unit = "%"
                    ))
                }

                // Save all vitals via repository (handles interpretation, sync status, etc.)
                if (vitalInputs.isNotEmpty()) {
                    vitalsRepository.recordVitalsBatch(
                        patientId = patientId,
                        encounterId = encounter.id,
                        vitals = vitalInputs,
                        performerId = performerId,
                        performerName = performerName
                    )
                }

                // Refresh patient list to show new vitals
                dismissVitalsEntry()
                refreshPatients()

            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to save vitals: ${e.message}") }
            }
        }
    }

    /**
     * Get performer info from current session
     */
    private suspend fun getPerformerInfo(): Pair<String?, String?> {
        return when (val state = sessionManager.sessionState.first()) {
            is SessionState.Active -> Pair(state.userId, state.userName)
            else -> Pair(null, null)
        }
    }

    /**
     * View vitals history for a patient
     */
    fun viewVitalsHistory(patientId: String) {
        // Navigate to history screen - would be handled by nav controller
        _uiState.update { it.copy(navigateToHistory = patientId) }
    }

    // Alert calculation helpers
    private fun calculateBpAlert(observation: ObservationEntity?): AlertLevel? {
        // Simplified - would need both systolic and diastolic in real implementation
        return observation?.let { AlertLevel.LOW }
    }

    private fun calculateHrAlert(hr: Int?): AlertLevel? {
        return hr?.let {
            when {
                it < 50 || it > 120 -> AlertLevel.CRITICAL
                it < 60 || it > 100 -> AlertLevel.HIGH
                else -> AlertLevel.LOW
            }
        }
    }

    private fun calculateTempAlert(temp: Double?): AlertLevel? {
        return temp?.let {
            when {
                it < 35.0 || it > 39.5 -> AlertLevel.CRITICAL
                it < 36.0 || it > 38.0 -> AlertLevel.HIGH
                else -> AlertLevel.LOW
            }
        }
    }

    private fun calculateSpO2Alert(spO2: Int?): AlertLevel? {
        return spO2?.let {
            when {
                it < 90 -> AlertLevel.CRITICAL
                it < 94 -> AlertLevel.HIGH
                else -> AlertLevel.LOW
            }
        }
    }
}

/**
 * UI State for Vitals Flowsheet
 */
data class VitalsFlowsheetUiState(
    val isLoading: Boolean = false,
    val bedsideMode: Boolean = false,
    val showVitalsEntryDialog: Boolean = false,
    val selectedPatientName: String = "",
    val errorMessage: String? = null,
    val navigateToHistory: String? = null
)
