package com.neurohis.ui.vitals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.local.entity.PatientEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

/**
 * ViewModel for Triage Screen
 *
 * Manages triage queue, patient intake, and ESI level assignments.
 */
@HiltViewModel
class TriageViewModel @Inject constructor(
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(TriageUiState())
    val uiState: StateFlow<TriageUiState> = _uiState.asStateFlow()

    private val _triageQueue = MutableStateFlow<List<TriagePatientData>>(emptyList())
    val triageQueue: StateFlow<List<TriagePatientData>> = _triageQueue.asStateFlow()

    init {
        loadTriageQueue()
    }

    /**
     * Load patients in triage (status = TRIAGED or ARRIVED)
     */
    private fun loadTriageQueue() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                // Get encounters in triage status
                val triageEncounters = encounterDao.getEncountersByStatus("TRIAGED") +
                    encounterDao.getEncountersByStatus("ARRIVED")

                val queueItems = triageEncounters.mapNotNull { encounter ->
                    val patient = patientDao.getPatientById(encounter.patientId)
                    patient?.let {
                        TriagePatientData(
                            encounterId = encounter.id,
                            patientId = patient.id,
                            patientName = "${patient.givenName} ${patient.familyName}",
                            chiefComplaint = encounter.chiefComplaint ?: "Not specified",
                            triageLevel = parseTriageLevel(encounter.triageLevel),
                            arrivalTime = encounter.startDateTime
                        )
                    }
                }

                // Sort by triage level (1 = most critical first), then by arrival time
                _triageQueue.value = queueItems.sortedWith(
                    compareBy<TriagePatientData> { it.triageLevel.esiLevel }
                        .thenBy { it.arrivalTime }
                )

            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to load triage queue: ${e.message}") }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun parseTriageLevel(level: Int?): TriageLevel {
        return when (level) {
            1 -> TriageLevel.ESI_1
            2 -> TriageLevel.ESI_2
            3 -> TriageLevel.ESI_3
            4 -> TriageLevel.ESI_4
            5 -> TriageLevel.ESI_5
            else -> TriageLevel.ESI_3 // Default to urgent
        }
    }

    /**
     * Show add patient dialog
     */
    fun showAddPatientDialog() {
        _uiState.update { it.copy(showAddPatientDialog = true) }
    }

    /**
     * Hide add patient dialog
     */
    fun hideAddPatientDialog() {
        _uiState.update { it.copy(showAddPatientDialog = false) }
    }

    /**
     * Add a new patient to the triage queue
     */
    fun addPatientToQueue(data: NewTriagePatient) {
        viewModelScope.launch {
            try {
                val now = LocalDateTime.now()
                val patientId = UUID.randomUUID().toString()
                val encounterId = UUID.randomUUID().toString()

                // Create patient (simplified - would normally have more info)
                val nameParts = data.patientName.split(" ", limit = 2)
                val patient = PatientEntity(
                    id = patientId,
                    mrn = "TRI-${System.currentTimeMillis()}",
                    givenName = nameParts.getOrElse(0) { data.patientName },
                    familyName = nameParts.getOrElse(1) { "" },
                    gender = null,
                    birthDate = null,
                    phone = null,
                    email = null,
                    addressLine = null,
                    city = null,
                    state = null,
                    postalCode = null,
                    allergiesJson = "[]",
                    bloodType = null,
                    emergencyContactName = null,
                    emergencyContactPhone = null,
                    emergencyContactRelation = null,
                    photoUri = null,
                    isActive = true,
                    syncStatus = "PENDING",
                    localVersion = 1,
                    serverVersion = 0,
                    lastModified = now,
                    lastSyncedAt = null,
                    isDeleted = false
                )
                patientDao.insert(patient)

                // Create triage encounter
                val encounter = EncounterEntity(
                    id = encounterId,
                    patientId = patientId,
                    status = "TRIAGED",
                    encounterClass = "EMER",
                    encounterType = "emergency",
                    chiefComplaint = data.chiefComplaint,
                    triageLevel = data.triageLevel.esiLevel,
                    triageNotes = null,
                    locationId = "TRIAGE",
                    bedNumber = null,
                    departmentCode = "ER",
                    startDateTime = now,
                    endDateTime = null,
                    providersJson = "[]",
                    diagnosisCodesJson = "[]",
                    clinicalNotesJson = "{}",
                    syncStatus = "PENDING",
                    localVersion = 1,
                    serverVersion = 0,
                    lastModified = now,
                    lastSyncedAt = null,
                    isDeleted = false
                )
                encounterDao.insert(encounter)

                hideAddPatientDialog()
                loadTriageQueue()

            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to add patient: ${e.message}") }
            }
        }
    }

    /**
     * Start assessment for a patient
     */
    fun startAssessment(encounterId: String) {
        viewModelScope.launch {
            // Update encounter status to IN_PROGRESS
            encounterDao.updateStatus(encounterId, "IN_PROGRESS", LocalDateTime.now())

            // Navigate to assessment screen
            _uiState.update { it.copy(navigateToAssessment = encounterId) }
        }
    }

    /**
     * Update triage level for a patient
     */
    fun updateTriageLevel(encounterId: String, level: TriageLevel) {
        viewModelScope.launch {
            try {
                encounterDao.updateTriageLevel(encounterId, level.esiLevel, LocalDateTime.now())
                loadTriageQueue() // Refresh queue to re-sort
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to update triage level: ${e.message}") }
            }
        }
    }

    /**
     * Clear navigation state
     */
    fun clearNavigation() {
        _uiState.update { it.copy(navigateToAssessment = null) }
    }
}

/**
 * UI State for Triage Screen
 */
data class TriageUiState(
    val isLoading: Boolean = false,
    val showAddPatientDialog: Boolean = false,
    val errorMessage: String? = null,
    val navigateToAssessment: String? = null
)
