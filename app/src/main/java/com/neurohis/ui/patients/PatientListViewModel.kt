package com.neurohis.ui.patients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.entity.PatientEntity
import com.neurohis.data.repository.PatientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for Patient List
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class PatientListViewModel @Inject constructor(
    private val patientRepository: PatientRepository
) : ViewModel() {
    
    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    
    // Patients list
    val patients: StateFlow<List<PatientEntity>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                patientRepository.getAllPatients()
            } else {
                patientRepository.searchPatients(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    // Loading state
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // Selected patient
    private val _selectedPatientId = MutableStateFlow<String?>(null)
    val selectedPatientId: StateFlow<String?> = _selectedPatientId.asStateFlow()
    
    // Pending sync count
    val pendingSyncCount: StateFlow<Int> = patientRepository.getPendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    
    /**
     * Update search query
     */
    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }
    
    /**
     * Select a patient
     */
    fun selectPatient(patientId: String) {
        _selectedPatientId.value = patientId
    }
    
    /**
     * Clear selection
     */
    fun clearSelection() {
        _selectedPatientId.value = null
    }
    
    /**
     * Create demo patients for testing
     */
    fun createDemoPatients() {
        viewModelScope.launch {
            _isLoading.value = true
            
            try {
                // Check if demo patients exist
                if (patientRepository.getPatientByMrn("MRN-2026-000001") == null) {
                    patientRepository.createPatient(
                        givenName = "John",
                        familyName = "Doe",
                        gender = "Male",
                        birthDate = java.time.LocalDate.of(1980, 5, 15),
                        phone = "+1-555-0101",
                        allergies = listOf("Penicillin", "Sulfa drugs")
                    )
                    
                    patientRepository.createPatient(
                        givenName = "Jane",
                        familyName = "Smith",
                        gender = "Female",
                        birthDate = java.time.LocalDate.of(1975, 8, 22),
                        phone = "+1-555-0102",
                        allergies = listOf("Latex")
                    )
                    
                    patientRepository.createPatient(
                        givenName = "Robert",
                        familyName = "Johnson",
                        gender = "Male",
                        birthDate = java.time.LocalDate.of(1990, 3, 10),
                        phone = "+1-555-0103"
                    )
                    
                    patientRepository.createPatient(
                        givenName = "Maria",
                        familyName = "Garcia",
                        gender = "Female",
                        birthDate = java.time.LocalDate.of(1985, 11, 5),
                        phone = "+1-555-0104",
                        allergies = listOf("Aspirin", "NSAIDs")
                    )
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
}
