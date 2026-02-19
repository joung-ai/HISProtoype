package com.neurohis.ui.sync

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.repository.SyncQueueStatus
import com.neurohis.data.repository.SyncRepository
import com.neurohis.sync.NetworkMonitor
import com.neurohis.sync.SyncResult
import com.neurohis.sync.TieredSyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class SyncStatusViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    private val networkMonitor: NetworkMonitor,
    private val encounterDao: EncounterDao,
    private val patientDao: PatientDao,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val pendingSyncCount: StateFlow<Int> = syncRepository.getTotalPendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _uiState = MutableStateFlow(SyncStatusUiState())
    val uiState: StateFlow<SyncStatusUiState> = _uiState.asStateFlow()

    init {
        refreshStatus()
    }

    fun refreshStatus() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val queueStatus = syncRepository.getSyncQueueStatus()
                val transmitted = encounterDao.getEncountersByTransmissionStatus("TRANSMITTED")
                val pending = encounterDao.getEncountersByTransmissionStatus("PENDING_TRANSMISSION")
                val locked = encounterDao.getEncountersByTransmissionStatus("LOCKED")

                val recentTransmissions = (transmitted + locked)
                    .sortedByDescending { it.lastModified }
                    .take(10)
                    .map { encounter ->
                        val patient = patientDao.getPatientById(encounter.patientId)
                        TransmissionInfo(
                            encounterId = encounter.id,
                            patientName = patient?.let { "${it.givenName} ${it.familyName}" } ?: "Unknown",
                            patientMrn = patient?.mrn ?: "",
                            encounterType = encounter.encounterType ?: "Consultation",
                            transmissionStatus = encounter.transmissionStatus,
                            transmittedAt = encounter.transmittedAt?.format(
                                DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")
                            ),
                            isEditable = encounter.isEditable
                        )
                    }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    queueStatus = queueStatus,
                    recentTransmissions = recentTransmissions,
                    pendingTransmissionCount = pending.size
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, lastSyncResult = null, error = null)
            try {
                val result = syncRepository.performFullSync()
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    lastSyncResult = result
                )
                // Refresh status after sync
                refreshStatus()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    error = "Sync failed: ${e.message}"
                )
            }
        }
    }

    fun retryFailed() {
        viewModelScope.launch {
            try {
                syncRepository.resetFailedSyncItems()
                refreshStatus()
                // Trigger immediate sync after reset
                TieredSyncWorker.triggerImmediateSync(appContext)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Retry failed: ${e.message}"
                )
            }
        }
    }

    fun verifyChecksum(encounterId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(verifyingEncounterId = encounterId)
            try {
                val result = syncRepository.verifySyncChecksum(encounterId, "")
                result.fold(
                    onSuccess = { verifyResponse ->
                        _uiState.value = _uiState.value.copy(
                            verifyingEncounterId = null,
                            verifyResult = VerifyResult(
                                encounterId = encounterId,
                                verified = verifyResponse.verified,
                                message = if (verifyResponse.verified) "Checksum verified" else "Checksum mismatch"
                            )
                        )
                    },
                    onFailure = { e ->
                        _uiState.value = _uiState.value.copy(
                            verifyingEncounterId = null,
                            verifyResult = VerifyResult(
                                encounterId = encounterId,
                                verified = false,
                                message = "Verification failed: ${e.message}"
                            )
                        )
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    verifyingEncounterId = null,
                    error = "Verify error: ${e.message}"
                )
            }
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun dismissVerifyResult() {
        _uiState.value = _uiState.value.copy(verifyResult = null)
    }
}

data class SyncStatusUiState(
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val queueStatus: SyncQueueStatus = SyncQueueStatus(),
    val recentTransmissions: List<TransmissionInfo> = emptyList(),
    val pendingTransmissionCount: Int = 0,
    val lastSyncResult: SyncResult? = null,
    val verifyingEncounterId: String? = null,
    val verifyResult: VerifyResult? = null,
    val error: String? = null
)

data class TransmissionInfo(
    val encounterId: String,
    val patientName: String,
    val patientMrn: String,
    val encounterType: String,
    val transmissionStatus: String,
    val transmittedAt: String?,
    val isEditable: Boolean
)

data class VerifyResult(
    val encounterId: String,
    val verified: Boolean,
    val message: String
)
