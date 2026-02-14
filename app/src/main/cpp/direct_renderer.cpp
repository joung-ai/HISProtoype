/**
 * direct_renderer.cpp
 *
 * Front-buffer OpenGL ES 3.0 renderer for sub-10ms latency.
 * Bypasses double-buffering by rendering directly to the front buffer.
 */

#include "include/neurohis_canvas.h"
#include <android/log.h>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <cmath>
#include <vector>

#define LOG_TAG "NativeCanvas"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace neurohis {

/**
 * OpenGL ES shader source for stroke rendering.
 * Uses instanced rendering for efficient segment drawing.
 */
static const char* VERTEX_SHADER_SOURCE = R"(#version 300 es
    layout(location = 0) in vec2 aPosition;
    layout(location = 1) in float aPressure;
    layout(location = 2) in vec4 aColor;

    uniform mat4 uProjection;
    uniform float uBaseWidth;

    out vec4 vColor;
    out float vPressure;

    void main() {
        vColor = aColor;
        vPressure = aPressure;
        gl_Position = uProjection * vec4(aPosition, 0.0, 1.0);
        gl_PointSize = uBaseWidth * aPressure;
    }
)";

static const char* FRAGMENT_SHADER_SOURCE = R"(#version 300 es
    precision mediump float;

    in vec4 vColor;
    in float vPressure;

    out vec4 fragColor;

    void main() {
        // Smooth circular point with antialiasing
        vec2 coord = gl_PointCoord - vec2(0.5);
        float dist = length(coord);

        if (dist > 0.5) {
            discard;
        }

        // Soft edge for antialiasing
        float alpha = 1.0 - smoothstep(0.4, 0.5, dist);
        fragColor = vec4(vColor.rgb, vColor.a * alpha);
    }
)";

/**
 * Line segment shader for connecting points.
 */
static const char* LINE_VERTEX_SHADER = R"(#version 300 es
    layout(location = 0) in vec2 aPosition;
    layout(location = 1) in vec4 aColor;

    uniform mat4 uProjection;

    out vec4 vColor;

    void main() {
        vColor = aColor;
        gl_Position = uProjection * vec4(aPosition, 0.0, 1.0);
    }
)";

static const char* LINE_FRAGMENT_SHADER = R"(#version 300 es
    precision mediump float;

    in vec4 vColor;
    out vec4 fragColor;

    void main() {
        fragColor = vColor;
    }
)";

class DirectRenderer {
public:
    DirectRenderer();
    ~DirectRenderer();

    bool initialize(ANativeWindow* window, const RendererConfig& config);
    void destroy();

    void beginFrame();
    void endFrame();

    void renderSegment(float x1, float y1, float x2, float y2,
                       float pressure, uint32_t color, float width);

    void renderStroke(const InkStroke& stroke);
    void clear(float r, float g, float b, float a);
    void onSurfaceChanged(int32_t width, int32_t height);

    bool isInitialized() const { return m_initialized; }

private:
    bool setupEGL(ANativeWindow* window);
    bool setupShaders();
    bool setupBuffers();
    void updateProjection();
    GLuint compileShader(GLenum type, const char* source);
    GLuint linkProgram(GLuint vertexShader, GLuint fragmentShader);

    bool m_initialized;
    RendererConfig m_config;

    // EGL context
    EGLDisplay m_display;
    EGLSurface m_surface;
    EGLContext m_context;
    ANativeWindow* m_window;

    // Shaders
    GLuint m_pointProgram;
    GLuint m_lineProgram;

    // Uniforms
    GLint m_pointProjectionLoc;
    GLint m_pointBaseWidthLoc;
    GLint m_lineProjectionLoc;

    // Buffers
    GLuint m_vao;
    GLuint m_vbo;

    // Projection matrix (orthographic)
    float m_projection[16];
};

DirectRenderer::DirectRenderer()
    : m_initialized(false)
    , m_display(EGL_NO_DISPLAY)
    , m_surface(EGL_NO_SURFACE)
    , m_context(EGL_NO_CONTEXT)
    , m_window(nullptr)
    , m_pointProgram(0)
    , m_lineProgram(0)
    , m_vao(0)
    , m_vbo(0)
{
    memset(m_projection, 0, sizeof(m_projection));
}

DirectRenderer::~DirectRenderer() {
    destroy();
}

