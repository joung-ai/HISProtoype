//! Stroke Smoothing with Catmull-Rom and Bezier Curves
//!
//! Provides interpolation and smoothing for ink strokes to produce
//! visually pleasing curves from discrete sample points.

/// A 2D point with pressure information.
#[repr(C)]
#[derive(Clone, Copy, Debug)]
pub struct Point {
    pub x: f32,
    pub y: f32,
    pub pressure: f32,
}

impl Point {
    pub fn new(x: f32, y: f32, pressure: f32) -> Self {
        Self { x, y, pressure }
    }

    pub fn lerp(&self, other: &Point, t: f32) -> Point {
        Point {
            x: self.x + (other.x - self.x) * t,
            y: self.y + (other.y - self.y) * t,
            pressure: self.pressure + (other.pressure - self.pressure) * t,
        }
    }

    pub fn distance(&self, other: &Point) -> f32 {
        let dx = other.x - self.x;
        let dy = other.y - self.y;
        (dx * dx + dy * dy).sqrt()
    }
}

/// Catmull-Rom spline interpolation.
///
/// Given 4 control points, generates smooth curve passing through P1 and P2.
/// Tension parameter controls curve tightness (0.5 is standard).
pub struct CatmullRomSpline {
    tension: f32,
}

impl CatmullRomSpline {
    pub fn new() -> Self {
        Self { tension: 0.5 }
    }

    pub fn with_tension(tension: f32) -> Self {
        Self { tension: tension.clamp(0.0, 1.0) }
    }

    /// Interpolate between p1 and p2 using p0 and p3 for tangent calculation.
    /// Parameter t goes from 0 (at p1) to 1 (at p2).
    pub fn interpolate(&self, p0: &Point, p1: &Point, p2: &Point, p3: &Point, t: f32) -> Point {
        let t2 = t * t;
        let t3 = t2 * t;

        let tau = self.tension;

        // Catmull-Rom basis matrix coefficients
        let a0 = -tau * t3 + 2.0 * tau * t2 - tau * t;
        let a1 = (2.0 - tau) * t3 + (tau - 3.0) * t2 + 1.0;
        let a2 = (tau - 2.0) * t3 + (3.0 - 2.0 * tau) * t2 + tau * t;
        let a3 = tau * t3 - tau * t2;

        Point {
            x: a0 * p0.x + a1 * p1.x + a2 * p2.x + a3 * p3.x,
            y: a0 * p0.y + a1 * p1.y + a2 * p2.y + a3 * p3.y,
            pressure: a0 * p0.pressure + a1 * p1.pressure + a2 * p2.pressure + a3 * p3.pressure,
        }
    }

    /// Smooth a stroke by inserting interpolated points.
    /// `samples_per_segment` controls smoothness (higher = smoother but more points).
    pub fn smooth_stroke(&self, points: &[Point], samples_per_segment: usize) -> Vec<Point> {
        if points.len() < 2 {
            return points.to_vec();
        }

        if points.len() == 2 {
            // Simple linear interpolation for 2 points
            let mut result = Vec::with_capacity(samples_per_segment + 1);
            for i in 0..=samples_per_segment {
                let t = i as f32 / samples_per_segment as f32;
                result.push(points[0].lerp(&points[1], t));
            }
            return result;
        }

        let mut result = Vec::with_capacity((points.len() - 1) * samples_per_segment + 1);

        for i in 0..points.len() - 1 {
            // Get 4 control points (duplicate endpoints as needed)
            let p0 = if i == 0 { &points[0] } else { &points[i - 1] };
            let p1 = &points[i];
            let p2 = &points[i + 1];
            let p3 = if i + 2 >= points.len() { &points[points.len() - 1] } else { &points[i + 2] };

            // Sample the spline segment
            let num_samples = if i == points.len() - 2 {
                samples_per_segment + 1 // Include last point
            } else {
                samples_per_segment
            };

            for j in 0..num_samples {
                let t = j as f32 / samples_per_segment as f32;
                result.push(self.interpolate(p0, p1, p2, p3, t));
            }
        }

        result
    }
}

impl Default for CatmullRomSpline {
    fn default() -> Self {
        Self::new()
    }
}

/// Quadratic Bezier curve helper.
pub struct QuadraticBezier;

impl QuadraticBezier {
    /// Evaluate quadratic Bezier at parameter t.
    pub fn evaluate(p0: &Point, p1: &Point, p2: &Point, t: f32) -> Point {
        let t1 = 1.0 - t;
        let t1_sq = t1 * t1;
        let t_sq = t * t;
        let two_t1_t = 2.0 * t1 * t;

        Point {
            x: t1_sq * p0.x + two_t1_t * p1.x + t_sq * p2.x,
            y: t1_sq * p0.y + two_t1_t * p1.y + t_sq * p2.y,
            pressure: t1_sq * p0.pressure + two_t1_t * p1.pressure + t_sq * p2.pressure,
        }
    }

