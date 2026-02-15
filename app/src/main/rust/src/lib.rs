//! NeuroHIS Stroke Processing Library
//!
//! Provides:
//! - Kalman filter for motion prediction (sub-10ms latency)
//! - Stroke smoothing with Catmull-Rom/Bezier interpolation
//! - AES-256-GCM encryption for secure sync

pub mod kalman_filter;
pub mod stroke_smoother;
pub mod crypto;
pub mod ffi;

use log::info;

/// Initialize the Rust library (called from JNI)
#[no_mangle]
pub extern "C" fn rust_init() {
    // Initialize Android logger
    #[cfg(target_os = "android")]
    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(log::LevelFilter::Debug)
            .with_tag("RustStroke"),
    );

    info!("NeuroHIS Rust stroke library initialized");
}

/// Library version
#[no_mangle]
pub extern "C" fn rust_version() -> u32 {
    // Version 0.1.0 = 0x000100
    0x000100
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_version() {
        assert_eq!(rust_version(), 0x000100);
    }
}
