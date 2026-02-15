package com.neurohis.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.*

/**
 * Shape Recognition Engine
 *
 * Analyzes ink strokes and detects geometric shapes:
 * - Circles
 * - Rectangles/Squares
 * - Lines
 * - Triangles
 * - Arrows
 */
class ShapeRecognizer {

    companion object {
        private const val CIRCLE_THRESHOLD = 0.25f      // How "circular" it must be
        private const val LINE_THRESHOLD = 0.15f        // How straight it must be
        private const val RECTANGLE_THRESHOLD = 0.30f   // How rectangular
        private const val MIN_POINTS = 10               // Minimum points to analyze
    }

    /**
     * Recognize shape from a stroke
     */
    fun recognizeShape(stroke: InkStroke): ShapeRecognitionResult {
        val points = stroke.points

        if (points.size < MIN_POINTS) {
            return ShapeRecognitionResult(ShapeType.None, 0f, null)
        }

        val offsets = points.map { Offset(it.x, it.y) }

        // Try to recognize in order of complexity
        val lineResult = recognizeLine(offsets)
        if (lineResult.confidence > LINE_THRESHOLD) {
            val shape = createLineShape(stroke, offsets)
            return ShapeRecognitionResult(ShapeType.Line, lineResult.confidence, shape)
        }

        val circleResult = recognizeCircle(offsets)
        if (circleResult.confidence > CIRCLE_THRESHOLD) {
            val shape = createCircleShape(stroke, offsets)
            return ShapeRecognitionResult(ShapeType.Circle, circleResult.confidence, shape)
        }

        val rectResult = recognizeRectangle(offsets)
        if (rectResult.confidence > RECTANGLE_THRESHOLD) {
            val shape = createRectangleShape(stroke, offsets)
            return ShapeRecognitionResult(ShapeType.Rectangle, rectResult.confidence, shape)
        }

        val triangleResult = recognizeTriangle(offsets)
        if (triangleResult.confidence > 0.25f) {
            val shape = createTriangleShape(stroke, offsets)
            return ShapeRecognitionResult(ShapeType.Triangle, triangleResult.confidence, shape)
        }

        val arrowResult = recognizeArrow(offsets)
        if (arrowResult.confidence > 0.20f) {
            val shape = createArrowShape(stroke, offsets)
            return ShapeRecognitionResult(ShapeType.Arrow, arrowResult.confidence, shape)
        }

        return ShapeRecognitionResult(ShapeType.None, 0f, null)
    }

    // ==================== Circle Recognition ====================

    private fun recognizeCircle(points: List<Offset>): RecognitionScore {
        if (points.size < MIN_POINTS) return RecognitionScore(0f)

        // Check if path is closed (start and end are close)
        val startPoint = points.first()
        val endPoint = points.last()
        val distance = distance(startPoint, endPoint)

        val bbox = getBoundingBox(points)
        val maxDimension = maxOf(bbox.width, bbox.height)

        if (distance > maxDimension * 0.3f) {
            return RecognitionScore(0f) // Not closed
        }

        // Find center
        val center = Offset(
            x = points.map { it.x }.average().toFloat(),
            y = points.map { it.y }.average().toFloat()
        )

        // Calculate distances from center
        val distances = points.map { distance(it, center) }
        val avgRadius = distances.average().toFloat()
        val stdDev = calculateStdDev(distances, avgRadius.toDouble()).toFloat()

        // Circle should have consistent radius
        val variance = stdDev / avgRadius
        val circleScore = 1f - variance.coerceIn(0f, 1f)

        return RecognitionScore(circleScore)
    }

    private fun createCircleShape(stroke: InkStroke, points: List<Offset>): PerfectShape {
        val center = Offset(
            x = points.map { it.x }.average().toFloat(),
            y = points.map { it.y }.average().toFloat()
        )

        val distances = points.map { distance(it, center) }
        val radius = distances.average().toFloat()

        val bbox = BoundingBox(
            left = center.x - radius,
            top = center.y - radius,
            right = center.x + radius,
            bottom = center.y + radius
        )

        return PerfectShape(
            type = ShapeType.Circle,
            boundingBox = bbox,
            color = stroke.color,
            strokeWidth = stroke.strokeWidth,
            sourceStrokeIds = listOf(stroke.id)
        )
    }

