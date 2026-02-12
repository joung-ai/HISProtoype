package com.neurohis.ai

import android.content.Context
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * ML Kit Digital Ink Recognition Service
 * 
 * Handles handwriting recognition with configurable lift-off delay
 * for "Invisible Conversion" feature.
 */
@Singleton
class InkRecognitionService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var recognizer: DigitalInkRecognizer? = null
    private var currentModel: DigitalInkRecognitionModel? = null
    
    /** Whether the recognizer is initialized and ready for recognition */
    val isInitialized: Boolean get() = recognizer != null
    
    companion object {
        const val DEFAULT_LANGUAGE = "en-US"
        const val LIFT_OFF_DELAY_MS = 800L  // Configurable delay before recognition
    }
    
    /**
     * Initialize the recognizer with a language model
     */
    suspend fun initialize(languageTag: String = DEFAULT_LANGUAGE): Boolean = withContext(Dispatchers.IO) {
        try {
            android.util.Log.d("InkRecognition", "Initializing model for language: $languageTag")
            val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag(languageTag)
            
            if (modelIdentifier == null) {
                android.util.Log.e("InkRecognition", "Model identifier not found for tag: $languageTag")
                return@withContext false
            }
            
            val model = DigitalInkRecognitionModel.builder(modelIdentifier).build()
            
            // Check if model is downloaded
            val isDownloaded = checkModelDownloaded(model)
            android.util.Log.d("InkRecognition", "Model downloaded status: $isDownloaded")
            
            if (!isDownloaded) {
                android.util.Log.d("InkRecognition", "Downloading model...")
                downloadModel(model)
                android.util.Log.d("InkRecognition", "Model download completed")
            }
            
            // Create recognizer
            recognizer = DigitalInkRecognition.getClient(
                DigitalInkRecognizerOptions.builder(model).build()
            )
            
            currentModel = model
            android.util.Log.d("InkRecognition", "Recognizer initialized successfully")
            true
        } catch (e: Exception) {
            android.util.Log.e("InkRecognition", "Initialization failed", e)
            false
        }
    }
    
    /**
     * Check if the model is already downloaded
     */
    private suspend fun checkModelDownloaded(model: DigitalInkRecognitionModel): Boolean = 
        suspendCancellableCoroutine { continuation ->
            val remoteModelManager = RemoteModelManager.getInstance()
            
            remoteModelManager.isModelDownloaded(model)
                .addOnSuccessListener { isDownloaded ->
                    continuation.resume(isDownloaded)
                }
                .addOnFailureListener { e ->
                    continuation.resume(false)
                }
        }
    
    /**
     * Download the recognition model
     */
    private suspend fun downloadModel(model: DigitalInkRecognitionModel): Boolean = 
        suspendCancellableCoroutine { continuation ->
            val remoteModelManager = RemoteModelManager.getInstance()
            
            remoteModelManager.download(model, DownloadConditions.Builder().build())
                .addOnSuccessListener {
                    continuation.resume(true)
                }
                .addOnFailureListener { e ->
                    continuation.resumeWithException(e)
                }
        }
    
    /**
     * Recognize ink strokes
     * 
     * @param strokes List of stroke data with points
     * @return Recognition result with candidates
     */
    suspend fun recognize(strokes: List<InkStrokeData>): RecognitionResponse = withContext(Dispatchers.IO) {
        val recognizerInstance = recognizer 
            ?: return@withContext RecognitionResponse.Error("Recognizer not initialized").also {
                 android.util.Log.e("InkRecognition", "Recognizer not initialized during recognize call")
            }
        
        if (strokes.isEmpty()) {
            return@withContext RecognitionResponse.Empty
        }
        
        try {
            android.util.Log.d("InkRecognition", "Starting recognition for ${strokes.size} strokes")
            // Build ML Kit Ink object
            val inkBuilder = Ink.builder()
            
            strokes.forEach { strokeData ->
                val strokeBuilder = Ink.Stroke.builder()
                
                strokeData.points.forEach { point ->
                    strokeBuilder.addPoint(
                        Ink.Point.create(point.x, point.y, point.timestamp)
                    )
                }
                
                inkBuilder.addStroke(strokeBuilder.build())
            }
            
            val ink = inkBuilder.build()
            
            // Perform recognition
            val result = recognizeInk(recognizerInstance, ink)
            
            if (result.candidates.isEmpty()) {
                android.util.Log.d("InkRecognition", "No candidates found")
                RecognitionResponse.Empty
            } else {
                android.util.Log.d("InkRecognition", "Recognition successful: ${result.candidates.first().text}")
                RecognitionResponse.Success(
                    candidates = result.candidates.map { it.text },
                    bestCandidate = result.candidates.first().text
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("InkRecognition", "Recognition failed", e)
            RecognitionResponse.Error(e.message ?: "Recognition failed")
        }
    }
    
    private suspend fun recognizeInk(
        recognizer: DigitalInkRecognizer,
        ink: Ink
    ): RecognitionResult = suspendCancellableCoroutine { continuation ->
        recognizer.recognize(ink)
            .addOnSuccessListener { result ->
                continuation.resume(result)
            }
            .addOnFailureListener { e ->
                continuation.resumeWithException(e)
            }
    }
    
    /**
     * Clean up resources
     */
    fun close() {
        recognizer?.close()
        recognizer = null
    }
}

/**
 * Ink stroke data for recognition
 */
data class InkStrokeData(
    val id: String,
    val points: List<InkPointData>
)

data class InkPointData(
    val x: Float,
    val y: Float,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Recognition response
 */
sealed class RecognitionResponse {
    data class Success(
        val candidates: List<String>,
        val bestCandidate: String
    ) : RecognitionResponse()
    
    data object Empty : RecognitionResponse()
    
    data class Error(val message: String) : RecognitionResponse()
}
