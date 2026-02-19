package com.neurohis.ui.patients

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.local.entity.ObservationEntity
import com.neurohis.data.local.entity.PatientEntity
import com.neurohis.data.repository.EncounterRepository
import com.neurohis.data.repository.PatientRepository
import com.neurohis.data.repository.VitalsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PatientDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val patientRepository: PatientRepository,
    private val encounterRepository: EncounterRepository,
    private val vitalsRepository: VitalsRepository
) : ViewModel() {

    private val patientId: String = savedStateHandle["patientId"] ?: ""

    val patient: StateFlow<PatientEntity?> = patientRepository.getPatientByIdFlow(patientId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val encounters: StateFlow<List<EncounterEntity>> = encounterRepository
        .getEncountersByPatient(patientId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestVitals: StateFlow<List<ObservationEntity>> = vitalsRepository
        .getLatestVitals(patientId, limit = 20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _newEncounterResult = MutableStateFlow<NewEncounterResult?>(null)
    val newEncounterResult: StateFlow<NewEncounterResult?> = _newEncounterResult.asStateFlow()

    init {
        viewModelScope.launch {
            patient.collect { _isLoading.value = it == null && patientId.isNotEmpty() }
        }
    }

    fun createEncounter(
        encounterClass: String,
        chiefComplaint: String,
        departmentCode: String? = null,
        roomNumber: String? = null,
        triageLevel: Int? = null
    ) {
        viewModelScope.launch {
            _newEncounterResult.value = NewEncounterResult(isCreating = true)
            try {
                val encounter = encounterRepository.createEncounter(
                    patientId = patientId,
                    encounterClass = encounterClass,
                    chiefComplaint = chiefComplaint,
                    providerId = "",
                    providerName = "",
                    departmentCode = departmentCode,
                    roomNumber = roomNumber,
                    triageLevel = triageLevel
                )
                _newEncounterResult.value = NewEncounterResult(
                    isCreating = false,
                    encounterId = encounter.id
                )
            } catch (e: Exception) {
                _newEncounterResult.value = NewEncounterResult(
                    isCreating = false,
                    error = e.message ?: "Failed to create encounter"
                )
            }
        }
    }

    fun clearNewEncounterResult() {
        _newEncounterResult.value = null
    }
}

data class NewEncounterResult(
    val isCreating: Boolean = false,
    val encounterId: String? = null,
    val error: String? = null
)
