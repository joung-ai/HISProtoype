# CMakeLists.txt
#
# NeuroHIS Native Canvas - Sub-10ms Latency Rendering
#
# Build configuration for the native canvas library with:
# - OpenGL ES 3.0 front-buffer rendering
# - Direct AHardwareBuffer access
# - JNI bridge to Kotlin

cmake_minimum_required(VERSION 3.22.1)

project("neurohis_canvas"
    VERSION 1.0.0
    LANGUAGES CXX)

# C++17 for structured bindings, constexpr, etc.
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Optimization flags for release builds
set(CMAKE_CXX_FLAGS_RELEASE "${CMAKE_CXX_FLAGS_RELEASE} -O3 -ffast-math -fno-exceptions")

# Include directories
include_directories(${CMAKE_CURRENT_SOURCE_DIR}/include)

# Find required Android libraries
find_library(log-lib log)
find_library(android-lib android)
find_library(EGL-lib EGL)
find_library(GLESv3-lib GLESv3)
find_library(jnigraphics-lib jnigraphics)

# Source files
set(NEUROHIS_SOURCES
    neurohis_canvas.cpp
    direct_renderer.cpp
    jni_bridge.cpp
)

# Create shared library
add_library(neurohis_canvas SHARED ${NEUROHIS_SOURCES})

# Link against required libraries
target_link_libraries(neurohis_canvas
    ${log-lib}
    ${android-lib}
    ${EGL-lib}
    ${GLESv3-lib}
    ${jnigraphics-lib}
)

# Export symbols for JNI
set_target_properties(neurohis_canvas PROPERTIES
    CXX_VISIBILITY_PRESET hidden
    VISIBILITY_INLINES_HIDDEN ON
)

# Rust library integration (linked at runtime)
# The Rust library (neurohis_stroke) is built separately via cargo-ndk
# and linked dynamically. We declare the dependency here for documentation.
# target_link_libraries(neurohis_canvas neurohis_stroke)

# Print configuration summary
message(STATUS "NeuroHIS Native Canvas Configuration:")
message(STATUS "  C++ Standard: ${CMAKE_CXX_STANDARD}")
message(STATUS "  Build Type: ${CMAKE_BUILD_TYPE}")
message(STATUS "  OpenGL ES 3.0: ${GLESv3-lib}")
message(STATUS "  EGL: ${EGL-lib}")
