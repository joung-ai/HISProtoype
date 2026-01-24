package com.neurohis.ui.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ai.ClinicalSuggestionEngine
import com.neurohis.ai.OrderPriority
import com.neurohis.ai.OrderSuggestion
import com.neurohis.ai.OrderType
import com.neurohis.ui.theme.ClinicalColors

/**
 * CPOE Order Entry Screen
 * 
 * Computerized Physician Order Entry with AI suggestions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderEntryScreen(
    patientId: String,
    patientName: String,
    chiefComplaint: String,
    currentMedications: List<String> = emptyList(),
    onOrderPlaced: (Order) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestionEngine = remember { ClinicalSuggestionEngine() }
    
    // Get AI suggestions
    val suggestions = remember(chiefComplaint) {
        suggestionEngine.suggestOrders(chiefComplaint)
    }
    
    // Selected tab
    var selectedTab by remember { mutableStateOf(OrderCategory.ALL) }
    
    // Order being created
    var selectedOrder by remember { mutableStateOf<Order?>(null) }
    var orderNotes by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf(OrderPriority.ROUTINE) }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Order Entry",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = patientName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left: Category tabs and order catalog
            Column(modifier = Modifier.weight(1f)) {
                // Category tabs
                ScrollableTabRow(
                    selectedTabIndex = OrderCategory.entries.indexOf(selectedTab),
                    edgePadding = 0.dp
                ) {
                    OrderCategory.entries.forEach { category ->
                        Tab(
                            selected = selectedTab == category,
                            onClick = { selectedTab = category },
                            text = { Text(category.displayName) },
                            icon = {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // AI Suggestions banner
                if (suggestions.isNotEmpty() && selectedTab == OrderCategory.ALL) {
                    AiSuggestionsBanner(
                        suggestions = suggestions,
                        onAccept = { suggestion ->
                            selectedOrder = Order(
                                name = suggestion.name,
                                type = suggestion.type,
                                priority = suggestion.priority,
                                reason = suggestion.reason,
                                isAiSuggested = true,
                                aiConfidence = suggestion.confidence
                            )
                        }
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                // Order catalog
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val orders = getOrderCatalog(selectedTab)
                    items(orders) { order ->
                        OrderCatalogItem(
                            order = order,
                            isSelected = selectedOrder?.name == order.name,
                            onClick = { selectedOrder = order }
                        )
                    }
                }
            }
            
            // Right: Order details
            Surface(
                modifier = Modifier
                    .width(350.dp)
                    .fillMaxHeight(),
                shape = MaterialTheme.shapes.large, // ClinicalShapes.large (8dp)
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                if (selectedOrder != null) {
                    OrderDetailsPanel(
                        order = selectedOrder!!,
                        notes = orderNotes,
                        onNotesChange = { orderNotes = it },
                        priority = selectedPriority,
                        onPriorityChange = { selectedPriority = it },
                        onPlaceOrder = {
                            onOrderPlaced(
                                selectedOrder!!.copy(
                                    priority = selectedPriority,
                                    notes = orderNotes
                                )
                            )
                            selectedOrder = null
                            orderNotes = ""
                        },
                        onCancel = {
                            selectedOrder = null
                            orderNotes = ""
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Select an order",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiSuggestionsBanner(
    suggestions: List<OrderSuggestion>,
    onAccept: (OrderSuggestion) -> Unit
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = ClinicalColors.AiHighlight.copy(alpha = 0.05f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, ClinicalColors.AiHighlight.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "AI SUGGESTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ClinicalColors.AiHighlight
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            suggestions.take(3).forEach { suggestion ->
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    onClick = { onAccept(suggestion) }
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = suggestion.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = suggestion.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        
                        // Priority badge
                        PriorityBadge(priority = suggestion.priority)
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriorityBadge(priority: OrderPriority) {
    val (color, text) = when (priority) {
        OrderPriority.STAT -> ClinicalColors.Critical to "STAT"
        OrderPriority.URGENT -> ClinicalColors.Warning to "URGENT"
        OrderPriority.ROUTINE -> MaterialTheme.colorScheme.outline to "ROUTINE"
    }
    
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = color.copy(alpha = 0.1f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = color,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderCatalogItem(
    order: Order,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f) 
                     else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) 
                 else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = order.type.icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                order.code?.let { code ->
                    Text(
                        text = code,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailsPanel(
    order: Order,
    notes: String,
    onNotesChange: (String) -> Unit,
    priority: OrderPriority,
    onPriorityChange: (OrderPriority) -> Unit,
    onPlaceOrder: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = order.type.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = order.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        if (order.isAiSuggested) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = ClinicalColors.AiHighlight.copy(alpha = 0.15f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Removed AutoAwesome icon
                    
                    Text(
                        text = "AI Suggested (${((order.aiConfidence ?: 0f) * 100).toInt()}% confidence)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClinicalColors.AiHighlight
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Priority selector
        Text(
            text = "Priority",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OrderPriority.entries.forEach { p ->
                FilterChip(
                    selected = priority == p,
                    onClick = { onPriorityChange(p) },
                    label = { Text(p.name) }
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Clinical notes
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            label = { Text("Clinical Notes (Optional)") },
            placeholder = { Text("Add any relevant clinical information...") },
            shape = RoundedCornerShape(8.dp)
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onPlaceOrder,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Place Order")
            }
        }
    }
}

// Data classes
data class Order(
    val name: String,
    val type: OrderType,
    val code: String? = null,
    val priority: OrderPriority = OrderPriority.ROUTINE,
    val reason: String? = null,
    val notes: String? = null,
    val isAiSuggested: Boolean = false,
    val aiConfidence: Float? = null
)

enum class OrderCategory(val displayName: String, val icon: ImageVector) {
    ALL("All", Icons.Default.List),
    LAB("Laboratory", Icons.Default.Science),
    IMAGING("Imaging", Icons.Default.CameraAlt),
    MEDICATIONS("Medications", Icons.Default.Medication),
    PROCEDURES("Procedures", Icons.Default.LocalHospital),
    CONSULTS("Consults", Icons.Default.Group)
}

val OrderType.icon: ImageVector get() = when (this) {
    OrderType.LAB -> Icons.Default.Science
    OrderType.IMAGING -> Icons.Default.CameraAlt
    OrderType.DIAGNOSTIC -> Icons.Default.MonitorHeart
    OrderType.MEDICATION -> Icons.Default.Medication
    OrderType.DIET -> Icons.Default.Restaurant
    OrderType.PROCEDURE -> Icons.Default.LocalHospital
}

private fun getOrderCatalog(category: OrderCategory): List<Order> {
    return when (category) {
        OrderCategory.ALL -> getLabOrders() + getImagingOrders()
        OrderCategory.LAB -> getLabOrders()
        OrderCategory.IMAGING -> getImagingOrders()
        OrderCategory.MEDICATIONS -> emptyList()  // Handled separately in e-Prescribing
        OrderCategory.PROCEDURES -> getProcedureOrders()
        OrderCategory.CONSULTS -> getConsultOrders()
    }
}

private fun getLabOrders() = listOf(
    Order("CBC with Differential", OrderType.LAB, "85025"),
    Order("BMP (Basic Metabolic Panel)", OrderType.LAB, "80048"),
    Order("CMP (Comprehensive Metabolic Panel)", OrderType.LAB, "80053"),
    Order("Lipid Panel", OrderType.LAB, "80061"),
    Order("Troponin I", OrderType.LAB, "84484"),
    Order("BNP/NT-proBNP", OrderType.LAB, "83880"),
    Order("D-Dimer", OrderType.LAB, "85379"),
    Order("Urinalysis with Culture", OrderType.LAB, "81001"),
    Order("Blood Cultures x2", OrderType.LAB, "87040"),
    Order("HbA1c", OrderType.LAB, "83036"),
    Order("TSH", OrderType.LAB, "84443"),
    Order("PT/INR", OrderType.LAB, "85610"),
    Order("ABG (Arterial Blood Gas)", OrderType.LAB, "82803")
)

private fun getImagingOrders() = listOf(
    Order("Chest X-Ray PA/Lateral", OrderType.IMAGING, "71046"),
    Order("CT Head without Contrast", OrderType.IMAGING, "70450"),
    Order("CT Abdomen/Pelvis with Contrast", OrderType.IMAGING, "74177"),
    Order("MRI Brain with/without Contrast", OrderType.IMAGING, "70553"),
    Order("Ultrasound Abdomen Complete", OrderType.IMAGING, "76700"),
    Order("Echocardiogram", OrderType.IMAGING, "93306"),
    Order("12-Lead ECG", OrderType.DIAGNOSTIC, "93000")
)

private fun getProcedureOrders() = listOf(
    Order("IV Access", OrderType.PROCEDURE),
    Order("Foley Catheter", OrderType.PROCEDURE),
    Order("Nasogastric Tube", OrderType.PROCEDURE),
    Order("Lumbar Puncture", OrderType.PROCEDURE),
    Order("Central Line Placement", OrderType.PROCEDURE)
)

private fun getConsultOrders() = listOf(
    Order("Cardiology Consult", OrderType.PROCEDURE),
    Order("Pulmonology Consult", OrderType.PROCEDURE),
    Order("GI Consult", OrderType.PROCEDURE),
    Order("Neurology Consult", OrderType.PROCEDURE),
    Order("Surgery Consult", OrderType.PROCEDURE)
)
