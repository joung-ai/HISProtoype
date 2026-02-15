package com.neurohis.ui.canvas

import android.view.MotionEvent
import android.view.Surface
import androidx.annotation.Keep

/**
 * JNI Bridge for Native Canvas Rendering
 *
 * Provides sub-10ms latency ink rendering by bypassing Compose
 * and rendering directly to a SurfaceView via OpenGL ES 3.0.
 *
 * Architecture:
 * - C++ Layer: Direct front-buffer rendering with OpenGL ES
 * - Rust Layer: Kalman filter prediction, stroke smoothing, AES-256 encryption
 * - Kotlin Layer: This bridge + ViewModel integration
 */
@Keep
object NativeCanvas {

    /** Tracks whether native canvas library loaded successfully */
    private var nativeLibraryLoaded = false

    /**
     * Load native libraries on class initialization.
     * Order matters: neurohis_stroke (Rust) must be loaded before neurohis_canvas (C++).
     */
    init {
        try {
            // Load Rust library first (provides encryption and prediction)
            System.loadLibrary("neurohis_stroke")
        } catch (e: UnsatisfiedLinkError) {
            // Rust library is optional during initial development
            android.util.Log.w("NativeCanvas", "Rust library not found, encryption disabled: ${e.message}")
        }

        try {
            // Load C++ canvas library
            System.loadLibrary("neurohis_canvas")
            nativeLibraryLoaded = true
            android.util.Log.i("NativeCanvas", "Native canvas library loaded successfully")
        } catch (e: UnsatisfiedLinkError) {
            nativeLibraryLoaded = false
            android.util.Log.w("NativeCanvas", "Native canvas library not available, using Compose fallback: ${e.message}")
        }
    }

    // =========================================================================
    // Lifecycle Methods
    // =========================================================================

    /**
     * Initialize the native renderer with a Surface.
     *
     * @param surface The Surface from a SurfaceView's SurfaceHolder
     * @return A handle to the native canvas instance, or 0 on failure
     */
    @JvmStatic
    external fun initRenderer(surface: Surface): Long

    /**
     * Destroy the native renderer and release all resources.
     *
     * @param handle The handle returned from initRenderer
     */
    @JvmStatic
    external fun destroyRenderer(handle: Long)

    /**
     * Check if the canvas is ready for rendering.
     *
     * @param handle The canvas handle
     * @return true if initialized and ready
     */
    @JvmStatic
    external fun isReady(handle: Long): Boolean

    // =========================================================================
    // Touch Event Handling
    // =========================================================================

    /**
     * Process a touch event and render immediately.
     *
     * This method extracts coordinates, pressure, and timestamps from the
     * MotionEvent and passes them to native code for immediate rendering.
     * Historical events are also processed for smooth stroke interpolation.
     *
     * @param handle The canvas handle
     * @param event The MotionEvent from the View's onTouchEvent
     * @return true if the event was handled
     */
    @JvmStatic
    external fun onTouchEvent(handle: Long, event: MotionEvent): Boolean

    // =========================================================================
    // Tool Settings
    // =========================================================================

    /**
     * Set the stroke color.
     *
     * @param handle The canvas handle
     * @param argb Color in ARGB format (e.g., 0xFF000000 for black)
     */
    @JvmStatic
    external fun setStrokeColor(handle: Long, argb: Int)

    /**
     * Set the stroke width.
     *
     * @param handle The canvas handle
     * @param width Stroke width in pixels
     */
    @JvmStatic
    external fun setStrokeWidth(handle: Long, width: Float)

    // =========================================================================
    // Canvas Operations
    // =========================================================================

    /**
     * Clear all strokes from the canvas.
     *
     * @param handle The canvas handle
     */
    @JvmStatic
    external fun clear(handle: Long)

    /**
     * Undo the last completed stroke.
     *
     * @param handle The canvas handle
     * @return true if a stroke was removed
     */
    @JvmStatic
    external fun undo(handle: Long): Boolean

    /**
     * Force a full redraw of all strokes.
     *
     * @param handle The canvas handle
     */
    @JvmStatic
    external fun redraw(handle: Long)

    /**
     * Notify the canvas of a surface size change.
     *
     * @param handle The canvas handle
     * @param width New width in pixels
     * @param height New height in pixels
     */
    @JvmStatic
    external fun onSurfaceChanged(handle: Long, width: Int, height: Int)

    // =========================================================================
    // Data Export
    // =========================================================================

    /**
     * Get stroke data as a byte array for sync/storage.
     *
     * The format is:
     * - [stroke_count: 4 bytes]
     * - For each stroke:
     *   - [point_count: 4 bytes]
     *   - [color_argb: 4 bytes]
     *   - [stroke_width: 4 bytes]
     *   - For each point:
     *     - [x: 4 bytes]
     *     - [y: 4 bytes]
     *     - [pressure: 4 bytes]
     *     - [timestamp_ns: 8 bytes]
     *
     * @param handle The canvas handle
     * @return Serialized stroke data, or null on error
     */
    @JvmStatic
    external fun getStrokeData(handle: Long): ByteArray?

    /**
     * Encrypt stroke data for secure sync using AES-256-GCM.
     *
     * The output format is:
     * - [nonce: 12 bytes][ciphertext + auth_tag]
     *
     * @param handle The canvas handle
     * @param key 32-byte AES-256 key
     * @return Encrypted stroke data, or null on error
     */
    @JvmStatic
    external fun encryptForSync(handle: Long, key: ByteArray): ByteArray?

    // =========================================================================
    // Debug/Info
    // =========================================================================

    /**
     * Get the current stroke count.
     *
     * @param handle The canvas handle
     * @return Number of strokes on the canvas
     */
    @JvmStatic
    external fun getStrokeCount(handle: Long): Int

    // =========================================================================
    // Kotlin Helper Methods (non-native)
    // =========================================================================

    /**
     * Convert a Compose Color to ARGB int.
     */
    fun colorToArgb(color: androidx.compose.ui.graphics.Color): Int {
        return android.graphics.Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        )
    }

    /**
     * Check if native libraries are available.
     * Returns true only if the C++ canvas library loaded successfully.
     */
    fun isNativeAvailable(): Boolean {
        return nativeLibraryLoaded
    }
}

/**
 * Extension function to easily create a native canvas from a Surface.
 */
fun Surface.createNativeCanvas(): Long {
    return NativeCanvas.initRenderer(this)
}
