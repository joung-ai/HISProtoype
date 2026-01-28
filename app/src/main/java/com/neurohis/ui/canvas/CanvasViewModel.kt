package com.neurohis.ui.canvas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neurohis.ai.InkPointData
import com.neurohis.ai.InkRecognitionService
import com.neurohis.ai.InkStrokeData
import com.neurohis.ai.RecognitionResponse
import com.neurohis.ui.theme.InkColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Infinite Canvas
 * 
 * Manages document state, recognition, and undo/redo.
 */
@HiltViewModel
class CanvasViewModel @Inject constructor(
    private val inkRecognitionService: InkRecognitionService
) : ViewModel() {
    
    // Document state
    private val _document = MutableStateFlow(CanvasDocument())
    val document: StateFlow<CanvasDocument> = _document.asStateFlow()
    
    // UI state
    var currentColor by mutableStateOf<Color>(InkColors.Black)
        private set
    
    var strokeWidth by mutableStateOf(4f)
        private set
    
    var isTypingMode by mutableStateOf(false)
        private set
    
    var palmRejectionEnabled by mutableStateOf(true)
        private set
    
    // Recognition state
    private val _recognizedText = MutableStateFlow<String>("")
    val recognizedText: StateFlow<String> = _recognizedText.asStateFlow()
    
    private val _isRecognizing = MutableStateFlow(false)
    val isRecognizing: StateFlow<Boolean> = _isRecognizing.asStateFlow()
    
    // Undo stack
    private val undoStack = mutableListOf<InkStroke>()
    private val redoStack = mutableListOf<InkStroke>()
    
    init {
        // Initialize ML Kit
        viewModelScope.launch {
            inkRecognitionService.initialize()
        }
    }
    
    /**
     * Handle completed stroke
     */
    fun onStrokeCompleted(stroke: InkStroke) {
        redoStack.clear()  // Clear redo when new stroke is added
    }
    
    /**
     * Request recognition for strokes
     */
    fun requestRecognition(strokes: List<InkStroke>) {
        viewModelScope.launch {
            _isRecognizing.value = true
            android.util.Log.d("CanvasViewModel", "Requesting recognition for ${strokes.size} strokes")
            
            try {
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
                
                val response = inkRecognitionService.recognize(inkStrokes)
                
                when (response) {
                    is RecognitionResponse.Success -> {
                        android.util.Log.d("CanvasViewModel", "Recognition success: ${response.bestCandidate}")
                        // Append recognized text
                        val newText = if (_recognizedText.value.isEmpty()) {
                            response.bestCandidate
                        } else {
                            "${_recognizedText.value} ${response.bestCandidate}"
                        }
                        _recognizedText.value = newText
                        
                        // Add to document's recognized text blocks
                        val bbox = strokes.last().getBoundingBox()
                        _document.value.recognizedText.add(
                            RecognizedTextBlock(
                                text = response.bestCandidate,
                                boundingBox = bbox,
                                sourceStrokeIds = strokes.map { it.id },
                                confidence = 0.9f  // ML Kit doesn't provide confidence
                            )
                        )
                    }
                    is RecognitionResponse.Empty -> {
                        android.util.Log.d("CanvasViewModel", "Recognition returned empty")
                    }
                    is RecognitionResponse.Error -> {
                        android.util.Log.e("CanvasViewModel", "Recognition error: ${response.message}")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("CanvasViewModel", "Exception in requestRecognition", e)
            } finally {
                _isRecognizing.value = false
            }
        }
    }
    
    /**
     * Undo last stroke
     */
    fun undo() {
        val stroke = _document.value.undoLastStroke()
        if (stroke != null) {
            undoStack.add(stroke)
        }
    }
    
    /**
     * Redo last undone stroke
     */
    fun redo() {
        if (redoStack.isNotEmpty()) {
            val stroke = redoStack.removeAt(redoStack.lastIndex)
            _document.value.addStroke(stroke)
        }
    }
    
    /**
     * Clear canvas
     */
    fun clearCanvas() {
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
        // TODO: Implement proper JSON serialization
        return ""
    }
    
    override fun onCleared() {
        super.onCleared()
        inkRecognitionService.close()
    }
}
