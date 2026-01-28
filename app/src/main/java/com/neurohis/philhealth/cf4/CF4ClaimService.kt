package com.neurohis.philhealth.cf4

import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton
import com.neurohis.philhealth.NoteCompletionService
import com.neurohis.ui.cockpit.panels.AlertSeverity
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.BackoffPolicy
import androidx.work.WorkManager
import androidx.work.ExistingWorkPolicy
import java.util.concurrent.TimeUnit
import com.neurohis.philhealth.sync.PhilHealthSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context

/**
 * CF4ClaimService: Orchestrates CF4 generation, validation, and queueing.
 * 
 * This is the main entry point triggered by SaveNote().
 */
@Singleton
class CF4ClaimService @Inject constructor(
    private val claimDao: PendingClaimDao,
    @ApplicationContext private val context: Context
) : NoteCompletionService {
    
    /**
     * Called when a clinical note is signed/finalized.
     * Triggers async CF4 generation and validation.
     */
    override suspend fun onNoteFinalized(encounterId: String, claimData: ClaimData) {
        if (hasClaim(encounterId)) {
            // Claim already exists, maybe update it? 
            // For now, we'll skip to avoid duplicates or assume this is an update.
            // In a real app, we'd check if it's already synced.
            val existing = claimDao.getByEncounterId(encounterId)
            if (existing != null && existing.status != ClaimStatus.SYNCED) {
                 // Re-process for updates
                 processNote(claimData) 
            }
            return
        }
        processNote(claimData)
    }

    /**
     * Check if a claim exists for this encounter.
     */
    override suspend fun hasClaim(encounterId: String): Boolean {
        return claimDao.getByEncounterId(encounterId) != null
    }

    /**
     * Process a SOAP note and generate CF4 claim.
     * Called automatically on SaveNote() completion.
     * 
     * @param claimData Mapped claim data from SOAP note
     * @return Result containing generated claim and any alerts
     */
    suspend fun processNote(claimData: ClaimData): CF4ProcessResult {
        // 1. Validate for revenue risks
        val validator = RevenueRiskValidator(claimData)
        val alerts = validator.validate()
        
        // 2. Build XML
        val xmlBuilder = CF4XMLBuilder(claimData)
        val xmlResult = xmlBuilder.buildXML()
        
        if (xmlResult.isFailure) {
            return CF4ProcessResult.Error(
                message = "Failed to generate XML: ${xmlResult.exceptionOrNull()?.message}"
            )
        }
        
        val xmlContent = xmlResult.getOrThrow()
        
        // 3. Save to pending queue
        val status = if (alerts.any { it.severity == AlertSeverity.Critical }) {
            ClaimStatus.PENDING_VALIDATION
        } else {
            ClaimStatus.PENDING_SYNC
        }

        val pendingClaim = PendingClaim(
            patientId = claimData.patientId,
            encounterId = generateEncounterId(claimData),
            philHealthPin = claimData.philHealthPin,
            xmlContent = xmlContent,
            claimType = when (claimData.patientType) {
                PatientType.INPATIENT -> ClaimType.INPATIENT
                PatientType.OUTPATIENT -> ClaimType.OUTPATIENT
                PatientType.EMERGENCY -> ClaimType.EMERGENCY
            },
            totalAmount = calculateTotalAmount(claimData),
            status = status,
            createdAt = LocalDateTime.now(),
            syncedAt = null,
            trackingNumber = null,
            errorMessage = null,
            revenueAlerts = alerts.size,
            isValidated = status == ClaimStatus.PENDING_SYNC
        )
        
        val claimId = claimDao.insert(pendingClaim)
        
        // 4. Trigger Sync if valid
        if (status == ClaimStatus.PENDING_SYNC) {
            enqueueSyncWorker()
        }
        
        return CF4ProcessResult.Success(
            claimId = claimId,
            revenueAlerts = alerts,
            xmlPreview = xmlContent.take(500) + "..."
        )
    }

    private fun enqueueSyncWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .build()

        val syncRequest = OneTimeWorkRequest.Builder(PhilHealthSyncWorker::class.java)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                androidx.work.WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "PhilHealth_Sync_Immediate",
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            syncRequest
        )
    }
    
    /**
     * Manually approve a claim with revenue alerts.
     */
    suspend fun approveClaim(claimId: Long) {
        val claim = claimDao.getById(claimId) ?: return
        claimDao.update(claim.copy(
            status = ClaimStatus.PENDING_SYNC,
            isValidated = true
        ))
        enqueueSyncWorker()
    }
    
    /**
     * Get claims pending user review.
     */
    suspend fun getPendingReview(): List<PendingClaim> {
        return claimDao.getByStatus(ClaimStatus.PENDING_VALIDATION)
    }

    /**
     * Verification only
     */
    suspend fun getLastClaimGenerated(): PendingClaim? {
        return claimDao.getLastInserted()
    }
    
    private fun generateEncounterId(claim: ClaimData): String {
        return "${claim.hciCode}-${claim.patientId}-${claim.admissionDate.toLocalDate()}"
    }
    
    private fun calculateTotalAmount(claim: ClaimData): Double {
        val medsCost = claim.medications.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
        // Add procedure costs, room rates, etc. in real implementation
        return medsCost
    }
}

/**
 * Result of CF4 processing operation.
 */
sealed class CF4ProcessResult {
    data class Success(
        val claimId: Long,
        val revenueAlerts: List<RevenueAlert>,
        val xmlPreview: String
    ) : CF4ProcessResult()
    
    data class Error(
        val message: String
    ) : CF4ProcessResult()
}
