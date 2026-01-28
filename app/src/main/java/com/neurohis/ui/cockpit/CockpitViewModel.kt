package com.neurohis.ui.cockpit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.philhealth.cf4.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class CockpitViewModel @Inject constructor(
    private val cf4ClaimService: CF4ClaimService,
    private val encounterDao: com.neurohis.data.local.dao.EncounterDao,
    private val syncEngine: com.neurohis.sync.SyncEngine,
    private val claimMapper: com.neurohis.philhealth.cf4.ClaimMapper,
    private val fpeDao: com.neurohis.philhealth.konsulta.FPERecordDao
) : ViewModel() {

    private val _revenueAlerts = MutableStateFlow<List<RevenueAlert>>(emptyList())
    val revenueAlerts = _revenueAlerts.asStateFlow()

    private val _uiState = MutableStateFlow(CockpitUiState())
    val uiState = _uiState.asStateFlow()
    
    // FPE Wizard State
    private val _showFpeWizard = MutableStateFlow(false)
    val showFpeWizard = _showFpeWizard.asStateFlow()
    
    // Flag to prevent re-triggering wizard on configuration changes/tab switches
    // Flag removed - Manual trigger only

    fun loadPatient(patientId: String) {
         // FPE Check is now MANUAL only via "Konsulta Profiling" button
         // to prevent intrusive popups.
         // NO-OP for now regarding FPE auto-check.
    }

    // checkFpeStatus removed to disable auto-popup behavior
    
    fun saveFpeRecord(record: com.neurohis.philhealth.konsulta.FPERecord) {
        viewModelScope.launch {
             _uiState.value = _uiState.value.copy(isLoading = true)
             try {
                 // In a real app, populate patientId/PIN from current context
                 val completeRecord = record.copy(
                     patientId = "P-12345", // Mock ID for now
                     philHealthPin = "20-123456789-1",
                     encounterDate = LocalDate.now()
                 )
                 fpeDao.insert(completeRecord)
                 _showFpeWizard.value = false
                 _uiState.value = _uiState.value.copy(isLoading = false)
             } catch (e: Exception) {
                 _uiState.value = _uiState.value.copy(isLoading = false, error = e.message)
             }
        }
    }
    
    fun dismissFpeWizard() {
        _showFpeWizard.value = false
    }

    fun triggerManualFpeWizard() {
        _showFpeWizard.value = true
    }

    fun finalizeNote(encounterId: String) {
        android.util.Log.d("NEUROHIS_DEBUG", "finalizeNote called for: $encounterId")
        viewModelScope.launch {
            _uiState.value = CockpitUiState(isLoading = true)
            try {
                // 1. Fetch Real Encounter from Database
                val encounter = encounterDao.getEncounterById(encounterId)
                if (encounter == null) {
                    android.util.Log.e("NEUROHIS_DEBUG", "Encounter NOT FOUND: $encounterId")
                    _uiState.value = CockpitUiState(error = "Encounter not found: $encounterId")
                    return@launch
                }
                android.util.Log.d("NEUROHIS_DEBUG", "Encounter found: ${encounter.id}")

                // 2. Assemble Patient Record Packet (reuse Sync Logic)
                val packet = syncEngine.assemblePacket(encounter)
                
                // 3. Map to Claim Data (reuse Shared Mapper)
                val claimData = claimMapper.mapToClaimData(packet)
                
                // 4. Validate and Check Revenue Risks
                val result = cf4ClaimService.processNote(claimData)
                if (result is CF4ProcessResult.Success) {
                    android.util.Log.d("NEUROHIS_DEBUG", "Claim Generation SUCCESS. Alerts: ${result.revenueAlerts.size}")
                    _revenueAlerts.value = result.revenueAlerts
                    
                    // VERIFICATION STEP: Confirm it's in the DB
                    val lastClaim = cf4ClaimService.getLastClaimGenerated()
                    android.util.Log.d("NEUROHIS_DEBUG", "Verification Query Result: $lastClaim")
                    
                    if (lastClaim != null) {
                         android.util.Log.d("NEUROHIS_DEBUG", "VERIFICATION PASSED! Claim ID: ${lastClaim.id}")
                         _uiState.value = CockpitUiState(
                             isLoading = false,
                             successMessage = "SUCCESS: Claim #${lastClaim.id} Generated & Queued for Sync!"
                         )
                    } else {
                         android.util.Log.e("NEUROHIS_DEBUG", "VERIFICATION FAILED: Claim processed but not found in DB")
                         _uiState.value = CockpitUiState(isLoading = false, error = "Claim processed but DB Verification Failed")
                    }
                } else {
                     val errMsg = (result as? CF4ProcessResult.Error)?.message ?: "Unknown Error"
                     android.util.Log.e("NEUROHIS_DEBUG", "Claim Generation FAILED: $errMsg")
                     _uiState.value = CockpitUiState(isLoading = false, error = "Generation Failed: $errMsg")
                }
            } catch (e: Exception) {
                android.util.Log.e("NEUROHIS_DEBUG", "EXCEPTION in finalizeNote", e)
                _uiState.value = CockpitUiState(error = "Error: ${e.message}")
                e.printStackTrace()
            }
        }
    }
}

data class CockpitUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)
