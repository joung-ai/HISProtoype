package com.neurohis.philhealth

import com.neurohis.philhealth.cf4.ClaimData

/**
 * NoteCompletionService: Interface for listening to clinical note completion events.
 * This triggers downstream PhilHealth workflows like CF4 generation.
 */
interface NoteCompletionService {
    
    /**
     * Called when a clinical note is signed/finalized.
     * Triggers async CF4 generation and validation.
     */
    suspend fun onNoteFinalized(
        encounterId: String,
        claimData: ClaimData
    )
    
    /**
     * Check if a claim exists for this encounter.
     */
    suspend fun hasClaim(encounterId: String): Boolean
}
