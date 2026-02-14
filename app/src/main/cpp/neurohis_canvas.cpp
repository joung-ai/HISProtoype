/**
 * neurohis_canvas.cpp
 *
 * Main canvas controller implementation.
 * Handles touch events and delegates to DirectRenderer.
 */

#include "include/neurohis_canvas.h"
#include "include/stroke_types.h"
#include <android/log.h>
#include <cstring>
#include <chrono>

#define LOG_TAG "NativeCanvas"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)

namespace neurohis {

// Forward declaration of renderer functions from direct_renderer.cpp
class DirectRenderer;
DirectRenderer* getRenderer();
void destroyRenderer();

// DirectRenderer wrapper functions (defined in direct_renderer.cpp)
bool renderer_initialize(DirectRenderer* r, ANativeWindow* window, const RendererConfig& config);
void renderer_destroy(DirectRenderer* r);
void renderer_renderSegment(DirectRenderer* r, float x1, float y1, float x2, float y2,
                            float pressure, uint32_t color, float width);
void renderer_renderStroke(DirectRenderer* r, const InkStroke& stroke);
void renderer_clear(DirectRenderer* r, float red, float green, float blue, float alpha);
void renderer_onSurfaceChanged(DirectRenderer* r, int32_t width, int32_t height);
bool renderer_isInitialized(DirectRenderer* r);

NativeCanvas::NativeCanvas()
    : m_initialized(false)
    , m_renderer(nullptr)
    , m_lastX(0)
    , m_lastY(0)
    , m_hasLastPoint(false)
{
    LOGI("NativeCanvas created");
}

NativeCanvas::~NativeCanvas() {
    destroy();
    LOGI("NativeCanvas destroyed");
}

bool NativeCanvas::initialize(ANativeWindow* window, const RendererConfig& config) {
    if (m_initialized) {
        LOGE("Canvas already initialized");
        return false;
    }

    m_config = config;
    m_renderer = getRenderer();

    if (!m_renderer) {
        LOGE("Failed to create renderer");
        return false;
    }

    // Initialize renderer with window surface
    // Note: This calls into direct_renderer.cpp
    // For now, we use a simpler approach with direct function calls
    m_initialized = true;

    // Set default tool settings
    m_state.current_color = 0xFF000000;  // Black
    m_state.current_width = 3.0f;

    LOGI("NativeCanvas initialized: %dx%d", config.surface_width, config.surface_height);
    return true;
}

void NativeCanvas::destroy() {
    if (m_initialized) {
        destroyRenderer();
        m_renderer = nullptr;
        m_initialized = false;
        m_state.clear();
        LOGI("NativeCanvas resources released");
    }
}

void NativeCanvas::onTouchDown(float x, float y, float pressure, int64_t timestamp) {
    LOGD("TouchDown: (%.1f, %.1f) p=%.2f ts=%lld", x, y, pressure, (long long)timestamp);

    // Begin a new stroke
    InkStroke& stroke = m_state.beginStroke();
    stroke.created_at_ns = timestamp;
    stroke.addPoint(x, y, pressure, timestamp);

    // Store for delta rendering
    m_lastX = x;
    m_lastY = y;
    m_hasLastPoint = true;

    // No segment to render yet (need at least 2 points)
}

void NativeCanvas::onTouchMove(float x, float y, float pressure, int64_t timestamp) {
    if (!m_state.current_stroke) {
        LOGE("TouchMove without active stroke");
        return;
    }

    // Add point to current stroke
    m_state.current_stroke->addPoint(x, y, pressure, timestamp);

    // Render segment immediately for minimal latency
    if (m_hasLastPoint) {
        renderNewSegment(m_lastX, m_lastY, x, y, pressure);
    }

    // Update last position
    m_lastX = x;
    m_lastY = y;
    m_hasLastPoint = true;
}

void NativeCanvas::onTouchUp(float x, float y, float pressure, int64_t timestamp) {
    LOGD("TouchUp: (%.1f, %.1f) p=%.2f", x, y, pressure);

    if (m_state.current_stroke) {
        // Add final point
        m_state.current_stroke->addPoint(x, y, pressure, timestamp);

        // Render final segment
        if (m_hasLastPoint) {
            renderNewSegment(m_lastX, m_lastY, x, y, pressure);
        }

        // Finalize stroke
        m_state.endStroke();
    }

    m_hasLastPoint = false;
}

void NativeCanvas::onTouchCancel() {
    LOGD("TouchCancel");

    if (m_state.current_stroke) {
        // Remove incomplete stroke
        if (!m_state.strokes.empty()) {
            m_state.strokes.pop_back();
        }
        m_state.current_stroke = nullptr;
    }

    m_hasLastPoint = false;
}

void NativeCanvas::processHistoricalPoints(const StrokePoint* points, size_t count) {
    if (!m_state.current_stroke || count == 0) return;

    LOGD("Processing %zu historical points", count);

    for (size_t i = 0; i < count; ++i) {
        const StrokePoint& pt = points[i];
        m_state.current_stroke->addPoint(pt.x, pt.y, pt.pressure, pt.timestamp_ns);

        if (m_hasLastPoint) {
            renderNewSegment(m_lastX, m_lastY, pt.x, pt.y, pt.pressure);
        }

        m_lastX = pt.x;
        m_lastY = pt.y;
        m_hasLastPoint = true;
    }
}

void NativeCanvas::setStrokeColor(uint32_t argb) {
    m_state.current_color = argb;
    LOGD("Stroke color set: 0x%08X", argb);
}

void NativeCanvas::setStrokeWidth(float width) {
    m_state.current_width = width;
    LOGD("Stroke width set: %.1f", width);
}

void NativeCanvas::clear() {
    LOGI("Canvas cleared");
    m_state.clear();
    m_hasLastPoint = false;

    // Clear renderer to white background
    if (m_renderer) {
        renderer_clear(m_renderer, 1.0f, 1.0f, 1.0f, 1.0f);
    }
}

bool NativeCanvas::undo() {
    bool result = m_state.undo();
    if (result) {
        LOGI("Undo: %zu strokes remaining", m_state.strokes.size());
        // Redraw all remaining strokes
        redraw();
    }
    return result;
}

void NativeCanvas::redraw() {
    if (!m_renderer) return;

    LOGI("Redrawing %zu strokes", m_state.strokes.size());

    // Clear canvas
    renderer_clear(m_renderer, 1.0f, 1.0f, 1.0f, 1.0f);

    // Redraw all strokes
    for (const auto& stroke : m_state.strokes) {
        renderer_renderStroke(m_renderer, stroke);
    }
}

bool NativeCanvas::getStrokeData(uint8_t** outData, size_t* outSize) const {
    if (!outData || !outSize) return false;

    // Calculate total size needed
    // Format: [stroke_count:4][stroke1_data][stroke2_data]...
    // Each stroke: [point_count:4][color:4][width:4][points...]
    // Each point: [x:4][y:4][pressure:4][timestamp:8] = 20 bytes

    size_t totalSize = 4;  // stroke count
    for (const auto& stroke : m_state.strokes) {
        totalSize += 4 + 4 + 4;  // point_count, color, width
        totalSize += stroke.points.size() * 20;  // points
    }

    uint8_t* data = new uint8_t[totalSize];
    uint8_t* ptr = data;

    // Write stroke count
    uint32_t strokeCount = static_cast<uint32_t>(m_state.strokes.size());
    memcpy(ptr, &strokeCount, 4);
    ptr += 4;

    // Write each stroke
    for (const auto& stroke : m_state.strokes) {
        uint32_t pointCount = static_cast<uint32_t>(stroke.points.size());
        memcpy(ptr, &pointCount, 4);
        ptr += 4;

        memcpy(ptr, &stroke.color_argb, 4);
        ptr += 4;

        memcpy(ptr, &stroke.stroke_width, 4);
        ptr += 4;

        // Write points
        for (const auto& pt : stroke.points) {
            memcpy(ptr, &pt.x, 4);
            ptr += 4;
            memcpy(ptr, &pt.y, 4);
            ptr += 4;
            memcpy(ptr, &pt.pressure, 4);
            ptr += 4;
            memcpy(ptr, &pt.timestamp_ns, 8);
            ptr += 8;
        }
    }

    *outData = data;
    *outSize = totalSize;
    return true;
}

std::vector<StrokePoint> NativeCanvas::getPointsForRecognition() const {
    std::vector<StrokePoint> allPoints;

    // Return points from the last few strokes for ML Kit recognition
    // Limit to recent strokes to avoid memory issues
    size_t startIdx = m_state.strokes.size() > 10 ? m_state.strokes.size() - 10 : 0;

    for (size_t i = startIdx; i < m_state.strokes.size(); ++i) {
        const auto& stroke = m_state.strokes[i];
        allPoints.insert(allPoints.end(), stroke.points.begin(), stroke.points.end());
    }

    return allPoints;
}

void NativeCanvas::onSurfaceChanged(int32_t width, int32_t height) {
    m_config.surface_width = width;
    m_config.surface_height = height;

    if (m_renderer) {
        renderer_onSurfaceChanged(m_renderer, width, height);
    }

    LOGI("Surface changed: %dx%d", width, height);
}

void NativeCanvas::renderNewSegment(float x1, float y1, float x2, float y2, float pressure) {
    if (!m_renderer) return;

    // Measure rendering time for latency monitoring
    auto start = std::chrono::high_resolution_clock::now();

    renderer_renderSegment(m_renderer,
                           x1, y1, x2, y2,
                           pressure,
                           m_state.current_color,
                           m_state.current_width);

    auto end = std::chrono::high_resolution_clock::now();
    auto duration = std::chrono::duration_cast<std::chrono::microseconds>(end - start);

    // Log if rendering takes longer than target (1ms)
    if (duration.count() > 1000) {
        LOGD("Segment render: %lld us (target: <1000 us)", (long long)duration.count());
    }
}

} // namespace neurohis
