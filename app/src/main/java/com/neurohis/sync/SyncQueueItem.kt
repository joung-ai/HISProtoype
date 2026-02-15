package com.neurohis.sync

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * Sync queue item for tracking pending sync operations
 */
@Entity(tableName = "sync_queue")
data class SyncQueueItem(
    @PrimaryKey
    val id: String,

    val itemType: String, // SyncItemType enum name

    val priority: String, // SyncPriority enum name

    val entityType: String, // PATIENT, ENCOUNTER, OBSERVATION, etc.

    val entityId: String,

    val payload: String, // JSON payload to sync

    val checksum: String? = null, // SHA-256 checksum for integrity

    val status: SyncStatus = SyncStatus.PENDING,

    val retryCount: Int = 0,

    val maxRetries: Int,

    val lastAttemptAt: LocalDateTime? = null,

    val nextRetryAt: LocalDateTime? = null,

    val createdAt: LocalDateTime = LocalDateTime.now(),

    val syncedAt: LocalDateTime? = null,

    val errorMessage: String? = null
)

enum class SyncStatus {
    PENDING,
    IN_FLIGHT,
    SYNCED,
    FAILED,
    RETRY
}
