package com.neurohis.ui.cockpit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.philhealth.cf4.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import com.neurohis.ai.AISuggestionService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

@HiltViewModel
class CockpitViewModel @Inject constructor(
    private val cf4ClaimService: CF4ClaimService,
    private val encounterDao: com.neurohis.data.local.dao.EncounterDao,
    private val syncEngine: com.neurohis.sync.SyncEngine,
    private val claimMapper: com.neurohis.philhealth.cf4.ClaimMapper,
    private val fpeDao: com.neurohis.philhealth.konsulta.FPERecordDao,
    private val biometricAuthenticator: com.neurohis.security.BiometricAuthenticator,
    private val auditLogDao: com.neurohis.data.local.dao.AuditLogDao,
    private val aiSuggestionService: AISuggestionService
) : ViewModel() {

    // ... existing state ...
    private val _revenueAlerts = MutableStateFlow<List<RevenueAlert>>(emptyList())
    val revenueAlerts = _revenueAlerts.asStateFlow()

    private val _uiState = MutableStateFlow(CockpitUiState())
    val uiState = _uiState.asStateFlow()
    
    // FPE Wizard State
    private val _showFpeWizard = MutableStateFlow(false)
    val showFpeWizard = _showFpeWizard.asStateFlow()

    // ... existing FPE methods ...
    fun loadPatient(patientId: String) {}

    fun saveFpeRecord(record: com.neurohis.philhealth.konsulta.FPERecord) {
        viewModelScope.launch {
             _uiState.value = _uiState.value.copy(isLoading = true)
             try {
                 val completeRecord = record.copy(
                     patientId = "P-12345",
                     philHealthPin = "20-123456789-1",
                     encounterDate = LocalDate.now()
                 )
                 fpeDao.insert(completeRecord)
                 
                 logAction("CREATE_FPE", record.patientId, "FPE Profile Created")
                 
                 _showFpeWizard.value = false
                 _uiState.value = _uiState.value.copy(isLoading = false)
             } catch (e: Exception) {
                 _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
             }
        }
    }
    
    fun dismissFpeWizard() { _showFpeWizard.value = false }
    fun triggerManualFpeWizard() { _showFpeWizard.value = true }
    
    /**
     * Trigger Biometric Authentication
     */
    suspend fun authenticateUser(activity: androidx.fragment.app.FragmentActivity): Boolean {
        return try {
            val result = biometricAuthenticator.authenticate(
                activity = activity,
                title = "Sign Clinical Note",
                subtitle = "Verify your identity to finalize this record"
            )
            when (result) {
                is com.neurohis.security.BiometricResult.Success -> true
                is com.neurohis.security.BiometricResult.Error -> {
                    _uiState.value = _uiState.value.copy(error = "Auth Error: ${result.message}")
                    false
                }
                else -> false
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = "Auth Exception: ${e.message}")
            false
        }
    }

    // ... existing properties ...
    private val _aiSuggestions = MutableStateFlow<List<com.neurohis.philhealth.ref.Icd10Code>>(emptyList())
    val aiSuggestions: StateFlow<List<com.neurohis.philhealth.ref.Icd10Code>> = _aiSuggestions.asStateFlow()
    
    // AI Analysis Job to handle debouncing
    private var analysisJob: Job? = null
    
    /**
     * Called when the clinical note text changes.
     * Triggers AI analysis with debouncing.
     */
    fun analyzeNoteWithAi(content: String) {
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch(Dispatchers.Default) {
            delay(500) // Debounce 500ms
            val suggestions = aiSuggestionService.analyzeText(content)
            _aiSuggestions.value = suggestions
        }
    }

    fun finalizeNote(encounterId: String) {
        // ... existing implementation ...
        viewModelScope.launch {
            _uiState.value = CockpitUiState(isLoading = true)
            try {
                // 1. Fetch Real Encounter from Database
                val encounter = encounterDao.getEncounterById(encounterId)
                if (encounter == null) {
                    _uiState.value = CockpitUiState(error = "Encounter not found")
                    return@launch
                }

                // 2. Assemble Patient Record Packet
                val packet = syncEngine.assemblePacket(encounter)
                
                // 3. Map to Claim Data
                val claimData = claimMapper.mapToClaimData(packet)
                
                // 4. Validate and Check Revenue Risks
                val result = cf4ClaimService.processNote(claimData)
                if (result is CF4ProcessResult.Success) {
                    _revenueAlerts.value = result.revenueAlerts
                    
                    val claimId = result.claimId.toString()
                    
                    // AUDIT LOGGING
                    logAction("SIGN_NOTE", encounterId, "Clinical Note Finalized")
                    logAction("GENERATE_CLAIM", claimId, "CF4 Claim Generated: $claimId")
                    
                    _uiState.value = CockpitUiState(
                         isLoading = false,
                         successMessage = "Signed & Securely Logged. Claim #$claimId Queued."
                     )
                } else {
                     val errMsg = (result as? CF4ProcessResult.Error)?.message ?: "Unknown Error"
                     _uiState.value = CockpitUiState(isLoading = false, error = "Generation Failed: $errMsg")
                }
            } catch (e: Exception) {
                _uiState.value = CockpitUiState(error = "Error: ${e.message}")
                e.printStackTrace()
            }
        }
    }
    
    private suspend fun logAction(action: String, entityId: String, description: String) {
        try {
            auditLogDao.insert(
                com.neurohis.data.local.entity.AuditLogEntity(
                    userId = "DR_SMITH", // Simulated User
                    userName = "Dr. John Smith",
                    userRole = "PHYSICIAN",
                    action = action, 
                    entityType = "TRANSACTION",
                    entityId = entityId,
                    description = description,
                    ipAddress = "127.0.0.1", 
                    deviceId = null, 
                    deviceInfo = "Tablet", 
                    sessionId = "SESSION-123", 
                    locationId = "WARD-1", 
                    departmentCode = "NEURO"
                )
            )
        } catch (e: Exception) {
            e.printStackTrace() // Audit failure should not crash app, but should be noted
        }
    }
}

data class CockpitUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)
