/**
 * jni_bridge.cpp
 *
 * JNI bridge between Kotlin and native canvas.
 * Provides external functions callable from com.neurohis.ui.canvas.NativeCanvas
 */

#include <jni.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <android/log.h>
#include <map>
#include <vector>
#include "include/neurohis_canvas.h"
#include "include/stroke_types.h"

#define LOG_TAG "JNI_Bridge"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

using namespace neurohis;

// Store canvas instances by handle
static std::map<jlong, NativeCanvas*> g_canvasInstances;
static jlong g_nextHandle = 1;

/**
 * Initialize the native renderer with a Surface.
 * Returns a handle for future calls.
 */
extern "C" JNIEXPORT jlong JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_initRenderer(
    JNIEnv* env,
    jobject thiz,
    jobject surface
) {
    LOGI("initRenderer called");

    if (!surface) {
        LOGE("Surface is null");
        return 0;
    }

    ANativeWindow* window = ANativeWindow_fromSurface(env, surface);
    if (!window) {
        LOGE("Failed to get ANativeWindow from Surface");
        return 0;
    }

    // Get surface dimensions
    int32_t width = ANativeWindow_getWidth(window);
    int32_t height = ANativeWindow_getHeight(window);

    LOGI("Surface dimensions: %dx%d", width, height);

    // Create canvas instance
    NativeCanvas* canvas = new NativeCanvas();

    RendererConfig config;
    config.surface_width = width;
    config.surface_height = height;
    config.use_front_buffer = true;
    config.enable_antialiasing = true;

    if (!canvas->initialize(window, config)) {
        LOGE("Failed to initialize canvas");
        delete canvas;
        ANativeWindow_release(window);
        return 0;
    }

    // Store instance and return handle
    jlong handle = g_nextHandle++;
    g_canvasInstances[handle] = canvas;

    LOGI("Canvas initialized with handle %lld", (long long)handle);
    return handle;
}

/**
 * Destroy the renderer and release resources.
 */
extern "C" JNIEXPORT void JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_destroyRenderer(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    LOGI("destroyRenderer called for handle %lld", (long long)handle);

    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        it->second->destroy();
        delete it->second;
        g_canvasInstances.erase(it);
        LOGI("Canvas destroyed");
    } else {
        LOGE("Invalid handle: %lld", (long long)handle);
    }
}

/**
 * Handle touch event from MotionEvent.
 * Processes action and extracts touch data.
 */
extern "C" JNIEXPORT jboolean JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_onTouchEvent(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jobject motionEvent
) {
    auto it = g_canvasInstances.find(handle);
    if (it == g_canvasInstances.end()) {
        LOGE("Invalid handle in onTouchEvent: %lld", (long long)handle);
        return JNI_FALSE;
    }

    NativeCanvas* canvas = it->second;

    // Get MotionEvent class and methods
    jclass motionEventClass = env->GetObjectClass(motionEvent);

    jmethodID getActionMethod = env->GetMethodID(motionEventClass, "getAction", "()I");
    jmethodID getXMethod = env->GetMethodID(motionEventClass, "getX", "()F");
    jmethodID getYMethod = env->GetMethodID(motionEventClass, "getY", "()F");
    jmethodID getPressureMethod = env->GetMethodID(motionEventClass, "getPressure", "()F");
    jmethodID getEventTimeMethod = env->GetMethodID(motionEventClass, "getEventTime", "()J");
    jmethodID getHistorySizeMethod = env->GetMethodID(motionEventClass, "getHistorySize", "()I");
    jmethodID getHistoricalXMethod = env->GetMethodID(motionEventClass, "getHistoricalX", "(I)F");
    jmethodID getHistoricalYMethod = env->GetMethodID(motionEventClass, "getHistoricalY", "(I)F");
    jmethodID getHistoricalPressureMethod = env->GetMethodID(motionEventClass, "getHistoricalPressure", "(I)F");
    jmethodID getHistoricalEventTimeMethod = env->GetMethodID(motionEventClass, "getHistoricalEventTime", "(I)J");
    jmethodID getToolTypeMethod = env->GetMethodID(motionEventClass, "getToolType", "(I)I");

    // Extract event data
    jint action = env->CallIntMethod(motionEvent, getActionMethod);
    jfloat x = env->CallFloatMethod(motionEvent, getXMethod);
    jfloat y = env->CallFloatMethod(motionEvent, getYMethod);
    jfloat pressure = env->CallFloatMethod(motionEvent, getPressureMethod);
    jlong eventTime = env->CallLongMethod(motionEvent, getEventTimeMethod);
    jint toolType = env->CallIntMethod(motionEvent, getToolTypeMethod, 0);

    // Convert timestamp to nanoseconds
    int64_t timestamp_ns = eventTime * 1000000LL;

    // Mask action to get base action
    int actionMasked = action & 0xFF;  // ACTION_MASK

    // Tool type constants
    const int TOOL_TYPE_FINGER = 1;
    const int TOOL_TYPE_STYLUS = 2;
    const int TOOL_TYPE_ERASER = 4;

    // Optional: Palm rejection - ignore finger input when stylus was recently used
    // For now, accept all input types

    switch (actionMasked) {
        case 0:  // ACTION_DOWN
            canvas->onTouchDown(x, y, pressure, timestamp_ns);
            break;

        case 2:  // ACTION_MOVE
            {
                // Process historical points first for smoother strokes
                jint historySize = env->CallIntMethod(motionEvent, getHistorySizeMethod);
                if (historySize > 0) {
                    std::vector<StrokePoint> historicalPoints;
                    historicalPoints.reserve(historySize);

                    for (jint i = 0; i < historySize; ++i) {
                        StrokePoint pt;
                        pt.x = env->CallFloatMethod(motionEvent, getHistoricalXMethod, i);
                        pt.y = env->CallFloatMethod(motionEvent, getHistoricalYMethod, i);
                        pt.pressure = env->CallFloatMethod(motionEvent, getHistoricalPressureMethod, i);
                        pt.timestamp_ns = env->CallLongMethod(motionEvent, getHistoricalEventTimeMethod, i) * 1000000LL;
                        historicalPoints.push_back(pt);
                    }

                    canvas->processHistoricalPoints(historicalPoints.data(), historicalPoints.size());
                }

                // Process current point
                canvas->onTouchMove(x, y, pressure, timestamp_ns);
            }
            break;

        case 1:  // ACTION_UP
            canvas->onTouchUp(x, y, pressure, timestamp_ns);
            break;

        case 3:  // ACTION_CANCEL
            canvas->onTouchCancel();
            break;

        default:
            return JNI_FALSE;
    }

    return JNI_TRUE;
}