bool DirectRenderer::initialize(ANativeWindow* window, const RendererConfig& config) {
    if (m_initialized) {
        LOGE("Renderer already initialized");
        return false;
    }

    m_config = config;
    m_window = window;

    if (!setupEGL(window)) {
        LOGE("Failed to setup EGL");
        return false;
    }

    if (!setupShaders()) {
        LOGE("Failed to setup shaders");
        destroy();
        return false;
    }

    if (!setupBuffers()) {
        LOGE("Failed to setup buffers");
        destroy();
        return false;
    }

    // Enable blending for antialiased strokes
    glEnable(GL_BLEND);
    glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

    // Note: GL_PROGRAM_POINT_SIZE is not needed in OpenGL ES 3.0
    // gl_PointSize in vertex shader works automatically

    // Clear to white (paper background)
    glClearColor(1.0f, 1.0f, 1.0f, 1.0f);
    glClear(GL_COLOR_BUFFER_BIT);

    updateProjection();

    m_initialized = true;
    LOGI("DirectRenderer initialized: %dx%d", config.surface_width, config.surface_height);
    return true;
}

void DirectRenderer::destroy() {
    if (m_pointProgram) {
        glDeleteProgram(m_pointProgram);
        m_pointProgram = 0;
    }
    if (m_lineProgram) {
        glDeleteProgram(m_lineProgram);
        m_lineProgram = 0;
    }
    if (m_vbo) {
        glDeleteBuffers(1, &m_vbo);
        m_vbo = 0;
    }
    if (m_vao) {
        glDeleteVertexArrays(1, &m_vao);
        m_vao = 0;
    }

    if (m_display != EGL_NO_DISPLAY) {
        eglMakeCurrent(m_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
        if (m_context != EGL_NO_CONTEXT) {
            eglDestroyContext(m_display, m_context);
        }
        if (m_surface != EGL_NO_SURFACE) {
            eglDestroySurface(m_display, m_surface);
        }
        eglTerminate(m_display);
    }

    m_display = EGL_NO_DISPLAY;
    m_surface = EGL_NO_SURFACE;
    m_context = EGL_NO_CONTEXT;
    m_window = nullptr;
    m_initialized = false;

    LOGI("DirectRenderer destroyed");
}

bool DirectRenderer::setupEGL(ANativeWindow* window) {
    m_display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (m_display == EGL_NO_DISPLAY) {
        LOGE("eglGetDisplay failed");
        return false;
    }

    EGLint major, minor;
    if (!eglInitialize(m_display, &major, &minor)) {
        LOGE("eglInitialize failed");
        return false;
    }
    LOGI("EGL version: %d.%d", major, minor);

    // Request OpenGL ES 3.0 with front-buffer rendering capability
    EGLint configAttribs[] = {
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT,
        EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
        EGL_RED_SIZE, 8,
        EGL_GREEN_SIZE, 8,
        EGL_BLUE_SIZE, 8,
        EGL_ALPHA_SIZE, 8,
        EGL_DEPTH_SIZE, 0,  // No depth buffer needed for 2D
        EGL_STENCIL_SIZE, 0,
        EGL_NONE
    };

    EGLConfig config;
    EGLint numConfigs;
    if (!eglChooseConfig(m_display, configAttribs, &config, 1, &numConfigs) || numConfigs == 0) {
        LOGE("eglChooseConfig failed");
        return false;
    }

    // Create window surface
    // For front-buffer rendering, we use EGL_SINGLE_BUFFER if available
    EGLint surfaceAttribs[] = {
        EGL_RENDER_BUFFER, m_config.use_front_buffer ? EGL_SINGLE_BUFFER : EGL_BACK_BUFFER,
        EGL_NONE
    };

    m_surface = eglCreateWindowSurface(m_display, config, window, surfaceAttribs);
    if (m_surface == EGL_NO_SURFACE) {
        // Fall back to default surface if single buffer not supported
        LOGI("Single buffer not supported, using double buffer");
        m_surface = eglCreateWindowSurface(m_display, config, window, nullptr);
        if (m_surface == EGL_NO_SURFACE) {
            LOGE("eglCreateWindowSurface failed");
            return false;
        }
    }

    // Create OpenGL ES 3.0 context
    EGLint contextAttribs[] = {
        EGL_CONTEXT_CLIENT_VERSION, 3,
        EGL_NONE
    };

    m_context = eglCreateContext(m_display, config, EGL_NO_CONTEXT, contextAttribs);
    if (m_context == EGL_NO_CONTEXT) {
        LOGE("eglCreateContext failed");
        return false;
    }

    if (!eglMakeCurrent(m_display, m_surface, m_surface, m_context)) {
        LOGE("eglMakeCurrent failed");
        return false;
    }

    // Query actual surface dimensions
    eglQuerySurface(m_display, m_surface, EGL_WIDTH, &m_config.surface_width);
    eglQuerySurface(m_display, m_surface, EGL_HEIGHT, &m_config.surface_height);

    LOGI("EGL setup complete: %dx%d", m_config.surface_width, m_config.surface_height);
    return true;
}

bool DirectRenderer::setupShaders() {
    // Point shader program
    GLuint pointVS = compileShader(GL_VERTEX_SHADER, VERTEX_SHADER_SOURCE);
    GLuint pointFS = compileShader(GL_FRAGMENT_SHADER, FRAGMENT_SHADER_SOURCE);
    if (!pointVS || !pointFS) return false;

    m_pointProgram = linkProgram(pointVS, pointFS);
    glDeleteShader(pointVS);
    glDeleteShader(pointFS);
    if (!m_pointProgram) return false;

    m_pointProjectionLoc = glGetUniformLocation(m_pointProgram, "uProjection");
    m_pointBaseWidthLoc = glGetUniformLocation(m_pointProgram, "uBaseWidth");

    // Line shader program
    GLuint lineVS = compileShader(GL_VERTEX_SHADER, LINE_VERTEX_SHADER);
    GLuint lineFS = compileShader(GL_FRAGMENT_SHADER, LINE_FRAGMENT_SHADER);
    if (!lineVS || !lineFS) return false;

    m_lineProgram = linkProgram(lineVS, lineFS);
    glDeleteShader(lineVS);
    glDeleteShader(lineFS);
    if (!m_lineProgram) return false;

    m_lineProjectionLoc = glGetUniformLocation(m_lineProgram, "uProjection");

    return true;
}

bool DirectRenderer::setupBuffers() {
    glGenVertexArrays(1, &m_vao);
    glGenBuffers(1, &m_vbo);

    glBindVertexArray(m_vao);
    glBindBuffer(GL_ARRAY_BUFFER, m_vbo);

    // Pre-allocate buffer for dynamic stroke data
    glBufferData(GL_ARRAY_BUFFER, 1024 * sizeof(StrokeVertex), nullptr, GL_DYNAMIC_DRAW);

    glBindVertexArray(0);
    return true;
}

void DirectRenderer::updateProjection() {
    // Orthographic projection matrix
    float left = 0.0f;
    float right = static_cast<float>(m_config.surface_width);
    float bottom = static_cast<float>(m_config.surface_height);
    float top = 0.0f;
    float near = -1.0f;
    float far = 1.0f;

    memset(m_projection, 0, sizeof(m_projection));
    m_projection[0] = 2.0f / (right - left);
    m_projection[5] = 2.0f / (top - bottom);
    m_projection[10] = -2.0f / (far - near);
    m_projection[12] = -(right + left) / (right - left);
    m_projection[13] = -(top + bottom) / (top - bottom);
    m_projection[14] = -(far + near) / (far - near);
    m_projection[15] = 1.0f;
}

GLuint DirectRenderer::compileShader(GLenum type, const char* source) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);

    GLint status;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &status);
    if (!status) {
        char log[512];
        glGetShaderInfoLog(shader, sizeof(log), nullptr, log);
        LOGE("Shader compilation failed: %s", log);
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

GLuint DirectRenderer::linkProgram(GLuint vertexShader, GLuint fragmentShader) {
    GLuint program = glCreateProgram();
    glAttachShader(program, vertexShader);
    glAttachShader(program, fragmentShader);
    glLinkProgram(program);

    GLint status;
    glGetProgramiv(program, GL_LINK_STATUS, &status);
    if (!status) {
        char log[512];
        glGetProgramInfoLog(program, sizeof(log), nullptr, log);
        LOGE("Program linking failed: %s", log);
        glDeleteProgram(program);
        return 0;
    }
    return program;
}

void DirectRenderer::beginFrame() {
    // No-op for immediate mode rendering
}

void DirectRenderer::endFrame() {
    // For front-buffer rendering, we call glFlush instead of eglSwapBuffers
    if (m_config.use_front_buffer) {
        glFlush();
    } else {
        eglSwapBuffers(m_display, m_surface);
    }
}

void DirectRenderer::renderSegment(float x1, float y1, float x2, float y2,
                                   float pressure, uint32_t color, float width) {
    // Extract color components
    float a = ((color >> 24) & 0xFF) / 255.0f;
    float r = ((color >> 16) & 0xFF) / 255.0f;
    float g = ((color >> 8) & 0xFF) / 255.0f;
    float b = (color & 0xFF) / 255.0f;

    // Calculate perpendicular offset for line width
    float dx = x2 - x1;
    float dy = y2 - y1;
    float len = std::sqrt(dx * dx + dy * dy);
    if (len < 0.001f) len = 0.001f;

    float halfWidth = width * pressure * 0.5f;
    float nx = -dy / len * halfWidth;
    float ny = dx / len * halfWidth;

    // Create quad vertices for thick line
    float vertices[] = {
        // Position           Color
        x1 - nx, y1 - ny,    r, g, b, a,
        x1 + nx, y1 + ny,    r, g, b, a,
        x2 - nx, y2 - ny,    r, g, b, a,
        x2 + nx, y2 + ny,    r, g, b, a,
    };

    glUseProgram(m_lineProgram);
    glUniformMatrix4fv(m_lineProjectionLoc, 1, GL_FALSE, m_projection);

    glBindVertexArray(m_vao);
    glBindBuffer(GL_ARRAY_BUFFER, m_vbo);
    glBufferSubData(GL_ARRAY_BUFFER, 0, sizeof(vertices), vertices);

    // Position attribute
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)0);

    // Color attribute
    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 4, GL_FLOAT, GL_FALSE, 6 * sizeof(float), (void*)(2 * sizeof(float)));

    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);

    // Draw round caps at endpoints
    glUseProgram(m_pointProgram);
    glUniformMatrix4fv(m_pointProjectionLoc, 1, GL_FALSE, m_projection);
    glUniform1f(m_pointBaseWidthLoc, width);

    float pointData[] = {
        x1, y1, pressure, r, g, b, a,
        x2, y2, pressure, r, g, b, a,
    };

    glBufferSubData(GL_ARRAY_BUFFER, 0, sizeof(pointData), pointData);

    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 2, GL_FLOAT, GL_FALSE, 7 * sizeof(float), (void*)0);

    glEnableVertexAttribArray(1);
    glVertexAttribPointer(1, 1, GL_FLOAT, GL_FALSE, 7 * sizeof(float), (void*)(2 * sizeof(float)));

    glEnableVertexAttribArray(2);
    glVertexAttribPointer(2, 4, GL_FLOAT, GL_FALSE, 7 * sizeof(float), (void*)(3 * sizeof(float)));

    glDrawArrays(GL_POINTS, 0, 2);

    glBindVertexArray(0);

    // Immediate flush for minimal latency
    glFlush();
}

