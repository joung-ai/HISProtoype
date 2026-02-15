package com.neurohis.ui.canvas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Complete Canvas Screen with all enhanced features
 *
 * USAGE EXAMPLE:
 * ```kotlin
 * @Composable
 * fun YourScreen() {
 *     EnhancedCanvasScreen()
 * }
 * ```
 *
 * NEW FEATURES DEMONSTRATED:
 * 1. Eraser Tool - Switch to erase mode to delete strokes
 * 2. Zoom & Pan - Pinch to zoom, drag to pan when in Pan mode
 * 3. Shape Recognition - Draw rough circles/rectangles, they auto-convert to perfect shapes
 * 4. Layers - Organize your work in multiple layers
 * 5. Templates - Load pre-made medical templates (SOAP Note, Physical Exam, etc.)
 *
 * KEYBOARD SHORTCUTS (if implemented in parent):
 * - Ctrl+Z: Undo
 * - Ctrl+Y: Redo
 * - D: Draw mode
 * - E: Erase mode
 * - P: Pan mode
 * - +/-: Zoom in/out
 */
@Composable
fun EnhancedCanvasScreen(
    viewModel: CanvasViewModel = hiltViewModel()
) {
    val document by viewModel.document.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()

    Scaffold(
        topBar = {
            CanvasToolbar(viewModel = viewModel)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            StylusCanvas(
                document = document,
                isLocked = isLocked,
                toolMode = viewModel.currentTool,
                inkColor = viewModel.currentColor,
                strokeWidth = viewModel.strokeWidth,
                eraserWidth = viewModel.eraserWidth,
                palmRejectionEnabled = viewModel.palmRejectionEnabled,
                zoomLevel = viewModel.zoomLevel,
                panOffset = viewModel.panOffset,
                onStrokeCompleted = { stroke ->
                    viewModel.onStrokeCompleted(stroke)
                },
                onRecognitionRequest = { strokes ->
                    viewModel.requestRecognition(strokes)
                },
                onErase = { bounds ->
                    viewModel.eraseStrokesInBounds(bounds)
                },
                onZoomChanged = { zoom ->
                    viewModel.setZoom(zoom)
                },
                onPanChanged = { offset ->
                    viewModel.updatePanOffset(offset)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
        }
    }
}

/**
 * Quick Start Guide for Developers
 */
object CanvasQuickStart {
    /**
     * Example 1: Basic Canvas with Drawing
     */
    @Composable
    fun BasicCanvas(viewModel: CanvasViewModel) {
        val document by viewModel.document.collectAsState()

        StylusCanvas(
            document = document,
            toolMode = CanvasToolMode.Draw,
            inkColor = androidx.compose.ui.graphics.Color.Black,
            strokeWidth = 4f,
            onStrokeCompleted = { stroke ->
                viewModel.onStrokeCompleted(stroke)
            },
            modifier = Modifier.fillMaxSize()
        )
    }

    /**
     * Example 2: Canvas with Shape Recognition
     */
    @Composable
    fun CanvasWithShapeRecognition(viewModel: CanvasViewModel) {
        val document by viewModel.document.collectAsState()

        // Enable auto shape recognition
        LaunchedEffect(Unit) {
            viewModel.toggleShapeRecognition() // Turn on if off
        }

        StylusCanvas(
            document = document,
            toolMode = viewModel.currentTool,
            inkColor = viewModel.currentColor,
            strokeWidth = viewModel.strokeWidth,
            onStrokeCompleted = { stroke ->
                // Shape recognition happens automatically in onStrokeCompleted
                viewModel.onStrokeCompleted(stroke)
            },
            modifier = Modifier.fillMaxSize()
        )
    }

    /**
     * Example 3: Load a SOAP Note Template
     */
    @Composable
    fun SOAPNoteCanvas(viewModel: CanvasViewModel) {
        val document by viewModel.document.collectAsState()

        LaunchedEffect(Unit) {
            viewModel.loadTemplate(TemplateType.SOAPNote)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                "SOAP Note Template Loaded",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )

            StylusCanvas(
                document = document,
                toolMode = viewModel.currentTool,
                inkColor = viewModel.currentColor,
                strokeWidth = viewModel.strokeWidth,
                onStrokeCompleted = { viewModel.onStrokeCompleted(it) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    /**
     * Example 4: Multi-Layer Canvas with Layer Controls
     */
    @Composable
    fun MultiLayerCanvas(viewModel: CanvasViewModel) {
        val document by viewModel.document.collectAsState()

        LaunchedEffect(Unit) {
            // Create layers
            viewModel.addLayer("Background")
            viewModel.addLayer("Annotations")
            viewModel.addLayer("Labels")
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Layer switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                document.layers.forEachIndexed { index, layer ->
                    Button(
                        onClick = { viewModel.switchToLayer(index) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (index == document.currentLayerIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                        )
                    ) {
                        Text(layer.name)
                    }
                }
            }

            StylusCanvas(
                document = document,
                toolMode = viewModel.currentTool,
                inkColor = viewModel.currentColor,
                strokeWidth = viewModel.strokeWidth,
                onStrokeCompleted = { viewModel.onStrokeCompleted(it) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    /**
     * Example 5: Canvas with Eraser Tool
     */
    @Composable
    fun CanvasWithEraser(viewModel: CanvasViewModel) {
        val document by viewModel.document.collectAsState()

        Column(modifier = Modifier.fillMaxSize()) {
            // Tool switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { viewModel.setToolMode(CanvasToolMode.Draw) }) {
                    Text("Draw")
                }
                Button(onClick = { viewModel.setToolMode(CanvasToolMode.Erase) }) {
                    Text("Erase")
                }
            }

            StylusCanvas(
                document = document,
                toolMode = viewModel.currentTool,
                inkColor = viewModel.currentColor,
                strokeWidth = viewModel.strokeWidth,
                eraserWidth = viewModel.eraserWidth,
                onStrokeCompleted = { viewModel.onStrokeCompleted(it) },
                onErase = { bounds -> viewModel.eraseStrokesInBounds(bounds) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    /**
     * Example 6: Zoomable Canvas
     */
    @Composable
    fun ZoomableCanvas(viewModel: CanvasViewModel) {
        val document by viewModel.document.collectAsState()

        Column(modifier = Modifier.fillMaxSize()) {
            // Zoom controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { viewModel.setZoom(viewModel.zoomLevel - 0.25f) }) {
                    Text("Zoom Out")
                }
                Text(
                    "${(viewModel.zoomLevel * 100).toInt()}%",
                    modifier = Modifier.padding(8.dp)
                )
                Button(onClick = { viewModel.setZoom(viewModel.zoomLevel + 0.25f) }) {
                    Text("Zoom In")
                }
                Button(onClick = { viewModel.resetView() }) {
                    Text("Reset")
                }
            }

            StylusCanvas(
                document = document,
                toolMode = viewModel.currentTool,
                inkColor = viewModel.currentColor,
                strokeWidth = viewModel.strokeWidth,
                zoomLevel = viewModel.zoomLevel,
                panOffset = viewModel.panOffset,
                onStrokeCompleted = { viewModel.onStrokeCompleted(it) },
                onZoomChanged = { viewModel.setZoom(it) },
                onPanChanged = { viewModel.updatePanOffset(it) },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Integration Tips:
 *
 * 1. ADDING TO NAVIGATION:
 * ```kotlin
 * NavHost(navController, startDestination = "canvas") {
 *     composable("canvas") {
 *         EnhancedCanvasScreen()
 *     }
 * }
 * ```
 *
 * 2. SAVING CANVAS DATA:
 * ```kotlin
 * val json = viewModel.exportDocumentJson()
 * // Save json to database or file
 * ```
 *
 * 3. LOADING CANVAS DATA:
 * ```kotlin
 * val json = // Load from database or file
 * viewModel.importDocumentJson(json)
 * ```
 *
 * 4. GETTING RECOGNIZED TEXT:
 * ```kotlin
 * val recognizedText by viewModel.recognizedText.collectAsState()
 * Text("Recognized: $recognizedText")
 * ```
 *
 * 5. PROGRAMMATIC TOOL SWITCHING:
 * ```kotlin
 * // Switch to eraser
 * viewModel.setToolMode(CanvasToolMode.Erase)
 *
 * // Switch back to draw
 * viewModel.setToolMode(CanvasToolMode.Draw)
 * ```
 */
