package com.neurohis.ui.imaging

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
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
 * DICOM Viewer Screen
 * 
 * Medical imaging viewer for radiology studies:
 * - Study navigation (series, images)
 * - Basic viewing tools (zoom, pan, window/level)
 * - Annotation capabilities
 * - Report integration
 * 
 * Note: Actual DICOM parsing requires integration with libraries like:
 * - DicomParser/Decoders for Android
 * - dcm4che for DICOM file handling
 * - Cornerstone.js (via WebView) for advanced viewing
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DicomViewerScreen(
    studyId: String = "demo",
    modifier: Modifier = Modifier
) {
    var selectedSeries by remember { mutableStateOf(0) }
    var selectedImage by remember { mutableStateOf(0) }
    var zoom by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var windowLevel by remember { mutableStateOf(Pair(400, 40)) } // Window/Level values
    var showAnnotations by remember { mutableStateOf(true) }
    var selectedTool by remember { mutableStateOf(ViewerTool.PAN) }
    
    // Mock study data
    val study = remember {
        ImagingStudy(
            studyId = "STD-2026-00123",
            patientName = "John Doe",
            patientId = "PAT-001234",
            modality = "CT",
            studyDate = "Jan 22, 2026",
            description = "CT Chest with Contrast",
            accessionNumber = "ACC-2026-00456",
            series = listOf(
                ImageSeries("1", "Axial 5mm", "CT", 45),
                ImageSeries("2", "Axial 2.5mm", "CT", 120),
                ImageSeries("3", "Coronal MPR", "CT", 35),
                ImageSeries("4", "Sagittal MPR", "CT", 35)
            )
        )
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(study.description)
                        Text(
                            text = "${study.patientName} • ${study.studyDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { /* Navigate back */ }) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAnnotations = !showAnnotations }) {
                        Icon(
                            if (showAnnotations) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            "Toggle Annotations"
                        )
                    }
                    IconButton(onClick = { /* Share */ }) {
                        Icon(Icons.Default.Share, "Share")
                    }
                    IconButton(onClick = { /* Report */ }) {
                        Icon(Icons.Default.Description, "Report")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.Black)
        ) {
            // Left: Series Navigator
            Surface(
                modifier = Modifier
                    .width(200.dp)
                    .fillMaxHeight(),
                color = Color(0xFF1A1A1A)
            ) {
                Column {
                    Text(
                        text = "Series",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                    
                    LazyColumn {
                        items(study.series.size) { index ->
                            val series = study.series[index]
                            SeriesThumbnail(
                                series = series,
                                isSelected = selectedSeries == index,
                                onClick = { 
                                    selectedSeries = index
                                    selectedImage = 0
                                }
                            )
                        }
                    }
                }
            }
            
            // Center: Image Viewer
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Toolbar
                ViewerToolbar(
                    selectedTool = selectedTool,
                    onToolSelect = { selectedTool = it },
                    onZoomIn = { zoom *= 1.2f },
                    onZoomOut = { zoom /= 1.2f },
                    onReset = { 
                        zoom = 1f
                        offset = Offset.Zero
                    }
                )
                
                // Main viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom *= gestureZoom
                                offset += pan
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Placeholder DICOM image (simulated CT scan)
                    DicomImagePlaceholder(
                        zoom = zoom,
                        offset = offset,
                        showAnnotations = showAnnotations
                    )
                    
                    // Overlay info
                    ImageOverlayInfo(
                        study = study,
                        series = study.series[selectedSeries],
                        imageIndex = selectedImage,
                        windowLevel = windowLevel,
                        modifier = Modifier.align(Alignment.TopStart)
                    )
                }
                
                // Image slider
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF1A1A1A)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Image:",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = selectedImage.toFloat(),
                            onValueChange = { selectedImage = it.toInt() },
                            valueRange = 0f..(study.series[selectedSeries].imageCount - 1).toFloat(),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = ClinicalColors.Info,
                                activeTrackColor = ClinicalColors.Info
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${selectedImage + 1} / ${study.series[selectedSeries].imageCount}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            
            // Right: Tools Panel
            Surface(
                modifier = Modifier
                    .width(200.dp)
                    .fillMaxHeight(),
                color = Color(0xFF1A1A1A)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Window/Level",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    WindowLevelPreset("Lung", 1500, -600) { windowLevel = Pair(1500, -600) }
                    WindowLevelPreset("Bone", 2500, 480) { windowLevel = Pair(2500, 480) }
                    WindowLevelPreset("Soft Tissue", 400, 40) { windowLevel = Pair(400, 40) }
                    WindowLevelPreset("Brain", 80, 40) { windowLevel = Pair(80, 40) }
                    WindowLevelPreset("Liver", 150, 30) { windowLevel = Pair(150, 30) }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = "Measurements",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "No measurements",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                    
                    Spacer(modifier = Modifier.weight(1f))
                    
                    // Study info
                    Text(
                        text = "Study Info",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StudyInfoItem("Accession", study.accessionNumber)
                    StudyInfoItem("Modality", study.modality)
                    StudyInfoItem("Date", study.studyDate)
                }
            }
        }
    }
}