    // ==================== Line Recognition ====================

    private fun recognizeLine(points: List<Offset>): RecognitionScore {
        if (points.size < 3) return RecognitionScore(0f)

        val startPoint = points.first()
        val endPoint = points.last()
        val lineLength = distance(startPoint, endPoint)

        if (lineLength < 20f) return RecognitionScore(0f) // Too short

        // Calculate perpendicular distance of each point from the line
        var totalDeviation = 0f
        points.forEach { point ->
            val deviation = perpendicularDistance(point, startPoint, endPoint)
            totalDeviation += deviation
        }

        val avgDeviation = totalDeviation / points.size
        val lineScore = 1f - (avgDeviation / lineLength).coerceIn(0f, 1f)

        return RecognitionScore(lineScore)
    }

    private fun createLineShape(stroke: InkStroke, points: List<Offset>): PerfectShape {
        val start = points.first()
        val end = points.last()

        val bbox = BoundingBox(
            left = minOf(start.x, end.x),
            top = minOf(start.y, end.y),
            right = maxOf(start.x, end.x),
            bottom = maxOf(start.y, end.y)
        )

        return PerfectShape(
            type = ShapeType.Line,
            boundingBox = bbox,
            color = stroke.color,
            strokeWidth = stroke.strokeWidth,
            sourceStrokeIds = listOf(stroke.id)
        )
    }

    // ==================== Rectangle Recognition ====================

    private fun recognizeRectangle(points: List<Offset>): RecognitionScore {
        if (points.size < MIN_POINTS) return RecognitionScore(0f)

        // Check if path is closed
        val distance = distance(points.first(), points.last())
        val bbox = getBoundingBox(points)
        val maxDimension = maxOf(bbox.width, bbox.height)

        if (distance > maxDimension * 0.3f) {
            return RecognitionScore(0f)
        }

        // Find corners (points with high curvature)
        val corners = findCorners(points)

        if (corners.size < 4) return RecognitionScore(0f)

        // Check if corners form a rectangle
        val rectScore = evaluateRectangularity(corners)

        return RecognitionScore(rectScore)
    }

    private fun createRectangleShape(stroke: InkStroke, points: List<Offset>): PerfectShape {
        val bbox = getBoundingBox(points)

        return PerfectShape(
            type = ShapeType.Rectangle,
            boundingBox = bbox,
            color = stroke.color,
            strokeWidth = stroke.strokeWidth,
            sourceStrokeIds = listOf(stroke.id)
        )
    }

    // ==================== Triangle Recognition ====================

    private fun recognizeTriangle(points: List<Offset>): RecognitionScore {
        if (points.size < MIN_POINTS) return RecognitionScore(0f)

        // Check if closed
        val distance = distance(points.first(), points.last())
        val bbox = getBoundingBox(points)
        val maxDimension = maxOf(bbox.width, bbox.height)

        if (distance > maxDimension * 0.3f) {
            return RecognitionScore(0f)
        }

        val corners = findCorners(points)

        if (corners.size == 3) {
            return RecognitionScore(0.8f)
        } else if (corners.size == 4) {
            // Might be a triangle with one extra corner
            return RecognitionScore(0.5f)
        }

        return RecognitionScore(0f)
    }

    private fun createTriangleShape(stroke: InkStroke, points: List<Offset>): PerfectShape {
        val bbox = getBoundingBox(points)

        return PerfectShape(
            type = ShapeType.Triangle,
            boundingBox = bbox,
            color = stroke.color,
            strokeWidth = stroke.strokeWidth,
            sourceStrokeIds = listOf(stroke.id)
        )
    }

    // ==================== Arrow Recognition ====================

