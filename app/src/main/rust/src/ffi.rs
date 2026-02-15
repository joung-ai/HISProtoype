//! FFI (Foreign Function Interface) exports for C/C++ interoperability
//!
//! These functions are called from the C++ layer via dlopen/dlsym.
//! All functions use C calling convention and raw pointers.

use crate::kalman_filter::KalmanFilter;
use crate::crypto::{encrypt_stroke_data, decrypt_stroke_data, CryptoError};
use crate::stroke_smoother::{Point, CatmullRomSpline};
use std::ptr;
use std::slice;

/// Result codes for FFI functions
pub const RESULT_OK: i32 = 0;
pub const RESULT_ERROR_NULL_POINTER: i32 = -1;
pub const RESULT_ERROR_INVALID_LENGTH: i32 = -2;
pub const RESULT_ERROR_ENCRYPTION_FAILED: i32 = -3;
pub const RESULT_ERROR_DECRYPTION_FAILED: i32 = -4;
pub const RESULT_ERROR_BUFFER_TOO_SMALL: i32 = -5;

// ============================================================================
// Kalman Filter FFI
// ============================================================================

/// Create a new Kalman filter instance.
/// Returns a pointer to the filter (caller owns, must call rust_kalman_destroy).
#[no_mangle]
pub extern "C" fn rust_kalman_create() -> *mut KalmanFilter {
    Box::into_raw(Box::new(KalmanFilter::new()))
}

/// Create a Kalman filter with custom noise parameters.
#[no_mangle]
pub extern "C" fn rust_kalman_create_with_noise(
    process_noise: f32,
    measurement_noise: f32,
) -> *mut KalmanFilter {
    Box::into_raw(Box::new(KalmanFilter::with_noise(process_noise, measurement_noise)))
}

/// Destroy a Kalman filter instance.
#[no_mangle]
pub extern "C" fn rust_kalman_destroy(filter: *mut KalmanFilter) {
    if !filter.is_null() {
        unsafe {
            drop(Box::from_raw(filter));
        }
    }
}

/// Initialize the Kalman filter with a first measurement.
#[no_mangle]
pub extern "C" fn rust_kalman_initialize(
    filter: *mut KalmanFilter,
    x: f32,
    y: f32,
    timestamp_ns: i64,
) -> i32 {
    if filter.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    unsafe {
        (*filter).initialize(x, y, timestamp_ns);
    }
    RESULT_OK
}

/// Update the Kalman filter with a new measurement.
#[no_mangle]
pub extern "C" fn rust_kalman_update(
    filter: *mut KalmanFilter,
    x: f32,
    y: f32,
    timestamp_ns: i64,
) -> i32 {
    if filter.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    unsafe {
        (*filter).update(x, y, timestamp_ns);
    }
    RESULT_OK
}

/// Predict position dt seconds into the future.
/// Writes predicted x, y to out_x, out_y.
#[no_mangle]
pub extern "C" fn rust_kalman_predict(
    filter: *mut KalmanFilter,
    dt: f32,
    out_x: *mut f32,
    out_y: *mut f32,
) -> i32 {
    if filter.is_null() || out_x.is_null() || out_y.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    unsafe {
        let (px, py) = (*filter).predict(dt);
        *out_x = px;
        *out_y = py;
    }
    RESULT_OK
}

/// Get current position estimate.
#[no_mangle]
pub extern "C" fn rust_kalman_position(
    filter: *const KalmanFilter,
    out_x: *mut f32,
    out_y: *mut f32,
) -> i32 {
    if filter.is_null() || out_x.is_null() || out_y.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    unsafe {
        let (x, y) = (*filter).position();
        *out_x = x;
        *out_y = y;
    }
    RESULT_OK
}

/// Get current velocity estimate.
#[no_mangle]
pub extern "C" fn rust_kalman_velocity(
    filter: *const KalmanFilter,
    out_vx: *mut f32,
    out_vy: *mut f32,
) -> i32 {
    if filter.is_null() || out_vx.is_null() || out_vy.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    unsafe {
        let (vx, vy) = (*filter).velocity();
        *out_vx = vx;
        *out_vy = vy;
    }
    RESULT_OK
}