    /// Fit a quadratic Bezier to three points (start, peak, end).
    pub fn fit_through_points(start: &Point, through: &Point, end: &Point) -> Point {
        // Calculate control point that makes curve pass through 'through' at t=0.5
        Point {
            x: 2.0 * through.x - 0.5 * (start.x + end.x),
            y: 2.0 * through.y - 0.5 * (start.y + end.y),
            pressure: 2.0 * through.pressure - 0.5 * (start.pressure + end.pressure),
        }
    }
}

/// Cubic Bezier curve helper.
pub struct CubicBezier;

impl CubicBezier {
    /// Evaluate cubic Bezier at parameter t.
    pub fn evaluate(p0: &Point, p1: &Point, p2: &Point, p3: &Point, t: f32) -> Point {
        let t1 = 1.0 - t;
        let t1_sq = t1 * t1;
        let t1_cu = t1_sq * t1;
        let t_sq = t * t;
        let t_cu = t_sq * t;

        Point {
            x: t1_cu * p0.x + 3.0 * t1_sq * t * p1.x + 3.0 * t1 * t_sq * p2.x + t_cu * p3.x,
            y: t1_cu * p0.y + 3.0 * t1_sq * t * p1.y + 3.0 * t1 * t_sq * p2.y + t_cu * p3.y,
            pressure: t1_cu * p0.pressure + 3.0 * t1_sq * t * p1.pressure
                + 3.0 * t1 * t_sq * p2.pressure + t_cu * p3.pressure,
        }
    }
}

/// Velocity-adaptive smoothing.
/// Uses less smoothing for fast strokes, more for slow/precise strokes.
pub struct AdaptiveSmoother {
    /// Minimum samples per segment for fast strokes
    min_samples: usize,
    /// Maximum samples per segment for slow strokes
    max_samples: usize,
    /// Velocity threshold (pixels/second) for switching
    velocity_threshold: f32,
}

impl AdaptiveSmoother {
    pub fn new() -> Self {
        Self {
            min_samples: 2,
            max_samples: 8,
            velocity_threshold: 500.0, // pixels per second
        }
    }

    /// Calculate velocity from two timestamped points.
    pub fn calculate_velocity(p1: &Point, t1_ns: i64, p2: &Point, t2_ns: i64) -> f32 {
        let dt = (t2_ns - t1_ns) as f32 / 1_000_000_000.0; // seconds
        if dt <= 0.0 {
            return 0.0;
        }
        p1.distance(p2) / dt
    }

    /// Determine samples per segment based on velocity.
    pub fn samples_for_velocity(&self, velocity: f32) -> usize {
        if velocity >= self.velocity_threshold {
            self.min_samples
        } else if velocity <= 0.0 {
            self.max_samples
        } else {
            let ratio = velocity / self.velocity_threshold;
            let samples = self.max_samples as f32 * (1.0 - ratio) + self.min_samples as f32 * ratio;
            samples.round() as usize
        }
    }
}

impl Default for AdaptiveSmoother {
    fn default() -> Self {
        Self::new()
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_catmull_rom_interpolation() {
        let spline = CatmullRomSpline::new();

        let p0 = Point::new(0.0, 0.0, 1.0);
        let p1 = Point::new(1.0, 0.0, 1.0);
        let p2 = Point::new(2.0, 0.0, 1.0);
        let p3 = Point::new(3.0, 0.0, 1.0);

        // At t=0, should be at p1
        let result = spline.interpolate(&p0, &p1, &p2, &p3, 0.0);
        assert!((result.x - 1.0).abs() < 0.01);

        // At t=1, should be at p2
        let result = spline.interpolate(&p0, &p1, &p2, &p3, 1.0);
        assert!((result.x - 2.0).abs() < 0.01);

        // At t=0.5, should be between p1 and p2
        let result = spline.interpolate(&p0, &p1, &p2, &p3, 0.5);
        assert!(result.x > 1.0 && result.x < 2.0);
    }

    #[test]
    fn test_smooth_stroke() {
        let spline = CatmullRomSpline::new();

        let points = vec![
            Point::new(0.0, 0.0, 1.0),
            Point::new(10.0, 10.0, 1.0),
            Point::new(20.0, 0.0, 1.0),
        ];

        let smoothed = spline.smooth_stroke(&points, 4);

        // Should have more points than original
        assert!(smoothed.len() > points.len());

        // First and last points should match
        assert!((smoothed.first().unwrap().x - points.first().unwrap().x).abs() < 0.01);
        assert!((smoothed.last().unwrap().x - points.last().unwrap().x).abs() < 0.01);
    }

    #[test]
    fn test_adaptive_smoother() {
        let smoother = AdaptiveSmoother::new();

        // Fast stroke should use fewer samples
        let fast_samples = smoother.samples_for_velocity(1000.0);
        let slow_samples = smoother.samples_for_velocity(100.0);

        assert!(fast_samples < slow_samples);
    }
}
