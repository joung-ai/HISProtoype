package com.neurohis.ui.documentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Clinical Documentation Section Types
 * 
 * Each section has contextual ghost prompts that guide clinicians
 * without forcing templates. The prompts fade as the user writes,
 * reducing cognitive load while supporting thorough documentation.
 */
enum class NoteSection(
    val displayName: String,
    val shortName: String,
    val icon: ImageVector,
    val ghostPrompt: String,
    val order: Int
) {
    HPI(
        displayName = "History of Present Illness",
        shortName = "HPI",
        icon = Icons.Default.History,
        ghostPrompt = "Onset, location, duration, severity, character, radiation, alleviating/aggravating factors, associated symptoms...",
        order = 1
    ),
    ROS(
        displayName = "Review of Systems",
        shortName = "ROS",
        icon = Icons.Default.Checklist,
        ghostPrompt = "Constitutional, HEENT, Cardiovascular, Respiratory, GI, GU, MSK, Neuro, Skin, Psych... (negatives and positives)",
        order = 2
    ),
    PHYSICAL_EXAM(
        displayName = "Physical Examination",
        shortName = "PE",
        icon = Icons.Default.PersonSearch,
        ghostPrompt = "General appearance, vitals, HEENT, neck, lungs, cardiovascular, abdomen, extremities, neuro...",
        order = 3
    ),
    ASSESSMENT(
        displayName = "Assessment",
        shortName = "A",
        icon = Icons.Default.Psychology,
        ghostPrompt = "Primary diagnosis, differential diagnoses, clinical reasoning based on findings...",
        order = 4
    ),
    PLAN(
        displayName = "Plan",
        shortName = "P",
        icon = Icons.Default.ListAlt,
        ghostPrompt = "Workup (labs, imaging), medications, therapies, patient education, disposition, follow-up...",
        order = 5
    );
    
    companion object {
        /**
         * Get the next logical section after the current one.
         * Returns null if at the last section.
         */
        fun getNextSection(current: NoteSection): NoteSection? {
            return entries.find { it.order == current.order + 1 }
        }
        
        /**
         * Detect section from text content using keyword heuristics.
         * This is a simple implementation - production would use ML.
         */
        fun detectFromText(text: String): NoteSection? {
            val lowerText = text.lowercase()
            return when {
                lowerText.contains("onset") || lowerText.contains("began") || 
                lowerText.contains("started") || lowerText.contains("chief complaint") -> HPI
                
                lowerText.contains("denies") || lowerText.contains("no fever") ||
                lowerText.contains("no chest pain") || lowerText.contains("review of systems") -> ROS
                
                lowerText.contains("on exam") || lowerText.contains("physical exam") ||
                lowerText.contains("auscultation") || lowerText.contains("palpation") -> PHYSICAL_EXAM
                
                lowerText.contains("assessment") || lowerText.contains("diagnosis") ||
                lowerText.contains("differential") || lowerText.contains("likely") -> ASSESSMENT
                
                lowerText.contains("plan") || lowerText.contains("will order") ||
                lowerText.contains("start") || lowerText.contains("follow up") -> PLAN
                
                else -> null
            }
        }
    }
}

/**
 * Section Navigation Bar
 * 
 * Displays clinical note sections as a horizontal bar.
 * Features:
 * - Current section highlighting
 * - Next section "nudge" animation when typing pauses
 * - Quick navigation without forcing workflow
 */
@Composable
fun SectionNavigationBar(
    currentSection: NoteSection,
    onSectionSelected: (NoteSection) -> Unit,
    showNextSectionNudge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val nextSection = NoteSection.getNextSection(currentSection)
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                RoundedCornerShape(12.dp)
            )
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        NoteSection.entries.forEach { section ->
            val isSelected = section == currentSection
            val isNextNudge = showNextSectionNudge && section == nextSection
            
            SectionChip(
                section = section,
                isSelected = isSelected,
                isNudging = isNextNudge,
                onClick = { onSectionSelected(section) }
            )
        }
    }
}

@Composable
private fun SectionChip(
    section: NoteSection,
    isSelected: Boolean,
    isNudging: Boolean,
    onClick: () -> Unit
) {
    // Nudge animation - subtle pulse to draw attention
    val infiniteTransition = rememberInfiniteTransition(label = "nudge")
    val nudgeAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nudgeAlpha"
    )
    
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isNudging -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = nudgeAlpha)
            else -> Color.Transparent
        },
        label = "chipBackground"
    )
    
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isNudging -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    
    Surface(
        modifier = Modifier
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = section.icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = contentColor
            )
            Text(
                text = section.shortName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = contentColor
            )
        }
    }
}

/**
 * Ghost Prompt Text
 * 
 * Faint placeholder text that guides documentation without forcing structure.
 * Fades out as the user begins typing in a section.
 */
@Composable
fun GhostPromptText(
    section: NoteSection,
    currentText: String,
    modifier: Modifier = Modifier
) {
    // Fade out as user types
    val alpha = if (currentText.isEmpty()) 0.4f else 0f
    
    Text(
        text = section.ghostPrompt,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
        modifier = modifier.alpha(alpha)
    )
}

/**
 * Composable that manages section detection and nudging.
 * 
 * Tracks typing activity and triggers next-section nudge
 * after a pause (default 2 seconds).
 */
@Composable
fun rememberSectionNudgeState(
    currentText: String,
    nudgeDelayMs: Long = 2000L
): Boolean {
    var showNudge by remember { mutableStateOf(false) }
    var lastTextLength by remember { mutableIntStateOf(0) }
    
    LaunchedEffect(currentText) {
        // Only consider nudging if user has typed substantial content
        if (currentText.length > 20 && currentText.length != lastTextLength) {
            lastTextLength = currentText.length
            showNudge = false
            
            // Wait for pause in typing
            delay(nudgeDelayMs)
            
            // If we got here, user paused - show nudge
            showNudge = true
        }
    }
    
    return showNudge
}
