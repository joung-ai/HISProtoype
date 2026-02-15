package com.neurohis.ui.canvas

import androidx.compose.ui.graphics.Color
import com.neurohis.ui.theme.InkColors
import java.time.LocalDateTime

/**
 * Pre-made Canvas Templates for Medical Documentation
 */
object CanvasTemplates {

    /**
     * Create a document from template
     */
    fun createFromTemplate(templateType: TemplateType): CanvasDocument {
        return when (templateType) {
            TemplateType.Blank -> createBlankTemplate()
            TemplateType.SOAPNote -> createSOAPNoteTemplate()
            TemplateType.PhysicalExam -> createPhysicalExamTemplate()
            TemplateType.AnatomyDiagram -> createAnatomyDiagramTemplate()
            TemplateType.VitalSigns -> createVitalSignsTemplate()
            TemplateType.ProgressNote -> createProgressNoteTemplate()
        }
    }

    // ==================== Blank Template ====================

    private fun createBlankTemplate(): CanvasDocument {
        return CanvasDocument(
            templateType = TemplateType.Blank,
            layers = mutableListOf(
                CanvasLayer(name = "Notes")
            )
        )
    }

    // ==================== SOAP Note Template ====================

    private fun createSOAPNoteTemplate(): CanvasDocument {
        val doc = CanvasDocument(
            templateType = TemplateType.SOAPNote,
            layers = mutableListOf(
                CanvasLayer(name = "Template", isLocked = true),
                CanvasLayer(name = "Subjective"),
                CanvasLayer(name = "Objective"),
                CanvasLayer(name = "Assessment"),
                CanvasLayer(name = "Plan")
            )
        )

        // Add template guidelines to locked layer
        val templateLayer = doc.layers[0]
        val lineColor = Color(0xFFE0E0E0)

        // Title
        templateLayer.shapes.add(
            createTextRegion(
                text = "SOAP NOTE",
                x = 100f, y = 50f,
                width = 600f
            )
        )

        // Subjective section
        templateLayer.shapes.add(
            createSectionDivider("SUBJECTIVE", 100f, 150f, 600f, lineColor)
        )
        templateLayer.shapes.add(
            createRectangle(100f, 180f, 600f, 200f, lineColor)
        )

        // Objective section
        templateLayer.shapes.add(
            createSectionDivider("OBJECTIVE", 100f, 400f, 600f, lineColor)
        )
        templateLayer.shapes.add(
            createRectangle(100f, 430f, 600f, 200f, lineColor)
        )

        // Assessment section
        templateLayer.shapes.add(
            createSectionDivider("ASSESSMENT", 100f, 650f, 600f, lineColor)
        )
        templateLayer.shapes.add(
            createRectangle(100f, 680f, 600f, 150f, lineColor)
        )

        // Plan section
        templateLayer.shapes.add(
            createSectionDivider("PLAN", 100f, 850f, 600f, lineColor)
        )
        templateLayer.shapes.add(
            createRectangle(100f, 880f, 600f, 150f, lineColor)
        )

        doc.currentLayerIndex = 1 // Start on Subjective layer

        return doc
    }

    // ==================== Physical Exam Template ====================

    private fun createPhysicalExamTemplate(): CanvasDocument {
        val doc = CanvasDocument(
            templateType = TemplateType.PhysicalExam,
            layers = mutableListOf(
                CanvasLayer(name = "Template", isLocked = true),
                CanvasLayer(name = "Findings")
            )
        )

        val templateLayer = doc.layers[0]
        val lineColor = Color(0xFFE0E0E0)

        // Body system checkboxes
        val systems = listOf(
            "General Appearance",
            "HEENT (Head, Eyes, Ears, Nose, Throat)",
            "Cardiovascular",
            "Respiratory",
            "Abdomen",
            "Musculoskeletal",
            "Neurological",
            "Skin"
        )

        var yPos = 100f
        systems.forEach { system ->
            templateLayer.shapes.add(
                createCheckbox(80f, yPos, lineColor)
            )
            templateLayer.shapes.add(
                createTextRegion(system, 150f, yPos, 500f)
            )
            yPos += 100f
        }

        doc.currentLayerIndex = 1

        return doc
    }

    // ==================== Anatomy Diagram Template ====================

    private fun createAnatomyDiagramTemplate(): CanvasDocument {
        val doc = CanvasDocument(
            templateType = TemplateType.AnatomyDiagram,
            layers = mutableListOf(
                CanvasLayer(name = "Grid", isLocked = true),
                CanvasLayer(name = "Diagram"),
                CanvasLayer(name = "Labels")
            )
        )

        // Add grid to template layer
        val gridLayer = doc.layers[0]
        val gridColor = Color(0xFFF0F0F0)

        // Vertical grid lines
        for (x in 0..800 step 50) {
            gridLayer.shapes.add(
                createLine(x.toFloat(), 0f, x.toFloat(), 1200f, gridColor, 1f)
            )
        }

        // Horizontal grid lines
        for (y in 0..1200 step 50) {
            gridLayer.shapes.add(
                createLine(0f, y.toFloat(), 800f, y.toFloat(), gridColor, 1f)
            )
        }

        doc.currentLayerIndex = 1

        return doc
    }

