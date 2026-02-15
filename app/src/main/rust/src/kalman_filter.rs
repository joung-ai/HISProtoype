//! Kalman Filter for Motion Prediction
//!
//! Predicts stylus position 5-10ms ahead to compensate for system latency.
//! Uses a constant velocity model with position and velocity state.

use nalgebra::{Matrix4, Vector4};

/// Kalman filter state for 2D motion prediction.
/// State vector: [x, y, vx, vy]
#[repr(C)]
pub struct KalmanFilter {
    /// State vector: [x, y, velocity_x, velocity_y]
    state: Vector4<f32>,

    /// State covariance matrix (4x4)
    covariance: Matrix4<f32>,

    /// Process noise variance (how much we expect velocity to change)
    process_noise: f32,

    /// Measurement noise variance (sensor noise)
    measurement_noise: f32,

    /// Last update timestamp in nanoseconds
    last_timestamp_ns: i64,

    /// Whether filter has been initialized with first measurement
    initialized: bool,
}

impl KalmanFilter {
    /// Create a new Kalman filter with default parameters.
    pub fn new() -> Self {
        Self {
            state: Vector4::zeros(),
            covariance: Matrix4::identity() * 1000.0, // High initial uncertainty
            process_noise: 0.1,      // Velocity change variance
            measurement_noise: 1.0,  // Sensor noise variance
            last_timestamp_ns: 0,
            initialized: false,
        }
    }

    /// Create with custom noise parameters.
    pub fn with_noise(process_noise: f32, measurement_noise: f32) -> Self {
        let mut filter = Self::new();
        filter.process_noise = process_noise;
        filter.measurement_noise = measurement_noise;
        filter
    }

    /// Initialize filter with first measurement.
    pub fn initialize(&mut self, x: f32, y: f32, timestamp_ns: i64) {
        self.state = Vector4::new(x, y, 0.0, 0.0);
        self.covariance = Matrix4::identity() * 10.0;
        self.last_timestamp_ns = timestamp_ns;
        self.initialized = true;
    }

    /// Predict state dt seconds into the future.
    /// Returns predicted (x, y) position.
    pub fn predict(&mut self, dt: f32) -> (f32, f32) {
        if !self.initialized || dt <= 0.0 {
            return (self.state[0], self.state[1]);
        }

        // State transition matrix F
        // [1  0  dt  0 ]   [x ]   [x + vx*dt]
        // [0  1  0   dt] * [y ] = [y + vy*dt]
        // [0  0  1   0 ]   [vx]   [vx       ]
        // [0  0  0   1 ]   [vy]   [vy       ]
        let f = Matrix4::new(
            1.0, 0.0, dt,  0.0,
            0.0, 1.0, 0.0, dt,
            0.0, 0.0, 1.0, 0.0,
            0.0, 0.0, 0.0, 1.0,
        );

        // Process noise covariance Q
        let dt2 = dt * dt;
        let dt3 = dt2 * dt;
        let dt4 = dt3 * dt;
        let q = self.process_noise;

        let process_cov = Matrix4::new(
            dt4/4.0*q, 0.0,       dt3/2.0*q, 0.0,
            0.0,       dt4/4.0*q, 0.0,       dt3/2.0*q,
            dt3/2.0*q, 0.0,       dt2*q,     0.0,
            0.0,       dt3/2.0*q, 0.0,       dt2*q,
        );

        // Predict state
        let predicted_state = &f * &self.state;

        // Predict covariance
        let predicted_cov = &f * &self.covariance * f.transpose() + process_cov;

        // Store predictions (but don't update state - that's done in update())
        (predicted_state[0], predicted_state[1])
    }

