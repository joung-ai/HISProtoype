package com.neurohis.ui.encounter

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Clinical Encounter Timeline
 * 
 * Visual timeline of all events during an encounter.
 */
@Composable
fun EncounterTimeline(
    events: List<TimelineEvent>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        items(events) { event ->
            TimelineItem(
                event = event,
                isFirst = events.indexOf(event) == 0,
                isLast = events.indexOf(event) == events.lastIndex
            )
        }
    }
}

@Composable
private fun TimelineItem(
    event: TimelineEvent,
    isFirst: Boolean,
    isLast: Boolean
) {
    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
        // Timeline connector
        Column(
            modifier = Modifier.width(48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top line
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(16.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Event dot
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(event.type.color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = event.type.icon,
                    contentDescription = null,
                    tint = event.type.color,
                    modifier = Modifier.size(18.dp)
                )
            }
            
            // Bottom line
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        
        // Event content
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, bottom = 12.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = event.timestamp.format(DateTimeFormatter.ofPattern("HH:mm")),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Description
                if (event.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                // Performer
                event.performedBy?.let { performer ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = performer,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                // Additional data
                event.additionalData?.let { data ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            data.forEach { (key, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = key,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class TimelineEvent(
    val id: String,
    val type: EventType,
    val title: String,
    val description: String = "",
    val timestamp: LocalDateTime,
    val performedBy: String? = null,
    val additionalData: Map<String, String>? = null
)

enum class EventType(val icon: ImageVector, val color: Color) {
    ARRIVAL(Icons.Default.Login, Color(0xFF2196F3)),
    TRIAGE(Icons.Default.Assignment, Color(0xFFF57C00)),
    VITALS(Icons.Default.Favorite, Color(0xFFE91E63)),
    ORDER(Icons.Default.Assignment, Color(0xFF9C27B0)),
    LAB_RESULT(Icons.Default.Science, Color(0xFF4CAF50)),
    IMAGING(Icons.Default.CameraAlt, Color(0xFF00BCD4)),
    MEDICATION(Icons.Default.Medication, Color(0xFFFF5722)),
    PROCEDURE(Icons.Default.LocalHospital, Color(0xFF795548)),
    NOTE(Icons.Default.Edit, Color(0xFF607D8B)),
    CONSULT(Icons.Default.Group, Color(0xFF3F51B5)),
    DISCHARGE(Icons.Default.Logout, Color(0xFF4CAF50))
}

/**
 * Sample timeline data for preview
 */
fun getSampleTimeline(): List<TimelineEvent> = listOf(
    TimelineEvent(
        id = "1",
        type = EventType.ARRIVAL,
        title = "Patient Arrived",
        description = "Walk-in via Emergency Department",
        timestamp = LocalDateTime.now().minusHours(3),
        performedBy = "Registration Desk"
    ),
    TimelineEvent(
        id = "2",
        type = EventType.TRIAGE,
        title = "Triage Complete",
        description = "ESI Level 3 - Urgent",
        timestamp = LocalDateTime.now().minusHours(2).minusMinutes(45),
        performedBy = "RN Sarah Johnson"
    ),
    TimelineEvent(
        id = "3",
        type = EventType.VITALS,
        title = "Vitals Recorded",
        timestamp = LocalDateTime.now().minusHours(2).minusMinutes(40),
        performedBy = "RN Sarah Johnson",
        additionalData = mapOf(
            "BP" to "142/88 mmHg",
            "HR" to "92 bpm",
            "Temp" to "38.2°C",
            "SpO2" to "96%"
        )
    ),
    TimelineEvent(
        id = "4",
        type = EventType.ORDER,
        title = "Orders Placed",
        description = "CBC, BMP, Chest X-Ray",
        timestamp = LocalDateTime.now().minusHours(2).minusMinutes(30),
        performedBy = "Dr. Michael Chen"
    ),
    TimelineEvent(
        id = "5",
        type = EventType.LAB_RESULT,
        title = "Lab Results Available",
        description = "CBC, BMP - Critical values flagged",
        timestamp = LocalDateTime.now().minusHours(1),
        additionalData = mapOf(
            "WBC" to "14.2 (H)",
            "Glucose" to "185 (H)"
        )
    ),
    TimelineEvent(
        id = "6",
        type = EventType.MEDICATION,
        title = "Medication Administered",
        description = "Acetaminophen 650mg PO",
        timestamp = LocalDateTime.now().minusMinutes(45),
        performedBy = "RN Sarah Johnson"
    )
)