/// Reset the Kalman filter to uninitialized state.
#[no_mangle]
pub extern "C" fn rust_kalman_reset(filter: *mut KalmanFilter) -> i32 {
    if filter.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    unsafe {
        (*filter).reset();
    }
    RESULT_OK
}

// ============================================================================
// Encryption FFI
// ============================================================================

/// Encrypt stroke data using AES-256-GCM.
///
/// # Parameters
/// - `key`: 32-byte encryption key
/// - `key_len`: Must be 32
/// - `data`: Plaintext data to encrypt
/// - `data_len`: Length of plaintext
/// - `out`: Output buffer for encrypted data (must be at least data_len + 28)
/// - `out_cap`: Capacity of output buffer
/// - `out_len`: Receives actual length of encrypted data
///
/// # Returns
/// RESULT_OK on success, error code on failure.
#[no_mangle]
pub extern "C" fn rust_encrypt_stroke(
    key: *const u8,
    key_len: usize,
    data: *const u8,
    data_len: usize,
    out: *mut u8,
    out_cap: usize,
    out_len: *mut usize,
) -> i32 {
    // Validate pointers
    if key.is_null() || data.is_null() || out.is_null() || out_len.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    // Validate key length
    if key_len != 32 {
        return RESULT_ERROR_INVALID_LENGTH;
    }

    // Required output size: nonce (12) + ciphertext (data_len) + auth tag (16)
    let required_size = data_len + 28;
    if out_cap < required_size {
        return RESULT_ERROR_BUFFER_TOO_SMALL;
    }

    unsafe {
        let key_slice = slice::from_raw_parts(key, 32);
        let key_array: [u8; 32] = key_slice.try_into().unwrap();
        let data_slice = slice::from_raw_parts(data, data_len);

        match encrypt_stroke_data(&key_array, data_slice) {
            Ok(encrypted) => {
                ptr::copy_nonoverlapping(encrypted.as_ptr(), out, encrypted.len());
                *out_len = encrypted.len();
                RESULT_OK
            }
            Err(_) => RESULT_ERROR_ENCRYPTION_FAILED,
        }
    }
}

/// Decrypt stroke data using AES-256-GCM.
///
/// # Parameters
/// - `key`: 32-byte encryption key
/// - `key_len`: Must be 32
/// - `data`: Encrypted data (nonce + ciphertext + auth tag)
/// - `data_len`: Length of encrypted data
/// - `out`: Output buffer for plaintext
/// - `out_cap`: Capacity of output buffer
/// - `out_len`: Receives actual length of plaintext
///
/// # Returns
/// RESULT_OK on success, error code on failure.
#[no_mangle]
pub extern "C" fn rust_decrypt_stroke(
    key: *const u8,
    key_len: usize,
    data: *const u8,
    data_len: usize,
    out: *mut u8,
    out_cap: usize,
    out_len: *mut usize,
) -> i32 {
    if key.is_null() || data.is_null() || out.is_null() || out_len.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    if key_len != 32 {
        return RESULT_ERROR_INVALID_LENGTH;
    }

    // Minimum encrypted size: nonce (12) + auth tag (16) = 28
    if data_len < 28 {
        return RESULT_ERROR_INVALID_LENGTH;
    }

    unsafe {
        let key_slice = slice::from_raw_parts(key, 32);
        let key_array: [u8; 32] = key_slice.try_into().unwrap();
        let data_slice = slice::from_raw_parts(data, data_len);

        match decrypt_stroke_data(&key_array, data_slice) {
            Ok(plaintext) => {
                if out_cap < plaintext.len() {
                    return RESULT_ERROR_BUFFER_TOO_SMALL;
                }
                ptr::copy_nonoverlapping(plaintext.as_ptr(), out, plaintext.len());
                *out_len = plaintext.len();
                RESULT_OK
            }
            Err(_) => RESULT_ERROR_DECRYPTION_FAILED,
        }
    }
}

// ============================================================================
// Stroke Smoothing FFI
// ============================================================================

/// Opaque handle for CatmullRomSpline
pub struct SplineHandle {
    spline: CatmullRomSpline,
}

