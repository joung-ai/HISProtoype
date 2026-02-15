package com.neurohis.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bedside Mode Theme
 *
 * High-contrast, touch-optimized theme for clinical bedside use.
 * Designed for fast input in high-pressure environments.
 *
 * Key Features:
 * - Large touch targets (64dp minimum)
 * - High contrast colors
 * - Bold, readable text
 * - Accessible for low-light environments
 */

// ========== HIGH-CONTRAST COLOR SCHEME ==========

val BedsideColorScheme = lightColorScheme(
    primary = Color(0xFF0D47A1),          // Deep blue - primary actions
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBBDEFB),
    onPrimaryContainer = Color(0xFF0D47A1),

    secondary = Color(0xFF00695C),         // Teal - secondary actions
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2DFDB),
    onSecondaryContainer = Color(0xFF00695C),

    tertiary = Color(0xFF7B1FA2),          // Purple - special actions
    onTertiary = Color.White,

    error = Color(0xFFB71C1C),             // Dark red - critical alerts
    onError = Color.White,
    errorContainer = Color(0xFFFFCDD2),
    onErrorContainer = Color(0xFFB71C1C),

    background = Color(0xFFF5F5F5),        // Light gray background
    onBackground = Color(0xFF212121),      // High contrast text

    surface = Color.White,
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = Color(0xFF424242),

    outline = Color(0xFF757575),
    outlineVariant = Color(0xFFBDBDBD)
)

// ========== BEDSIDE DIMENSIONS ==========

/**
 * Dimension specifications for bedside mode
 * All touch targets meet WCAG 2.1 AA guidelines (44dp minimum)
 */
object BedsideDimensions {
    // Button sizes
    val ButtonMinHeight = 64.dp
    val ButtonMinWidth = 120.dp
    val SmallButtonMinHeight = 48.dp
    val SmallButtonMinWidth = 80.dp

    // Icon sizes
    val IconSizeLarge = 32.dp
    val IconSizeMedium = 28.dp
    val IconSizeSmall = 24.dp

    // Text sizes
    val TextSizeXLarge = 24.sp
    val TextSizeLarge = 20.sp
    val TextSizeNormal = 18.sp
    val TextSizeSmall = 16.sp

    // Spacing
    val TouchPadding = 16.dp
    val ContentPadding = 12.dp
    val ItemSpacing = 12.dp

    // Card dimensions
    val CardMinHeight = 100.dp
    val CardCornerRadius = 16.dp
}

// ========== CLINICAL ALERT COLORS ==========

/**
 * Colors for clinical alert levels
 */
object BedsideAlertColors {
    val Critical = Color(0xFFB71C1C)       // Dark red - immediate attention
    val High = Color(0xFFE65100)           // Orange - urgent
    val Moderate = Color(0xFFF9A825)       // Yellow - elevated
    val Low = Color(0xFF2E7D32)            // Green - normal
    val Info = Color(0xFF1565C0)           // Blue - informational

    val CriticalBackground = Color(0xFFFFEBEE)
    val HighBackground = Color(0xFFFFF3E0)
    val ModerateBackground = Color(0xFFFFFDE7)
    val LowBackground = Color(0xFFE8F5E9)
    val InfoBackground = Color(0xFFE3F2FD)
}

// ========== BEDSIDE MODE COMPOSABLES ==========

/**
 * Large, touch-friendly button for bedside mode
 */
@Composable
fun BedsideModeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = BedsideDimensions.ButtonMinHeight)
            .widthIn(min = BedsideDimensions.ButtonMinWidth),
        shape = RoundedCornerShape(BedsideDimensions.CardCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.4f),
            disabledContentColor = contentColor.copy(alpha = 0.4f)
        ),
        contentPadding = PaddingValues(
            horizontal = BedsideDimensions.TouchPadding,
            vertical = BedsideDimensions.ContentPadding
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(BedsideDimensions.IconSizeLarge)
            )
            Spacer(Modifier.width(BedsideDimensions.ItemSpacing))
        }
        Text(
            text = text,
            fontSize = BedsideDimensions.TextSizeLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Outlined variant of bedside button
 */
@Composable
fun BedsideModeOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = BedsideDimensions.ButtonMinHeight)
            .widthIn(min = BedsideDimensions.ButtonMinWidth),
        shape = RoundedCornerShape(BedsideDimensions.CardCornerRadius),
        contentPadding = PaddingValues(
            horizontal = BedsideDimensions.TouchPadding,
            vertical = BedsideDimensions.ContentPadding
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(BedsideDimensions.IconSizeLarge)
            )
            Spacer(Modifier.width(BedsideDimensions.ItemSpacing))
        }
        Text(
            text = text,
            fontSize = BedsideDimensions.TextSizeLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Alert button with color-coded urgency
 */
@Composable
fun BedsideAlertButton(
    text: String,
    onClick: () -> Unit,
    alertLevel: AlertLevel,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val (containerColor, contentColor) = when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical to Color.White
        AlertLevel.HIGH -> BedsideAlertColors.High to Color.White
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate to Color.Black
        AlertLevel.LOW -> BedsideAlertColors.Low to Color.White
        AlertLevel.INFO -> BedsideAlertColors.Info to Color.White
    }

    BedsideModeButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        containerColor = containerColor,
        contentColor = contentColor,
        enabled = enabled
    )
}

/**
 * Alert levels for clinical UI
 */
enum class AlertLevel {
    CRITICAL,  // Immediate attention required
    HIGH,      // Urgent attention needed
    MODERATE,  // Elevated concern
    LOW,       // Normal/good
    INFO       // Informational only
}

/**
 * Quick action button (smaller, for frequent actions)
 */
@Composable
fun BedsideQuickAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = BedsideDimensions.SmallButtonMinHeight)
            .widthIn(min = BedsideDimensions.SmallButtonMinWidth),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(
            horizontal = 12.dp,
            vertical = 8.dp
        )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(BedsideDimensions.IconSizeMedium)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            fontSize = BedsideDimensions.TextSizeNormal,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Vital sign display with alert coloring
 */
@Composable
fun getVitalAlertLevel(
    value: Double,
    lowCritical: Double,
    lowWarning: Double,
    highWarning: Double,
    highCritical: Double
): AlertLevel {
    return when {
        value <= lowCritical || value >= highCritical -> AlertLevel.CRITICAL
        value <= lowWarning || value >= highWarning -> AlertLevel.HIGH
        else -> AlertLevel.LOW
    }
}

/**
 * Get background color for alert level
 */
@Composable
fun getAlertBackgroundColor(alertLevel: AlertLevel): Color {
    return when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.CriticalBackground
        AlertLevel.HIGH -> BedsideAlertColors.HighBackground
        AlertLevel.MODERATE -> BedsideAlertColors.ModerateBackground
        AlertLevel.LOW -> BedsideAlertColors.LowBackground
        AlertLevel.INFO -> BedsideAlertColors.InfoBackground
    }
}

/**
 * Get text color for alert level
 */
@Composable
fun getAlertTextColor(alertLevel: AlertLevel): Color {
    return when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical
        AlertLevel.HIGH -> BedsideAlertColors.High
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate
        AlertLevel.LOW -> BedsideAlertColors.Low
        AlertLevel.INFO -> BedsideAlertColors.Info
    }
}
