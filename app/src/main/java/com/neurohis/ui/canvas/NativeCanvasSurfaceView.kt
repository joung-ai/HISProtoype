package com.neurohis.ui.canvas

import android.content.Context
import android.graphics.PixelFormat
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * SurfaceView wrapper for native canvas rendering.
 *
 * This view provides the Surface required by the native OpenGL ES renderer.
 * It handles:
 * - Surface lifecycle (created, changed, destroyed)
 * - Touch event dispatch to native code
 * - Tool settings synchronization
 *
 * Usage with Compose:
 * ```kotlin
 * AndroidView(
 *     factory = { context ->
 *         NativeCanvasSurfaceView(context).apply {
 *             setStrokeColor(Color.Black)
 *             setStrokeWidth(3f)
 *         }
 *     },
 *     modifier = Modifier.fillMaxSize()
 * )
 * ```
 */
class NativeCanvasSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {

    companion object {
        private const val TAG = "NativeCanvasSurfaceView"
    }

    /** Handle to the native canvas instance. 0 = not initialized */
    private var nativeHandle: Long = 0

    /** Current stroke color in ARGB format */
    private var currentColor: Int = 0xFF000000.toInt() // Black

    /** Current stroke width in pixels */
    private var currentWidth: Float = 3f

    /** Callback for stroke events */
    var onStrokeCompleted: (() -> Unit)? = null

    /** Callback for native canvas ready */
    var onCanvasReady: ((Long) -> Unit)? = null

    /** Track if we're in a stroke */
    private var isDrawing = false

    init {
        // Configure SurfaceView for optimal rendering
        holder.addCallback(this)
        holder.setFormat(PixelFormat.TRANSLUCENT)

        // Enable hardware acceleration
        setZOrderOnTop(false)
        setWillNotDraw(false)

        Log.d(TAG, "NativeCanvasSurfaceView initialized")
    }

    // =========================================================================
    // SurfaceHolder.Callback Implementation
    // =========================================================================

    override fun surfaceCreated(holder: SurfaceHolder) {
        Log.d(TAG, "Surface created")

        // Initialize native renderer with the surface
        nativeHandle = NativeCanvas.initRenderer(holder.surface)

        if (nativeHandle != 0L) {
            Log.d(TAG, "Native canvas initialized with handle: $nativeHandle")

            // Apply current settings
            NativeCanvas.setStrokeColor(nativeHandle, currentColor)
            NativeCanvas.setStrokeWidth(nativeHandle, currentWidth)

            // Notify listener
            onCanvasReady?.invoke(nativeHandle)
        } else {
            Log.e(TAG, "Failed to initialize native canvas")
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        Log.d(TAG, "Surface changed: ${width}x$height, format: $format")

        if (nativeHandle != 0L) {
            NativeCanvas.onSurfaceChanged(nativeHandle, width, height)
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        Log.d(TAG, "Surface destroyed")

        if (nativeHandle != 0L) {
            NativeCanvas.destroyRenderer(nativeHandle)
            nativeHandle = 0
        }
    }

    // =========================================================================
    // Touch Event Handling
    // =========================================================================

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (nativeHandle == 0L) {
            Log.w(TAG, "Touch event ignored: native canvas not ready")
            return false
        }

        // Track stroke state for callbacks
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDrawing = true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDrawing) {
                    isDrawing = false
                    onStrokeCompleted?.invoke()
                }
            }
        }

        // Dispatch to native code for immediate rendering
        return NativeCanvas.onTouchEvent(nativeHandle, event)
    }

    // =========================================================================
    // Tool Settings
    // =========================================================================

    /**
     * Set the stroke color.
     *
     * @param color Compose Color
     */
    fun setStrokeColor(color: Color) {
        currentColor = color.toArgb()
        if (nativeHandle != 0L) {
            NativeCanvas.setStrokeColor(nativeHandle, currentColor)
        }
    }

    /**
     * Set the stroke color from ARGB int.
     *
     * @param argb Color in ARGB format
     */
    fun setStrokeColorArgb(argb: Int) {
        currentColor = argb
        if (nativeHandle != 0L) {
            NativeCanvas.setStrokeColor(nativeHandle, currentColor)
        }
    }

    /**
     * Set the stroke width.
     *
     * @param width Width in pixels
     */
    fun setStrokeWidth(width: Float) {
        currentWidth = width
        if (nativeHandle != 0L) {
            NativeCanvas.setStrokeWidth(nativeHandle, currentWidth)
        }
    }

    // =========================================================================
    // Canvas Operations
    // =========================================================================

    /**
     * Clear all strokes.
     */
    fun clear() {
        if (nativeHandle != 0L) {
            NativeCanvas.clear(nativeHandle)
        }
    }

    /**
     * Undo the last stroke.
     *
     * @return true if a stroke was undone
     */
    fun undo(): Boolean {
        return if (nativeHandle != 0L) {
            NativeCanvas.undo(nativeHandle)
        } else {
            false
        }
    }

    /**
     * Force a full redraw.
     */
    fun redraw() {
        if (nativeHandle != 0L) {
            NativeCanvas.redraw(nativeHandle)
        }
    }

    // =========================================================================
    // Data Export
    // =========================================================================

    /**
     * Get stroke data for sync/storage.
     *
     * @return Serialized stroke data, or null if not available
     */
    fun getStrokeData(): ByteArray? {
        return if (nativeHandle != 0L) {
            NativeCanvas.getStrokeData(nativeHandle)
        } else {
            null
        }
    }

    /**
     * Get encrypted stroke data for secure sync.
     *
     * @param key 32-byte AES-256 key
     * @return Encrypted data, or null if not available
     */
    fun encryptForSync(key: ByteArray): ByteArray? {
        require(key.size == 32) { "Key must be 32 bytes for AES-256" }
        return if (nativeHandle != 0L) {
            NativeCanvas.encryptForSync(nativeHandle, key)
        } else {
            null
        }
    }

    // =========================================================================
    // State Queries
    // =========================================================================

    /**
     * Check if the native canvas is ready.
     */
    fun isCanvasReady(): Boolean {
        return nativeHandle != 0L && NativeCanvas.isReady(nativeHandle)
    }

    /**
     * Get the current stroke count.
     */
    fun getStrokeCount(): Int {
        return if (nativeHandle != 0L) {
            NativeCanvas.getStrokeCount(nativeHandle)
        } else {
            0
        }
    }

    /**
     * Get the native handle for direct access.
     * Use with caution - prefer using this view's methods.
     */
    fun getNativeHandle(): Long = nativeHandle

    // =========================================================================
    // Lifecycle
    // =========================================================================

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Log.d(TAG, "Detached from window")

        // Ensure native resources are released
        if (nativeHandle != 0L) {
            NativeCanvas.destroyRenderer(nativeHandle)
            nativeHandle = 0
        }
    }
}
