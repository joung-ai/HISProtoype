package com.neurohis.ui.prescribing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.repository.MedicationRepository
import com.neurohis.data.repository.PrescriptionRepository
import com.neurohis.data.repository.DrugResult
import com.neurohis.philhealth.pndf.PNDFDrugDao
import com.neurohis.philhealth.pndf.DrugSearchResult
import com.neurohis.philhealth.pndf.MatchType
import com.neurohis.security.SessionManager
import com.neurohis.security.SessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * PrescribingViewModel
 *
 * Handles drug search via PrescriptionRepository and persists prescriptions
 * via MedicationRepository. Supports offline-first workflow with signing.
 */
@HiltViewModel
class PrescribingViewModel @Inject constructor(
    private val prescriptionRepository: PrescriptionRepository,
    private val medicationRepository: MedicationRepository,
    private val pndfDao: PNDFDrugDao,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrescribingUiState())
    val uiState: StateFlow<PrescribingUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }

        searchJob?.cancel()
        if (query.length >= 2) {
            searchJob = viewModelScope.launch {
                _uiState.update { it.copy(isSearching = true) }
                delay(300) // Debounce
                
                try {
                    val repoResults = prescriptionRepository.onPrescriptionSearch(query)
                    
                    val uiResults = repoResults.map { repoResult ->
                         val drug = pndfDao.getByCode(repoResult.pndfCode)
                         
                         DrugSearchResult(
                            drug = drug,
                            matchType = if (repoResult.isBrandMap) MatchType.BRAND_TO_GENERIC else MatchType.GENERIC_DIRECT,
                            isPNDF = true,
                            displayName = repoResult.displayName,
                            subtitle = repoResult.preparation,
                            matchedBrand = repoResult.matchedBrand,
                            warning = repoResult.warning
                         )
                    }

                    _uiState.update { 
                        it.copy(
                            searchResults = uiResults,
                            isSearching = false
                        ) 
                    }
                } catch (e: Exception) {
                    _uiState.update { it.copy(isSearching = false) }
                }
            }
        } else {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
        }
    }

    fun onDrugSelected(result: DrugSearchResult) {
        val drug = result.drug ?: return
        
        val medication = Medication(
            id = drug.pndfCode,
            name = result.displayName,
            genericName = drug.genericName,
            doseForms = drug.strengthForms.joinToString(", "),
            defaultDosage = drug.strengthForms.firstOrNull() ?: "",
            formularyStatus = if (drug.isEssentialDrug) FormularyStatus.PREFERRED else FormularyStatus.COVERED
        )
        
        _uiState.update { 
            it.copy(
                selectedMedication = medication,
                searchQuery = "" 
            ) 
        }
    }

    fun onAddToPrescription(prescription: Prescription) {
        _uiState.update {
            it.copy(
                prescriptionList = it.prescriptionList + prescription,
                selectedMedication = null
            )
        }
    }

    fun onCancelSelection() {
        _uiState.update { it.copy(selectedMedication = null) }
    }

    fun onRemovePrescription(prescription: Prescription) {
        _uiState.update {
            it.copy(prescriptionList = it.prescriptionList.filter { p -> p.id != prescription.id })
        }
    }

    /**
     * Set the encounter context for prescriptions
     */
    fun setEncounterContext(patientId: String, encounterId: String) {
        _uiState.update {
            it.copy(
                currentPatientId = patientId,
                currentEncounterId = encounterId
            )
        }
    }

    /**
     * Save all prescriptions to the database as drafts
     */
    fun savePrescriptionsAsDraft() {
        viewModelScope.launch {
            val state = _uiState.value
            val patientId = state.currentPatientId ?: return@launch
            val encounterId = state.currentEncounterId

            _uiState.update { it.copy(isSaving = true) }

            try {
                val (requesterId, requesterName) = getPrescriberInfo()

                state.prescriptionList.forEach { prescription ->
                    // Check if medication is from PNDF (Preferred or Covered formulary status)
                    val isPndf = prescription.medication.formularyStatus == FormularyStatus.PREFERRED ||
                                 prescription.medication.formularyStatus == FormularyStatus.COVERED

                    medicationRepository.createPrescription(
                        patientId = patientId,
                        encounterId = encounterId,
                        medicationCode = prescription.medication.id,
                        medicationDisplay = prescription.medication.name,
                        genericName = prescription.medication.genericName,
                        brandName = null,
                        dosageText = prescription.dosage,
                        route = "ORAL", // Default route, could be extended
                        frequency = prescription.frequency,
                        durationValue = parseDurationValue(prescription.duration),
                        durationUnit = parseDurationUnit(prescription.duration),
                        dispenseQuantity = prescription.quantity.toDouble(),
                        instructions = prescription.instructions,
                        isPNDF = isPndf,
                        pndfCode = if (isPndf) prescription.medication.id else null,
                        requesterId = requesterId,
                        requesterName = requesterName
                    )
                }

                _uiState.update {
                    it.copy(
                        prescriptionList = emptyList(),
                        isSaving = false,
                        successMessage = "Prescriptions saved as draft"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Failed to save prescriptions: ${e.message}"
                    )
                }
            }
        }
    }

    /**
     * Parse duration string to extract numeric value (e.g., "7 days" -> 7)
     */
    private fun parseDurationValue(duration: String): Int? {
        return duration.split(" ").firstOrNull()?.toIntOrNull()
    }

    /**
     * Parse duration string to extract unit (e.g., "7 days" -> "days")
     */
    private fun parseDurationUnit(duration: String): String? {
        val parts = duration.split(" ")
        return if (parts.size > 1) parts.drop(1).joinToString(" ") else null
    }

    /**
     * Sign a specific prescription
     */
    fun signPrescription(medicationId: String) {
        viewModelScope.launch {
            val (_, signedBy) = getPrescriberInfo()
            if (signedBy == null) {
                _uiState.update { it.copy(errorMessage = "Unable to identify prescriber") }
                return@launch
            }

            val result = medicationRepository.signPrescription(medicationId, signedBy)
            result.onSuccess {
                _uiState.update { it.copy(successMessage = "Prescription signed successfully") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = "Failed to sign: ${e.message}") }
            }
        }
    }

    /**
     * Cancel a prescription
     */
    fun cancelPrescription(medicationId: String, reason: String? = null) {
        viewModelScope.launch {
            val (_, cancelledBy) = getPrescriberInfo()
            if (cancelledBy == null) {
                _uiState.update { it.copy(errorMessage = "Unable to identify prescriber") }
                return@launch
            }

            val result = medicationRepository.cancelPrescription(medicationId, cancelledBy, reason)
            result.onSuccess {
                _uiState.update { it.copy(successMessage = "Prescription cancelled") }
            }.onFailure { e ->
                _uiState.update { it.copy(errorMessage = "Failed to cancel: ${e.message}") }
            }
        }
    }

    /**
     * Clear messages
     */
    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, errorMessage = null) }
    }

    /**
     * Get prescriber info from current session
     */
    private suspend fun getPrescriberInfo(): Pair<String?, String?> {
        return when (val state = sessionManager.sessionState.first()) {
            is SessionState.Active -> Pair(state.userId, state.userName)
            else -> Pair(null, null)
        }
    }
}

data class PrescribingUiState(
    val searchQuery: String = "",
    val searchResults: List<DrugSearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val selectedMedication: Medication? = null,
    val prescriptionList: List<Prescription> = emptyList(),
    // Encounter context
    val currentPatientId: String? = null,
    val currentEncounterId: String? = null,
    // Saving state
    val isSaving: Boolean = false,
    // Messages
    val successMessage: String? = null,
    val errorMessage: String? = null
)
