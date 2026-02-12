package com.neurohis.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors

/**
 * Reusable UI State Components
 *
 * Enhanced standard components for loading, error, and empty states
 * with shimmer effects and smooth animations for consistent UX.
 */

// ============== SHIMMER EFFECT ==============

/**
 * Creates an animated shimmer brush for loading placeholders
 */
@Composable
fun shimmerBrush(
    targetValue: Float = 1000f,
    shimmerColors: List<Color> = listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    )
): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnimation by transition.animateFloat(
        initialValue = 0f,
        targetValue = targetValue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnimation - 200, translateAnimation - 200),
        end = Offset(translateAnimation, translateAnimation)
    )
}

// ============== LOADING STATES ==============

/**
 * Full screen loading indicator with optional message and pulse animation
 */
@Composable
fun LoadingScreen(
    message: String = "Loading...",
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "loading_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Animated loading indicator
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 4.dp
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Inline loading indicator for lists and cards
 */
@Composable
fun LoadingIndicator(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
            strokeWidth = 3.dp
        )
    }
}

/**
 * Enhanced skeleton loading card with shimmer effect
 */
@Composable
fun SkeletonCard(
    modifier: Modifier = Modifier,
    height: Dp = 80.dp
) {
    val brush = shimmerBrush()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(brush)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar placeholder
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Title placeholder
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Subtitle placeholder
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                )
            }
        }
    }
}

/**
 * Multiple skeleton cards for list loading state
 */
@Composable
fun SkeletonList(
    count: Int = 5,
    cardHeight: Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            SkeletonCard(height = cardHeight)
        }
    }
}

// ============== ERROR STATES ==============

/**
 * Full screen error display with retry option
 */
@Composable
fun ErrorScreen(
    title: String = "Something went wrong",
    message: String = "We couldn't load the data. Please try again.",
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            // Error icon in container
            Surface(
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                color = ClinicalColors.Critical.copy(alpha = 0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = ClinicalColors.Critical
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Try Again", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Inline error banner for non-blocking errors
 */
@Composable
fun ErrorBanner(
    message: String,
    onDismiss: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ClinicalColors.Critical.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = ClinicalColors.Critical,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = ClinicalColors.Critical,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text("Retry", color = ClinicalColors.Critical, fontWeight = FontWeight.SemiBold)
                }
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = ClinicalColors.Critical,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Network error with offline indicator
 */
@Composable
fun OfflineIndicator(
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ClinicalColors.Warning.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = null,
                tint = ClinicalColors.Warning,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "You're offline. Changes will sync when connected.",
                style = MaterialTheme.typography.labelSmall,
                color = ClinicalColors.Warning
            )
        }
    }
}

// ============== EMPTY STATES ==============

/**
 * Enhanced empty state for lists and screens with no data
 */
@Composable
fun EmptyState(
    icon: ImageVector = Icons.Default.Inbox,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            // Icon in soft container
            Surface(
                modifier = Modifier.size(120.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Contextual empty states for common clinical scenarios
 */
object ClinicalEmptyStates {

    @Composable
    fun NoPatients(
        onAddPatient: (() -> Unit)? = null,
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.PersonOff,
            title = "No patients found",
            message = "There are no patients matching your criteria.",
            actionLabel = onAddPatient?.let { "Add Patient" },
            onAction = onAddPatient,
            modifier = modifier
        )
    }

    @Composable
    fun NoEncounters(
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.EventBusy,
            title = "No encounters",
            message = "This patient has no recorded encounters.",
            modifier = modifier
        )
    }

    @Composable
    fun NoVitals(
        onRecordVitals: (() -> Unit)? = null,
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.MonitorHeart,
            title = "No vitals recorded",
            message = "No vital signs have been recorded yet.",
            actionLabel = onRecordVitals?.let { "Record Vitals" },
            onAction = onRecordVitals,
            modifier = modifier
        )
    }

    @Composable
    fun NoMedications(
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.Medication,
            title = "No medications",
            message = "No medications have been prescribed.",
            modifier = modifier
        )
    }

    @Composable
    fun NoResults(
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.Science,
            title = "No results",
            message = "No lab or imaging results available.",
            modifier = modifier
        )
    }

    @Composable
    fun NoNotes(
        onCreateNote: (() -> Unit)? = null,
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.EditNote,
            title = "No clinical notes",
            message = "No notes have been documented yet.",
            actionLabel = onCreateNote?.let { "Create Note" },
            onAction = onCreateNote,
            modifier = modifier
        )
    }

    @Composable
    fun SearchNoResults(
        query: String,
        modifier: Modifier = Modifier
    ) {
        EmptyState(
            icon = Icons.Default.SearchOff,
            title = "No results for \"$query\"",
            message = "Try adjusting your search terms.",
            modifier = modifier
        )
    }
}

// ============== SUCCESS STATES ==============

/**
 * Success toast/snackbar content
 */
@Composable
fun SuccessBanner(
    message: String,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ClinicalColors.Success.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = ClinicalColors.Success,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = ClinicalColors.Success,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = ClinicalColors.Success,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Sync success indicator with animation
 */
@Composable
fun SyncSuccessBanner(
    recordCount: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = true,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = ClinicalColors.Success.copy(alpha = 0.15f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDone,
                    contentDescription = null,
                    tint = ClinicalColors.Success,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sync Complete",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = ClinicalColors.Success
                    )
                    Text(
                        text = "$recordCount record${if (recordCount != 1) "s" else ""} synchronized",
                        style = MaterialTheme.typography.bodySmall,
                        color = ClinicalColors.Success.copy(alpha = 0.8f)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = ClinicalColors.Success,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ============== UI STATE WRAPPER ==============

/**
 * Sealed class for representing UI states
 */
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String, val throwable: Throwable? = null) : UiState<Nothing>()
    object Empty : UiState<Nothing>()
}

/**
 * Composable that handles all UI states with appropriate displays
 */
@Composable
fun <T> StateHandler(
    state: UiState<T>,
    onRetry: (() -> Unit)? = null,
    emptyIcon: ImageVector = Icons.Default.Inbox,
    emptyTitle: String = "No Data",
    emptyMessage: String = "Nothing to display",
    loadingMessage: String = "Loading...",
    content: @Composable (T) -> Unit
) {
    when (state) {
        is UiState.Loading -> LoadingScreen(message = loadingMessage)
        is UiState.Error -> ErrorScreen(
            message = state.message,
            onRetry = onRetry
        )
        is UiState.Empty -> EmptyState(
            icon = emptyIcon,
            title = emptyTitle,
            message = emptyMessage
        )
        is UiState.Success -> content(state.data)
    }
}

/**
 * Composable for handling async list data with shimmer loading
 */
@Composable
fun <T> ListStateHandler(
    state: UiState<List<T>>,
    onRetry: (() -> Unit)? = null,
    emptyIcon: ImageVector = Icons.Default.Inbox,
    emptyTitle: String = "No Data",
    emptyMessage: String = "Nothing to display",
    skeletonCount: Int = 5,
    content: @Composable (List<T>) -> Unit
) {
    when (state) {
        is UiState.Loading -> SkeletonList(count = skeletonCount)
        is UiState.Error -> ErrorScreen(
            message = state.message,
            onRetry = onRetry
        )
        is UiState.Empty -> EmptyState(
            icon = emptyIcon,
            title = emptyTitle,
            message = emptyMessage
        )
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyState(
                    icon = emptyIcon,
                    title = emptyTitle,
                    message = emptyMessage
                )
            } else {
                content(state.data)
            }
        }
    }
}