@Composable
private fun SeriesThumbnail(
    series: ImageSeries,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp),
        color = if (isSelected) ClinicalColors.Info.copy(alpha = 0.3f) else Color.Transparent,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Placeholder thumbnail
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFF333333), MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Image,
                    contentDescription = null,
                    tint = Color.Gray
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Column {
                Text(
                    text = series.description,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
                Text(
                    text = "${series.imageCount} images",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun ViewerToolbar(
    selectedTool: ViewerTool,
    onToolSelect: (ViewerTool) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF2A2A2A)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ViewerTool.values().forEach { tool ->
                IconButton(
                    onClick = { onToolSelect(tool) },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (selectedTool == tool) ClinicalColors.Info else Color.Transparent,
                        contentColor = if (selectedTool == tool) Color.White else Color.Gray
                    )
                ) {
                    Icon(tool.icon, tool.displayName)
                }
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            IconButton(onClick = onZoomOut) {
                Icon(Icons.Default.ZoomOut, "Zoom Out", tint = Color.White)
            }
            IconButton(onClick = onZoomIn) {
                Icon(Icons.Default.ZoomIn, "Zoom In", tint = Color.White)
            }
            IconButton(onClick = onReset) {
                Icon(Icons.Default.Refresh, "Reset", tint = Color.White)
            }
        }
    }
}

@Composable
private fun DicomImagePlaceholder(
    zoom: Float,
    offset: Offset,
    showAnnotations: Boolean
) {
    Canvas(
        modifier = Modifier
            .size(400.dp * zoom)
            .offset(x = (offset.x / 2).dp, y = (offset.y / 2).dp)
    ) {
        // Simulated CT scan appearance
        val gradient = listOf(
            Color.Black,
            Color(0xFF1A1A1A),
            Color(0xFF2A2A2A),
            Color(0xFF3A3A3A),
            Color(0xFF2A2A2A),
            Color(0xFF1A1A1A),
            Color.Black
        )
        
        // Draw circular "body" outline
        drawCircle(
            color = Color(0xFF3A3A3A),
            radius = size.minDimension * 0.4f,
            center = center
        )
        
        // Draw "spine" (simplified)
        drawCircle(
            color = Color(0xFF6A6A6A),
            radius = size.minDimension * 0.05f,
            center = Offset(center.x, center.y + size.minDimension * 0.15f)
        )
        
        // Draw "lungs" (simplified dark areas)
        drawCircle(
            color = Color.Black,
            radius = size.minDimension * 0.12f,
            center = Offset(center.x - size.minDimension * 0.15f, center.y - size.minDimension * 0.05f)
        )
        drawCircle(
            color = Color.Black,
            radius = size.minDimension * 0.12f,
            center = Offset(center.x + size.minDimension * 0.15f, center.y - size.minDimension * 0.05f)
        )
        
        // Annotation example
        if (showAnnotations) {
            drawCircle(
                color = Color.Yellow,
                radius = size.minDimension * 0.08f,
                center = Offset(center.x - size.minDimension * 0.1f, center.y - size.minDimension * 0.08f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun ImageOverlayInfo(
    study: ImagingStudy,
    series: ImageSeries,
    imageIndex: Int,
    windowLevel: Pair<Int, Int>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(12.dp)
    ) {
        Text(
            text = study.patientName,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
        Text(
            text = study.patientId,
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = series.description,
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
        )
        Text(
            text = "W: ${windowLevel.first} L: ${windowLevel.second}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
        )
    }
}

@Composable
private fun WindowLevelPreset(
    name: String,
    window: Int,
    level: Int,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "$name (W:$window L:$level)",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun StudyInfoItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = Color.Gray
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

// Data classes
data class ImagingStudy(
    val studyId: String,
    val patientName: String,
    val patientId: String,
    val modality: String,
    val studyDate: String,
    val description: String,
    val accessionNumber: String,
    val series: List<ImageSeries>
)

data class ImageSeries(
    val seriesId: String,
    val description: String,
    val modality: String,
    val imageCount: Int
)

enum class ViewerTool(
    val displayName: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    PAN("Pan", Icons.Default.PanTool),
    ZOOM("Zoom", Icons.Default.ZoomIn),
    WINDOW("Window/Level", Icons.Default.Tune),
    MEASURE("Measure", Icons.Default.Straighten),
    ANNOTATE("Annotate", Icons.Default.Edit)
}
