package com.neurohis.ui.cockpit.panels

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.InkColors
import com.neurohis.ui.documentation.*

/**
 * Panel 2: The Infinite Canvas
 * 
 * Rich-text and vector-ink canvas for clinical documentation.
 * Features:
 * - Hybrid input (typing + handwriting)
 * - Section-aware ghost prompts
 * - Real-time structure tagging from free text (Phase 3)
 */
@Composable
fun InfiniteCanvasPanel(
    patientName: String,
    chiefComplaint: String,
    module: String,
    modifier: Modifier = Modifier
) {
    // Single ink color - Black only (sterile clinical aesthetic)
    val inkColor = InkColors.Black
    var strokeWidth by remember { mutableFloatStateOf(3f) }
    var isTypingMode by remember { mutableStateOf(false) }
    
    // Documentation State
    var currentSection by remember { mutableStateOf(NoteSection.HPI) }
    
    // Ink strokes storage
    val strokes = remember { mutableStateListOf<InkStroke>() }
    var currentPath by remember { mutableStateOf<MutableList<Offset>>(mutableListOf()) }
    
    // Recognized text (simulated - will be replaced with ML Kit)
    var recognizedText by remember { mutableStateOf("") }
    
    // Structure Tags (Phase 3)
    var structureTags by remember { mutableStateOf<List<StructureTag>>(emptyList()) }
    
    // Analyze text whenever it changes
    LaunchedEffect(recognizedText) {
        if (recognizedText.length > 5) {
            // In a real app, run this on a background thread
            structureTags = TextAnalyzer.analyze(recognizedText)
        } else {
            structureTags = emptyList()
        }
    }
    
    // Nudge detection logic
    val showNudge = rememberSectionNudgeState(currentText = recognizedText)
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header with patient context
        CanvasHeader(patientName = patientName, module = module)
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Toolbar (simplified - no color selector)
        CanvasToolbar(
            isTypingMode = isTypingMode,
            onTypingModeToggle = { isTypingMode = !isTypingMode },
            onClear = { 
                strokes.clear()
                recognizedText = ""
            },
            onUndo = { 
                if (strokes.isNotEmpty()) {
                    strokes.removeAt(strokes.lastIndex)
                }
            }
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Section Navigation Bar
        SectionNavigationBar(
            currentSection = currentSection,
            onSectionSelected = { currentSection = it },
            showNextSectionNudge = showNudge
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Main Canvas Area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Canvas Content
                Box(modifier = Modifier.weight(1f)) {
                    if (isTypingMode) {
                        TypedDocumentationArea(
                            initialText = recognizedText,
                            onTextChange = { recognizedText = it },
                            currentSection = currentSection
                        )
                    } else {
                        InkCanvas(
                            strokes = strokes,
                            currentPath = currentPath,
                            currentColor = inkColor,
                            strokeWidth = strokeWidth,
                            onStrokeStart = { offset ->
                                currentPath = mutableListOf(offset)
                            },
                            onStrokeDrag = { offset ->
                                currentPath = (currentPath + offset).toMutableList()
                            },
                            onStrokeEnd = {
                                if (currentPath.isNotEmpty()) {
                                    strokes.add(
                                        InkStroke(
                                            points = currentPath.toList(),
                                            color = inkColor,
                                            width = strokeWidth
                                        )
                                    )
                                    currentPath = mutableListOf()
                                    
                                    // Simulate recognition after lift-off
                                    if (strokes.size == 5) {
                                        recognizedText = "Patient denies chest pain but has BP 145/90"
                                    }
                                }
                            }
                        )
                        
                        if (recognizedText.isNotEmpty()) {
                            RecognizedTextOverlay(text = recognizedText)
                        }
                    }
                }
                
                // Structure Tags Display (Phase 3)
                if (structureTags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        structureTags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tag.category.color.copy(alpha = 0.1f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, tag.category.color.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = tag.category.color,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tag.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tag.category.color,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasHeader(patientName: String, module: String) {
    val noteTitle = when(module) {
        "Inpatient" -> "Daily Rounds Note"
        "Outpatient" -> "SOAP Visit Note"
        "Laboratory" -> "Pathology Report"
        else -> "Clinical Note"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = noteTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = patientName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        
        // Sign Note Button
        FilledTonalButton(
            onClick = { /* Sign note action */ },
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Icon(
                imageVector = Icons.Default.Draw,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Note")
        }
    }
}

@Composable
private fun CanvasToolbar(
    isTypingMode: Boolean,
    onTypingModeToggle: () -> Unit,
    onClear: () -> Unit,
    onUndo: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode Toggle
            SegmentedButton(
                isTypingMode = isTypingMode,
                onToggle = onTypingModeToggle
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Actions
            IconButton(onClick = onUndo) {
                Icon(
                    imageVector = Icons.Default.Undo,
                    contentDescription = "Undo",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            
            IconButton(onClick = onClear) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Clear",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun SegmentedButton(
    isTypingMode: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(8.dp)
            )
            .padding(4.dp)
    ) {
        IconButton(
            onClick = { if (isTypingMode) onToggle() },
            modifier = Modifier
                .background(
                    if (!isTypingMode) MaterialTheme.colorScheme.primary
                    else Color.Transparent,
                    MaterialTheme.shapes.small
                )
                .size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Stylus",
                tint = if (!isTypingMode) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
        
        IconButton(
            onClick = { if (!isTypingMode) onToggle() },
            modifier = Modifier
                .background(
                    if (isTypingMode) MaterialTheme.colorScheme.primary
                    else Color.Transparent,
                    MaterialTheme.shapes.small
                )
                .size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Keyboard,
                contentDescription = "Keyboard",
                tint = if (isTypingMode) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ColorPalette(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit
) {
    val colors = listOf(
        InkColors.Black,
        InkColors.Blue,
        InkColors.Red,
        InkColors.Green
    )
    
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(color, RoundedCornerShape(6.dp))
                    .then(
                        if (color == selectedColor) {
                            Modifier.padding(2.dp)
                        } else Modifier
                    )
            ) {
                IconButton(
                    onClick = { onColorSelected(color) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (color == selectedColor) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InkCanvas(
    strokes: List<InkStroke>,
    currentPath: List<Offset>,
    currentColor: Color,
    strokeWidth: Float,
    onStrokeStart: (Offset) -> Unit,
    onStrokeDrag: (Offset) -> Unit,
    onStrokeEnd: () -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> onStrokeStart(offset) },
                    onDrag = { change, _ ->
                        change.consume()
                        onStrokeDrag(change.position)
                    },
                    onDragEnd = { onStrokeEnd() }
                )
            }
    ) {
        // Draw existing strokes
        strokes.forEach { stroke ->
            if (stroke.points.size > 1) {
                val path = Path().apply {
                    moveTo(stroke.points.first().x, stroke.points.first().y)
                    stroke.points.drop(1).forEach { point ->
                        lineTo(point.x, point.y)
                    }
                }
                drawPath(
                    path = path,
                    color = stroke.color,
                    style = Stroke(
                        width = stroke.width,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
        
        // Draw current stroke
        if (currentPath.size > 1) {
            val path = Path().apply {
                moveTo(currentPath.first().x, currentPath.first().y)
                currentPath.drop(1).forEach { point ->
                    lineTo(point.x, point.y)
                }
            }
            drawPath(
                path = path,
                color = currentColor,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
private fun TypedDocumentationArea(
    initialText: String,
    onTextChange: (String) -> Unit,
    currentSection: NoteSection
) {
    var text by remember { mutableStateOf(initialText) }
    
    Box(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = text,
            onValueChange = { 
                text = it
                onTextChange(it)
            },
            modifier = Modifier
                .fillMaxSize(),
            // Empty placeholder to avoid conflict with GhostPrompt
            placeholder = null,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        )
        
        // Ghost Prompt Overlay
        GhostPromptText(
            section = currentSection,
            currentText = text,
            modifier = Modifier
                .padding(start = 16.dp, top = 16.dp)
        )
    }
}

@Composable
private fun RecognizedTextOverlay(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = InkColors.Ghost
        )
    }
}

// Data class for ink strokes
data class InkStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)
