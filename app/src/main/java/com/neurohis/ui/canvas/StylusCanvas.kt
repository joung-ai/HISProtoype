package com.neurohis.ui.canvas

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.neurohis.ui.theme.InkColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Rendering mode for the canvas.
 */
enum class CanvasRenderMode {
    /** Compose Canvas rendering (legacy, 8-35ms latency) */
    Compose,
    /** Native OpenGL ES rendering (sub-10ms latency) */
    Native,
    /** Automatic: try native first, fallback to Compose */
    Auto
}

/**
 * Enhanced High-Performance Stylus Canvas
 *
 * FEATURES:
 * - Dual rendering modes: Native (sub-10ms) or Compose (fallback)
 * - Eraser tool with stroke deletion
 * - Zoom & Pan with pinch gestures
 * - Shape rendering (circles, rectangles, lines, arrows)
 * - Layer support with visibility
 * - Palm rejection using tool type detection
 * - Pressure sensitivity support
 * - Lift-off delay for "invisible conversion"
 *
 * NATIVE RENDERING (renderMode = Native):
 * - OpenGL ES 3.0 front-buffer rendering
 * - Direct MotionEvent handling in C++
 * - Kalman filter motion prediction
 * - Sub-10ms touch-to-photon latency
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StylusCanvas(
    document: CanvasDocument,
    toolMode: CanvasToolMode = CanvasToolMode.Draw,
    inkColor: Color = InkColors.Black,
    strokeWidth: Float = 4f,
    eraserWidth: Float = 20f,
    palmRejectionEnabled: Boolean = true,
    zoomLevel: Float = 1f,
    panOffset: Offset = Offset.Zero,
    onStrokeCompleted: (InkStroke) -> Unit = {},
    onRecognitionRequest: (List<InkStroke>) -> Unit = {},
    onErase: (BoundingBox) -> Unit = {},
    onZoomChanged: (Float) -> Unit = {},
    onPanChanged: (Offset) -> Unit = {},
    liftOffDelayMs: Long = 800L,
    isLocked: Boolean = false,
    lockedMessage: String = "Transmitted - Read Only",
    renderMode: CanvasRenderMode = CanvasRenderMode.Compose,
    onNativeCanvasReady: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Determine actual render mode
    val actualRenderMode = remember(renderMode) {
        when (renderMode) {
            CanvasRenderMode.Native -> CanvasRenderMode.Native
            CanvasRenderMode.Compose -> CanvasRenderMode.Compose
            CanvasRenderMode.Auto -> {
                // Try native, fallback to Compose if not available
                if (NativeCanvas.isNativeAvailable()) {
                    CanvasRenderMode.Native
                } else {
                    CanvasRenderMode.Compose
                }
            }
        }
    }

    // Use native or Compose rendering based on mode
    if (actualRenderMode == CanvasRenderMode.Native && !isLocked) {
        NativeStylusCanvas(
            inkColor = inkColor,
            strokeWidth = strokeWidth,
            onStrokeCompleted = onStrokeCompleted,
            onNativeCanvasReady = onNativeCanvasReady,
            modifier = modifier
        )
    } else {
        ComposeStylusCanvas(
            document = document,
            toolMode = toolMode,
            inkColor = inkColor,
            strokeWidth = strokeWidth,
            eraserWidth = eraserWidth,
            palmRejectionEnabled = palmRejectionEnabled,
            zoomLevel = zoomLevel,
            panOffset = panOffset,
            onStrokeCompleted = onStrokeCompleted,
            onRecognitionRequest = onRecognitionRequest,
            onErase = onErase,
            onZoomChanged = onZoomChanged,
            onPanChanged = onPanChanged,
            liftOffDelayMs = liftOffDelayMs,
            isLocked = isLocked,
            lockedMessage = lockedMessage,
            modifier = modifier
        )
    }
}

/**
 * Native OpenGL ES canvas for sub-10ms latency rendering.
 */
@Composable
private fun NativeStylusCanvas(
    inkColor: Color,
    strokeWidth: Float,
    onStrokeCompleted: (InkStroke) -> Unit,
    onNativeCanvasReady: ((Long) -> Unit)?,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            NativeCanvasSurfaceView(context).apply {
                setStrokeColor(inkColor)
                setStrokeWidth(strokeWidth)

                onCanvasReady = { handle ->
                    onNativeCanvasReady?.invoke(handle)
                }

                this.onStrokeCompleted = {
                    // When a stroke is completed in native, create an InkStroke for ML Kit
                    // The actual points are stored in native memory
                    val stroke = InkStroke(
                        points = emptyList(), // Points are in native layer
                        color = inkColor,
                        strokeWidth = strokeWidth,
                        toolType = ToolType.Stylus
                    )
                    onStrokeCompleted(stroke)
                }
            }
        },
        update = { view ->
            view.setStrokeColor(inkColor)
            view.setStrokeWidth(strokeWidth)
        },
        modifier = modifier
            .fillMaxSize()
            .background(Color.White, RoundedCornerShape(12.dp))
    )
}

