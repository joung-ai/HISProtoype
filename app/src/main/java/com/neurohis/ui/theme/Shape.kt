package com.neurohis.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * NeuroHIS Clinical Shapes
 * 
 * Optimized for a professional, sterile, and precise look.
 * Reduced corner radiuses compared to standard Material 3 to avoid "cartoony" feel.
 */
val ClinicalShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),  // Tags, badges
    small = RoundedCornerShape(4.dp),       // Buttons, text fields
    medium = RoundedCornerShape(6.dp),      // Cards, dialogs
    large = RoundedCornerShape(8.dp),       // Modal drawers, large containers
    extraLarge = RoundedCornerShape(12.dp)  // Bottom sheets
)
