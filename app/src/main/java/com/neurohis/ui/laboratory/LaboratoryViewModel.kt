package com.neurohis.ui.laboratory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.ObservationDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.ObservationEntity
import com.neurohis.data.local.entity.PatientEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class LaboratoryViewModel @Inject constructor(
    private val observationDao: ObservationDao,
    private val patientDao: PatientDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(LabUiState())
    val uiState: StateFlow<LabUiState> = _uiState.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LabFilter.ALL)
    val selectedFilter: StateFlow<LabFilter> = _selectedFilter.asStateFlow()

    /**
     * All active patients for the order dialog patient picker.
     */
    val allPatients: StateFlow<List<PatientEntity>> =
        patientDao.getAllPatients()
            .map { patients -> patients.filter { it.isActive && !it.isDeleted } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * All lab results enriched with patient info, auto-updating via Flow.
     */
    private val allLabResults: StateFlow<List<LabResultWithPatient>> =
        observationDao.getAllLabResults()
            .map { observations ->
                observations.mapNotNull { obs ->
                    val patient = patientDao.getPatientById(obs.patientId)
                    patient?.let {
                        LabResultWithPatient(observation = obs, patient = it)
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Filtered lab results based on selected filter.
     */
    val filteredResults: StateFlow<List<LabResultWithPatient>> =
        combine(allLabResults, _selectedFilter) { results, filter ->
            when (filter) {
                LabFilter.ALL -> results
                LabFilter.PENDING -> results.filter { it.observation.status in listOf("REGISTERED", "PRELIMINARY") }
                LabFilter.FINAL -> results.filter { it.observation.status == "FINAL" }
                LabFilter.ABNORMAL -> results.filter { it.observation.interpretation in listOf("HIGH", "LOW", "CRITICAL") }
                LabFilter.CRITICAL -> results.filter { it.observation.interpretation == "CRITICAL" }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Summary counts for dashboard chips.
     */
    val labSummary: StateFlow<LabSummary> =
        allLabResults.map { results ->
            LabSummary(
                total = results.size,
                pending = results.count { it.observation.status in listOf("REGISTERED", "PRELIMINARY") },
                abnormal = results.count { it.observation.interpretation in listOf("HIGH", "LOW", "CRITICAL") },
                critical = results.count { it.observation.interpretation == "CRITICAL" }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LabSummary())

    fun setFilter(filter: LabFilter) {
        _selectedFilter.value = filter
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Create a new lab order (observation with REGISTERED status).
     */
    fun createLabOrder(
        patientId: String,
        encounterId: String?,
        testCode: String,
        testName: String,
        performerName: String? = null
    ) {
        viewModelScope.launch {
            try {
                val order = ObservationEntity(
                    id = UUID.randomUUID().toString(),
                    patientId = patientId,
                    encounterId = encounterId,
                    status = "REGISTERED",
                    category = "LABORATORY",
                    code = testCode,
                    codeDisplay = testName,
                    valueType = "QUANTITY",
                    valueNumber = null,
                    valueString = null,
                    valueBoolean = null,
                    valueUnit = null,
                    referenceRangeLow = null,
                    referenceRangeHigh = null,
                    interpretation = null,
                    effectiveDateTime = LocalDateTime.now(),
                    issuedDateTime = null,
                    performerId = null,
                    performerName = performerName,
                    note = null,
                    syncStatus = "PENDING",
                    localVersion = 1,
                    serverVersion = 0,
                    lastModified = LocalDateTime.now(),
                    lastSyncedAt = null,
                    isDeleted = false
                )
                observationDao.insert(order)
                _uiState.update { it.copy(showOrderDialog = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to create lab order: ${e.message}") }
            }
        }
    }

    /**
     * Enter a lab result for an existing order.
     */
    fun enterResult(
        observationId: String,
        value: Double,
        unit: String,
        referenceRangeLow: Double?,
        referenceRangeHigh: Double?,
        interpretation: String
    ) {
        viewModelScope.launch {
            try {
                val existing = observationDao.getObservationById(observationId) ?: return@launch
                val updated = existing.copy(
                    status = "FINAL",
                    valueNumber = value,
                    valueUnit = unit,
                    referenceRangeLow = referenceRangeLow,
                    referenceRangeHigh = referenceRangeHigh,
                    interpretation = interpretation,
                    issuedDateTime = LocalDateTime.now(),
                    lastModified = LocalDateTime.now(),
                    localVersion = existing.localVersion + 1,
                    syncStatus = "PENDING"
                )
                observationDao.update(updated)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to enter result: ${e.message}") }
            }
        }
    }

    fun showOrderDialog() {
        _uiState.update { it.copy(showOrderDialog = true) }
    }

    fun hideOrderDialog() {
        _uiState.update { it.copy(showOrderDialog = false) }
    }

    /**
     * Create demo lab results for testing.
     */
    fun createDemoLabResults() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val now = LocalDateTime.now()
                val patientId = UUID.randomUUID().toString()

                // Create demo patient
                patientDao.insert(
                    PatientEntity(
                        id = patientId,
                        mrn = "LAB-DEMO-001",
                        givenName = "Juan",
                        familyName = "Dela Cruz",
                        gender = "Male",
                        birthDate = null,
                        phone = null,
                        email = null,
                        addressLine = null,
                        city = null,
                        state = null,
                        postalCode = null,
                        allergiesJson = "[\"Penicillin\"]",
                        bloodType = "O+",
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
                )

                val demoResults = listOf(
                    DemoLab("2345-7", "Glucose", 185.0, "mg/dL", 70.0, 100.0, "HIGH", "FINAL", -2),
                    DemoLab("33762-6", "Troponin I", 0.45, "ng/mL", 0.0, 0.04, "CRITICAL", "FINAL", -2),
                    DemoLab("6690-2", "WBC", 14.2, "K/uL", 4.5, 11.0, "HIGH", "FINAL", -1),
                    DemoLab("718-7", "Hemoglobin", 13.8, "g/dL", 12.0, 16.0, "NORMAL", "FINAL", -1),
                    DemoLab("2823-3", "Potassium", 3.2, "mEq/L", 3.5, 5.0, "LOW", "FINAL", -1),
                    DemoLab("2160-0", "Creatinine", 1.1, "mg/dL", 0.7, 1.3, "NORMAL", "FINAL", 0),
                    DemoLab("2951-2", "Sodium", 140.0, "mEq/L", 136.0, 145.0, "NORMAL", "FINAL", 0),
                    DemoLab("1742-6", "ALT/SGPT", null, "U/L", 7.0, 56.0, null, "REGISTERED", 0),
                    DemoLab("1920-8", "AST/SGOT", null, "U/L", 10.0, 40.0, null, "REGISTERED", 0),
                    DemoLab("14979-9", "aPTT", null, "seconds", 25.0, 35.0, null, "PRELIMINARY", 0)
                )

                demoResults.forEach { lab ->
                    observationDao.insert(
                        ObservationEntity(
                            id = UUID.randomUUID().toString(),
                            patientId = patientId,
                            encounterId = null,
                            status = lab.status,
                            category = "LABORATORY",
                            code = lab.code,
                            codeDisplay = lab.name,
                            valueType = "QUANTITY",
                            valueNumber = lab.value,
                            valueString = null,
                            valueBoolean = null,
                            valueUnit = lab.unit,
                            referenceRangeLow = lab.refLow,
                            referenceRangeHigh = lab.refHigh,
                            interpretation = lab.interpretation,
                            effectiveDateTime = now.plusHours(lab.hoursOffset.toLong()),
                            issuedDateTime = if (lab.status == "FINAL") now.plusHours(lab.hoursOffset.toLong()).plusMinutes(45) else null,
                            performerId = null,
                            performerName = if (lab.status == "FINAL") "Lab Tech Demo" else null,
                            note = null,
                            syncStatus = "PENDING",
                            localVersion = 1,
                            serverVersion = 0,
                            lastModified = now,
                            lastSyncedAt = null,
                            isDeleted = false
                        )
                    )
                }

                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to create demo: ${e.message}") }
            }
        }
    }
}

data class LabResultWithPatient(
    val observation: ObservationEntity,
    val patient: PatientEntity
)

data class LabUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showOrderDialog: Boolean = false
)

data class LabSummary(
    val total: Int = 0,
    val pending: Int = 0,
    val abnormal: Int = 0,
    val critical: Int = 0
)

enum class LabFilter(val displayName: String) {
    ALL("All"),
    PENDING("Pending"),
    FINAL("Final"),
    ABNORMAL("Abnormal"),
    CRITICAL("Critical")
}

private data class DemoLab(
    val code: String,
    val name: String,
    val value: Double?,
    val unit: String,
    val refLow: Double?,
    val refHigh: Double?,
    val interpretation: String?,
    val status: String,
    val hoursOffset: Int
)
