package com.neurohis.ui.vitals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.local.entity.PatientEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TriageViewModel @Inject constructor(
    private val patientDao: PatientDao,
    private val encounterDao: EncounterDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(TriageUiState())
    val uiState: StateFlow<TriageUiState> = _uiState.asStateFlow()

    /**
     * Reactive triage queue - auto-updates when encounters change.
     * Observes active encounters and filters for TRIAGED/ARRIVED status.
     */
    val triageQueue: StateFlow<List<TriagePatientData>> = encounterDao.getActiveEncountersFlow()
        .map { encounters ->
            encounters
                .filter { it.status in listOf("TRIAGED", "ARRIVED") }
                .mapNotNull { encounter ->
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
                .sortedWith(
                    compareBy<TriagePatientData> { it.triageLevel.esiLevel }
                        .thenBy { it.arrivalTime }
                )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun parseTriageLevel(level: Int?): TriageLevel {
        return when (level) {
            1 -> TriageLevel.ESI_1
            2 -> TriageLevel.ESI_2
            3 -> TriageLevel.ESI_3
            4 -> TriageLevel.ESI_4
            5 -> TriageLevel.ESI_5
            else -> TriageLevel.ESI_3
        }
    }

    fun showAddPatientDialog() {
        _uiState.update { it.copy(showAddPatientDialog = true) }
    }

    fun hideAddPatientDialog() {
        _uiState.update { it.copy(showAddPatientDialog = false) }
    }

    fun addPatientToQueue(data: NewTriagePatient) {
        viewModelScope.launch {
            try {
                val now = LocalDateTime.now()
                val patientId = UUID.randomUUID().toString()
                val encounterId = UUID.randomUUID().toString()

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
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to add patient: ${e.message}") }
            }
        }
    }

    fun startAssessment(encounterId: String) {
        viewModelScope.launch {
            encounterDao.updateStatus(encounterId, "IN_PROGRESS", LocalDateTime.now())
            _uiState.update { it.copy(navigateToAssessment = encounterId) }
        }
    }

    fun updateTriageLevel(encounterId: String, level: TriageLevel) {
        viewModelScope.launch {
            try {
                encounterDao.updateTriageLevel(encounterId, level.esiLevel, LocalDateTime.now())
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to update triage level: ${e.message}") }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearNavigation() {
        _uiState.update { it.copy(navigateToAssessment = null) }
    }

    fun createDemoQueue() {
        viewModelScope.launch {
            try {
                val now = LocalDateTime.now()
                val demoPatients = listOf(
                    Triple("Maria Santos", "Severe chest pain, radiating to left arm", TriageLevel.ESI_1),
                    Triple("Jose Reyes", "High fever 39.5C, productive cough x3 days", TriageLevel.ESI_2),
                    Triple("Ana Cruz", "Abdominal pain, nausea, vomiting since morning", TriageLevel.ESI_3),
                    Triple("Roberto Garcia", "Laceration on right forearm, controlled bleeding", TriageLevel.ESI_4),
                    Triple("Carmen Dela Cruz", "Sore throat, mild cough x1 week", TriageLevel.ESI_5)
                )

                demoPatients.forEachIndexed { index, (name, complaint, level) ->
                    val patientId = UUID.randomUUID().toString()
                    val encounterId = UUID.randomUUID().toString()
                    val nameParts = name.split(" ", limit = 2)
                    val arrivalTime = now.minusMinutes((index * 15 + 5).toLong())

                    patientDao.insert(
                        PatientEntity(
                            id = patientId,
                            mrn = "TRI-DEMO-${index + 1}",
                            givenName = nameParts[0],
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
                            lastModified = arrivalTime,
                            lastSyncedAt = null,
                            isDeleted = false
                        )
                    )

                    encounterDao.insert(
                        EncounterEntity(
                            id = encounterId,
                            patientId = patientId,
                            status = "TRIAGED",
                            encounterClass = "EMER",
                            encounterType = "emergency",
                            chiefComplaint = complaint,
                            triageLevel = level.esiLevel,
                            triageNotes = null,
                            locationId = "TRIAGE",
                            bedNumber = null,
                            departmentCode = "ER",
                            startDateTime = arrivalTime,
                            endDateTime = null,
                            providersJson = "[]",
                            diagnosisCodesJson = "[]",
                            clinicalNotesJson = "{}",
                            syncStatus = "PENDING",
                            localVersion = 1,
                            serverVersion = 0,
                            lastModified = arrivalTime,
                            lastSyncedAt = null,
                            isDeleted = false
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to create demo queue: ${e.message}") }
            }
        }
    }
}

data class TriageUiState(
    val isLoading: Boolean = false,
    val showAddPatientDialog: Boolean = false,
    val errorMessage: String? = null,
    val navigateToAssessment: String? = null
)
