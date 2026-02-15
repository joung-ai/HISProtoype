package com.neurohis.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.theme.ClinicalColors

/**
 * Offline Status Bar Component
 *
 * A comprehensive status bar for displaying network connectivity
 * and sync status. Critical for hospital environments where
 * offline-first architecture is essential.
 *
 * Features:
 * - Network connectivity status
 * - Sync progress indicator
 * - Pending record count
 * - Retry action for failed syncs
 * - Animated status transitions
 */

/**
 * Connection status states
 */
enum class ConnectionStatus {
    ONLINE,
    OFFLINE,
    CONNECTING,
    UNSTABLE
}

/**
 * Sync status states
 */
enum class SyncStatus {
    IDLE,
    SYNCING,
    SUCCESS,
    FAILED,
    PENDING
}

/**
 * Data class for offline status bar state
 */
data class OfflineStatusState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.ONLINE,
    val syncStatus: SyncStatus = SyncStatus.IDLE,
    val pendingRecordCount: Int = 0,
    val lastSyncTime: String? = null,
    val errorMessage: String? = null,
    val syncProgress: Float? = null
)

/**
 * Main offline status bar composable
 */
@Composable
fun OfflineStatusBar(
    state: OfflineStatusState,
    onRetrySync: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Only show when offline, syncing, or has pending items
    val shouldShow = state.connectionStatus != ConnectionStatus.ONLINE ||
            state.syncStatus == SyncStatus.SYNCING ||
            state.syncStatus == SyncStatus.FAILED ||
            state.pendingRecordCount > 0

    AnimatedVisibility(
        visible = shouldShow,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        when {
            state.connectionStatus == ConnectionStatus.OFFLINE -> {
                OfflineBar(
                    pendingCount = state.pendingRecordCount,
                    modifier = modifier
                )
            }
            state.connectionStatus == ConnectionStatus.CONNECTING -> {
                ConnectingBar(modifier = modifier)
            }
            state.connectionStatus == ConnectionStatus.UNSTABLE -> {
                UnstableConnectionBar(modifier = modifier)
            }
            state.syncStatus == SyncStatus.SYNCING -> {
                SyncingBar(
                    progress = state.syncProgress,
                    modifier = modifier
                )
            }
            state.syncStatus == SyncStatus.FAILED -> {
                SyncFailedBar(
                    errorMessage = state.errorMessage,
                    onRetry = onRetrySync,
                    modifier = modifier
                )
            }
            state.pendingRecordCount > 0 -> {
                PendingSyncBar(
                    count = state.pendingRecordCount,
                    modifier = modifier
                )
            }
        }
    }
}

/**
 * Offline status bar - shown when device is disconnected
 */
@Composable
fun OfflineBar(
    pendingCount: Int = 0,
    modifier: Modifier = Modifier
) {
    StatusBarSurface(
        backgroundColor = ClinicalColors.Warning.copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Animated wifi icon
            val infiniteTransition = rememberInfiniteTransition(label = "offline_pulse")
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "offline_alpha"
            )

            Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = "Offline",
                tint = ClinicalColors.Warning.copy(alpha = alpha),
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "You're offline",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = ClinicalColors.Warning
                )
                Text(
                    text = if (pendingCount > 0) {
                        "$pendingCount change${if (pendingCount != 1) "s" else ""} will sync when connected"
                    } else {
                        "Changes will sync when connected"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ClinicalColors.Warning.copy(alpha = 0.8f)
                )
            }

            // Pending count badge
            if (pendingCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = ClinicalColors.Warning
                ) {
                    Text(
                        text = if (pendingCount > 99) "99+" else pendingCount.toString(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Connecting status bar
 */
@Composable
fun ConnectingBar(
    modifier: Modifier = Modifier
) {
    StatusBarSurface(
        backgroundColor = ClinicalColors.Info.copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Animated connecting icon
                val infiniteTransition = rememberInfiniteTransition(label = "connecting")
                val rotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "rotation"
                )

                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = "Connecting",
                    tint = ClinicalColors.Info,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Connecting...",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = ClinicalColors.Info
                )
            }

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = ClinicalColors.Info,
                trackColor = ClinicalColors.Info.copy(alpha = 0.2f)
            )
        }
    }
}

/**
 * Unstable connection bar
 */
@Composable
fun UnstableConnectionBar(
    modifier: Modifier = Modifier
) {
    StatusBarSurface(
        backgroundColor = ClinicalColors.Moderate.copy(alpha = 0.15f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.SignalWifiOff,
                contentDescription = "Unstable connection",
                tint = ClinicalColors.Moderate,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "Unstable connection - Some features may be slow",
                style = MaterialTheme.typography.labelMedium,
                color = ClinicalColors.Moderate
            )
        }
    }
}

/**
 * Syncing progress bar
 */
@Composable
fun SyncingBar(
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    StatusBarSurface(
        backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Animated sync icon
                val infiniteTransition = rememberInfiniteTransition(label = "syncing")
                val rotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "sync_rotation"
                )

                Icon(
                    imageVector = Icons.Default.CloudSync,
                    contentDescription = "Syncing",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Syncing records...",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (progress != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                )
            }
        }
    }
}

/**
 * Sync failed bar with retry option
 */
@Composable
fun SyncFailedBar(
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    StatusBarSurface(
        backgroundColor = ClinicalColors.Critical.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.SyncProblem,
                contentDescription = "Sync failed",
                tint = ClinicalColors.Critical,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sync failed",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = ClinicalColors.Critical
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = ClinicalColors.Critical.copy(alpha = 0.8f)
                    )
                }
            }

            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(
                        text = "Retry",
                        fontWeight = FontWeight.Bold,
                        color = ClinicalColors.Critical
                    )
                }
            }
        }
    }
}

/**
 * Pending sync bar - shown when online but have unsynced items
 */
@Composable
fun PendingSyncBar(
    count: Int,
    modifier: Modifier = Modifier
) {
    StatusBarSurface(
        backgroundColor = ClinicalColors.Info.copy(alpha = 0.1f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CloudUpload,
                contentDescription = "Pending sync",
                tint = ClinicalColors.Info,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "$count record${if (count != 1) "s" else ""} waiting to sync",
                style = MaterialTheme.typography.labelMedium,
                color = ClinicalColors.Info
            )
        }
    }
}

/**
 * Compact connection indicator for use in headers/toolbars
 */
@Composable
fun CompactConnectionIndicator(
    connectionStatus: ConnectionStatus,
    pendingCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val (icon, color, contentDescription) = when (connectionStatus) {
        ConnectionStatus.ONLINE -> Triple(
            Icons.Default.CloudDone,
            ClinicalColors.Success,
            "Online"
        )
        ConnectionStatus.OFFLINE -> Triple(
            Icons.Default.CloudOff,
            ClinicalColors.Warning,
            "Offline"
        )
        ConnectionStatus.CONNECTING -> Triple(
            Icons.Default.Cloud,
            ClinicalColors.Info,
            "Connecting"
        )
        ConnectionStatus.UNSTABLE -> Triple(
            Icons.Default.Warning,
            ClinicalColors.Moderate,
            "Unstable"
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = color,
            modifier = Modifier.size(18.dp)
        )

        if (pendingCount > 0 && connectionStatus == ConnectionStatus.OFFLINE) {
            Surface(
                shape = CircleShape,
                color = color
            ) {
                Text(
                    text = if (pendingCount > 9) "9+" else pendingCount.toString(),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Private helper for consistent status bar styling
 */
@Composable
private fun StatusBarSurface(
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = backgroundColor,
        shadowElevation = 2.dp
    ) {
        content()
    }
}
