/**
 * stroke_types.h
 *
 * Native stroke data structures for sub-10ms latency rendering.
 * These structures are designed for cache-friendly memory layout
 * and direct GPU upload via AHardwareBuffer.
 */

#ifndef NEUROHIS_STROKE_TYPES_H
#define NEUROHIS_STROKE_TYPES_H

#include <cstdint>
#include <vector>

namespace neurohis {

/**
 * Single point in a stroke with full stylus metadata.
 * Packed structure for efficient memory transfer.
 */
struct StrokePoint {
    float x;                    // Canvas X coordinate
    float y;                    // Canvas Y coordinate
    float pressure;             // Pressure (0.0 - 1.0)
    float tilt_x;               // Tilt angle X (-1.0 to 1.0)
    float tilt_y;               // Tilt angle Y (-1.0 to 1.0)
    int64_t timestamp_ns;       // Hardware timestamp in nanoseconds

    StrokePoint() : x(0), y(0), pressure(1.0f), tilt_x(0), tilt_y(0), timestamp_ns(0) {}

    StrokePoint(float x, float y, float pressure, int64_t ts)
        : x(x), y(y), pressure(pressure), tilt_x(0), tilt_y(0), timestamp_ns(ts) {}
};

/**
 * Complete stroke with styling information.
 */
struct InkStroke {
    std::vector<StrokePoint> points;
    uint32_t color_argb;        // Color in ARGB format
    float stroke_width;         // Base stroke width in pixels
    int64_t created_at_ns;      // Creation timestamp
    bool is_complete;           // True when stroke is finalized

    InkStroke() : color_argb(0xFF000000), stroke_width(3.0f),
                  created_at_ns(0), is_complete(false) {}

    void addPoint(float x, float y, float pressure, int64_t ts) {
        points.emplace_back(x, y, pressure, ts);
    }

    void finalize() {
        is_complete = true;
    }

    size_t pointCount() const {
        return points.size();
    }
};

/**
 * Canvas state containing all strokes.
 */
struct CanvasState {
    std::vector<InkStroke> strokes;
    InkStroke* current_stroke;   // Pointer to stroke being drawn (null if none)

    // Current tool settings
    uint32_t current_color;
    float current_width;

    // Canvas transform (for pan/zoom)
    float offset_x;
    float offset_y;
    float scale;

    CanvasState() : current_stroke(nullptr), current_color(0xFF000000),
                    current_width(3.0f), offset_x(0), offset_y(0), scale(1.0f) {}

    InkStroke& beginStroke() {
        strokes.emplace_back();
        current_stroke = &strokes.back();
        current_stroke->color_argb = current_color;
        current_stroke->stroke_width = current_width;
        current_stroke->created_at_ns = 0; // Will be set by first point
        return *current_stroke;
    }

    void endStroke() {
        if (current_stroke) {
            current_stroke->finalize();
            current_stroke = nullptr;
        }
    }

    void clear() {
        strokes.clear();
        current_stroke = nullptr;
    }

    bool undo() {
        if (!strokes.empty() && current_stroke == nullptr) {
            strokes.pop_back();
            return true;
        }
        return false;
    }
};

/**
 * Vertex data for GPU rendering.
 * Packed for direct upload to OpenGL VBO.
 */
struct StrokeVertex {
    float x, y;          // Position
    float u, v;          // Texture coordinates (for round caps)
    float pressure;      // For variable width
    uint32_t color;      // Packed ARGB
};

/**
 * Configuration for the native renderer.
 */
struct RendererConfig {
    int32_t surface_width;
    int32_t surface_height;
    float device_pixel_ratio;
    bool use_front_buffer;       // True for minimal latency
    bool enable_antialiasing;
    int32_t max_strokes;         // Memory limit

    RendererConfig() : surface_width(0), surface_height(0), device_pixel_ratio(1.0f),
                       use_front_buffer(true), enable_antialiasing(true), max_strokes(10000) {}
};

} // namespace neurohis

#endif // NEUROHIS_STROKE_TYPES_H