/// Create a new Catmull-Rom spline smoother.
#[no_mangle]
pub extern "C" fn rust_spline_create(tension: f32) -> *mut SplineHandle {
    Box::into_raw(Box::new(SplineHandle {
        spline: CatmullRomSpline::with_tension(tension),
    }))
}

/// Destroy a spline smoother.
#[no_mangle]
pub extern "C" fn rust_spline_destroy(handle: *mut SplineHandle) {
    if !handle.is_null() {
        unsafe {
            drop(Box::from_raw(handle));
        }
    }
}

/// Smooth a stroke with Catmull-Rom interpolation.
///
/// # Parameters
/// - `handle`: Spline handle
/// - `points`: Array of Point structs (x, y, pressure)
/// - `point_count`: Number of input points
/// - `samples_per_segment`: Interpolation density
/// - `out_points`: Output buffer for smoothed points
/// - `out_cap`: Capacity of output buffer (in Points)
/// - `out_count`: Receives actual number of output points
#[no_mangle]
pub extern "C" fn rust_spline_smooth(
    handle: *const SplineHandle,
    points: *const Point,
    point_count: usize,
    samples_per_segment: usize,
    out_points: *mut Point,
    out_cap: usize,
    out_count: *mut usize,
) -> i32 {
    if handle.is_null() || points.is_null() || out_points.is_null() || out_count.is_null() {
        return RESULT_ERROR_NULL_POINTER;
    }

    if point_count == 0 {
        unsafe { *out_count = 0; }
        return RESULT_OK;
    }

    unsafe {
        let input = slice::from_raw_parts(points, point_count);
        let smoothed = (*handle).spline.smooth_stroke(input, samples_per_segment);

        if smoothed.len() > out_cap {
            return RESULT_ERROR_BUFFER_TOO_SMALL;
        }

        ptr::copy_nonoverlapping(smoothed.as_ptr(), out_points, smoothed.len());
        *out_count = smoothed.len();
    }

    RESULT_OK
}

// ============================================================================
// Utility FFI
// ============================================================================

/// Get the library version.
/// Returns version as 0xMMmmpp (major, minor, patch).
#[no_mangle]
pub extern "C" fn rust_stroke_version() -> u32 {
    // Version 0.1.0
    0x000100
}

/// Free memory allocated by Rust functions.
/// Use this to free byte arrays returned by encryption functions.
#[no_mangle]
pub extern "C" fn rust_free(ptr: *mut u8, len: usize) {
    if !ptr.is_null() && len > 0 {
        unsafe {
            let _ = Vec::from_raw_parts(ptr, len, len);
            // Vec drops and frees memory
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_kalman_ffi() {
        let filter = rust_kalman_create();
        assert!(!filter.is_null());

        // Initialize
        assert_eq!(rust_kalman_initialize(filter, 100.0, 200.0, 0), RESULT_OK);

        // Update
        assert_eq!(rust_kalman_update(filter, 110.0, 210.0, 16_000_000), RESULT_OK);

        // Predict
        let mut px: f32 = 0.0;
        let mut py: f32 = 0.0;
        assert_eq!(rust_kalman_predict(filter, 0.008, &mut px, &mut py), RESULT_OK);
        assert!(px > 100.0);

        rust_kalman_destroy(filter);
    }

    #[test]
    fn test_encrypt_decrypt_ffi() {
        let key = [0u8; 32];
        let data = b"Test data for encryption";
        let mut encrypted = [0u8; 256];
        let mut encrypted_len: usize = 0;
        let mut decrypted = [0u8; 256];
        let mut decrypted_len: usize = 0;

        // Encrypt
        let result = rust_encrypt_stroke(
            key.as_ptr(), 32,
            data.as_ptr(), data.len(),
            encrypted.as_mut_ptr(), 256,
            &mut encrypted_len,
        );
        assert_eq!(result, RESULT_OK);
        assert!(encrypted_len > data.len());

        // Decrypt
        let result = rust_decrypt_stroke(
            key.as_ptr(), 32,
            encrypted.as_ptr(), encrypted_len,
            decrypted.as_mut_ptr(), 256,
            &mut decrypted_len,
        );
        assert_eq!(result, RESULT_OK);
        assert_eq!(decrypted_len, data.len());
        assert_eq!(&decrypted[..decrypted_len], data);
    }
}