/**
 * Set stroke color.
 */
extern "C" JNIEXPORT void JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_setStrokeColor(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jint argb
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        it->second->setStrokeColor(static_cast<uint32_t>(argb));
    }
}

/**
 * Set stroke width.
 */
extern "C" JNIEXPORT void JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_setStrokeWidth(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jfloat width
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        it->second->setStrokeWidth(width);
    }
}

/**
 * Clear all strokes.
 */
extern "C" JNIEXPORT void JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_clear(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        it->second->clear();
    }
}

/**
 * Undo last stroke.
 */
extern "C" JNIEXPORT jboolean JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_undo(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        return it->second->undo() ? JNI_TRUE : JNI_FALSE;
    }
    return JNI_FALSE;
}

/**
 * Get stroke data as byte array for sync.
 */
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_getStrokeData(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    auto it = g_canvasInstances.find(handle);
    if (it == g_canvasInstances.end()) {
        LOGE("Invalid handle in getStrokeData");
        return nullptr;
    }

    uint8_t* data = nullptr;
    size_t size = 0;

    if (!it->second->getStrokeData(&data, &size)) {
        LOGE("Failed to get stroke data");
        return nullptr;
    }

    jbyteArray result = env->NewByteArray(static_cast<jsize>(size));
    if (result) {
        env->SetByteArrayRegion(result, 0, static_cast<jsize>(size),
                                reinterpret_cast<const jbyte*>(data));
    }

    delete[] data;
    return result;
}

/**
 * Encrypt stroke data for sync (placeholder - calls into Rust).
 */
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_encryptForSync(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jbyteArray key
) {
    auto it = g_canvasInstances.find(handle);
    if (it == g_canvasInstances.end()) {
        LOGE("Invalid handle in encryptForSync");
        return nullptr;
    }

    // Get stroke data
    uint8_t* strokeData = nullptr;
    size_t strokeSize = 0;

    if (!it->second->getStrokeData(&strokeData, &strokeSize)) {
        LOGE("Failed to get stroke data for encryption");
        return nullptr;
    }

    // TODO: Call into Rust encryption layer
    // For now, return unencrypted data as placeholder

    jbyteArray result = env->NewByteArray(static_cast<jsize>(strokeSize));
    if (result) {
        env->SetByteArrayRegion(result, 0, static_cast<jsize>(strokeSize),
                                reinterpret_cast<const jbyte*>(strokeData));
    }

    delete[] strokeData;
    return result;
}

/**
 * Force redraw of all strokes.
 */
extern "C" JNIEXPORT void JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_redraw(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        it->second->redraw();
    }
}

/**
 * Notify of surface size change.
 */
extern "C" JNIEXPORT void JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_onSurfaceChanged(
    JNIEnv* env,
    jobject thiz,
    jlong handle,
    jint width,
    jint height
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        it->second->onSurfaceChanged(width, height);
    }
}

/**
 * Get stroke count for debugging.
 */
extern "C" JNIEXPORT jint JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_getStrokeCount(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        return static_cast<jint>(it->second->getStrokeCount());
    }
    return 0;
}

/**
 * Check if canvas is ready.
 */
extern "C" JNIEXPORT jboolean JNICALL
Java_com_neurohis_ui_canvas_NativeCanvas_isReady(
    JNIEnv* env,
    jobject thiz,
    jlong handle
) {
    auto it = g_canvasInstances.find(handle);
    if (it != g_canvasInstances.end()) {
        return it->second->isReady() ? JNI_TRUE : JNI_FALSE;
    }
    return JNI_FALSE;
}
