package com.neurohis.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.theme.AlertLevel
import com.neurohis.ui.theme.BedsideAlertColors
import com.neurohis.ui.theme.BedsideDimensions

/**
 * Dashboard Components for NeuroHIS
 *
 * Touch-optimized tile system for role-adaptive dashboards.
 * Designed for fast clinical workflows in bedside environments.
 *
 * Tile Specifications:
 * - Minimum height: 140dp (exceeds WCAG AA 44dp requirement)
 * - Touch padding: 16dp internal
 * - Corner radius: 16dp (matches BedsideTheme)
 * - Alert states with color-coded borders
 */

// ========== TILE DIMENSIONS ==========

object DashboardDimensions {
    val TileMinHeight = 140.dp
    val TileLargeHeight = 180.dp
    val TileCornerRadius = 16.dp
    val TileElevation = 2.dp
    val TileElevationPressed = 1.dp
    val TileBorderWidth = 2.dp
    val TileIconSize = 36.dp
    val TileIconContainerSize = 56.dp
    val BadgeSize = 24.dp
    val GridSpacing = 12.dp
    val ContentPadding = 16.dp
}

// ========== DASHBOARD TILE ==========

/**
 * Primary dashboard tile component.
 * Large, tappable surface with icon, title, and content area.
 * Supports alert-level coloring for urgent items.
 */
@Composable
fun DashboardTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeCount: Int? = null,
    alertLevel: AlertLevel? = null,
    enabled: Boolean = true,
    content: @Composable (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(100),
        label = "tile_scale"
    )

    val elevation by animateFloatAsState(
        targetValue = if (isPressed) 1f else 2f,
        animationSpec = tween(100),
        label = "tile_elevation"
    )

    // Alert-based styling
    val borderColor = alertLevel?.let { getAlertBorderColor(it) }
    val backgroundColor = alertLevel?.let { getAlertTileBackground(it) }
        ?: MaterialTheme.colorScheme.surface
    val iconContainerColor = alertLevel?.let { getAlertIconBackground(it) }
        ?: MaterialTheme.colorScheme.primaryContainer
    val iconColor = alertLevel?.let { getAlertIconColor(it) }
        ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
            .heightIn(min = DashboardDimensions.TileMinHeight)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // We handle visual feedback via scale
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(DashboardDimensions.TileCornerRadius),
        elevation = CardDefaults.cardElevation(
            defaultElevation = elevation.dp,
            pressedElevation = DashboardDimensions.TileElevationPressed
        ),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor,
            disabledContainerColor = backgroundColor.copy(alpha = 0.5f)
        ),
        border = borderColor?.let {
            BorderStroke(DashboardDimensions.TileBorderWidth, it)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(DashboardDimensions.ContentPadding),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header: Icon + Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Icon container
                Surface(
                    modifier = Modifier.size(DashboardDimensions.TileIconContainerSize),
                    shape = RoundedCornerShape(12.dp),
                    color = iconContainerColor
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(DashboardDimensions.TileIconSize),
                            tint = iconColor
                        )
                    }
                }

                // Badge (if count provided)
                if (badgeCount != null && badgeCount > 0) {
                    CountBadge(
                        count = badgeCount,
                        alertLevel = alertLevel
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title and subtitle
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    }
                )

                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Custom content area
            if (content != null) {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

// ========== QUICK ACTION TILE ==========

/**
 * Compact action tile for frequently used operations.
 * Smaller than DashboardTile, designed for quick-tap workflows.
 */
@Composable
fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(100),
        label = "quick_action_scale"
    )

    Surface(
        modifier = modifier
            .height(80.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f)
            )
        }
    }
}

// ========== STAT TILE ==========

/**
 * Statistics tile showing a large number with label.
 * Used for at-a-glance metrics (patient count, pending tasks, etc.)
 */
@Composable
fun StatTile(
    value: String,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    alertLevel: AlertLevel? = null
) {
    val backgroundColor = alertLevel?.let { getAlertTileBackground(it) }
        ?: MaterialTheme.colorScheme.surface
    val valueColor = alertLevel?.let { getAlertIconColor(it) }
        ?: MaterialTheme.colorScheme.primary

    DashboardTile(
        title = label,
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        alertLevel = alertLevel
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = valueColor
        )
    }
}

// ========== COUNT BADGE ==========

/**
 * Badge showing count/number with alert-level coloring.
 */
@Composable
fun CountBadge(
    count: Int,
    modifier: Modifier = Modifier,
    alertLevel: AlertLevel? = null
) {
    val backgroundColor = when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical
        AlertLevel.HIGH -> BedsideAlertColors.High
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate
        AlertLevel.LOW -> BedsideAlertColors.Low
        AlertLevel.INFO -> BedsideAlertColors.Info
        null -> MaterialTheme.colorScheme.error
    }

    val textColor = when (alertLevel) {
        AlertLevel.MODERATE -> Color.Black
        else -> Color.White
    }

    Surface(
        modifier = modifier.heightIn(min = DashboardDimensions.BadgeSize),
        shape = CircleShape,
        color = backgroundColor
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (count > 99) "99+" else count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = textColor
            )
        }
    }
}

