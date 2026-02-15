package com.neurohis.ui.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.InkColors

/**
 * Enhanced Canvas Toolbar with all new features
 *
 * Features:
 * - Tool selection (Draw, Erase, Pan)
 * - Color picker
 * - Stroke width control
 * - Zoom controls
 * - Layer management
 * - Template selection
 * - Shape recognition toggle
 * - Undo/Redo
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CanvasToolbar(
    viewModel: CanvasViewModel,
    modifier: Modifier = Modifier
) {
    val document by viewModel.document.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()

    var showColorPicker by remember { mutableStateOf(false) }
    var showLayerPanel by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        // Main toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tool selection
            ToolButton(
                icon = Icons.Default.Edit,
                label = "Draw",
                isSelected = viewModel.currentTool == CanvasToolMode.Draw,
                onClick = { if (!isLocked) viewModel.setToolMode(CanvasToolMode.Draw) },
                enabled = !isLocked
            )

            ToolButton(
                icon = Icons.Default.Delete,
                label = "Erase",
                isSelected = viewModel.currentTool == CanvasToolMode.Erase,
                onClick = { if (!isLocked) viewModel.setToolMode(CanvasToolMode.Erase) },
                enabled = !isLocked
            )

            ToolButton(
                icon = Icons.Default.ZoomIn,
                label = "Pan",
                isSelected = viewModel.currentTool == CanvasToolMode.Pan,
                onClick = { if (!isLocked) viewModel.setToolMode(CanvasToolMode.Pan) },
                enabled = !isLocked
            )

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            // Color picker button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(viewModel.currentColor)
                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { showColorPicker = !showColorPicker }
            )

            // Stroke width
            Column {
                Text("Width", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = viewModel.strokeWidth,
                    onValueChange = { viewModel.updateStrokeWidth(it) },
                    valueRange = 1f..20f,
                    modifier = Modifier.width(120.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            // Zoom controls
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.setZoom(viewModel.zoomLevel - 0.25f) }) {
                    Icon(Icons.Default.ZoomOut, "Zoom Out")
                }
                Text("${(viewModel.zoomLevel * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                IconButton(onClick = { viewModel.setZoom(viewModel.zoomLevel + 0.25f) }) {
                    Icon(Icons.Default.ZoomIn, "Zoom In")
                }
                IconButton(onClick = { viewModel.resetView() }) {
                    Icon(Icons.Default.Refresh, "Reset View")
                }
            }

            Spacer(Modifier.weight(1f))

            // Shape recognition toggle
            IconToggleButton(
                checked = viewModel.autoShapeRecognitionEnabled,
                onCheckedChange = { viewModel.toggleShapeRecognition() }
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Auto Shape Recognition",
                    tint = if (viewModel.autoShapeRecognitionEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            // Layer panel
            IconButton(onClick = { showLayerPanel = !showLayerPanel }) {
                BadgedBox(
                    badge = { Badge { Text("${document.layers.size}") } }
                ) {
                    Icon(Icons.Default.Layers, "Layers")
                }
            }

            // Template selection
            IconButton(onClick = { showTemplateDialog = true }) {
                Icon(Icons.Default.Description, "Templates")
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            // Undo/Redo
            IconButton(onClick = { viewModel.undo() }) {
                Icon(Icons.Default.ArrowBack, "Undo")
            }

            IconButton(onClick = { viewModel.redo() }) {
                Icon(Icons.Default.ArrowForward, "Redo")
            }

            // Clear canvas
            IconButton(onClick = { viewModel.clearCanvas() }, enabled = !isLocked) {
                Icon(Icons.Default.Clear, "Clear")
            }
            
            Spacer(Modifier.width(16.dp))

            // Sign & Sync
            SignAndSyncButton(
                isLocked = isLocked,
                onSignAndSync = { viewModel.signAndSyncNote() }
            )
        }

        // Color picker panel
        if (showColorPicker && !isLocked) {
            ColorPickerPanel(
                currentColor = viewModel.currentColor,
                onColorSelected = { color ->
                    viewModel.setColor(color)
                    showColorPicker = false
                },
                onDismiss = { showColorPicker = false }
            )
        }

        // Layer panel
        if (showLayerPanel) {
            LayerPanel(
                viewModel = viewModel,
                onDismiss = { showLayerPanel = false }
            )
        }
    }

    // Template selection dialog
    if (showTemplateDialog) {
        TemplateSelectionDialog(
            currentTemplate = document.templateType,
            onTemplateSelected = { template ->
                viewModel.loadTemplate(template)
                showTemplateDialog = false
            },
            onDismiss = { showTemplateDialog = false }
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else Color.Transparent
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(8.dp)
            .then(if (!enabled) Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (!enabled) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            } else if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (!enabled) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            } else if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@Composable
private fun ColorPickerPanel(
    currentColor: Color,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = listOf(
        InkColors.Black,
        InkColors.Blue,
        InkColors.Red,
        InkColors.Green,
        Color(0xFFFF9800), // Orange
        Color(0xFF9C27B0), // Purple
        Color(0xFF795548), // Brown
        Color(0xFF607D8B)  // Blue Grey
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Select Color", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                colors.forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (color == currentColor) 3.dp else 1.dp,
                                color = if (color == currentColor) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(color) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LayerPanel(
    viewModel: CanvasViewModel,
    onDismiss: () -> Unit
) {
    val document by viewModel.document.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Layers", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { viewModel.addLayer("Layer ${document.layers.size + 1}") }) {
                    Icon(Icons.Default.Add, "Add Layer")
                }
            }

            Spacer(Modifier.height(8.dp))

            document.layers.forEachIndexed { index, layer ->
                LayerItem(
                    layer = layer,
                    isSelected = index == document.currentLayerIndex,
                    onSelect = { viewModel.switchToLayer(index) },
                    onToggleVisibility = { viewModel.toggleLayerVisibility(layer.id) },
                    onToggleLock = { viewModel.toggleLayerLock(layer.id) },
                    onDelete = {
                        if (document.layers.size > 1) {
                            viewModel.removeLayer(layer.id)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LayerItem(
    layer: CanvasLayer,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleLock: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = layer.name,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )

            IconButton(onClick = onToggleVisibility, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle Visibility",
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onToggleLock, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (layer.isLocked) Icons.Default.Lock else Icons.Default.Edit,
                    contentDescription = "Toggle Lock",
                    modifier = Modifier.size(20.dp)
                )
            }

            if (!layer.isLocked) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Layer",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateSelectionDialog(
    currentTemplate: TemplateType,
    onTemplateSelected: (TemplateType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Template") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TemplateType.values().forEach { template ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTemplateSelected(template) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (template == currentTemplate) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = getTemplateIcon(template),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = getTemplateName(template),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = getTemplateDescription(template),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun getTemplateIcon(template: TemplateType): ImageVector {
    return when (template) {
        TemplateType.Blank -> Icons.Default.Description
        TemplateType.SOAPNote -> Icons.Default.Description
        TemplateType.PhysicalExam -> Icons.Default.CheckCircle
        TemplateType.AnatomyDiagram -> Icons.Default.AccountCircle
        TemplateType.VitalSigns -> Icons.Default.Favorite
        TemplateType.ProgressNote -> Icons.Default.Create
    }
}

private fun getTemplateName(template: TemplateType): String {
    return when (template) {
        TemplateType.Blank -> "Blank Canvas"
        TemplateType.SOAPNote -> "SOAP Note"
        TemplateType.PhysicalExam -> "Physical Exam"
        TemplateType.AnatomyDiagram -> "Anatomy Diagram"
        TemplateType.VitalSigns -> "Vital Signs"
        TemplateType.ProgressNote -> "Progress Note"
    }
}

private fun getTemplateDescription(template: TemplateType): String {
    return when (template) {
        TemplateType.Blank -> "Empty canvas for free drawing"
        TemplateType.SOAPNote -> "Subjective, Objective, Assessment, Plan"
        TemplateType.PhysicalExam -> "Body system examination checklist"
        TemplateType.AnatomyDiagram -> "Grid-based canvas for anatomy sketches"
        TemplateType.VitalSigns -> "Vital signs form with trending graph"
        TemplateType.ProgressNote -> "Daily progress documentation"
    }
}
