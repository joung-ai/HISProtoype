package com.neurohis.ui.results

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.neurohis.ui.theme.ClinicalColors

/**
 * Results Review Screen
 * 
 * Displays lab results and imaging studies with:
 * - Sparkline trend visualization
 * - Critical value highlighting
 * - Historical comparison
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsReviewScreen(
    patientId: String = "demo",
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(ResultCategory.ALL) }
    
    // Mock results data
    val results = remember { getSampleLabResults() }
    
    val filteredResults = if (selectedCategory == ResultCategory.ALL) {
        results
    } else {
        results.filter { it.category == selectedCategory }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Results Review") },
                actions = {
                    IconButton(onClick = { /* Filter */ }) {
                        Icon(Icons.Default.FilterList, "Filter")
                    }
                    IconButton(onClick = { /* Print */ }) {
                        Icon(Icons.Default.Print, "Print")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Category Filter Chips
            ScrollableTabRow(
                selectedTabIndex = ResultCategory.entries.indexOf(selectedCategory),
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 16.dp
            ) {
                ResultCategory.entries.forEach { category ->
                    Tab(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        text = { Text(category.displayName) }
                    )
                }
            }
            
            // Results List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredResults) { result ->
                    LabResultCard(result = result)
                }
            }
        }
    }
}

@Composable
private fun LabResultCard(result: LabResult) {
    val statusColor = when (result.status) {
        ResultStatus.NORMAL -> ClinicalColors.Success
        ResultStatus.HIGH -> ClinicalColors.Warning
        ResultStatus.LOW -> Color(0xFF2196F3)
        ResultStatus.CRITICAL -> ClinicalColors.Critical
    }
    
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.testName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = result.category.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Value with status
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = result.value,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (result.status != ResultStatus.NORMAL) statusColor else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = result.unit,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    // Status badge
                    if (result.status != ResultStatus.NORMAL) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = result.status.displayName,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                }
            }
            
            // Reference Range
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Reference: ${result.referenceRange}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            // Sparkline Trend (if historical data available)
            if (result.historicalValues.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trend",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(40.dp)
                    )
                    SparklineChart(
                        values = result.historicalValues,
                        currentValue = result.value.toFloatOrNull() ?: 0f,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        color = statusColor
                    )
                }
            }
            
            // Timestamp
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Collected: ${result.collectedAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Resulted: ${result.resultedAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SparklineChart(
    values: List<Float>,
    currentValue: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val allValues = values + currentValue
    val minVal = allValues.minOrNull() ?: 0f
    val maxVal = allValues.maxOrNull() ?: 1f
    val range = (maxVal - minVal).coerceAtLeast(0.1f)
    
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val stepX = width / (allValues.size - 1).coerceAtLeast(1)
        
        // Draw line
        val path = Path()
        allValues.forEachIndexed { index, value ->
            val x = index * stepX
            val y = height - ((value - minVal) / range * height)
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx())
        )
        
        // Draw current value dot
        val lastX = (allValues.size - 1) * stepX
        val lastY = height - ((currentValue - minVal) / range * height)
        drawCircle(
            color = color,
            radius = 4.dp.toPx(),
            center = Offset(lastX, lastY)
        )
    }
}

// Data classes
data class LabResult(
    val id: String,
    val testName: String,
    val category: ResultCategory,
    val value: String,
    val unit: String,
    val referenceRange: String,
    val status: ResultStatus,
    val collectedAt: String,
    val resultedAt: String,
    val historicalValues: List<Float> = emptyList()
)

enum class ResultCategory(val displayName: String) {
    ALL("All"),
    CHEMISTRY("Chemistry"),
    HEMATOLOGY("Hematology"),
    COAGULATION("Coagulation"),
    CARDIAC("Cardiac"),
    IMAGING("Imaging")
}

enum class ResultStatus(val displayName: String) {
    NORMAL("Normal"),
    HIGH("High"),
    LOW("Low"),
    CRITICAL("Critical")
}

fun getSampleLabResults(): List<LabResult> = listOf(
    LabResult(
        id = "1",
        testName = "Glucose",
        category = ResultCategory.CHEMISTRY,
        value = "185",
        unit = "mg/dL",
        referenceRange = "70-100 mg/dL",
        status = ResultStatus.HIGH,
        collectedAt = "08:30",
        resultedAt = "09:15",
        historicalValues = listOf(142f, 156f, 178f, 165f, 172f)
    ),
    LabResult(
        id = "2",
        testName = "Troponin I",
        category = ResultCategory.CARDIAC,
        value = "0.45",
        unit = "ng/mL",
        referenceRange = "<0.04 ng/mL",
        status = ResultStatus.CRITICAL,
        collectedAt = "08:30",
        resultedAt = "09:45",
        historicalValues = listOf(0.02f, 0.08f, 0.22f, 0.38f)
    ),
    LabResult(
        id = "3",
        testName = "WBC",
        category = ResultCategory.HEMATOLOGY,
        value = "14.2",
        unit = "K/uL",
        referenceRange = "4.5-11.0 K/uL",
        status = ResultStatus.HIGH,
        collectedAt = "08:30",
        resultedAt = "09:00",
        historicalValues = listOf(8.5f, 9.2f, 11.8f, 13.1f)
    ),
    LabResult(
        id = "4",
        testName = "Hemoglobin",
        category = ResultCategory.HEMATOLOGY,
        value = "13.8",
        unit = "g/dL",
        referenceRange = "12.0-16.0 g/dL",
        status = ResultStatus.NORMAL,
        collectedAt = "08:30",
        resultedAt = "09:00",
        historicalValues = listOf(14.2f, 14.0f, 13.9f, 13.5f)
    ),
    LabResult(
        id = "5",
        testName = "Potassium",
        category = ResultCategory.CHEMISTRY,
        value = "3.2",
        unit = "mEq/L",
        referenceRange = "3.5-5.0 mEq/L",
        status = ResultStatus.LOW,
        collectedAt = "08:30",
        resultedAt = "09:15",
        historicalValues = listOf(4.1f, 3.8f, 3.5f, 3.4f)
    ),
    LabResult(
        id = "6",
        testName = "Creatinine",
        category = ResultCategory.CHEMISTRY,
        value = "1.1",
        unit = "mg/dL",
        referenceRange = "0.7-1.3 mg/dL",
        status = ResultStatus.NORMAL,
        collectedAt = "08:30",
        resultedAt = "09:15",
        historicalValues = listOf(1.0f, 1.1f, 1.0f, 1.1f)
    )
)
