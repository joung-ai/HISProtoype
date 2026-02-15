package com.neurohis.ui.vitals

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.theme.AlertLevel
import com.neurohis.ui.theme.BedsideAlertColors
import com.neurohis.util.PediatricZScoreCalculator
import com.neurohis.util.ZScoreInterpretation
import com.neurohis.util.ZScoreResult
import com.neurohis.util.ZScoreType
import java.time.LocalDate
import java.time.Period

/**
 * Z-Score Display Component for Pediatric Vitals
 *
 * Shows WHO Child Growth Standards Z-scores:
 * - Weight-for-Age
 * - Height-for-Age
 * - BMI-for-Age
 *
 * Auto-calculates when weight/height are entered for patients < 5 years
 */
@Composable
fun ZScorePanel(
    weightKg: Double?,
    heightCm: Double?,
    dateOfBirth: LocalDate,
    isMale: Boolean,
    modifier: Modifier = Modifier,
    calculator: PediatricZScoreCalculator = remember { PediatricZScoreCalculator() }
) {
    val ageMonths = remember(dateOfBirth) {
        Period.between(dateOfBirth, LocalDate.now()).let { period ->
            period.years * 12 + period.months
        }
    }

    // Only show for children 0-60 months (5 years)
    if (ageMonths > 60) {
        return
    }

    val zScores = remember(weightKg, heightCm, ageMonths, isMale) {
        calculator.calculateAllZScores(weightKg, heightCm, ageMonths, isMale)
    }

    if (zScores.isEmpty() || zScores.none { it.isValid() }) {
        return
    }

    val hasAlerts = zScores.any { it.requiresAttention() }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = if (hasAlerts) {
                BedsideAlertColors.HighBackground
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ChildCare,
                    contentDescription = null,
                    tint = if (hasAlerts) BedsideAlertColors.High else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pediatric Growth (WHO Z-Scores)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasAlerts) BedsideAlertColors.High else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
                AgeBadge(ageMonths = ageMonths)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Z-Score Cards Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                zScores.filter { it.isValid() }.forEach { result ->
                    ZScoreCard(
                        result = result,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Alert banner if any Z-scores need attention
            if (hasAlerts) {
                Spacer(modifier = Modifier.height(8.dp))
                ZScoreAlertBanner(
                    alerts = zScores.filter { it.requiresAttention() }
                )
            }
        }
    }
}

@Composable
private fun AgeBadge(ageMonths: Int) {
    val ageText = when {
        ageMonths < 1 -> "Newborn"
        ageMonths < 12 -> "$ageMonths mo"
        else -> "${ageMonths / 12}y ${ageMonths % 12}mo"
    }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = ageText,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun ZScoreCard(
    result: ZScoreResult,
    modifier: Modifier = Modifier
) {
    val (icon, label) = when (result.type) {
        ZScoreType.WEIGHT_FOR_AGE -> Icons.Default.Scale to "W/A"
        ZScoreType.HEIGHT_FOR_AGE -> Icons.Default.Height to "H/A"
        ZScoreType.BMI_FOR_AGE -> Icons.Default.Speed to "BMI"
        ZScoreType.WEIGHT_FOR_HEIGHT -> Icons.Default.Scale to "W/H"
    }

    val alertColor = getAlertColor(result.interpretation)
    val backgroundColor = alertColor.copy(alpha = 0.15f)

    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Icon and label
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = alertColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = alertColor
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Z-Score value
            Text(
                text = result.getFormattedZScore(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = alertColor
            )

            // Percentile
            Text(
                text = result.getFormattedPercentile(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Interpretation badge
            InterpretationBadge(interpretation = result.interpretation)
        }
    }
}

@Composable
private fun InterpretationBadge(interpretation: ZScoreInterpretation) {
    val alertColor = getAlertColor(interpretation)

    Surface(
        color = alertColor.copy(alpha = 0.2f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = interpretation.displayName,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            fontSize = 9.sp,
            color = alertColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun ZScoreAlertBanner(alerts: List<ZScoreResult>) {
    Surface(
        color = BedsideAlertColors.High.copy(alpha = 0.15f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = BedsideAlertColors.High,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "Growth Concern",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BedsideAlertColors.High
                )
                Text(
                    text = alerts.joinToString { "${it.type.displayName}: ${it.interpretation.displayName}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun getAlertColor(interpretation: ZScoreInterpretation): Color {
    return when (interpretation.alertLevel) {
        3 -> BedsideAlertColors.Critical  // Severe
        2 -> BedsideAlertColors.High      // Moderate
        1 -> BedsideAlertColors.Moderate  // Mild
        0 -> BedsideAlertColors.Low       // Normal
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

/**
 * Compact Z-Score indicator for inline display in vitals cards
 */
@Composable
fun ZScoreIndicator(
    zScore: Double,
    type: ZScoreType,
    modifier: Modifier = Modifier
) {
    val alertLevel = when {
        zScore < -3 || zScore > 3 -> AlertLevel.CRITICAL
        zScore < -2 || zScore > 2 -> AlertLevel.HIGH
        zScore < -1 || zScore > 1 -> AlertLevel.MODERATE
        else -> AlertLevel.LOW
    }

    val color = when (alertLevel) {
        AlertLevel.CRITICAL -> BedsideAlertColors.Critical
        AlertLevel.HIGH -> BedsideAlertColors.High
        AlertLevel.MODERATE -> BedsideAlertColors.Moderate
        AlertLevel.LOW -> BedsideAlertColors.Low
        AlertLevel.INFO -> BedsideAlertColors.Info
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Color indicator dot
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Z: ${String.format("%+.1f", zScore)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 10.sp
        )
    }
}