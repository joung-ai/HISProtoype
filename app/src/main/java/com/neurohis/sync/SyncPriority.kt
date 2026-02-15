package com.neurohis.sync

/**
 * Sync priority levels for tiered synchronization strategy
 */
enum class SyncPriority(
    val level: Int,
    val maxRetries: Int,
    val retryIntervals: List<Long> // in milliseconds
) {
    CRITICAL(
        level = 1,
        maxRetries = 10,
        retryIntervals = listOf(
            5_000L,      // 5 seconds
            10_000L,     // 10 seconds
            30_000L,     // 30 seconds
            60_000L,     // 1 minute
            120_000L,    // 2 minutes
            300_000L,    // 5 minutes
            600_000L,    // 10 minutes
            900_000L,    // 15 minutes
            1_800_000L,  // 30 minutes
            3_600_000L   // 1 hour
        )
    ),
    HIGH(
        level = 2,
        maxRetries = 5,
        retryIntervals = listOf(
            30_000L,     // 30 seconds
            120_000L,    // 2 minutes
            600_000L,    // 10 minutes
            1_800_000L,  // 30 minutes
            3_600_000L   // 1 hour
        )
    ),
    MEDIUM(
        level = 3,
        maxRetries = 3,
        retryIntervals = listOf(
            300_000L,    // 5 minutes
            900_000L,    // 15 minutes
            1_800_000L   // 30 minutes
        )
    ),
    LOW(
        level = 4,
        maxRetries = 1,
        retryIntervals = listOf(
            3_600_000L   // 1 hour
        )
    );

    /**
     * Get retry delay for a given attempt (0-indexed)
     */
    fun getRetryDelay(attemptNumber: Int): Long {
        return retryIntervals.getOrElse(attemptNumber) { retryIntervals.last() }
    }
}

/**
 * Sync item types and their priorities
 */
enum class SyncItemType(val priority: SyncPriority) {
    // CRITICAL - Immediate sync required
    MEDICATION_ORDER(SyncPriority.CRITICAL),
    CRITICAL_VITAL(SyncPriority.CRITICAL),
    ALLERGY_UPDATE(SyncPriority.CRITICAL),

    // HIGH - Store-and-forward with reliable delivery
    COMPLETE_ENCOUNTER(SyncPriority.HIGH),
    ROUTINE_PRESCRIPTION(SyncPriority.HIGH),
    LAB_ORDER(SyncPriority.HIGH),
    CLINICAL_NOTE_SIGNED(SyncPriority.HIGH),

    // MEDIUM - Background batch sync
    PATIENT_UPDATE(SyncPriority.MEDIUM),
    CLINICAL_NOTE_DRAFT(SyncPriority.MEDIUM),
    OBSERVATION_ROUTINE(SyncPriority.MEDIUM),

    // LOW - Periodic sync
    AUDIT_LOG(SyncPriority.LOW),
    REFERENCE_DATA_UPDATE(SyncPriority.LOW);
}