    /// Update filter with new measurement.
    pub fn update(&mut self, x: f32, y: f32, timestamp_ns: i64) {
        if !self.initialized {
            self.initialize(x, y, timestamp_ns);
            return;
        }

        // Calculate dt from last update
        let dt_ns = timestamp_ns - self.last_timestamp_ns;
        let dt = (dt_ns as f32) / 1_000_000_000.0; // Convert to seconds

        if dt <= 0.0 || dt > 1.0 {
            // Invalid time delta, reinitialize
            self.initialize(x, y, timestamp_ns);
            return;
        }

        // State transition matrix
        let f = Matrix4::new(
            1.0, 0.0, dt,  0.0,
            0.0, 1.0, 0.0, dt,
            0.0, 0.0, 1.0, 0.0,
            0.0, 0.0, 0.0, 1.0,
        );

        // Process noise
        let dt2 = dt * dt;
        let dt3 = dt2 * dt;
        let dt4 = dt3 * dt;
        let q = self.process_noise;

        let process_cov = Matrix4::new(
            dt4/4.0*q, 0.0,       dt3/2.0*q, 0.0,
            0.0,       dt4/4.0*q, 0.0,       dt3/2.0*q,
            dt3/2.0*q, 0.0,       dt2*q,     0.0,
            0.0,       dt3/2.0*q, 0.0,       dt2*q,
        );

        // Predict step
        let predicted_state = &f * &self.state;
        let predicted_cov = &f * &self.covariance * f.transpose() + process_cov;

        // Measurement matrix H (we observe x, y directly)
        // H = [1 0 0 0]
        //     [0 1 0 0]

        // Measurement noise R
        let r = self.measurement_noise;

        // Innovation (measurement residual)
        let innovation_x = x - predicted_state[0];
        let innovation_y = y - predicted_state[1];

        // Innovation covariance S = H * P * H' + R
        let s11 = predicted_cov[(0, 0)] + r;
        let s12 = predicted_cov[(0, 1)];
        let s21 = predicted_cov[(1, 0)];
        let s22 = predicted_cov[(1, 1)] + r;

        // Inverse of S (2x2 matrix)
        let det = s11 * s22 - s12 * s21;
        if det.abs() < 1e-10 {
            // Singular matrix, skip update
            return;
        }
        let inv_det = 1.0 / det;
        let si11 = s22 * inv_det;
        let si12 = -s12 * inv_det;
        let si21 = -s21 * inv_det;
        let si22 = s11 * inv_det;

        // Kalman gain K = P * H' * S^(-1)
        // K is 4x2
        let k00 = predicted_cov[(0, 0)] * si11 + predicted_cov[(0, 1)] * si21;
        let k01 = predicted_cov[(0, 0)] * si12 + predicted_cov[(0, 1)] * si22;
        let k10 = predicted_cov[(1, 0)] * si11 + predicted_cov[(1, 1)] * si21;
        let k11 = predicted_cov[(1, 0)] * si12 + predicted_cov[(1, 1)] * si22;
        let k20 = predicted_cov[(2, 0)] * si11 + predicted_cov[(2, 1)] * si21;
        let k21 = predicted_cov[(2, 0)] * si12 + predicted_cov[(2, 1)] * si22;
        let k30 = predicted_cov[(3, 0)] * si11 + predicted_cov[(3, 1)] * si21;
        let k31 = predicted_cov[(3, 0)] * si12 + predicted_cov[(3, 1)] * si22;

        // Update state
        self.state[0] = predicted_state[0] + k00 * innovation_x + k01 * innovation_y;
        self.state[1] = predicted_state[1] + k10 * innovation_x + k11 * innovation_y;
        self.state[2] = predicted_state[2] + k20 * innovation_x + k21 * innovation_y;
        self.state[3] = predicted_state[3] + k30 * innovation_x + k31 * innovation_y;

        // Update covariance (simplified Joseph form)
        // P = (I - K*H) * P
        let eye = Matrix4::identity();
        let kh = Matrix4::new(
            k00, k01, 0.0, 0.0,
            k10, k11, 0.0, 0.0,
            k20, k21, 0.0, 0.0,
            k30, k31, 0.0, 0.0,
        );
        self.covariance = (eye - kh) * predicted_cov;

        self.last_timestamp_ns = timestamp_ns;
    }

    /// Get current position estimate.
    pub fn position(&self) -> (f32, f32) {
        (self.state[0], self.state[1])
    }

    /// Get current velocity estimate.
    pub fn velocity(&self) -> (f32, f32) {
        (self.state[2], self.state[3])
    }

    /// Reset filter state.
    pub fn reset(&mut self) {
        self.state = Vector4::zeros();
        self.covariance = Matrix4::identity() * 1000.0;
        self.last_timestamp_ns = 0;
        self.initialized = false;
    }
}

impl Default for KalmanFilter {
    fn default() -> Self {
        Self::new()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_kalman_prediction() {
        let mut filter = KalmanFilter::new();

        // Initialize with point at origin
        filter.initialize(0.0, 0.0, 0);

        // Simulate movement to the right
        filter.update(10.0, 0.0, 16_000_000); // 16ms later at x=10
        filter.update(20.0, 0.0, 32_000_000); // 16ms later at x=20

        // Predict 8ms ahead
        let (px, py) = filter.predict(0.008);

        // Should predict x > 20 (moving right)
        assert!(px > 20.0);
        assert!(py.abs() < 1.0); // y should stay near 0
    }

    #[test]
    fn test_kalman_initialization() {
        let mut filter = KalmanFilter::new();
        assert!(!filter.initialized);

        filter.update(100.0, 200.0, 1000);
        assert!(filter.initialized);

        let (x, y) = filter.position();
        assert!((x - 100.0).abs() < 0.01);
        assert!((y - 200.0).abs() < 0.01);
    }
}
