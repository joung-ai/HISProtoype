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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.InkColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * High-Performance Stylus Canvas
 * 
 * Features:
 * - <20ms latency input handling via MotionEvent interop
 * - Palm rejection using tool type detection
 * - Pressure sensitivity support
 * - Lift-off delay for "invisible conversion"
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StylusCanvas(
    document: CanvasDocument,
    inkColor: Color = InkColors.Black,
    strokeWidth: Float = 4f,
    palmRejectionEnabled: Boolean = true,
    onStrokeCompleted: (InkStroke) -> Unit = {},
    onRecognitionRequest: (List<InkStroke>) -> Unit = {},
    liftOffDelayMs: Long = 800L,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    
    // Current stroke being drawn
    var currentPoints by remember { mutableStateOf<List<StrokePoint>>(emptyList()) }
    var isDrawing by remember { mutableStateOf(false) }
    
    // Recognition delay job
    var recognitionJob by remember { mutableStateOf<Job?>(null) }
    
    // Strokes pending recognition
    var pendingStrokes by remember { mutableStateOf<List<InkStroke>>(emptyList()) }
    
    // Ghost text (recognized but not confirmed)
    var ghostText by remember { mutableStateOf<String?>(null) }
    var ghostTextPosition by remember { mutableStateOf(Offset.Zero) }
    
    val density = LocalDensity.current.density
    
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White, RoundedCornerShape(12.dp))
                .pointerInteropFilter { event ->
                    // Palm rejection: only accept stylus input when enabled
                    if (palmRejectionEnabled && event.getToolType(0) == MotionEvent.TOOL_TYPE_FINGER) {
                        return@pointerInteropFilter false
                    }
                    
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            isDrawing = true
                            recognitionJob?.cancel()
                            
                            val point = StrokePoint(
                                x = event.x,
                                y = event.y,
                                pressure = event.pressure,
                                tiltX = event.getAxisValue(MotionEvent.AXIS_TILT),
                                tiltY = event.getAxisValue(MotionEvent.AXIS_ORIENTATION),
                                timestamp = event.eventTime
                            )
                            currentPoints = listOf(point)
                            true
                        }
                        
                        MotionEvent.ACTION_MOVE -> {
                            if (isDrawing) {
                                // Handle historical events for smoother strokes
                                val newPoints = mutableListOf<StrokePoint>()
                                
                                for (i in 0 until event.historySize) {
                                    newPoints.add(
                                        StrokePoint(
                                            x = event.getHistoricalX(i),
                                            y = event.getHistoricalY(i),
                                            pressure = event.getHistoricalPressure(i),
                                            timestamp = event.getHistoricalEventTime(i)
                                        )
                                    )
                                }
                                
                                // Add current point
                                newPoints.add(
                                    StrokePoint(
                                        x = event.x,
                                        y = event.y,
                                        pressure = event.pressure,
                                        tiltX = event.getAxisValue(MotionEvent.AXIS_TILT),
                                        tiltY = event.getAxisValue(MotionEvent.AXIS_ORIENTATION),
                                        timestamp = event.eventTime
                                    )
                                )
                                
                                currentPoints = currentPoints + newPoints
                            }
                            true
                        }
                        
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            if (isDrawing && currentPoints.isNotEmpty()) {
                                // Create completed stroke
                                val stroke = InkStroke(
                                    points = currentPoints,
                                    color = inkColor,
                                    strokeWidth = strokeWidth,
                                    toolType = when (event.getToolType(0)) {
                                        MotionEvent.TOOL_TYPE_STYLUS -> ToolType.Stylus
                                        MotionEvent.TOOL_TYPE_FINGER -> ToolType.Finger
                                        else -> ToolType.Mouse
                                    }
                                )
                                
                                // Add to document
                                document.addStroke(stroke)
                                onStrokeCompleted(stroke)
                                
                                // Add to pending for recognition
                                pendingStrokes = pendingStrokes + stroke
                                
                                // Schedule recognition after lift-off delay
                                recognitionJob?.cancel()
                                recognitionJob = scope.launch {
                                    delay(liftOffDelayMs)
                                    if (pendingStrokes.isNotEmpty()) {
                                        onRecognitionRequest(pendingStrokes)
                                        // Store position for ghost text
                                        val bbox = pendingStrokes.last().getBoundingBox()
                                        ghostTextPosition = Offset(bbox.left, bbox.top - 30f)
                                        pendingStrokes = emptyList()
                                    }
                                }
                                
                                currentPoints = emptyList()
                            }
                            isDrawing = false
                            true
                        }
                        
                        else -> false
                    }
                }
        ) {
            // Draw completed strokes from document
            document.strokes.forEach { stroke ->
                drawStroke(stroke)
            }
            
            // Draw current stroke being drawn
            if (currentPoints.size > 1) {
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
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: InkStroke) {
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
        color = stroke.color,
        style = Stroke(
            width = adjustedWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}
