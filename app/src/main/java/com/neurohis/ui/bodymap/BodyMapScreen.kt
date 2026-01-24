package com.neurohis.ui.bodymap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors

/**
 * Body Map Annotation Screen
 * 
 * Interactive body diagram for physical exam documentation:
 * - Front and back body views
 * - Tap to add annotations
 * - Annotation categories (pain, lesion, swelling, etc.)
 * - Notes for each annotation point
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyMapScreen(
    patientId: String = "demo",
    modifier: Modifier = Modifier
) {
    var annotations by remember { mutableStateOf(listOf<BodyAnnotation>()) }
    var selectedCategory by remember { mutableStateOf(AnnotationCategory.PAIN) }
    var showAnnotationDialog by remember { mutableStateOf(false) }
    var pendingAnnotation by remember { mutableStateOf<Offset?>(null) }
    var currentView by remember { mutableStateOf(BodyView.FRONT) }
    var selectedAnnotation by remember { mutableStateOf<BodyAnnotation?>(null) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Physical Exam - Body Map") },
                actions = {
                    IconButton(onClick = { 
                        currentView = if (currentView == BodyView.FRONT) BodyView.BACK else BodyView.FRONT 
                    }) {
                        Icon(Icons.Default.SwapHoriz, "Switch View")
                    }
                    IconButton(onClick = { annotations = emptyList() }) {
                        Icon(Icons.Default.Delete, "Clear All")
                    }
                }
            )
        }
    ) { padding ->
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Body Map Canvas
            Column(
                modifier = Modifier.weight(0.6f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // View Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilterChip(
                        selected = currentView == BodyView.FRONT,
                        onClick = { currentView = BodyView.FRONT },
                        label = { Text("Front") },
                        leadingIcon = if (currentView == BodyView.FRONT) {
                            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                        } else null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = currentView == BodyView.BACK,
                        onClick = { currentView = BodyView.BACK },
                        label = { Text("Back") },
                        leadingIcon = if (currentView == BodyView.BACK) {
                            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                        } else null
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Body Outline Canvas
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    tonalElevation = 1.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        BodyOutlineCanvas(
                            view = currentView,
                            annotations = annotations.filter { it.view == currentView },
                            selectedCategory = selectedCategory,
                            onTap = { offset ->
                                pendingAnnotation = offset
                                showAnnotationDialog = true
                            },
                            onAnnotationTap = { annotation ->
                                selectedAnnotation = annotation
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Category Selection
                Text(
                    text = "Annotation Type",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnnotationCategory.values().forEach { category ->
                        CategoryChip(
                            category = category,
                            isSelected = selectedCategory == category,
                            onClick = { selectedCategory = category }
                        )
                    }
                }
            }
            
            // Right: Annotations List
            Surface(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Findings (${annotations.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (annotations.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.TouchApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Tap on body map to add findings",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(annotations) { annotation ->
                                AnnotationCard(
                                    annotation = annotation,
                                    isSelected = selectedAnnotation == annotation,
                                    onClick = { selectedAnnotation = annotation },
                                    onDelete = { 
                                        annotations = annotations.filter { it.id != annotation.id }
                                        if (selectedAnnotation == annotation) selectedAnnotation = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    
    // Add Annotation Dialog
    if (showAnnotationDialog && pendingAnnotation != null) {
        AddAnnotationDialog(
            category = selectedCategory,
            onDismiss = { 
                showAnnotationDialog = false
                pendingAnnotation = null
            },
            onConfirm = { note ->
                val newAnnotation = BodyAnnotation(
                    id = System.currentTimeMillis().toString(),
                    view = currentView,
                    position = pendingAnnotation!!,
                    category = selectedCategory,
                    note = note
                )
                annotations = annotations + newAnnotation
                showAnnotationDialog = false
                pendingAnnotation = null
            }
        )
    }
}

@Composable
private fun BodyOutlineCanvas(
    view: BodyView,
    annotations: List<BodyAnnotation>,
    selectedCategory: AnnotationCategory,
    onTap: (Offset) -> Unit,
    onAnnotationTap: (BodyAnnotation) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    // Check if tapped on existing annotation
                    val tappedAnnotation = annotations.find { annotation ->
                        val distance = kotlin.math.sqrt(
                            (offset.x - annotation.position.x).let { it * it } +
                            (offset.y - annotation.position.y).let { it * it }
                        )
                        distance < 30f
                    }
                    
                    if (tappedAnnotation != null) {
                        onAnnotationTap(tappedAnnotation)
                    } else {
                        onTap(offset)
                    }
                }
            }
    ) {
        val centerX = size.width / 2
        val bodyHeight = size.height * 0.85f
        val bodyTop = size.height * 0.05f
        
        // Draw simplified body outline
        val outlineColor = Color.Gray.copy(alpha = 0.5f)
        val strokeWidth = 2.dp.toPx()
        
        // Head
        drawCircle(
            color = outlineColor,
            radius = size.width * 0.08f,
            center = Offset(centerX, bodyTop + size.width * 0.08f),
            style = Stroke(strokeWidth)
        )
        
        // Torso
        drawRect(
            color = outlineColor,
            topLeft = Offset(centerX - size.width * 0.15f, bodyTop + size.width * 0.18f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.3f, bodyHeight * 0.35f),
            style = Stroke(strokeWidth)
        )
        
        // Arms
        drawLine(
            color = outlineColor,
            start = Offset(centerX - size.width * 0.15f, bodyTop + size.width * 0.2f),
            end = Offset(centerX - size.width * 0.35f, bodyTop + bodyHeight * 0.45f),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = outlineColor,
            start = Offset(centerX + size.width * 0.15f, bodyTop + size.width * 0.2f),
            end = Offset(centerX + size.width * 0.35f, bodyTop + bodyHeight * 0.45f),
            strokeWidth = strokeWidth
        )
        
        // Legs
        drawLine(
            color = outlineColor,
            start = Offset(centerX - size.width * 0.08f, bodyTop + size.width * 0.18f + bodyHeight * 0.35f),
            end = Offset(centerX - size.width * 0.12f, bodyTop + bodyHeight),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = outlineColor,
            start = Offset(centerX + size.width * 0.08f, bodyTop + size.width * 0.18f + bodyHeight * 0.35f),
            end = Offset(centerX + size.width * 0.12f, bodyTop + bodyHeight),
            strokeWidth = strokeWidth
        )
        
        // Draw view label
        val viewLabel = if (view == BodyView.FRONT) "ANTERIOR" else "POSTERIOR"
        
        // Draw annotations
        annotations.forEach { annotation ->
            drawCircle(
                color = annotation.category.color,
                radius = 12.dp.toPx(),
                center = annotation.position
            )
            drawCircle(
                color = Color.White,
                radius = 8.dp.toPx(),
                center = annotation.position
            )
            drawCircle(
                color = annotation.category.color,
                radius = 6.dp.toPx(),
                center = annotation.position
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChip(
    category: AnnotationCategory,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) category.color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isSelected) BorderStroke(2.dp, category.color) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(category.color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = category.displayName,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnotationCard(
    annotation: BodyAnnotation,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        border = if (isSelected) 
            BorderStroke(2.dp, annotation.category.color)
        else 
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(annotation.category.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(annotation.category.color)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = annotation.category.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = annotation.note.ifEmpty { "No notes" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${annotation.view.displayName} view",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AddAnnotationDialog(
    category: AnnotationCategory,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(category.color)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text("Add ${category.displayName}")
            }
        },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(note) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Data classes
data class BodyAnnotation(
    val id: String,
    val view: BodyView,
    val position: Offset,
    val category: AnnotationCategory,
    val note: String
)

enum class BodyView(val displayName: String) {
    FRONT("Anterior"),
    BACK("Posterior")
}

enum class AnnotationCategory(val displayName: String, val color: Color) {
    PAIN("Pain", Color(0xFFE53935)),
    TENDERNESS("Tenderness", Color(0xFFFF7043)),
    SWELLING("Swelling", Color(0xFF42A5F5)),
    LESION("Lesion", Color(0xFF7E57C2)),
    SCAR("Scar", Color(0xFF78909C)),
    OTHER("Other", Color(0xFF26A69A))
}
