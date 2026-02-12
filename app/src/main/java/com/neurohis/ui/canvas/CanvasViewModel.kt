package com.neurohis.ui.canvas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.ai.InkPointData
import com.neurohis.ai.InkRecognitionService
import com.neurohis.ai.InkStrokeData
import com.neurohis.ai.RecognitionResponse
import com.neurohis.ai.CF4FieldMapper
import com.neurohis.data.repository.ClinicalNoteRepository
import com.neurohis.ui.theme.InkColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CanvasViewModel @Inject constructor(
    private val inkRecognitionService: InkRecognitionService,
    private val serializer: CanvasSerializer,
    private val cf4FieldMapper: CF4FieldMapper,
    private val clinicalNoteRepository: ClinicalNoteRepository,
    private val sessionManager: com.neurohis.security.SessionManager
) : ViewModel() {

    // Initialize ML Kit ink recognition model on ViewModel creation
    init {
        viewModelScope.launch {
            val success = inkRecognitionService.initialize()
            if (success) {
                android.util.Log.i("CanvasViewModel", "ML Kit ink recognition initialized successfully")
            } else {
                android.util.Log.e("CanvasViewModel", "ML Kit ink recognition failed to initialize")
            }
        }
    }

    // ==================== ENCOUNTER CONTEXT ====================
    // These are set by the UI when the canvas is opened for a specific encounter
    private var _encounterId: String = ""
    private var _patientId: String = ""

    val encounterId: String get() = _encounterId
    val patientId: String get() = _patientId

    /**
     * Set the encounter context for this canvas session.
     * Must be called before any note operations.
     */
    fun setEncounterContext(encounterId: String, patientId: String) {
        _encounterId = encounterId
        _patientId = patientId
        // Check lock status for this encounter
        checkLockStatus(encounterId)
    }

    // Document state
    private val _document = MutableStateFlow(CanvasDocument())
    val document: StateFlow<CanvasDocument> = _document.asStateFlow()

    // Recognition state
    private val _recognizedText = mutableStateOf("")
    val recognizedText: androidx.compose.runtime.State<String> = _recognizedText

    private val _isRecognizing = mutableStateOf(false)
    val isRecognizing: androidx.compose.runtime.State<Boolean> = _isRecognizing

    private val _isLoading = mutableStateOf(false)
    val isLoading: androidx.compose.runtime.State<Boolean> = _isLoading


    // Tool state
    var currentTool by mutableStateOf(CanvasToolMode.Draw)
    var currentColor by mutableStateOf(InkColors.Black)
    var strokeWidth by mutableStateOf(2f)
    var eraserWidth by mutableStateOf(20f)
    
    // View state
    var zoomLevel by mutableStateOf(1f)
    var panOffset by mutableStateOf(Offset.Zero)
    
    // Mode state
    var isTypingMode by mutableStateOf(false)
    var palmRejectionEnabled by mutableStateOf(true)
    var autoShapeRecognitionEnabled by mutableStateOf(false)

    // History
    private val undoStack = mutableListOf<InkStroke>()
    private val redoStack = mutableListOf<Any>() // stroke or shape

    // Shape Recognizer (in same package)
    private val shapeRecognizer = ShapeRecognizer()

    // ==================== NATIVE CANVAS ====================
    // Handle to the native OpenGL ES canvas for sub-10ms latency rendering

    private var _nativeCanvasHandle: Long = 0L
    val nativeCanvasHandle: Long get() = _nativeCanvasHandle

    private val _renderMode = MutableStateFlow(CanvasRenderMode.Auto)
    val renderMode: StateFlow<CanvasRenderMode> = _renderMode.asStateFlow()

    /**
     * Set the native canvas handle when it's ready.
     * Called from StylusCanvas when the native surface is created.
     */
    fun setNativeCanvasHandle(handle: Long) {
        _nativeCanvasHandle = handle
        android.util.Log.d("CanvasViewModel", "Native canvas ready: handle=$handle")
    }

    /**
     * Set the rendering mode.
     */
    fun setRenderMode(mode: CanvasRenderMode) {
        _renderMode.value = mode
    }

    /**
     * Check if native canvas is available and ready.
     */
    fun isNativeCanvasReady(): Boolean {
        return _nativeCanvasHandle != 0L && try {
            NativeCanvas.isReady(_nativeCanvasHandle)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Get stroke data from native canvas for sync.
     * Returns serialized byte array or null if not available.
     */
    fun getNativeStrokeData(): ByteArray? {
        return if (_nativeCanvasHandle != 0L) {
            try {
                NativeCanvas.getStrokeData(_nativeCanvasHandle)
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Failed to get native stroke data", e)
                null
            }
        } else {
            null
        }
    }

    /**
     * Get encrypted stroke data for secure sync.
     * Uses AES-256-GCM via the Rust layer.
     */
    fun getEncryptedStrokeData(key: ByteArray): ByteArray? {
        require(key.size == 32) { "Encryption key must be 32 bytes for AES-256" }

        return if (_nativeCanvasHandle != 0L) {
            try {
                NativeCanvas.encryptForSync(_nativeCanvasHandle, key)
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Failed to encrypt stroke data", e)
                null
            }
        } else {
            null
        }
    }

    /**
     * Clear the native canvas.
     */
    fun clearNativeCanvas() {
        if (_nativeCanvasHandle != 0L) {
            try {
                NativeCanvas.clear(_nativeCanvasHandle)
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Failed to clear native canvas", e)
            }
        }
    }

    /**
     * Undo in native canvas.
     */
    fun undoNative(): Boolean {
        return if (_nativeCanvasHandle != 0L) {
            try {
                NativeCanvas.undo(_nativeCanvasHandle)
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Failed to undo in native canvas", e)
                false
            }
        } else {
            false
        }
    }

    /**
     * Handle completed stroke
     */
    fun onStrokeCompleted(stroke: InkStroke) {
        // Add to document
        _document.value.addStroke(stroke)
        android.util.Log.d("CanvasViewModel", "Stroke completed: ${stroke.points.size} points, total strokes: ${_document.value.strokes.size}")
        
        // Add to history
        undoStack.add(stroke)
        redoStack.clear()
        
        // Auto-recognition if enabled
        if (autoShapeRecognitionEnabled) {
            recognizeShapeManually(stroke)
        }
    }

    /**
     * Request recognition for strokes and map to CF4
     */
    fun requestRecognition(strokes: List<InkStroke>) {
        android.util.Log.d("CanvasViewModel", "=== RECOGNITION REQUEST START === strokes: ${strokes.size}")
        viewModelScope.launch {
            _isRecognizing.value = true
            
            try {
                // Ensure the recognizer is initialized before attempting recognition
                if (!inkRecognitionService.isInitialized) {
                    android.util.Log.w("CanvasViewModel", "Recognizer not ready, attempting to initialize...")
                    val success = inkRecognitionService.initialize()
                    if (!success) {
                        android.util.Log.e("CanvasViewModel", "FAILED to initialize recognizer — check internet and Google Play Services")
                        return@launch
                    }
                    android.util.Log.d("CanvasViewModel", "Recognizer initialized on-demand successfully")
                }
                
                // Convert to ML Kit format
                val inkStrokes = strokes.map { stroke ->
                    InkStrokeData(
                        id = stroke.id,
                        points = stroke.points.map { point ->
                            InkPointData(
                                x = point.x,
                                y = point.y,
                                timestamp = point.timestamp
                            )
                        }
                    )
                }
                
                android.util.Log.d("CanvasViewModel", "Converted ${inkStrokes.size} strokes to ML Kit format, total points: ${inkStrokes.sumOf { it.points.size }}")
                
                val response = inkRecognitionService.recognize(inkStrokes)
                android.util.Log.d("CanvasViewModel", "Recognition response: ${response::class.simpleName}")
                
                when (response) {
                    is RecognitionResponse.Success -> {
                        val recognizedText = response.bestCandidate
                        android.util.Log.i("CanvasViewModel", "✓ RECOGNIZED: \"$recognizedText\" (${response.candidates.size} candidates)")
                        
                        // 1. Update UI Text
                        val newText = if (_recognizedText.value.isEmpty()) {
                            recognizedText
                        } else {
                            "${_recognizedText.value} $recognizedText"
                        }
                        _recognizedText.value = newText

                        // 2. CF4 Field Mapping
                        val mappedContent = cf4FieldMapper.mapTextToFields(recognizedText)
                        
                        // 3. Auto-save to Repository
                        val currentUserId = sessionManager.getCurrentUserId()
                        val currentUserName = sessionManager.getCurrentUserName() ?: ""
                        val currentUserRole = sessionManager.getCurrentRole()?.name
                        if (currentUserId != null && _encounterId.isNotEmpty() && _patientId.isNotEmpty()) {
                            clinicalNoteRepository.saveNote(
                                encounterId = _encounterId,
                                patientId = _patientId,
                                rawText = newText,
                                mappedContent = mappedContent,
                                authorId = currentUserId,
                                authorName = currentUserName,
                                authorRole = currentUserRole
                            )
                        }
                        
                        // Add to document's recognized text blocks
                        val bbox = strokes.last().getBoundingBox()
                        _document.value.recognizedText.add(
                            RecognizedTextBlock(
                                text = recognizedText,
                                boundingBox = bbox,
                                sourceStrokeIds = strokes.map { it.id },
                                confidence = 0.9f
                            )
                        )
                    }
                    is RecognitionResponse.Empty -> {
                        android.util.Log.w("CanvasViewModel", "Recognition returned EMPTY — no text detected in strokes")
                    }
                    is RecognitionResponse.Error -> {
                        android.util.Log.e("CanvasViewModel", "Recognition ERROR: ${response.message}")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "EXCEPTION in requestRecognition", e)
            } finally {
                _isRecognizing.value = false
            }
        }
    }
    
    /**
     * Undo last stroke (works with both native and Compose canvas)
     */
    fun undo() {
        // Try native undo first if available
        if (isNativeCanvasReady()) {
            undoNative()
        }

        // Also undo in Compose document for consistency
        val stroke = _document.value.undoLastStroke()
        if (stroke != null) {
            undoStack.add(stroke)
        }
    }
    
    /**
     * Redo last undone stroke or shape
     */
    fun redo() {
        if (redoStack.isNotEmpty()) {
            val item = redoStack.removeAt(redoStack.lastIndex)
            when (item) {
                is InkStroke -> _document.value.addStroke(item)
                is PerfectShape -> _document.value.addShape(item)
            }
        }
    }
    
    /**
     * Clear canvas (works with both native and Compose canvas)
     */
    fun clearCanvas() {
        // Clear native canvas if available
        if (isNativeCanvasReady()) {
            clearNativeCanvas()
        }

        // Save current strokes for undo
        undoStack.addAll(_document.value.strokes)
        _document.value.clear()
        _recognizedText.value = ""
    }
    
    /**
     * Set ink color
     */
    fun setColor(color: Color) {
        currentColor = color
    }
    
    /**
     * Set stroke width
     */
    fun updateStrokeWidth(width: Float) {
        strokeWidth = width.coerceIn(1f, 20f)
    }
    
    /**
     * Toggle between stylus and typing mode
     */
    fun toggleInputMode() {
        isTypingMode = !isTypingMode
    }
    
    /**
     * Toggle palm rejection
     */
    fun togglePalmRejection() {
        palmRejectionEnabled = !palmRejectionEnabled
    }
    
    /**
     * Get combined text (typed + recognized)
     */
    fun getCombinedText(): String {
        return _recognizedText.value
    }
    
    /**
     * Convert document to JSON for storage
     */
    fun exportDocumentJson(): String {
        return serializer.toJson(_document.value)
    }

    /**
     * Load document from JSON
     */
    fun importDocumentJson(json: String) {
        val newDoc = serializer.fromJson(json)
        _document.value = newDoc
        // Sync recognition text if needed from the doc, though currently _recognizedText is separate state.
        // ideally we should rebuild it from recognized blocks.
        if (newDoc.recognizedText.isNotEmpty()) {
            _recognizedText.value = newDoc.recognizedText.joinToString(" ") { it.text }
        } else {
             _recognizedText.value = ""
        }
    }

    // ==================== LOCKING & SIGNING ====================

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    fun checkLockStatus(encounterId: String) {
        viewModelScope.launch {
            val note = clinicalNoteRepository.getNoteForEncounter(encounterId)
            if (note != null) {
                _isLocked.value = !note.isEditable || note.status == "SIGNED" || note.transmissionStatus == "TRANSMITTED"
            }
        }
    }

    fun signAndSyncNote() {
        viewModelScope.launch {
            try {
                if (_encounterId.isEmpty()) {
                    android.util.Log.e("CanvasViewModel", "Cannot sign note: No encounter context set")
                    return@launch
                }

                _isLoading.value = true
                val userId = sessionManager.getCurrentUserId() ?: return@launch
                val userName = sessionManager.getCurrentUserName() ?: "Unknown"
                val userRole = sessionManager.getCurrentRole()?.name ?: "PHYSICIAN"

                clinicalNoteRepository.signNote(
                    encounterId = _encounterId,
                    authorId = userId,
                    authorName = userName,
                    authorRole = userRole
                )

                _isLocked.value = true
                // Trigger sync or notify success
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Error signing note", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // ==================== NEW FEATURES ====================

    /**
     * Switch tool mode (Draw, Erase, Select, Pan)
     */
    fun setToolMode(mode: CanvasToolMode) {
        currentTool = mode
    }

    /**
     * Erase strokes within bounds
     */
    fun eraseStrokesInBounds(bounds: BoundingBox) {
        _document.value.removeStrokesInBounds(bounds)
    }

    /**
     * Update eraser width
     */
    fun updateEraserWidth(width: Float) {
        eraserWidth = width.coerceIn(10f, 50f)
    }

    /**
     * Set zoom level
     */
    fun setZoom(level: Float) {
        zoomLevel = level.coerceIn(0.5f, 5f)
    }

    /**
     * Set pan offset
     */
    fun updatePanOffset(offset: Offset) {
        panOffset = offset
    }

    /**
     * Reset zoom and pan
     */
    fun resetView() {
        zoomLevel = 1f
        panOffset = Offset.Zero
    }

    /**
     * Toggle shape recognition
     */
    fun toggleShapeRecognition() {
        autoShapeRecognitionEnabled = !autoShapeRecognitionEnabled
    }

    /**
     * Manually trigger shape recognition on selected strokes
     */
    fun recognizeShapeManually(stroke: InkStroke) {
        val result = shapeRecognizer.recognizeShape(stroke)
        if (result.perfectShape != null) {
            _document.value.removeStroke(stroke.id)
            _document.value.addShape(result.perfectShape)
        }
    }

    // ==================== Layer Management ====================

    /**
     * Add a new layer
     */
    fun addLayer(name: String) {
        _document.value.addLayer(name)
    }

    /**
     * Remove a layer
     */
    fun removeLayer(layerId: String) {
        _document.value.removeLayer(layerId)
    }

    /**
     * Switch to a different layer
     */
    fun switchToLayer(index: Int) {
        val doc = _document.value
        if (index in doc.layers.indices) {
            doc.currentLayerIndex = index
        }
    }

    /**
     * Toggle layer visibility
     */
    fun toggleLayerVisibility(layerId: String) {
        val layer = _document.value.layers.find { it.id == layerId }
        if (layer != null) {
            val updatedLayer = layer.copy(isVisible = !layer.isVisible)
            val index = _document.value.layers.indexOf(layer)
            _document.value.layers[index] = updatedLayer
        }
    }

    /**
     * Lock/unlock layer
     */
    fun toggleLayerLock(layerId: String) {
        val layer = _document.value.layers.find { it.id == layerId }
        if (layer != null) {
            val updatedLayer = layer.copy(isLocked = !layer.isLocked)
            val index = _document.value.layers.indexOf(layer)
            _document.value.layers[index] = updatedLayer
        }
    }

    // ==================== Template Management ====================

    /**
     * Load a template
     */
    fun loadTemplate(templateType: TemplateType) {
        val templateDoc = CanvasTemplates.createFromTemplate(templateType)
        _document.value = templateDoc
        _recognizedText.value = ""
        undoStack.clear()
        redoStack.clear()
    }

    /**
     * Get current template type
     */
    fun getCurrentTemplate(): TemplateType {
        return _document.value.templateType
    }

    override fun onCleared() {
        super.onCleared()

        // Release native canvas resources
        if (_nativeCanvasHandle != 0L) {
            try {
                NativeCanvas.destroyRenderer(_nativeCanvasHandle)
                _nativeCanvasHandle = 0L
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Error releasing native canvas", e)
            }
        }

        inkRecognitionService.close()
    }
}