    // ==================== Vital Signs Template ====================

    private fun createVitalSignsTemplate(): CanvasDocument {
        val doc = CanvasDocument(
            templateType = TemplateType.VitalSigns,
            layers = mutableListOf(
                CanvasLayer(name = "Template", isLocked = true),
                CanvasLayer(name = "Values")
            )
        )

        val templateLayer = doc.layers[0]
        val lineColor = Color(0xFFE0E0E0)

        val vitals = listOf(
            "Blood Pressure: _____ / _____ mmHg",
            "Heart Rate: _____ bpm",
            "Respiratory Rate: _____ /min",
            "Temperature: _____ °C / °F",
            "O2 Saturation: _____ %",
            "Weight: _____ kg",
            "Height: _____ cm",
            "BMI: _____"
        )

        var yPos = 100f
        vitals.forEach { vital ->
            templateLayer.shapes.add(
                createTextRegion(vital, 100f, yPos, 600f)
            )
            yPos += 80f
        }

        // Add graph area for trending
        templateLayer.shapes.add(
            createSectionDivider("VITAL SIGNS TREND", 100f, yPos + 20f, 600f, lineColor)
        )
        templateLayer.shapes.add(
            createRectangle(100f, yPos + 50f, 600f, 300f, lineColor)
        )

        doc.currentLayerIndex = 1

        return doc
    }

    // ==================== Progress Note Template ====================

    private fun createProgressNoteTemplate(): CanvasDocument {
        val doc = CanvasDocument(
            templateType = TemplateType.ProgressNote,
            layers = mutableListOf(
                CanvasLayer(name = "Template", isLocked = true),
                CanvasLayer(name = "Notes")
            )
        )

        val templateLayer = doc.layers[0]
        val lineColor = Color(0xFFE0E0E0)

        // Header
        templateLayer.shapes.add(
            createTextRegion("PROGRESS NOTE", 100f, 50f, 600f)
        )

        // Date/Time
        templateLayer.shapes.add(
            createTextRegion("Date: ___________  Time: ___________", 100f, 100f, 600f)
        )

        // Progress note area
        templateLayer.shapes.add(
            createRectangle(100f, 150f, 600f, 700f, lineColor)
        )

        // Signature area
        templateLayer.shapes.add(
            createSectionDivider("SIGNATURE", 100f, 880f, 600f, lineColor)
        )
        templateLayer.shapes.add(
            createLine(100f, 950f, 500f, 950f, lineColor, 2f)
        )
        templateLayer.shapes.add(
            createTextRegion("Physician Signature", 100f, 960f, 400f)
        )

        doc.currentLayerIndex = 1

        return doc
    }

    // ==================== Shape Creation Helpers ====================

    private fun createRectangle(
        x: Float, y: Float,
        width: Float, height: Float,
        color: Color,
        strokeWidth: Float = 2f
    ): PerfectShape {
        return PerfectShape(
            type = ShapeType.Rectangle,
            boundingBox = BoundingBox(x, y, x + width, y + height),
            color = color,
            strokeWidth = strokeWidth
        )
    }

    private fun createLine(
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        color: Color,
        strokeWidth: Float = 2f
    ): PerfectShape {
        return PerfectShape(
            type = ShapeType.Line,
            boundingBox = BoundingBox(
                left = minOf(x1, x2),
                top = minOf(y1, y2),
                right = maxOf(x1, x2),
                bottom = maxOf(y1, y2)
            ),
            color = color,
            strokeWidth = strokeWidth
        )
    }

    private fun createCheckbox(x: Float, y: Float, color: Color): PerfectShape {
        return createRectangle(x, y, 40f, 40f, color, 2f)
    }

    private fun createTextRegion(
        text: String,
        x: Float, y: Float,
        width: Float
    ): PerfectShape {
        // Text regions are represented as rectangles with metadata
        return PerfectShape(
            type = ShapeType.Rectangle,
            boundingBox = BoundingBox(x, y, x + width, y + 30f),
            color = Color.Transparent,
            strokeWidth = 0f
        )
    }

    private fun createSectionDivider(
        label: String,
        x: Float, y: Float,
        width: Float,
        color: Color
    ): PerfectShape {
        return createLine(x, y, x + width, y, color, 3f)
    }
}