void DirectRenderer::renderStroke(const InkStroke& stroke) {
    if (stroke.points.size() < 2) return;

    for (size_t i = 1; i < stroke.points.size(); ++i) {
        const auto& p1 = stroke.points[i - 1];
        const auto& p2 = stroke.points[i];
        renderSegment(p1.x, p1.y, p2.x, p2.y, p2.pressure, stroke.color_argb, stroke.stroke_width);
    }
}

void DirectRenderer::clear(float r, float g, float b, float a) {
    glClearColor(r, g, b, a);
    glClear(GL_COLOR_BUFFER_BIT);
    glFlush();
}

void DirectRenderer::onSurfaceChanged(int32_t width, int32_t height) {
    m_config.surface_width = width;
    m_config.surface_height = height;
    glViewport(0, 0, width, height);
    updateProjection();
    LOGI("Surface changed: %dx%d", width, height);
}

// Global renderer instance accessor for NativeCanvas
static DirectRenderer* g_renderer = nullptr;

DirectRenderer* getRenderer() {
    if (!g_renderer) {
        g_renderer = new DirectRenderer();
    }
    return g_renderer;
}

void destroyRenderer() {
    if (g_renderer) {
        delete g_renderer;
        g_renderer = nullptr;
    }
}

// ============================================================================
// C-compatible wrapper functions for use by neurohis_canvas.cpp
// ============================================================================

bool renderer_initialize(DirectRenderer* r, ANativeWindow* window, const RendererConfig& config) {
    if (r) return r->initialize(window, config);
    return false;
}

void renderer_destroy(DirectRenderer* r) {
    if (r) r->destroy();
}

void renderer_renderSegment(DirectRenderer* r, float x1, float y1, float x2, float y2,
                            float pressure, uint32_t color, float width) {
    if (r) r->renderSegment(x1, y1, x2, y2, pressure, color, width);
}

void renderer_renderStroke(DirectRenderer* r, const InkStroke& stroke) {
    if (r) r->renderStroke(stroke);
}

void renderer_clear(DirectRenderer* r, float red, float green, float blue, float alpha) {
    if (r) r->clear(red, green, blue, alpha);
}

void renderer_onSurfaceChanged(DirectRenderer* r, int32_t width, int32_t height) {
    if (r) r->onSurfaceChanged(width, height);
}

bool renderer_isInitialized(DirectRenderer* r) {
    return r ? r->isInitialized() : false;
}

} // namespace neurohis