    private fun recognizeArrow(points: List<Offset>): RecognitionScore {
        // Arrow is typically a line with a sharp endpoint
        if (points.size < 10) return RecognitionScore(0f)

        // Check if majority of points form a line
        val lineScore = recognizeLine(points).confidence

        if (lineScore < 0.5f) return RecognitionScore(0f)

        // Check for arrowhead at the end
        val lastPoints = points.takeLast(5)
        val angleChanges = mutableListOf<Float>()

        for (i in 1 until lastPoints.size - 1) {
            val angle = calculateAngle(lastPoints[i - 1], lastPoints[i], lastPoints[i + 1])
            angleChanges.add(angle)
        }

        val hasSharpEnd = angleChanges.any { abs(it) > 30f }

        return if (hasSharpEnd) RecognitionScore(0.7f) else RecognitionScore(0f)
    }

    private fun createArrowShape(stroke: InkStroke, points: List<Offset>): PerfectShape {
        val bbox = getBoundingBox(points)

        return PerfectShape(
            type = ShapeType.Arrow,
            boundingBox = bbox,
            color = stroke.color,
            strokeWidth = stroke.strokeWidth,
            sourceStrokeIds = listOf(stroke.id)
        )
    }

    // ==================== Helper Functions ====================

    private fun getBoundingBox(points: List<Offset>): BoundingBox {
        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }

        return BoundingBox(minX, minY, maxX, maxY)
    }

    private fun distance(p1: Offset, p2: Offset): Float {
        return sqrt((p2.x - p1.x).pow(2) + (p2.y - p1.y).pow(2))
    }

    private fun perpendicularDistance(point: Offset, lineStart: Offset, lineEnd: Offset): Float {
        val num = abs(
            (lineEnd.y - lineStart.y) * point.x -
            (lineEnd.x - lineStart.x) * point.y +
            lineEnd.x * lineStart.y -
            lineEnd.y * lineStart.x
        )
        val den = distance(lineStart, lineEnd)
        return if (den > 0) num / den else 0f
    }

    private fun findCorners(points: List<Offset>, threshold: Float = 45f): List<Offset> {
        if (points.size < 3) return emptyList()

        val corners = mutableListOf<Offset>()

        for (i in 1 until points.size - 1) {
            val angle = calculateAngle(points[i - 1], points[i], points[i + 1])
            if (abs(angle) > threshold) {
                corners.add(points[i])
            }
        }

        return corners
    }

    private fun calculateAngle(p1: Offset, p2: Offset, p3: Offset): Float {
        val v1 = Offset(p1.x - p2.x, p1.y - p2.y)
        val v2 = Offset(p3.x - p2.x, p3.y - p2.y)

        val dot = v1.x * v2.x + v1.y * v2.y
        val mag1 = sqrt(v1.x * v1.x + v1.y * v1.y)
        val mag2 = sqrt(v2.x * v2.x + v2.y * v2.y)

        if (mag1 == 0f || mag2 == 0f) return 0f

        val cosAngle = (dot / (mag1 * mag2)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cosAngle.toDouble())).toFloat()
    }

    private fun evaluateRectangularity(corners: List<Offset>): Float {
        if (corners.size != 4) return 0f

        // Check if opposite sides are parallel and equal length
        val distances = mutableListOf<Float>()
        for (i in corners.indices) {
            val next = (i + 1) % corners.size
            distances.add(distance(corners[i], corners[next]))
        }

        val oppositeSide1 = abs(distances[0] - distances[2]) / maxOf(distances[0], distances[2])
        val oppositeSide2 = abs(distances[1] - distances[3]) / maxOf(distances[1], distances[3])

        val similarity = 1f - (oppositeSide1 + oppositeSide2) / 2f

        return similarity.coerceIn(0f, 1f)
    }

    private fun calculateStdDev(values: List<Float>, mean: Double): Double {
        val variance = values.map { (it - mean).pow(2) }.average()
        return sqrt(variance)
    }
}

/**
 * Shape recognition result
 */
data class ShapeRecognitionResult(
    val shapeType: ShapeType,
    val confidence: Float,
    val perfectShape: PerfectShape?
)

/**
 * Internal recognition score
 */
private data class RecognitionScore(val confidence: Float)
