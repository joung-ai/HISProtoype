package com.neurohis.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Additional Clinical Colors for NeuroHIS
 */
object ClinicalColors {
    // Material design palette
    val Primary = Color(0xFF1976D2)
    val Secondary = Color(0xFF7B1FA2)
    val Tertiary = Color(0xFF00796B)

    // Status colors
    val Success = Color(0xFF4CAF50)
    val Warning = Color(0xFFFFA726)
    val Critical = Color(0xFFE53935)
    val High = Color(0xFFE65100)            // Orange - urgent
    val Moderate = Color(0xFFF9A825)        // Yellow - elevated
    val Info = Color(0xFF2196F3)

    // Background colors
    val CriticalBackground = Color(0xFFFFEBEE)
    val HighBackground = Color(0xFFFFF3E0)
    val ModerateBackground = Color(0xFFFFFDE7)
    val WarningBackground = Color(0xFFFFF8E1)
    val SuccessBackground = Color(0xFFE8F5E9)
    val InfoBackground = Color(0xFFE3F2FD)

    // Containers (for badges/chips)
    val SuccessContainer = Color(0xFFE8F5E9)
    val WarningContainer = Color(0xFFFFF3E0)
    val CriticalContainer = Color(0xFFFFEBEE)
    val HighContainer = Color(0xFFFFE0B2)
    val ModerateContainer = Color(0xFFFFF9C4)
    val InfoContainer = Color(0xFFE3F2FD)

    // On colors (text on containers)
    val OnCritical = Color(0xFFFFFFFF)
    val OnHigh = Color(0xFFFFFFFF)
    val OnModerate = Color(0xFF000000)
    val OnSuccess = Color(0xFFFFFFFF)
    val OnWarning = Color(0xFF000000)
    val OnInfo = Color(0xFFFFFFFF)

    // AI highlight
    val AiHighlight = Color(0xFF7C4DFF)
    val AiHighlightContainer = Color(0xFFEDE7F6)

    // Triage colors
    val TriageResuscitation = Color(0xFFD32F2F)
    val TriageEmergent = Color(0xFFF57C00)
    val TriageUrgent = Color(0xFFFBC02D)
    val TriageLessUrgent = Color(0xFF388E3C)
    val TriageNonUrgent = Color(0xFF1976D2)
}

/**
 * Vitals color coding
 */
object VitalsColors {
    val Temperature = Color(0xFFFF7043)
    val HeartRate = Color(0xFFEC407A)
    val BloodPressure = Color(0xFF5C6BC0)
    val RespiratoryRate = Color(0xFF26A69A)
    val OxygenSat = Color(0xFF42A5F5)
    
    // Status
    val Normal = Color(0xFF4CAF50)
    val Low = Color(0xFF2196F3)
    val High = Color(0xFFFFA726)
    val Critical = Color(0xFFE53935)
}

/**
 * Ink/Canvas colors
 */
object InkColors {
    val Black = Color(0xFF1A1A2E)
    val Blue = Color(0xFF1565C0)
    val Red = Color(0xFFD32F2F)
    val Green = Color(0xFF2E7D32)
    val Purple = Color(0xFF7B1FA2)
    
    // Ghost text (recognized text preview)
    val Ghost = Color(0xFF9E9E9E)
    
    // Highlight
    val Highlight = Color(0xFFFFEB3B).copy(alpha = 0.4f)
}
