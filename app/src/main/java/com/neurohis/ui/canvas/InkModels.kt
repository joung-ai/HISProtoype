package com.neurohis.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.neurohis.ui.theme.InkColors
import java.time.LocalDateTime
import java.util.UUID

/**
 * Ink Stroke Data Model
 * 
 * Represents a single stroke on the canvas with full fidelity
 * for medico-legal auditing and replay.
 */
data class InkStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<StrokePoint>,
    val color: Color = InkColors.Black,
    val strokeWidth: Float = 4f,
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val toolType: ToolType = ToolType.Stylus
) {
    /**
     * Convert to simplified offset list for drawing
     */
    fun toOffsets(): List<Offset> = points.map { Offset(it.x, it.y) }
    
    /**
     * Calculate bounding box
     */
    fun getBoundingBox(): BoundingBox {
        if (points.isEmpty()) return BoundingBox(0f, 0f, 0f, 0f)
        
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        
        return BoundingBox(minX, minY, maxX, maxY)
    }
}

/**
 * Individual point in a stroke with pressure and tilt data
 */
data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float = 1f,      // 0.0 to 1.0
    val tiltX: Float = 0f,         // Radians
    val tiltY: Float = 0f,         // Radians
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Bounding box for selection and recognition
 */
data class BoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = left + width / 2
    val centerY: Float get() = top + height / 2
}

/**
 * Type of input tool
 */
enum class ToolType {
    Stylus,
    Finger,
    Mouse
}

/**
 * Recognition result from ML Kit
 */
data class RecognitionResult(
    val strokeIds: List<String>,      // Which strokes were recognized
    val candidates: List<String>,      // Recognition candidates (best first)
    val confidence: Float,             // 0.0 to 1.0
    val boundingBox: BoundingBox
)

/**
 * Canvas document containing strokes and recognized text
 */
data class CanvasDocument(
    val id: String = UUID.randomUUID().toString(),
    val strokes: MutableList<InkStroke> = mutableListOf(),
    val recognizedText: MutableList<RecognizedTextBlock> = mutableListOf(),
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val modifiedAt: LocalDateTime = LocalDateTime.now()
) {
    fun addStroke(stroke: InkStroke) {
        strokes.add(stroke)
    }
    
    fun removeStroke(strokeId: String) {
        strokes.removeAll { it.id == strokeId }
    }
    
    fun undoLastStroke(): InkStroke? {
        return if (strokes.isNotEmpty()) {
            strokes.removeAt(strokes.lastIndex)
        } else null
    }
    
    fun clear() {
        strokes.clear()
        recognizedText.clear()
    }
}

/**
 * Block of recognized text with position
 */
data class RecognizedTextBlock(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val boundingBox: BoundingBox,
    val sourceStrokeIds: List<String>,
    val confidence: Float,
    val timestamp: LocalDateTime = LocalDateTime.now()
)
