package com.neurohis.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Applies a glassmorphism effect with a subtle gradient background and border.
 */
fun Modifier.glassmorphism(
    shape: Shape = RoundedCornerShape(12.dp),
    stripeColor: Color = GlassWhite,
    borderColor: Color = GlassBorder
): Modifier = composed {
    this
        .clip(shape)
        .background(stripeColor)
        .border(1.dp, borderColor, shape)
}

/**
 * Applies a highly visible glass effect for cards on dark backgrounds.
 */
fun Modifier.highContrastGlass(
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier = composed {
    this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.15f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.3f),
                    Color.White.copy(alpha = 0.1f)
                )
            ),
            shape = shape
        )
}