// ========== STATUS BADGE ==========

/**
 * Status indicator badge with label.
 */
@Composable
fun StatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    alertLevel: AlertLevel = AlertLevel.INFO
) {
    val backgroundColor = getAlertTileBackground(alertLevel)
    val textColor = getAlertIconColor(alertLevel)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

// ========== DASHBOARD GRID ==========

/**
 * Responsive 2-column grid for dashboard tiles.
 * Adapts to screen size with consistent spacing.
 */
@Composable
fun DashboardGrid(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(DashboardDimensions.GridSpacing),
    content: @Composable () -> Unit
) {
    // Note: For actual implementation, use LazyVerticalGrid with items
    // This wrapper provides consistent styling
    Column(
        modifier = modifier.padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(DashboardDimensions.GridSpacing)
    ) {
        content()
    }
}

/**
 * Two-tile row for dashboard layout.
 */
@Composable
fun TileRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DashboardDimensions.GridSpacing)
    ) {
        content()
    }
}

// ========== HELPER FUNCTIONS ==========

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

@Composable
private fun getAlertTileBackground(alertLevel: AlertLevel): Color {
    return when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.CriticalBackground
        AlertLevel.HIGH -> BedsideAlertColors.HighBackground
        AlertLevel.MODERATE -> BedsideAlertColors.ModerateBackground
        AlertLevel.LOW -> BedsideAlertColors.LowBackground
        AlertLevel.INFO -> BedsideAlertColors.InfoBackground
    }
}

@Composable
private fun getAlertIconBackground(alertLevel: AlertLevel): Color {
    return when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical.copy(alpha = 0.15f)
        AlertLevel.HIGH -> BedsideAlertColors.High.copy(alpha = 0.15f)
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate.copy(alpha = 0.15f)
        AlertLevel.LOW -> BedsideAlertColors.Low.copy(alpha = 0.15f)
        AlertLevel.INFO -> BedsideAlertColors.Info.copy(alpha = 0.15f)
    }
}

@Composable
private fun getAlertIconColor(alertLevel: AlertLevel): Color {
    return when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical
        AlertLevel.HIGH -> BedsideAlertColors.High
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate
        AlertLevel.LOW -> BedsideAlertColors.Low
        AlertLevel.INFO -> BedsideAlertColors.Info
    }
}

// ========== SYNC STATUS CARD ==========

/**
 * Compact sync status card for dashboards.
 * Shows pending sync count, syncing state, and sync/retry button.
 */
@Composable
fun SyncStatusCard(
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToSyncStatus: (() -> Unit)? = null
) {
    val containerColor = when {
        isSyncing -> MaterialTheme.colorScheme.primaryContainer
        pendingSyncCount > 0 -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val contentColor = when {
        isSyncing -> MaterialTheme.colorScheme.onPrimaryContainer
        pendingSyncCount > 0 -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        onClick = { onNavigateToSyncStatus?.invoke() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isSyncing) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = contentColor
                    )
                } else {
                    Icon(
                        imageVector = if (pendingSyncCount > 0)
                            Icons.Default.CloudUpload
                        else
                            Icons.Default.CloudDone,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = contentColor
                    )
                }

                Text(
                    text = when {
                        isSyncing -> "Syncing..."
                        pendingSyncCount > 0 -> "$pendingSyncCount record(s) pending sync"
                        else -> "All records synced"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentColor
                )
            }

            if (!isSyncing && pendingSyncCount > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.TextButton(onClick = onRetryClick) {
                        Text("Retry", fontSize = 12.sp)
                    }
                    androidx.compose.material3.FilledTonalButton(onClick = onSyncClick) {
                        Text("Sync Now", fontSize = 12.sp)
                    }
                }
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.NavigateNext,
                    contentDescription = "View details",
                    modifier = Modifier.size(20.dp),
                    tint = contentColor
                )
            }
        }
    }
}

// ========== SECTION HEADER ==========

/**
 * Section header for grouping dashboard tiles.
 */
@Composable
fun DashboardSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        action?.invoke()
    }
}

// ========== LOCKED OVERLAY ==========

/**
 * Overlay for locked/transmitted records.
 * Shows grey semi-transparent cover with lock indicator.
 */
@Composable
fun LockedOverlay(
    modifier: Modifier = Modifier,
    message: String = "Transmitted - Read Only"
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                color = Color.Gray.copy(alpha = 0.7f),
                shape = RoundedCornerShape(DashboardDimensions.TileCornerRadius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Lock icon would go here
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}