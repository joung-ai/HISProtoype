package com.neurohis.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream

/**
 * Signature Capture Component
 *
 * Provides a canvas for capturing handwritten signatures as fallback
 * when biometric authentication is not available.
 *
 * Features:
 * - Pressure-sensitive stroke rendering (if supported)
 * - Undo last stroke
 * - Clear all
 * - Export to Base64 PNG
 */
@Composable
fun SignatureCapture(
    onSignatureComplete: (SignatureBitmap) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    signerName: String = "",
    strokeColor: Color = Color(0xFF1A237E),
    strokeWidth: Float = 4f,
    minStrokesRequired: Int = 1
) {
    var strokes by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var hasMinimumSignature by remember { mutableStateOf(false) }

    // Update minimum signature check
    LaunchedEffect(strokes) {
        hasMinimumSignature = strokes.size >= minStrokesRequired &&
                              strokes.any { it.size > 5 } // At least one stroke with some length
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = "Sign Below",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        if (signerName.isNotEmpty()) {
            Text(
                text = "Signing as: $signerName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Signature canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(8.dp)
                )
                .background(
                    color = Color.White,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                currentStroke = listOf(offset)
                            },
                            onDrag = { change, _ ->
                                currentStroke = currentStroke + change.position
                            },
                            onDragEnd = {
                                if (currentStroke.isNotEmpty()) {
                                    strokes = strokes + listOf(currentStroke)
                                    currentStroke = emptyList()
                                }
                            },
                            onDragCancel = {
                                currentStroke = emptyList()
                            }
                        )
                    }
            ) {
                // Draw completed strokes
                strokes.forEach { stroke ->
                    if (stroke.size > 1) {
                        for (i in 0 until stroke.size - 1) {
                            drawLine(
                                color = strokeColor,
                                start = stroke[i],
                                end = stroke[i + 1],
                                strokeWidth = strokeWidth,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Draw current stroke
                if (currentStroke.size > 1) {
                    for (i in 0 until currentStroke.size - 1) {
                        drawLine(
                            color = strokeColor,
                            start = currentStroke[i],
                            end = currentStroke[i + 1],
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Draw signature line
                val lineY = size.height * 0.75f
                drawLine(
                    color = Color.LightGray,
                    start = Offset(40f, lineY),
                    end = Offset(size.width - 40f, lineY),
                    strokeWidth = 1f
                )
            }

            // "Sign here" hint if empty
            if (strokes.isEmpty() && currentStroke.isEmpty()) {
                Text(
                    text = "Sign here",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.LightGray,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Clear and Undo
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        strokes = emptyList()
                        currentStroke = emptyList()
                    },
                    enabled = strokes.isNotEmpty()
                ) {
                    Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear")
                }

                OutlinedButton(
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            strokes = strokes.dropLast(1)
                        }
                    },
                    enabled = strokes.isNotEmpty()
                ) {
                    Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo")
                }
            }

            // Cancel and Confirm
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onCancel) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        val bitmap = createSignatureBitmap(strokes, strokeColor, strokeWidth)
                        onSignatureComplete(bitmap)
                    },
                    enabled = hasMinimumSignature
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Confirm")
                }
            }
        }
    }
}

/**
 * Create bitmap from signature strokes
 */
private fun createSignatureBitmap(
    strokes: List<List<Offset>>,
    strokeColor: Color,
    strokeWidth: Float
): SignatureBitmap {
    val width = 600
    val height = 200

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // White background
    canvas.drawColor(android.graphics.Color.WHITE)

    // Draw strokes
    val paint = Paint().apply {
        color = strokeColor.toArgb()
        this.strokeWidth = strokeWidth * 2 // Scale up for bitmap
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }

    // Scale factor (canvas was 200dp height, bitmap is 200px)
    val scaleX = width / 400f  // Approximate canvas width
    val scaleY = height / 200f

    strokes.forEach { stroke ->
        if (stroke.size > 1) {
            val path = Path()
            path.moveTo(stroke[0].x * scaleX, stroke[0].y * scaleY)
            for (i in 1 until stroke.size) {
                path.lineTo(stroke[i].x * scaleX, stroke[i].y * scaleY)
            }
            canvas.drawPath(path, paint)
        }
    }

    // Convert to Base64
    val outputStream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
    val base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

    return SignatureBitmap(
        bitmap = bitmap,
        base64 = base64,
        width = width,
        height = height
    )
}

/**
 * Signature bitmap with Base64 encoding
 */
data class SignatureBitmap(
    val bitmap: Bitmap,
    val base64: String,
    val width: Int,
    val height: Int
)

/**
 * Signature Dialog wrapper
 */
@Composable
fun SignatureDialog(
    onSignatureComplete: (SignatureBitmap) -> Unit,
    onDismiss: () -> Unit,
    signerName: String = ""
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Handwritten Signature") },
        text = {
            SignatureCapture(
                onSignatureComplete = onSignatureComplete,
                onCancel = onDismiss,
                signerName = signerName
            )
        },
        confirmButton = { /* Handled in SignatureCapture */ },
        dismissButton = { /* Handled in SignatureCapture */ }
    )
}
