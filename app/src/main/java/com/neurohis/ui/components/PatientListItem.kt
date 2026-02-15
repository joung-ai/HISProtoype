package com.neurohis.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.theme.AlertLevel
import com.neurohis.ui.theme.BedsideAlertColors
import com.neurohis.ui.theme.ClinicalColors

/**
 * Patient List Item Component
 *
 * Reusable, touch-optimized patient card for use in patient lists.
 * Designed for bedside tablets with large touch targets and clear visual hierarchy.
 *
 * Features:
 * - Avatar with initials
 * - Patient demographics (name, MRN, age, gender)
 * - Room/bed assignment
 * - Allergy warning indicator
 * - Critical vitals indicator
 * - Sync status indicator
 * - Transmission lock indicator
 */

data class PatientDisplayData(
    val id: String,
    val givenName: String,
    val familyName: String,
    val mrn: String,
    val age: Int? = null,
    val gender: String? = null,
    val roomNumber: String? = null,
    val bedNumber: String? = null,
    val allergyCount: Int = 0,
    val hasCriticalVitals: Boolean = false,
    val syncStatus: PatientSyncStatus = PatientSyncStatus.SYNCED,
    val isTransmissionLocked: Boolean = false,
    val alertLevel: AlertLevel? = null
)

enum class PatientSyncStatus {
    SYNCED,
    PENDING,
    FAILED
}

@Composable
fun PatientListItem(
    patient: PatientDisplayData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showRoomBed: Boolean = true,
    showVitalsIndicator: Boolean = true,
    compact: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = tween(100),
        label = "patient_card_scale"
    )

    val elevation by animateFloatAsState(
        targetValue = if (isPressed) 1f else 2f,
        animationSpec = tween(100),
        label = "patient_card_elevation"
    )

    // Border color based on alert level
    val borderColor = patient.alertLevel?.let { getAlertBorderColor(it) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (patient.isTransmissionLocked) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation.dp),
        border = borderColor?.let { BorderStroke(2.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar
            PatientAvatar(
                givenName = patient.givenName,
                familyName = patient.familyName,
                hasCriticalVitals = patient.hasCriticalVitals,
                size = if (compact) 48.dp else 56.dp
            )

            Spacer(modifier = Modifier.width(if (compact) 12.dp else 16.dp))

            // Patient Info
            Column(modifier = Modifier.weight(1f)) {
                // Name row with status indicators
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${patient.familyName}, ${patient.givenName}",
                        style = if (compact) {
                            MaterialTheme.typography.titleSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        fontWeight = FontWeight.Bold,
                        color = if (patient.isTransmissionLocked) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Status indicators
                    if (patient.isTransmissionLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    when (patient.syncStatus) {
                        PatientSyncStatus.PENDING -> {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = "Pending sync",
                                tint = ClinicalColors.Warning,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        PatientSyncStatus.FAILED -> {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Sync failed",
                                tint = ClinicalColors.Critical,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        else -> { /* No indicator */ }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Demographics row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant) {
                        // MRN
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = patient.mrn,
                            style = MaterialTheme.typography.bodySmall
                        )

                        // Age
                        patient.age?.let { age ->
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Default.Cake,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${age}y",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        // Gender
                        patient.gender?.let { gender ->
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = gender,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Room/Bed
                        if (showRoomBed && (patient.roomNumber != null || patient.bedNumber != null)) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Default.Bed,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = buildString {
                                    patient.roomNumber?.let { append(it) }
                                    patient.bedNumber?.let {
                                        if (isNotEmpty()) append("-")
                                        append(it)
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Alert tags row
                if (patient.allergyCount > 0 || (showVitalsIndicator && patient.hasCriticalVitals)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Allergy tag
                        if (patient.allergyCount > 0) {
                            AlertTag(
                                icon = Icons.Default.WarningAmber,
                                text = "${patient.allergyCount} Allergies",
                                alertLevel = AlertLevel.CRITICAL
                            )
                        }

                        // Critical vitals tag
                        if (showVitalsIndicator && patient.hasCriticalVitals) {
                            AlertTag(
                                icon = Icons.Default.MonitorHeart,
                                text = "Critical Vitals",
                                alertLevel = AlertLevel.HIGH
                            )
                        }
                    }
                }
            }

            // Chevron
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(if (compact) 28.dp else 32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "View Details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (compact) 18.dp else 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PatientAvatar(
    givenName: String,
    familyName: String,
    hasCriticalVitals: Boolean,
    size: androidx.compose.ui.unit.Dp
) {
    val backgroundColor = if (hasCriticalVitals) {
        BedsideAlertColors.CriticalBackground
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    val textColor = if (hasCriticalVitals) {
        BedsideAlertColors.Critical
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    val initials = buildString {
        givenName.firstOrNull()?.let { append(it.uppercaseChar()) }
        familyName.firstOrNull()?.let { append(it.uppercaseChar()) }
    }

    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = backgroundColor,
        border = if (hasCriticalVitals) {
            BorderStroke(2.dp, BedsideAlertColors.Critical)
        } else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
private fun AlertTag(
    icon: ImageVector,
    text: String,
    alertLevel: AlertLevel
) {
    val backgroundColor = when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.CriticalBackground
        AlertLevel.HIGH -> BedsideAlertColors.HighBackground
        AlertLevel.MODERATE -> BedsideAlertColors.ModerateBackground
        AlertLevel.LOW -> BedsideAlertColors.LowBackground
        AlertLevel.INFO -> BedsideAlertColors.InfoBackground
    }

    val contentColor = when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical
        AlertLevel.HIGH -> BedsideAlertColors.High
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate
        AlertLevel.LOW -> BedsideAlertColors.Low
        AlertLevel.INFO -> BedsideAlertColors.Info
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun getAlertBorderColor(alertLevel: AlertLevel): Color {
    return when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical
        AlertLevel.HIGH -> BedsideAlertColors.High
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate
        AlertLevel.LOW -> BedsideAlertColors.Low
        AlertLevel.INFO -> BedsideAlertColors.Info
    }
}