/**
 * Compose Canvas rendering — rewritten for reliable touch detection.
 * Uses stable pointerInput API instead of experimental pointerInteropFilter.
 */
@Composable
private fun ComposeStylusCanvas(
    document: CanvasDocument,
    toolMode: CanvasToolMode,
    inkColor: Color,
    strokeWidth: Float,
    eraserWidth: Float,
    palmRejectionEnabled: Boolean,
    zoomLevel: Float,
    panOffset: Offset,
    onStrokeCompleted: (InkStroke) -> Unit,
    onRecognitionRequest: (List<InkStroke>) -> Unit,
    onErase: (BoundingBox) -> Unit,
    onZoomChanged: (Float) -> Unit,
    onPanChanged: (Offset) -> Unit,
    liftOffDelayMs: Long,
    isLocked: Boolean,
    lockedMessage: String,
    modifier: Modifier
) {
    val scope = rememberCoroutineScope()
    
    // Current stroke being drawn
    var currentPoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var isDrawing by remember { mutableStateOf(false) }
    
    // Recognition delay job
    var recognitionJob by remember { mutableStateOf<Job?>(null) }
    
    // Strokes pending recognition
    var pendingStrokes by remember { mutableStateOf<List<InkStroke>>(emptyList()) }
    
    // Completed strokes count (for visual feedback)
    var completedStrokeCount by remember { mutableStateOf(0) }
    
    // Ghost text (recognized but not confirmed)
    var ghostText by remember { mutableStateOf<String?>(null) }
    var ghostTextPosition by remember { mutableStateOf(Offset.Zero) }
    
    val density = LocalDensity.current.density
    
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White, RoundedCornerShape(12.dp))
                .pointerInput(isLocked, toolMode) {
                    if (isLocked) return@pointerInput
                    
                    awaitPointerEventScope {
                        while (true) {
                            // Wait for first finger/stylus down
                            val downEvent = awaitPointerEvent()
                            val down = downEvent.changes.firstOrNull() ?: continue
                            
                            if (!down.pressed) continue
                            
                            // Start drawing
                            isDrawing = true
                            recognitionJob?.cancel()
                            
                            val startPoint = StrokePoint(
                                x = down.position.x,
                                y = down.position.y,
                                pressure = down.pressure,
                                timestamp = System.currentTimeMillis()
                            )
                            currentPoints = listOf(startPoint)
                            down.consume()
                            
                            // Track drag (MOVE events)
                            var lastPosition = down.position
                            while (true) {
                                val moveEvent = awaitPointerEvent()
                                val change = moveEvent.changes.firstOrNull() ?: break
                                
                                if (!change.pressed) {
                                    // Finger/stylus lifted — complete the stroke
                                    change.consume()
                                    
                                    if (currentPoints.size >= 2) {
                                        when (toolMode) {
                                            CanvasToolMode.Draw -> {
                                                val stroke = InkStroke(
                                                    points = currentPoints,
                                                    color = inkColor,
                                                    strokeWidth = strokeWidth,
                                                    toolType = ToolType.Finger
                                                )
                                                
                                                android.util.Log.d("StylusCanvas", "Stroke completed: ${currentPoints.size} points")
                                                
                                                // Notify ViewModel (which adds to document)
                                                onStrokeCompleted(stroke)
                                                completedStrokeCount++
                                                
                                                // Add to pending for recognition
                                                pendingStrokes = pendingStrokes + stroke
                                                
                                                // Schedule recognition after lift-off delay
                                                recognitionJob?.cancel()
                                                recognitionJob = scope.launch {
                                                    delay(liftOffDelayMs)
                                                    if (pendingStrokes.isNotEmpty()) {
                                                        android.util.Log.d("StylusCanvas", "Triggering recognition for ${pendingStrokes.size} pending strokes")
                                                        onRecognitionRequest(pendingStrokes)
                                                        val bbox = pendingStrokes.last().getBoundingBox()
                                                        ghostTextPosition = Offset(bbox.left, bbox.top - 30f)
                                                        pendingStrokes = emptyList()
                                                    }
                                                }
                                            }
                                            
                                            CanvasToolMode.Erase -> {
                                                val points = currentPoints.map { Offset(it.x, it.y) }
                                                val minX = points.minOf { it.x } - eraserWidth / 2
                                                val maxX = points.maxOf { it.x } + eraserWidth / 2
                                                val minY = points.minOf { it.y } - eraserWidth / 2
                                                val maxY = points.maxOf { it.y } + eraserWidth / 2
                                                onErase(BoundingBox(minX, minY, maxX, maxY))
                                            }
                                            
                                            else -> {}
                                        }
                                    }
                                    
                                    currentPoints = emptyList()
                                    isDrawing = false
                                    break
                                }
                                
                                // Still pressed — add point
                                val movePoint = StrokePoint(
                                    x = change.position.x,
                                    y = change.position.y,
                                    pressure = change.pressure,
                                    timestamp = System.currentTimeMillis()
                                )
                                currentPoints = currentPoints + movePoint
                                lastPosition = change.position
                                change.consume()
                            }
                        }
                    }
                }
        ) {
            // Apply zoom and pan transformations
            translate(left = panOffset.x, top = panOffset.y) {
                scale(scale = zoomLevel, pivot = center) {
                    // Draw all layers
                    document.layers.forEach { layer ->
                        if (layer.isVisible) {
                            // Draw strokes in layer
                            layer.strokes.forEach { stroke ->
                                drawStroke(stroke, layer.opacity)
                            }

                            // Draw perfect shapes in layer
                            layer.shapes.forEach { shape ->
                                drawPerfectShape(shape, layer.opacity)
                            }
                        }
                    }

                    // Draw current stroke being drawn
                    if (currentPoints.size > 1) {
                        when (toolMode) {
                            CanvasToolMode.Draw -> {
                                val path = Path().apply {
                                    moveTo(currentPoints.first().x, currentPoints.first().y)
                                    currentPoints.drop(1).forEach { point ->
                                        lineTo(point.x, point.y)
                                    }
                                }

                                drawPath(
                                    path = path,
                                    color = inkColor,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                            CanvasToolMode.Erase -> {
                                // Draw eraser cursor
                                currentPoints.forEach { point ->
                                    drawCircle(
                                        color = Color(0x40FF0000), // Semi-transparent red
                                        radius = eraserWidth / 2,
                                        center = Offset(point.x, point.y)
                                    )
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
        
        // Ghost text overlay
        ghostText?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = InkColors.Ghost,
                modifier = Modifier
                    .offset(
                        x = (ghostTextPosition.x / density).dp,
                        y = (ghostTextPosition.y / density).dp
                    )
            )
        }
    }
}

/**
 * Extension function to draw a stroke on canvas
 */
private fun DrawScope.drawStroke(stroke: InkStroke, opacity: Float = 1f) {
    if (stroke.points.size < 2) return

    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x, first.y)

        stroke.points.drop(1).forEach { point ->
            lineTo(point.x, point.y)
        }
    }

    // Apply pressure sensitivity to stroke width
    val avgPressure = stroke.points.map { it.pressure }.average().toFloat()
    val adjustedWidth = stroke.strokeWidth * (0.5f + avgPressure * 0.5f)

    drawPath(
        path = path,
        color = stroke.color.copy(alpha = stroke.color.alpha * opacity),
        style = Stroke(
            width = adjustedWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/**
 * Extension function to draw perfect shapes
 */
private fun DrawScope.drawPerfectShape(shape: PerfectShape, opacity: Float = 1f) {
    val bbox = shape.boundingBox
    val color = shape.color.copy(alpha = shape.color.alpha * opacity)
    val strokeStyle = Stroke(
        width = shape.strokeWidth,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )

    when (shape.type) {
        ShapeType.Circle -> {
            val center = Offset(bbox.centerX, bbox.centerY)
            val radius = minOf(bbox.width, bbox.height) / 2
            drawCircle(
                color = color,
                radius = radius,
                center = center,
                style = strokeStyle
            )
        }

        ShapeType.Rectangle -> {
            drawRect(
                color = color,
                topLeft = Offset(bbox.left, bbox.top),
                size = androidx.compose.ui.geometry.Size(bbox.width, bbox.height),
                style = strokeStyle
            )
        }

        ShapeType.Line -> {
            drawLine(
                color = color,
                start = Offset(bbox.left, bbox.top),
                end = Offset(bbox.right, bbox.bottom),
                strokeWidth = shape.strokeWidth,
                cap = StrokeCap.Round
            )
        }

        ShapeType.Triangle -> {
            val path = Path().apply {
                // Top point
                moveTo(bbox.centerX, bbox.top)
                // Bottom right
                lineTo(bbox.right, bbox.bottom)
                // Bottom left
                lineTo(bbox.left, bbox.bottom)
                // Close path
                close()
            }
            drawPath(path, color, style = strokeStyle)
        }

        ShapeType.Arrow -> {
            val path = Path().apply {
                // Main line
                moveTo(bbox.left, bbox.centerY)
                lineTo(bbox.right - 30f, bbox.centerY)

                // Arrowhead
                moveTo(bbox.right, bbox.centerY)
                lineTo(bbox.right - 30f, bbox.centerY - 15f)
                moveTo(bbox.right, bbox.centerY)
                lineTo(bbox.right - 30f, bbox.centerY + 15f)
            }
            drawPath(path, color, style = strokeStyle)
        }

        ShapeType.None -> {}
    }
}
