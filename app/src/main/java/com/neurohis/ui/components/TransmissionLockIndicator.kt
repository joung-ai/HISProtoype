package com.neurohis.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Transmission Status for clinical records
 */
enum class TransmissionStatusUI(
    val displayName: String,
    val icon: ImageVector,
    val color: Color,
    val description: String
) {
    LOCAL(
        displayName = "Local",
        icon = Icons.Default.PhoneAndroid,
        color = Color(0xFF9E9E9E),
        description = "Saved locally, not yet synced"
    ),
    PENDING(
        displayName = "Pending Sync",
        icon = Icons.Default.CloudQueue,
        color = Color(0xFFFFA726),
        description = "Queued for transmission to server"
    ),
    SYNCING(
        displayName = "Syncing",
        icon = Icons.Default.Sync,
        color = Color(0xFF2196F3),
        description = "Currently transmitting to server"
    ),
    TRANSMITTED(
        displayName = "Transmitted",
        icon = Icons.Default.CloudDone,
        color = Color(0xFF4CAF50),
        description = "Successfully sent to HIS Admin Panel"
    ),
    LOCKED(
        displayName = "Locked",
        icon = Icons.Default.Lock,
        color = Color(0xFF607D8B),
        description = "Record is locked and cannot be modified"
    ),
    CLAIM_FILED(
        displayName = "Claim Filed",
        icon = Icons.Default.VerifiedUser,
        color = Color(0xFF00897B),
        description = "PhilHealth claim has been filed"
    ),
    ERROR(
        displayName = "Sync Error",
        icon = Icons.Default.CloudOff,
        color = Color(0xFFE53935),
        description = "Failed to transmit, will retry"
    );

    companion object {
        fun fromString(status: String?): TransmissionStatusUI {
            return when (status?.uppercase()) {
                "LOCAL" -> LOCAL
                "PENDING", "PENDING_TRANSMISSION" -> PENDING
                "SYNCING" -> SYNCING
                "TRANSMITTED", "SYNCED" -> TRANSMITTED
                "LOCKED" -> LOCKED
                "CLAIM_FILED" -> CLAIM_FILED
                "ERROR", "FAILED" -> ERROR
                else -> LOCAL
            }
        }
    }
}

/**
 * Compact badge showing transmission status
 */
@Composable
fun TransmissionStatusBadge(
    status: TransmissionStatusUI,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    val backgroundColor by animateColorAsState(
        targetValue = status.color.copy(alpha = 0.15f),
        animationSpec = tween(300),
        label = "badgeBg"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = status.icon,
                contentDescription = status.displayName,
                modifier = Modifier.size(16.dp),
                tint = status.color
            )
            if (showLabel) {
                Text(
                    text = status.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = status.color,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Full-width banner for locked records
 * Shows at the top of a screen when viewing a locked record
 */
@Composable
fun LockedRecordBanner(
    status: TransmissionStatusUI,
    transmittedAt: String? = null,
    modifier: Modifier = Modifier
) {
    if (status != TransmissionStatusUI.TRANSMITTED &&
        status != TransmissionStatusUI.LOCKED &&
        status != TransmissionStatusUI.CLAIM_FILED) {
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = status.color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Locked",
                modifier = Modifier.size(24.dp),
                tint = status.color
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Record Locked",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = status.color
                )
                Text(
                    text = if (status == TransmissionStatusUI.CLAIM_FILED) {
                        "PhilHealth claim has been filed. This record cannot be modified."
                    } else {
                        "This record has been transmitted to the HIS Admin Panel and cannot be modified."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                transmittedAt?.let {
                    Text(
                        text = "Transmitted: $it",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Modifier extension to apply locked/greyed-out appearance
 */
@Composable
fun Modifier.lockedAppearance(isLocked: Boolean): Modifier {
    return if (isLocked) {
        this.alpha(0.6f)
    } else {
        this
    }
}

/**
 * Card wrapper that shows locked state with grey overlay
 */
@Composable
fun LockableCard(
    isLocked: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isLocked) 0.6f else 1f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            content()
        }

        // Lock icon overlay for locked records
        if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF607D8B).copy(alpha = 0.9f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        modifier = Modifier
                            .padding(4.dp)
                            .size(16.dp),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Sync status chip for list items
 */
@Composable
fun SyncStatusChip(
    status: TransmissionStatusUI,
    modifier: Modifier = Modifier
) {
    AssistChip(
        onClick = { },
        label = {
            Text(
                text = status.displayName,
                style = MaterialTheme.typography.labelSmall
            )
        },
        leadingIcon = {
            Icon(
                imageVector = status.icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        modifier = modifier,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = status.color.copy(alpha = 0.1f),
            labelColor = status.color,
            leadingIconContentColor = status.color
        ),
        border = null
    )
}

/**
 * Transmission progress indicator for sync operations
 */
@Composable
fun TransmissionProgressIndicator(
    currentTier: Int, // 1-4
    totalItems: Int,
    syncedItems: Int,
    modifier: Modifier = Modifier
) {
    val tierLabels = listOf("Critical", "High", "Medium", "Low")
    val tierColors = listOf(
        Color(0xFFE53935), // Critical - Red
        Color(0xFFFFA726), // High - Orange
        Color(0xFF2196F3), // Medium - Blue
        Color(0xFF9E9E9E)  // Low - Grey
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Syncing: ${tierLabels.getOrElse(currentTier - 1) { "Unknown" }} Priority",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$syncedItems / $totalItems",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Progress bar with tier color
        LinearProgressIndicator(
            progress = { if (totalItems > 0) syncedItems.toFloat() / totalItems else 0f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = tierColors.getOrElse(currentTier - 1) { Color.Gray },
            trackColor = tierColors.getOrElse(currentTier - 1) { Color.Gray }.copy(alpha = 0.2f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Tier indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tierLabels.forEachIndexed { index, label ->
                val isActive = index + 1 <= currentTier
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(
                                color = if (isActive) tierColors[index] else tierColors[index].copy(alpha = 0.3f),
                                shape = RoundedCornerShape(6.dp)
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive)
                            MaterialTheme.colorScheme.onSurface
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
