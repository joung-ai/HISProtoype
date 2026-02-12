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
 * Canvas tool mode
 */
enum class CanvasToolMode {
    Draw,       // Normal drawing
    Erase,      // Erase strokes
    Select,     // Lasso selection
    Pan,        // Pan/move canvas
    Text        // Add text box
}

/**
 * Recognized shape types
 */
enum class ShapeType {
    Circle,
    Rectangle,
    Line,
    Triangle,
    Arrow,
    None
}

/**
 * Perfect geometric shape
 */
data class PerfectShape(
    val id: String = UUID.randomUUID().toString(),
    val type: ShapeType,
    val boundingBox: BoundingBox,
    val color: Color = InkColors.Black,
    val strokeWidth: Float = 4f,
    val timestamp: LocalDateTime = LocalDateTime.now(),
    val sourceStrokeIds: List<String> = emptyList()
)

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
 * Canvas Layer for organization
 */
data class CanvasLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Layer 1",
    val strokes: MutableList<InkStroke> = mutableListOf(),
    val shapes: MutableList<PerfectShape> = mutableListOf(),
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val opacity: Float = 1f
)

/**
 * Canvas document containing layers, strokes and recognized text
 */
data class CanvasDocument(
    val id: String = UUID.randomUUID().toString(),
    val layers: MutableList<CanvasLayer> = mutableListOf(CanvasLayer(name = "Default Layer")),
    val recognizedText: MutableList<RecognizedTextBlock> = mutableListOf(),
    val createdAt: LocalDateTime = LocalDateTime.now(),
    var modifiedAt: LocalDateTime = LocalDateTime.now(),
    var templateType: TemplateType = TemplateType.Blank,
    var currentLayerIndex: Int = 0
) {
    // Legacy compatibility - strokes from all layers
    val strokes: List<InkStroke>
        get() = layers.flatMap { it.strokes }

    val currentLayer: CanvasLayer
        get() = layers.getOrElse(currentLayerIndex) { layers.first() }

    fun addStroke(stroke: InkStroke) {
        currentLayer.strokes.add(stroke)
        modifiedAt = LocalDateTime.now()
    }

    fun addShape(shape: PerfectShape) {
        currentLayer.shapes.add(shape)
        modifiedAt = LocalDateTime.now()
    }

    fun removeStroke(strokeId: String) {
        layers.forEach { layer ->
            layer.strokes.removeAll { it.id == strokeId }
        }
        modifiedAt = LocalDateTime.now()
    }

    fun removeStrokesInBounds(bounds: BoundingBox) {
        layers.forEach { layer ->
            layer.strokes.removeAll { stroke ->
                val bbox = stroke.getBoundingBox()
                boundsOverlap(bbox, bounds)
            }
        }
        modifiedAt = LocalDateTime.now()
    }

    fun undoLastStroke(): InkStroke? {
        val stroke = currentLayer.strokes.lastOrNull()
        if (stroke != null) {
            currentLayer.strokes.removeAt(currentLayer.strokes.lastIndex)
            modifiedAt = LocalDateTime.now()
        }
        return stroke
    }

    fun clear() {
        currentLayer.strokes.clear()
        currentLayer.shapes.clear()
        recognizedText.clear()
        modifiedAt = LocalDateTime.now()
    }

    fun addLayer(name: String): CanvasLayer {
        val layer = CanvasLayer(name = name)
        layers.add(layer)
        return layer
    }

    fun removeLayer(layerId: String) {
        if (layers.size > 1) {
            layers.removeAll { it.id == layerId }
            if (currentLayerIndex >= layers.size) {
                currentLayerIndex = layers.size - 1
            }
        }
    }

    private fun boundsOverlap(a: BoundingBox, b: BoundingBox): Boolean {
        return !(a.right < b.left || a.left > b.right || a.bottom < b.top || a.top > b.bottom)
    }
}

/**
 * Canvas template types
 */
enum class TemplateType {
    Blank,
    SOAPNote,
    PhysicalExam,
    AnatomyDiagram,
    VitalSigns,
    ProgressNote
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
