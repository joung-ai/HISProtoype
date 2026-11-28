package com.neurohis.ui.cockpit.panels

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.philhealth.cf4.RevenueAlert
import com.neurohis.ui.theme.ClinicalColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Panel 3: The AI Sidebar
 * 
 * A persistent, non-blocking drawer for the AI Agent.
 * Features:
 * - Real-time contextual suggestions with reasoning
 * - Drug interaction warnings with uncertainty transparency
 * - ICD-10/11 code suggestions
 * - Silence Mode (Per-encounter quiet settings)
 * - One-tap acceptance with visual memory
 */
@Composable
fun AISidebarPanel(
    onCollapse: () -> Unit,
    module: String,
    modifier: Modifier = Modifier,
    revenueAlerts: List<RevenueAlert> = emptyList(),
    icd10Suggestions: List<com.neurohis.philhealth.ref.Icd10Code> = emptyList(),
    onAddDiagnosis: (com.neurohis.philhealth.ref.Icd10Code) -> Unit = {}
) {
    // AI Silence/Quiet Mode State
    var aiMode by remember { mutableStateOf(AiMode.FULL_ASSISTANCE) }
    
    // Mock AI suggestions - mutable list to allow interactions
    val suggestions = remember(module) {
        mutableStateListOf<AISuggestion>().apply {
            when(module) {
                "Outpatient" -> addAll(listOf(
                    AISuggestion(
                        "1", SuggestionType.Order, "Order HbA1c", "Due for diabetic screening", 
                        RelevanceCue.COMMON_NEXT_STEP, "Last HbA1c was >6 months ago (7.2%)", false, false
                    ),
                    AISuggestion(
                        "2", SuggestionType.Medication, "Refill Lisinopril", "Patient request + stable BP", 
                        RelevanceCue.HIGH_RELEVANCE, "Patient adhered to regimen, BP goal met", false, false
                    ),
                    AISuggestion(
                        "3", SuggestionType.Procedure, "Flu Vaccine", "Seasonal recommendation", 
                        RelevanceCue.COMMON_NEXT_STEP, "No record of vaccination this season", false, false
                    )
                ))
                "Laboratory" -> addAll(listOf(
                    AISuggestion(
                        "1", SuggestionType.Order, "Reflex to Culture", "Positive UA detected", 
                        RelevanceCue.HIGH_RELEVANCE, "Leukocyte esterase positive", false, false
                    ),
                    AISuggestion(
                        "2", SuggestionType.Diagnosis, "Critical Value", "Potassium 6.2 - Notify Provider", 
                        RelevanceCue.SAFETY_CRITICAL, "Exceeds critical threshold (6.0)", false, false
                    )
                ))
                else -> addAll(listOf( // Inpatient details
                    AISuggestion(
                        "1", SuggestionType.Order, "Order ECG", "Based on chief complaint: chest pain", 
                        RelevanceCue.HIGH_RELEVANCE, "Standard protocol for chest pain", false, false
                    ),
                    AISuggestion(
                        "2", SuggestionType.Order, "Order Troponin I", "Cardiac biomarker for ACS workup", 
                        RelevanceCue.HIGH_RELEVANCE, "Rule out myocardial injury", false, false
                    )
                ))
            }
        }
    }
    
    val safetyAlerts = remember(module) {
        when(module) {
            "Laboratory" -> listOf(
                SafetyAlert("1", AlertSeverity.Warning, "Hemolyzed Sample", "K+ result may be artifactually elevated", "Request Redraw", isUncertain = true)
            )
            else -> listOf(
                SafetyAlert("1", AlertSeverity.Warning, "Potential Drug Interaction", "Aspirin + Lisinopril: Monitor for hypotension", "Review meds", isUncertain = false)
            )
        }
    }
    
    val codeSuggestions = remember(icd10Suggestions) {
        icd10Suggestions.map { 
             CodeSuggestion(it.code, it.description, RelevanceCue.HIGH_RELEVANCE) 
        }
    }
    
    // Keyed on module: suggestion IDs ("1", "2", ...) are reused across modules,
    // so accepted state must not carry over when the module changes.
    var acceptedSuggestions by remember(module) { mutableStateOf(setOf<String>()) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // Chat state is hoisted here so it survives switching between the Insights and Chat tabs.
    val chatMessages = remember { mutableStateListOf(ChatMessage(CHAT_GREETING, isUser = false)) }
    val chatScope = rememberCoroutineScope()
    val tabs = listOf("Insights", "Chat")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header with Silence Mode Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "AI Assistant",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (aiMode != AiMode.FULL_ASSISTANCE) {
                    Text(
                        text = aiMode.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Silence Mode Toggle/Menu
                Box {
                    var menuExpanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = when(aiMode) {
                                AiMode.FULL_ASSISTANCE -> Icons.Default.NotificationsActive
                                AiMode.SAFETY_ONLY -> Icons.Default.NotificationsNone
                                AiMode.QUIET_MODE -> Icons.Default.NotificationsOff
                            },
                            contentDescription = "AI Mode",
                            tint = when(aiMode) {
                                AiMode.FULL_ASSISTANCE -> MaterialTheme.colorScheme.primary
                                AiMode.SAFETY_ONLY -> ClinicalColors.Warning
                                AiMode.QUIET_MODE -> MaterialTheme.colorScheme.outline
                            }
                        )
                    }
                    
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        AiMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.displayName) },
                                onClick = { 
                                    aiMode = mode
                                    menuExpanded = false 
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when(mode) {
                                            AiMode.FULL_ASSISTANCE -> Icons.Default.NotificationsActive
                                            AiMode.SAFETY_ONLY -> Icons.Default.NotificationsNone
                                            AiMode.QUIET_MODE -> Icons.Default.NotificationsOff
                                        },
                                        contentDescription = null
                                    )
                                }
                            )
                        }
                    }
                }
            
                IconButton(onClick = onCollapse) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Collapse",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Only show tabs if not in Quiet Mode (or handle content visibility below)
        if (aiMode != AiMode.QUIET_MODE) {
            // Tabs
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        text = { 
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTabIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            ) 
                        },
                        icon = {
                            Icon(
                                imageVector = if (index == 0) Icons.Default.Lightbulb else Icons.Default.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (selectedTabIndex == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        // Content
        Box(modifier = Modifier.weight(1f)) {
            if (aiMode == AiMode.QUIET_MODE) {
                // Quiet Mode UI
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.NotificationsOff,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "AI Assistance Paused",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Safety alerts and suggestions are hidden for this session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            } else {
                // Insights View (filtered by mode)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (selectedTabIndex == 0) Modifier else Modifier.graphicsLayer { alpha = 0f })
                ) {
                    if (selectedTabIndex == 0) {
                        InsightsView(
                            suggestions = if (aiMode == AiMode.SAFETY_ONLY) mutableListOf() else suggestions,
                            safetyAlerts = safetyAlerts, // Safety alerts always shown unless Quiet Mode
                            revenueAlerts = revenueAlerts, // PhilHealth revenue alerts
                            codeSuggestions = if (aiMode == AiMode.SAFETY_ONLY) listOf() else codeSuggestions,
                            acceptedSuggestions = acceptedSuggestions,
                            onAccept = { id -> acceptedSuggestions = acceptedSuggestions + id },
                            onDismiss = { suggestion -> suggestions.remove(suggestion) },
                            icd10Suggestions = icd10Suggestions,
                            onAddDiagnosis = onAddDiagnosis
                        )
                    }
                }
                
                // Chat View - hidden in Safety Only mode? Clinician choice, likely still available.
                // Assuming chat is always available if not fully Quiet.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (selectedTabIndex == 1) Modifier else Modifier.graphicsLayer { alpha = 0f })
                ) {
                    if (selectedTabIndex == 1) {
                        ChatView(
                            messages = chatMessages,
                            onSend = { userQuery ->
                                chatMessages.add(ChatMessage(userQuery, isUser = true))
                                // Scoped to the sidebar's composition: cancelled if the panel leaves,
                                // unlike a Handler callback.
                                chatScope.launch {
                                    delay(1.seconds)
                                    chatMessages.add(
                                        ChatMessage(
                                            "I see you're asking about '$userQuery'. In a real implementation, I would query the LLM backend.",
                                            isUser = false
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsView(
    suggestions: MutableList<AISuggestion>,
    safetyAlerts: List<SafetyAlert>,
    revenueAlerts: List<RevenueAlert>,
    codeSuggestions: List<CodeSuggestion>,
    acceptedSuggestions: Set<String>,
    onAccept: (String) -> Unit,
    onDismiss: (AISuggestion) -> Unit,
    icd10Suggestions: List<com.neurohis.philhealth.ref.Icd10Code>,
    onAddDiagnosis: (com.neurohis.philhealth.ref.Icd10Code) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Safety Alerts
        if (safetyAlerts.isNotEmpty()) {
            item {
                SectionLabel(
                    icon = Icons.Default.Warning,
                    label = "SAFETY ALERTS",
                    color = ClinicalColors.Warning
                )
            }
            items(safetyAlerts) { alert ->
                SafetyAlertCard(alert = alert)
            }
            
            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
        
        // PhilHealth Revenue Alerts
        if (revenueAlerts.isNotEmpty()) {
            item {
                SectionLabel(
                    icon = Icons.Default.MonetizationOn,
                    label = "REVENUE ALERTS",
                    color = Color(0xFFFF9800)
                )
            }
            items(revenueAlerts) { alert ->
                RevenueAlertCard(alert = alert)
            }
            
            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
        
        // Order Suggestions
        if (suggestions.isNotEmpty() || codeSuggestions.isNotEmpty()) {
            item {
                SectionLabel(
                    icon = Icons.Default.Assignment,
                    label = "SUGGESTED ACTIONS",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        if (suggestions.isEmpty() && codeSuggestions.isEmpty() && safetyAlerts.isEmpty()) {
            item {
                Text(
                    text = "No new suggestions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.padding(start = 24.dp)
                )
            }
        } else {
            items(suggestions, key = { it.id }) { suggestion ->
                SuggestionCard(
                    suggestion = suggestion,
                    isAccepted = suggestion.id in acceptedSuggestions,
                    onAccept = { onAccept(suggestion.id) },
                    onDismiss = { onDismiss(suggestion) }
                )
            }
        }
        
        if (codeSuggestions.isNotEmpty()) {
            item { Spacer(modifier = Modifier.height(8.dp)) }
            
            // ... Codes ...
            item {
                SectionLabel(
                    icon = Icons.Default.Code,
                    label = "ICD-10 CODES",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(codeSuggestions) { code ->
                CodeSuggestionCard(
                    code = code,
                    onClick = { 
                        icd10Suggestions.find { it.code == code.code }?.let { onAddDiagnosis(it) }
                    }
                )
            }
        }
    }
}

private const val CHAT_GREETING =
    "Hello! I'm NeuroHIS AI. I can help you with clinical decision support, order sets, and documentation. How can I assist?"

@Composable
private fun ChatView(
    messages: List<ChatMessage>,
    onSend: (String) -> Unit
) {
    var messageText by remember { mutableStateOf("") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    
    // Scroll to bottom on new message
    LaunchedEffect(messages.size) {
        listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Message List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(messages) { msg ->
                ChatBubble(message = msg)
            }
        }
        
        // Input Area
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                .border(androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(24.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp),
                placeholder = { Text("Ask anything...", style = MaterialTheme.typography.bodyMedium) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent,
                    errorBorderColor = Color.Transparent
                ),
                maxLines = 3
            )
            
            IconButton(
                onClick = {
                    if (messageText.isNotBlank()) {
                        onSend(messageText)
                        messageText = ""
                    }
                },
                enabled = messageText.isNotBlank(),
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Send, "Send")
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    val bubbleColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val textColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val shape = if (isUser) RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp) else RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)
    
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = bubbleColor,
            shape = shape,
            modifier = Modifier.widthIn(max = 260.dp)
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

data class ChatMessage(val text: String, val isUser: Boolean)

@Composable
private fun SectionLabel(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
private fun SafetyAlertCard(alert: SafetyAlert) {
    var expanded by remember { mutableStateOf(false) }
    
    val backgroundColor = when (alert.severity) {
        AlertSeverity.Critical -> ClinicalColors.CriticalContainer
        AlertSeverity.Warning -> ClinicalColors.WarningContainer
        AlertSeverity.Info -> ClinicalColors.InfoContainer
    }
    
    val accentColor = when (alert.severity) {
        AlertSeverity.Critical -> ClinicalColors.Critical
        AlertSeverity.Warning -> ClinicalColors.Warning
        AlertSeverity.Info -> ClinicalColors.Info
    }
    
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = backgroundColor.copy(alpha = 0.1f) 
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (alert.severity) {
                        AlertSeverity.Critical -> Icons.Default.Error
                        AlertSeverity.Warning -> Icons.Default.Warning
                        AlertSeverity.Info -> Icons.Default.Info
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    // Uncertainty indicator
                    if (alert.isUncertain) {
                        Text(
                            text = "⚠ AI interpretation may be limited by data quality",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                maxLines = if (expanded) Int.MAX_VALUE else 2
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            TextButton(
                onClick = { expanded = !expanded },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = accentColor
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = if (expanded) "Show Less" else alert.action,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun RevenueAlertCard(alert: RevenueAlert) {
    var expanded by remember { mutableStateOf(false) }
    
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = Color(0xFFFF9800).copy(alpha = 0.05f) 
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.MonetizationOn,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = alert.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Potential Loss: " + (alert.estimatedLoss?.let { "₱${it.toInt()}" } ?: "Unknown"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFF9800),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            Text(
                text = alert.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                maxLines = if (expanded) Int.MAX_VALUE else 2
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            if (expanded) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.AutoFixHigh,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = alert.action,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (expanded) "Show Less" else "Details",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFF9800)
                    )
                }
                
                Button(
                    onClick = { /* Apply fix */ },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF9800)
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "Apply Fix",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    suggestion: AISuggestion,
    isAccepted: Boolean,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isAccepted) 0.98f else 1f,
        label = "scale"
    )
    
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isAccepted) ClinicalColors.SuccessContainer.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
        ),
        border = if (isAccepted) androidx.compose.foundation.BorderStroke(1.dp, ClinicalColors.Success) 
                 else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Reason "Why"
                    if (!isAccepted) {
                        Text(
                            text = suggestion.reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = suggestion.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
                
                // Relevance Cue Badge (replaces percentage)
                if (!isAccepted) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = suggestion.relevanceCue.color.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = suggestion.relevanceCue.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = suggestion.relevanceCue.color,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            
            // Uncertainty Indicator
            if (suggestion.isUncertain && !isAccepted) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.HelpOutline, 
                        null, 
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Low confidence - please verify",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            if (isAccepted) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ClinicalColors.Success
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = ClinicalColors.OnSuccess,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Queued",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClinicalColors.OnSuccess
                        )
                    }
                }
                // Visual Memory Indicator (Sparkle)
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = "AI Assisted",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp).align(Alignment.CenterHorizontally)
                )
            } else {
                // High-risk items get SwipeToConfirm, others get simple Accept button
                if (suggestion.relevanceCue == RelevanceCue.SAFETY_CRITICAL || 
                    suggestion.relevanceCue == RelevanceCue.HIGH_RELEVANCE) {
                    
                    com.neurohis.ui.components.SwipeToConfirm(
                        onConfirm = onAccept,
                        label = "Swipe to Order",
                        thumbColor = suggestion.relevanceCue.color,
                        trackColor = suggestion.relevanceCue.color.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onAccept,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Accept", style = MaterialTheme.typography.labelMedium)
                        }
                        
                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                "Dismiss",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeSuggestionCard(
    code: CodeSuggestion,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Code badge
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = code.code,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Text(
                text = code.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            
            // Relevance cue
             Text(
                text = code.relevanceCue.label,
                style = MaterialTheme.typography.labelSmall,
                color = code.relevanceCue.color,
                fontSize = 10.sp
            )
        }
    }
}

// Data classes
data class AISuggestion(
    val id: String,
    val type: SuggestionType,
    val title: String,
    val description: String,
    val relevanceCue: RelevanceCue,
    val reason: String,
    val isUncertain: Boolean,
    val isAccepted: Boolean
)

enum class SuggestionType {
    Order, Medication, Diagnosis, Procedure
}

data class SafetyAlert(
    val id: String,
    val severity: AlertSeverity,
    val title: String,
    val description: String,
    val action: String,
    val isUncertain: Boolean
)

enum class AlertSeverity {
    Critical, Warning, Info
}

data class CodeSuggestion(
    val code: String,
    val description: String,
    val relevanceCue: RelevanceCue
)

enum class RelevanceCue(val label: String, val color: Color) {
    SAFETY_CRITICAL("Safety-critical", ClinicalColors.Critical),
    HIGH_RELEVANCE("High relevance", ClinicalColors.Primary),
    COMMON_NEXT_STEP("Common next step", ClinicalColors.Secondary),
    BILLING_RELEVANT("Billing-relevant", ClinicalColors.Tertiary)
}

enum class AiMode(val displayName: String) {
    FULL_ASSISTANCE("Full AI Support"),
    SAFETY_ONLY("Safety Alerts Only"),
    QUIET_MODE("Quiet Mode")
}


