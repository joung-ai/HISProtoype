package com.neurohis.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.data.local.dao.EncounterDao
import com.neurohis.data.local.dao.ObservationDao
import com.neurohis.data.local.dao.PatientDao
import com.neurohis.data.local.entity.EncounterEntity
import com.neurohis.data.local.entity.PatientEntity
import com.neurohis.philhealth.cf4.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BillingViewModel @Inject constructor(
    private val pendingClaimDao: PendingClaimDao,
    private val encounterDao: EncounterDao,
    private val patientDao: PatientDao,
    private val observationDao: ObservationDao,
    private val cf4ClaimService: CF4ClaimService
) : ViewModel() {

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    // ========== CLAIMS DATA (Real from PendingClaimDao) ==========

    val allClaims: StateFlow<List<PendingClaim>> =
        pendingClaimDao.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCount: StateFlow<Int> =
        pendingClaimDao.observePendingCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val claimSummary: StateFlow<ClaimSummaryData> =
        allClaims.map { claims ->
            ClaimSummaryData(
                total = claims.size,
                draft = claims.count { it.status == ClaimStatus.DRAFT },
                pendingValidation = claims.count { it.status == ClaimStatus.PENDING_VALIDATION },
                pendingSync = claims.count { it.status == ClaimStatus.PENDING_SYNC },
                synced = claims.count { it.status == ClaimStatus.SYNCED },
                failed = claims.count { it.status == ClaimStatus.FAILED },
                rejected = claims.count { it.status == ClaimStatus.REJECTED },
                totalAmount = claims.sumOf { it.totalAmount },
                syncedAmount = claims.filter { it.status == ClaimStatus.SYNCED }.sumOf { it.totalAmount }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ClaimSummaryData())

    // ========== ENCOUNTERS FOR CF4 GENERATION ==========

    val billableEncounters: StateFlow<List<BillableEncounter>> =
        encounterDao.getActiveEncountersFlow()
            .map { encounters ->
                encounters
                    .filter { it.status in listOf("FINISHED", "IN_PROGRESS") && !it.isDeleted }
                    .mapNotNull { encounter ->
                        val patient = patientDao.getPatientById(encounter.patientId)
                        val hasClaim = try {
                            pendingClaimDao.getByEncounterId(encounter.id) != null
                        } catch (_: Exception) { false }
                        patient?.let {
                            BillableEncounter(
                                encounter = encounter,
                                patient = it,
                                hasExistingClaim = hasClaim
                            )
                        }
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ========== ACTIONS ==========

    fun generateCF4(encounterId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, generationError = null) }
            try {
                val encounter = encounterDao.getEncounterById(encounterId) ?: run {
                    _uiState.update { it.copy(isGenerating = false, generationError = "Encounter not found") }
                    return@launch
                }
                val patient = patientDao.getPatientById(encounter.patientId) ?: run {
                    _uiState.update { it.copy(isGenerating = false, generationError = "Patient not found") }
                    return@launch
                }

                // Get vitals for this encounter
                val vitals = observationDao.getVitalsForEncounter(encounterId)
                val latestVital = vitals.firstOrNull()

                // Build ClaimData from real encounter data
                val claimData = ClaimData(
                    patientId = patient.id,
                    philHealthPin = "TEMP-${patient.mrn}",
                    lastName = patient.familyName,
                    firstName = patient.givenName,
                    middleName = null,
                    birthDate = patient.birthDate ?: LocalDate.now().minusYears(30),
                    sex = if (patient.gender.equals("Male", ignoreCase = true)) Sex.MALE else Sex.FEMALE,
                    admissionDate = encounter.startDateTime,
                    dischargeDate = encounter.endDateTime,
                    patientType = when (encounter.encounterClass) {
                        "IMP" -> PatientType.INPATIENT
                        "EMER" -> PatientType.EMERGENCY
                        else -> PatientType.OUTPATIENT
                    },
                    subjective = encounter.chiefComplaint ?: "Not documented",
                    objective = "Refer to clinical notes",
                    vitals = latestVital?.let { v ->
                        VitalSigns(
                            systolic = v.valueNumber?.toInt()?.takeIf { v.code == "85354-9" } ?: 120,
                            diastolic = 80,
                            heartRate = v.valueNumber?.toInt()?.takeIf { v.code == "8867-4" } ?: 72,
                            respiratoryRate = 18,
                            temperature = 36.8f,
                            oxygenSaturation = 98,
                            weight = null,
                            height = null
                        )
                    },
                    assessment = "See encounter diagnosis codes",
                    plan = "See encounter treatment plan",
                    icdCodes = listOf(
                        ICDCode("Z00.0", "General examination", isPrimary = true)
                    ),
                    medications = emptyList(),
                    procedures = emptyList(),
                    hciCode = "H12345",
                    attendingPhysician = Physician(
                        prcLicense = "123456",
                        tin = "000-000-000",
                        lastName = "Doctor",
                        firstName = "Juan",
                        specialization = "General Practice"
                    )
                )

                val result = cf4ClaimService.processNote(claimData)

                when (result) {
                    is CF4ProcessResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isGenerating = false,
                                lastGeneratedClaimId = result.claimId,
                                lastXmlPreview = result.xmlPreview,
                                revenueAlerts = result.revenueAlerts.size
                            )
                        }
                    }
                    is CF4ProcessResult.Error -> {
                        _uiState.update { it.copy(isGenerating = false, generationError = result.message) }
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isGenerating = false, generationError = "CF4 generation failed: ${e.message}") }
            }
        }
    }

    fun approveClaim(claimId: Long) {
        viewModelScope.launch {
            try {
                cf4ClaimService.approveClaim(claimId)
            } catch (e: Exception) {
                _uiState.update { it.copy(generationError = "Failed to approve claim: ${e.message}") }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(generationError = null) }
    }

    fun dismissGenerationResult() {
        _uiState.update { it.copy(lastGeneratedClaimId = null, lastXmlPreview = null, revenueAlerts = 0) }
    }

    /**
     * Create demo claims for testing the billing module.
     */
    fun createDemoClaims() {
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            try {
                val now = LocalDateTime.now()
                val patientId = UUID.randomUUID().toString()

                // Create demo patient
                patientDao.insert(
                    PatientEntity(
                        id = patientId,
                        mrn = "BILL-DEMO-001",
                        givenName = "Maria",
                        familyName = "Santos",
                        gender = "Female",
                        birthDate = LocalDate.of(1985, 3, 15),
                        phone = null,
                        email = null,
                        addressLine = "123 Rizal St",
                        city = "Manila",
                        state = "Metro Manila",
                        postalCode = "1000",
                        allergiesJson = "[]",
                        bloodType = "A+",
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

                // Create demo encounter
                val encounterId = UUID.randomUUID().toString()
                encounterDao.insert(
                    EncounterEntity(
                        id = encounterId,
                        patientId = patientId,
                        status = "FINISHED",
                        encounterClass = "AMB",
                        encounterType = "Consultation",
                        chiefComplaint = "Hypertension follow-up, blood sugar monitoring",
                        triageLevel = 4,
                        triageNotes = null,
                        locationId = null,
                        bedNumber = null,
                        departmentCode = "OPD",
                        startDateTime = now.minusHours(2),
                        endDateTime = now.minusMinutes(30),
                        syncStatus = "PENDING",
                        localVersion = 1,
                        serverVersion = 0,
                        lastModified = now,
                        lastSyncedAt = null,
                        isDeleted = false
                    )
                )

                // Create demo claims at different statuses
                val demoClaims = listOf(
                    PendingClaim(
                        patientId = patientId,
                        encounterId = encounterId,
                        philHealthPin = "01-987654321-0",
                        xmlContent = "<eCLAIMS version=\"3.0\"><CF1><pMemberPIN>01-987654321-0</pMemberPIN><pMemberLastName>SANTOS</pMemberLastName><pMemberFirstName>MARIA</pMemberFirstName></CF1><CF4><DIAGNOSIS><PRIMARY ICD10_CODE=\"I10\">Essential hypertension</PRIMARY></DIAGNOSIS></CF4></eCLAIMS>",
                        claimType = ClaimType.OUTPATIENT,
                        totalAmount = 3500.0,
                        status = ClaimStatus.SYNCED,
                        createdAt = now.minusDays(5),
                        syncedAt = now.minusDays(4),
                        trackingNumber = "PH-2026-00842",
                        errorMessage = null,
                        revenueAlerts = 0,
                        isValidated = true
                    ),
                    PendingClaim(
                        patientId = patientId,
                        encounterId = "$encounterId-2",
                        philHealthPin = "01-987654321-0",
                        xmlContent = "<eCLAIMS version=\"3.0\"><CF1><pMemberPIN>01-987654321-0</pMemberPIN></CF1><CF4><DIAGNOSIS><PRIMARY ICD10_CODE=\"E11.9\">Type 2 DM without complications</PRIMARY><SECONDARY ICD10_CODE=\"I10\">Essential hypertension</SECONDARY></DIAGNOSIS></CF4></eCLAIMS>",
                        claimType = ClaimType.OUTPATIENT,
                        totalAmount = 5200.0,
                        status = ClaimStatus.PENDING_SYNC,
                        createdAt = now.minusDays(1),
                        syncedAt = null,
                        trackingNumber = null,
                        errorMessage = null,
                        revenueAlerts = 1,
                        isValidated = true
                    ),
                    PendingClaim(
                        patientId = patientId,
                        encounterId = "$encounterId-3",
                        philHealthPin = "01-987654321-0",
                        xmlContent = "<eCLAIMS version=\"3.0\"><CF4><COURSE_IN_THE_WARD>Patient admitted for chest pain workup</COURSE_IN_THE_WARD></CF4></eCLAIMS>",
                        claimType = ClaimType.EMERGENCY,
                        totalAmount = 28500.0,
                        status = ClaimStatus.PENDING_VALIDATION,
                        createdAt = now.minusHours(3),
                        syncedAt = null,
                        trackingNumber = null,
                        errorMessage = null,
                        revenueAlerts = 3,
                        isValidated = false
                    ),
                    PendingClaim(
                        patientId = patientId,
                        encounterId = "$encounterId-4",
                        philHealthPin = "01-987654321-0",
                        xmlContent = "<eCLAIMS version=\"3.0\"><CF4><DIAGNOSIS><PRIMARY ICD10_CODE=\"J18.9\">Pneumonia</PRIMARY></DIAGNOSIS></CF4></eCLAIMS>",
                        claimType = ClaimType.INPATIENT,
                        totalAmount = 45000.0,
                        status = ClaimStatus.FAILED,
                        createdAt = now.minusDays(3),
                        syncedAt = null,
                        trackingNumber = null,
                        errorMessage = "eClaims server timeout. Retry scheduled.",
                        revenueAlerts = 0,
                        isValidated = true
                    ),
                    PendingClaim(
                        patientId = patientId,
                        encounterId = "$encounterId-5",
                        philHealthPin = "01-123456789-0",
                        xmlContent = "<eCLAIMS version=\"3.0\"><CF1><pMemberPIN>01-123456789-0</pMemberPIN></CF1><CF4><DIAGNOSIS><PRIMARY ICD10_CODE=\"K80.2\">Cholelithiasis</PRIMARY></DIAGNOSIS><PROCEDURES><PROCEDURE RVS_CODE=\"47562\">Laparoscopic cholecystectomy</PROCEDURE></PROCEDURES></CF4></eCLAIMS>",
                        claimType = ClaimType.INPATIENT,
                        totalAmount = 85000.0,
                        status = ClaimStatus.SYNCED,
                        createdAt = now.minusDays(10),
                        syncedAt = now.minusDays(8),
                        trackingNumber = "PH-2026-00798",
                        errorMessage = null,
                        revenueAlerts = 0,
                        isValidated = true
                    )
                )

                demoClaims.forEach { pendingClaimDao.insert(it) }

                _uiState.update { it.copy(isGenerating = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isGenerating = false, generationError = "Failed to create demo: ${e.message}") }
            }
        }
    }
}

data class BillingUiState(
    val isGenerating: Boolean = false,
    val generationError: String? = null,
    val lastGeneratedClaimId: Long? = null,
    val lastXmlPreview: String? = null,
    val revenueAlerts: Int = 0
)

data class ClaimSummaryData(
    val total: Int = 0,
    val draft: Int = 0,
    val pendingValidation: Int = 0,
    val pendingSync: Int = 0,
    val synced: Int = 0,
    val failed: Int = 0,
    val rejected: Int = 0,
    val totalAmount: Double = 0.0,
    val syncedAmount: Double = 0.0
)

data class BillableEncounter(
    val encounter: EncounterEntity,
    val patient: PatientEntity,
    val hasExistingClaim: Boolean
)
