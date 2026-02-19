package com.neurohis.ui.clinical

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.local.entity.PatientEntity
import com.neurohis.data.repository.EncounterRepository
import com.neurohis.security.SessionManager
import com.neurohis.security.SessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ClinicalEncounterListViewModel @Inject constructor(
    private val encounterRepository: EncounterRepository,
    private val patientDao: PatientDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClinicalListUiState())
    val uiState: StateFlow<ClinicalListUiState> = _uiState.asStateFlow()

    /**
     * Active encounters enriched with patient data, auto-updating via Flow.
     */
    val activeEncounters: StateFlow<List<EncounterWithPatient>> =
        encounterRepository.getActiveEncounters()
            .map { encounters ->
                encounters.mapNotNull { encounter ->
                    val patient = patientDao.getPatientById(encounter.patientId)
                    patient?.let {
                        EncounterWithPatient(
                            encounter = encounter,
                            patient = it
                        )
                    }
                }.sortedWith(
                    compareBy<EncounterWithPatient> { it.encounter.status != "IN_PROGRESS" }
                        .thenByDescending { it.encounter.startDateTime }
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Create a new encounter for a walk-in patient.
     */
    fun createNewEncounter(
        patientId: String,
        encounterClass: String,
        chiefComplaint: String,
        departmentCode: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true) }
            try {
                val (providerId, providerName) = getProviderInfo()
                val encounter = encounterRepository.createEncounter(
                    patientId = patientId,
                    encounterClass = encounterClass,
                    chiefComplaint = chiefComplaint,
                    providerId = providerId ?: "UNKNOWN",
                    providerName = providerName ?: "Unknown Provider",
                    departmentCode = departmentCode
                )
                _uiState.update {
                    it.copy(
                        isCreating = false,
                        navigateToEncounter = encounter.id
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isCreating = false, errorMessage = "Failed to create encounter: ${e.message}")
                }
            }
        }
    }

    /**
     * Create demo encounters for testing.
     */
    fun createDemoEncounters() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCreating = true) }
            try {
                val now = LocalDateTime.now()
                val demoData = listOf(
                    DemoEncounter("Juan Dela Cruz", "Chest pain, shortness of breath", "EMER", "ER", "IN_PROGRESS"),
                    DemoEncounter("Maria Santos", "Follow-up hypertension check", "AMB", "OPD", "IN_PROGRESS"),
                    DemoEncounter("Pedro Reyes", "Post-op wound check day 3", "IMP", "SURG", "IN_PROGRESS"),
                    DemoEncounter("Ana Garcia", "Pediatric fever 3 days", "AMB", "PEDIA", "ARRIVED"),
                    DemoEncounter("Roberto Cruz", "Diabetic foot ulcer evaluation", "AMB", "OPD", "TRIAGED")
                )

                demoData.forEachIndexed { index, demo ->
                    val patientId = UUID.randomUUID().toString()
                    val encounterId = UUID.randomUUID().toString()
                    val nameParts = demo.name.split(" ", limit = 2)
                    val startTime = now.minusHours((index + 1).toLong())

                    patientDao.insert(
                        PatientEntity(
                            id = patientId,
                            mrn = "CLN-DEMO-${index + 1}",
                            givenName = nameParts[0],
                            familyName = nameParts.getOrElse(1) { "" },
                            gender = if (index % 2 == 0) "Male" else "Female",
                            birthDate = null,
                            phone = null,
                            email = null,
                            addressLine = null,
                            city = null,
                            state = null,
                            postalCode = null,
                            allergiesJson = if (index == 0) "[\"Penicillin\",\"Sulfa\"]" else "[]",
                            bloodType = if (index == 0) "O+" else null,
                            emergencyContactName = null,
                            emergencyContactPhone = null,
                            emergencyContactRelation = null,
                            photoUri = null,
                            isActive = true,
                            syncStatus = "PENDING",
                            localVersion = 1,
                            serverVersion = 0,
                            lastModified = startTime,
                            lastSyncedAt = null,
                            isDeleted = false
                        )
                    )

                    encounterRepository.createEncounter(
                        patientId = patientId,
                        encounterClass = demo.encounterClass,
                        chiefComplaint = demo.chiefComplaint,
                        providerId = "demo-doc",
                        providerName = "Dr. Demo",
                        departmentCode = demo.department
                    )
                }

                _uiState.update { it.copy(isCreating = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isCreating = false, errorMessage = "Failed to create demo: ${e.message}")
                }
            }
        }
    }

    fun clearNavigation() {
        _uiState.update { it.copy(navigateToEncounter = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private suspend fun getProviderInfo(): Pair<String?, String?> {
        return when (val state = sessionManager.sessionState.first()) {
            is SessionState.Active -> Pair(state.userId, state.userName)
            else -> Pair(null, null)
        }
    }
}

data class EncounterWithPatient(
    val encounter: EncounterEntity,
    val patient: PatientEntity
)

data class ClinicalListUiState(
    val isCreating: Boolean = false,
    val errorMessage: String? = null,
    val navigateToEncounter: String? = null
)

private data class DemoEncounter(
    val name: String,
    val chiefComplaint: String,
    val encounterClass: String,
    val department: String,
    val status: String
)
