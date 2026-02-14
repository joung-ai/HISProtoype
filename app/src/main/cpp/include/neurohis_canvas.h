/**
 * neurohis_canvas.h
 *
 * Main header for the NeuroHIS native canvas library.
 * Defines the public API for canvas operations and rendering.
 */

#ifndef NEUROHIS_CANVAS_H
#define NEUROHIS_CANVAS_H

#include "stroke_types.h"
#include <android/native_window.h>

namespace neurohis {

// Forward declarations
class DirectRenderer;

/**
 * Native canvas controller.
 * Manages stroke state and delegates rendering to DirectRenderer.
 */
class NativeCanvas {
public:
    NativeCanvas();
    ~NativeCanvas();

    /**
     * Initialize the canvas with a native window surface.
     * @param window ANativeWindow from SurfaceView
     * @param config Renderer configuration
     * @return true on success
     */
    bool initialize(ANativeWindow* window, const RendererConfig& config);

    /**
     * Release all resources.
     */
    void destroy();

    /**
     * Handle touch down event. Begins a new stroke.
     * @param x Canvas X coordinate
     * @param y Canvas Y coordinate
     * @param pressure Stylus pressure
     * @param timestamp Hardware timestamp in nanoseconds
     */
    void onTouchDown(float x, float y, float pressure, int64_t timestamp);

    /**
     * Handle touch move event. Extends current stroke.
     * Renders immediately for minimal latency.
     */
    void onTouchMove(float x, float y, float pressure, int64_t timestamp);

    /**
     * Handle touch up event. Finalizes current stroke.
     */
    void onTouchUp(float x, float y, float pressure, int64_t timestamp);

    /**
     * Handle touch cancel event.
     */
    void onTouchCancel();

    /**
     * Process historical events from a batched MotionEvent.
     * @param points Array of historical points
     * @param count Number of points
     */
    void processHistoricalPoints(const StrokePoint* points, size_t count);

    /**
     * Set the current stroke color.
     * @param argb Color in ARGB format
     */
    void setStrokeColor(uint32_t argb);

    /**
     * Set the current stroke width.
     * @param width Width in pixels
     */
    void setStrokeWidth(float width);

    /**
     * Clear all strokes from the canvas.
     */
    void clear();

    /**
     * Undo the last completed stroke.
     * @return true if a stroke was removed
     */
    bool undo();

    /**
     * Force a full redraw of all strokes.
     */
    void redraw();

    /**
     * Get serialized stroke data for sync.
     * @param outData Pointer to receive allocated data (caller must free)
     * @param outSize Pointer to receive data size
     * @return true on success
     */
    bool getStrokeData(uint8_t** outData, size_t* outSize) const;

    /**
     * Get points for ML Kit recognition.
     * @return Vector of all stroke points from current/recent strokes
     */
    std::vector<StrokePoint> getPointsForRecognition() const;

    /**
     * Update surface dimensions after resize.
     */
    void onSurfaceChanged(int32_t width, int32_t height);

    /**
     * Check if canvas is initialized and ready.
     */
    bool isReady() const { return m_initialized; }

    /**
     * Get current stroke count.
     */
    size_t getStrokeCount() const { return m_state.strokes.size(); }

private:
    bool m_initialized;
    CanvasState m_state;
    DirectRenderer* m_renderer;
    RendererConfig m_config;

    // Last known position for delta rendering
    float m_lastX;
    float m_lastY;
    bool m_hasLastPoint;

    // Rendering helpers
    void renderNewSegment(float x1, float y1, float x2, float y2, float pressure);
};

} // namespace neurohis

#endif // NEUROHIS_CANVAS_H
