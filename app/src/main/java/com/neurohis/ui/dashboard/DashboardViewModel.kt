package com.neurohis.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.ClinicalNoteDao
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.MedicationRequestDao
import com.neurohis.data.local.dao.ObservationDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.repository.SyncRepository
import com.neurohis.security.ClinicalRole
import com.neurohis.security.SessionManager
import com.neurohis.security.SessionState
import com.neurohis.sync.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Dashboard ViewModel
 *
 * Aggregates data for role-adaptive dashboards.
 * Provides real-time counts and status for:
 * - Nurse Mode: Active patients, triage queue, pending orders, vitals due
 * - Doctor Mode: My patients, pending signatures, results to review, schedule
 * - Sync status: Pending sync items count
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val syncRepository: SyncRepository,
    private val networkMonitor: NetworkMonitor,
    private val encounterDao: EncounterDao,
    private val patientDao: PatientDao,
    private val observationDao: ObservationDao,
    private val medicationRequestDao: MedicationRequestDao,
    private val clinicalNoteDao: ClinicalNoteDao
) : ViewModel() {

    // ========== SESSION STATE ==========

    val sessionState: StateFlow<SessionState> = sessionManager.sessionState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SessionState.LoggedOut
        )

    val currentRole: StateFlow<ClinicalRole?> = sessionState.map { state ->
        when (state) {
            is SessionState.Active -> state.role
            else -> null
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // ========== DASHBOARD DATA ==========

    private val _dashboardState = MutableStateFlow(DashboardState())
    val dashboardState: StateFlow<DashboardState> = _dashboardState.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // ========== SYNC STATUS ==========

    /**
     * Real-time pending sync count via SyncRepository
     */
    val pendingSyncCount: StateFlow<Int> = syncRepository.getTotalPendingSyncCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    init {
        loadDashboardData()
        observeActiveEncounters()
        observeSyncStatus()
    }

    private fun observeSyncStatus() {
        viewModelScope.launch {
            combine(networkMonitor.isOnline, pendingSyncCount) { online, count ->
                Pair(online, count)
            }.collect { (online, count) ->
                _dashboardState.value = _dashboardState.value.copy(
                    pendingSyncCount = count,
                    isOffline = !online
                )
            }
        }
    }

    private fun loadDashboardData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                refreshDashboardCounts()
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun observeActiveEncounters() {
        viewModelScope.launch {
            encounterDao.getActiveEncountersFlow().collect { encounters ->
                updateEncounterCounts(encounters)
            }
        }
    }

    private suspend fun refreshDashboardCounts() {
        val activeEncounters = encounterDao.getActiveEncountersList()
        val triageQueue = encounterDao.getEncountersByStatus("ARRIVED")
        val inProgressEncounters = encounterDao.getEncountersByStatus("IN_PROGRESS")

        // Get pending signatures (notes in PENDING_SIGNATURE status)
        // Note: This would need a corresponding DAO method
        val pendingNotes = try {
            clinicalNoteDao.getNotesWithStatus("PENDING_SIGNATURE")
        } catch (e: Exception) {
            emptyList()
        }

        // Get pending medication orders
        val pendingMeds = try {
            medicationRequestDao.getPendingMedications()
        } catch (e: Exception) {
            emptyList()
        }

        // Get critical observations (vitals that need attention)
        val criticalVitals = try {
            observationDao.getCriticalObservations()
        } catch (e: Exception) {
            emptyList()
        }

        _dashboardState.value = DashboardState(
            // Shared counts
            activePatientCount = activeEncounters.size,

            // Nurse-specific
            triageQueueCount = triageQueue.size,
            pendingOrdersCount = pendingMeds.size,
            criticalVitalsCount = criticalVitals.size,

            // Doctor-specific
            pendingSignaturesCount = pendingNotes.size,
            inProgressEncountersCount = inProgressEncounters.size,

            // Status
            hasAlerts = criticalVitals.isNotEmpty() || triageQueue.any { (it.triageLevel ?: 5) <= 2 }
        )
    }

    private fun updateEncounterCounts(encounters: List<EncounterEntity>) {
        val arrived = encounters.count { it.status == "ARRIVED" }
        val triaged = encounters.count { it.status == "TRIAGED" }
        val inProgress = encounters.count { it.status == "IN_PROGRESS" }
        val criticalTriage = encounters.count { (it.triageLevel ?: 5) <= 2 }

        _dashboardState.value = _dashboardState.value.copy(
            activePatientCount = encounters.size,
            triageQueueCount = arrived,
            inProgressEncountersCount = inProgress,
            hasAlerts = criticalTriage > 0
        )
    }

    /**
     * Refresh dashboard data manually
     */
    fun refresh() {
        loadDashboardData()
    }

    /**
     * Update activity timestamp to prevent idle timeout
     */
    fun updateActivity() {
        viewModelScope.launch {
            sessionManager.updateActivity()
        }
    }

    /**
     * Trigger manual sync
     */
    fun triggerSync() {
        viewModelScope.launch {
            _dashboardState.value = _dashboardState.value.copy(isSyncing = true)
            try {
                syncRepository.performFullSync()
            } finally {
                _dashboardState.value = _dashboardState.value.copy(isSyncing = false)
            }
        }
    }

    /**
     * Reset failed sync items to retry
     */
    fun retryFailedSync() {
        viewModelScope.launch {
            syncRepository.resetFailedSyncItems()
            triggerSync()
        }
    }
}

/**
 * Dashboard state containing all counts and status flags
 */
data class DashboardState(
    // Shared
    val activePatientCount: Int = 0,

    // Nurse Mode
    val triageQueueCount: Int = 0,
    val pendingOrdersCount: Int = 0,
    val criticalVitalsCount: Int = 0,
    val vitalsDueCount: Int = 0,

    // Doctor Mode
    val pendingSignaturesCount: Int = 0,
    val resultsToReviewCount: Int = 0,
    val inProgressEncountersCount: Int = 0,
    val scheduledTodayCount: Int = 0,

    // Sync status
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,

    // Status flags
    val hasAlerts: Boolean = false,
    val isOffline: Boolean = false
)

/**
 * Quick action definitions for dashboard tiles
 */
sealed class DashboardAction {
    // Nurse actions
    data object RecordVitals : DashboardAction()
    data object StartTriage : DashboardAction()
    data object ViewMar : DashboardAction()
    data object ViewQueue : DashboardAction()

    // Doctor actions
    data object OpenCanvas : DashboardAction()
    data object Prescribe : DashboardAction()
    data object ReviewResults : DashboardAction()
    data object SignNotes : DashboardAction()

    // Shared actions
    data object ViewPatientList : DashboardAction()
    data object ViewEncounters : DashboardAction()
}