package com.neurohis.ui.cockpit

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neurohis.ui.cockpit.panels.AISidebarPanel
import com.neurohis.ui.cockpit.panels.ContextPanel
import com.neurohis.ui.cockpit.panels.InfiniteCanvasPanel
import com.neurohis.ui.theme.*
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch

/**
 * Clinician Cockpit - Three Panel Layout
 * 
 * Enhanced with:
 * - Animated panel transitions
 * - Glass borders and subtle glows
 * - Refined spacing and visual hierarchy
 */
@Composable
fun CockpitScreen(
    module: String,
    modifier: Modifier = Modifier,
    viewModel: CockpitViewModel = hiltViewModel()
) {
    // Panel visibility states
    var isAISidebarExpanded by remember { mutableStateOf(true) }
    val revenueAlerts by viewModel.revenueAlerts.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val showFpeWizard by viewModel.showFpeWizard.collectAsState()
    val aiSuggestions by viewModel.aiSuggestions.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    // Trigger Patient Load (Mock)
    LaunchedEffect(Unit) {
        viewModel.loadPatient("P-12345")
    }
    
    // FPE Wizard Dialog (Using the Advanced Multi-Step Wizard)
    if (showFpeWizard) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { viewModel.dismissFpeWizard() },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false) 
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.9f),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                com.neurohis.philhealth.konsulta.KonsultaFPEWizard(
                    patientId = "P-12345", // Mock ID
                    philHealthPin = "20-123456789-1",
                    onComplete = { record -> viewModel.saveFpeRecord(record) },
                    onCancel = { viewModel.dismissFpeWizard() }
                )
            }
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { 
             android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let {
             android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
        }
    }
    
    // Show success toast when revenue alerts update (proxy for success)
    LaunchedEffect(revenueAlerts) {
        if (revenueAlerts.isNotEmpty()) {
             android.widget.Toast.makeText(context, "Note Signed & Validated. ${revenueAlerts.size} Alerts Found.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Tertiary)
        }
    }

    
    // Current encounter context - in production, this comes from navigation/ViewModel
    val currentEncounterId = "ENC-001"
    val currentPatientId = "PAT-001"

    // Mock patient data - will be replaced with ViewModel
    val currentPatient = remember {
        MockPatientContext(
            id = currentPatientId,
            name = "John Doe",
            mrn = "MRN-2026-001234",
            age = 45,
            gender = "Male",
            chiefComplaint = "Chest pain radiating to left arm",
            vitals = listOf(
                Vital("HR", "88", "bpm", VitalStatus.Normal),
                Vital("BP", "142/88", "mmHg", VitalStatus.Elevated),
                Vital("Temp", "37.2", "°C", VitalStatus.Normal),
                Vital("SpO2", "98", "%", VitalStatus.Normal),
                Vital("RR", "18", "/min", VitalStatus.Normal)
            ),
            allergies = listOf("Penicillin", "Sulfa drugs"),
            activeMedications = listOf(
                "Aspirin 81mg daily",
                "Lisinopril 10mg daily",
                "Metformin 500mg BID"
            ),
            encounterId = currentEncounterId
        )
    }
    
    // Secure Sign Note Handler
    val scope = rememberCoroutineScope()
    val handleSignNote: () -> Unit = {
        val activity = context as? androidx.fragment.app.FragmentActivity
        if (activity != null) {
            scope.launch {
                val authenticated = viewModel.authenticateUser(activity)
                if (authenticated) {
                    viewModel.finalizeNote(currentEncounterId)
                }
            }
        } else {
            // Fallback (e.g., inside wrapper) - Try to find activity
            var ctx = context
            while (ctx is android.content.ContextWrapper) {
                if (ctx is androidx.fragment.app.FragmentActivity) break
                ctx = ctx.baseContext
            }

            if (ctx is androidx.fragment.app.FragmentActivity) {
                scope.launch {
                    if (viewModel.authenticateUser(ctx)) {
                        viewModel.finalizeNote(currentEncounterId)
                    }
                }
            } else {
                android.widget.Toast.makeText(context, "Cannot access security context", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp)
    ) {
        // Determine orientation using constraints from this scope
        val isLandscape = this.maxWidth > this.maxHeight
        
        if (isLandscape) {
            // ===== LANDSCAPE LAYOUT =====
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Panel 1: Context (Fixed width)
                CockpitPanel(
                    modifier = Modifier
                        .width(320.dp)
                        .fillMaxHeight(),
                    title = "Patient Context"
                ) {
                    ContextPanel(
                        patient = currentPatient, 
                        module = module,
                        onSignNote = handleSignNote
                    )
                }

                // Panel 2: Canvas (Flexible)
                CockpitPanel(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    title = "Clinical Canvas",
                    isMain = true
                ) {
                    InfiniteCanvasPanel(
                        patientName = currentPatient.name,
                        encounterId = currentEncounterId,
                        patientId = currentPatientId,
                        module = module,
                        onContentChange = { viewModel.analyzeNoteWithAi(it) }
                    )
                }

                // Panel 3: AI Sidebar (Collapsible)
                AnimatedVisibility(
                    visible = isAISidebarExpanded,
                    enter = slideInHorizontally { it } + expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                    exit = slideOutHorizontally { it } + shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                ) {
                    CockpitPanel(
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight(),
                        title = "NeuroHIS AI",
                        isAi = true
                    ) {
                        AISidebarPanel(
                            onCollapse = { isAISidebarExpanded = false },
                            module = module,
                            revenueAlerts = revenueAlerts,
                            icd10Suggestions = aiSuggestions,
                            onAddDiagnosis = { code -> 
                                android.widget.Toast.makeText(context, "Added Diagnosis: ${code.code} - ${code.description}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
            
            // FAB to open AI when collapsed
            AnimatedVisibility(
                visible = !isAISidebarExpanded,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                FloatingActionButton(
                    onClick = { isAISidebarExpanded = true },
                    containerColor = Tertiary,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(8.dp)
                ) {
                    Icon(Icons.Default.Psychology, "AI Assistant")
                }
            }
            
        } else {
            // ===== PORTRAIT LAYOUT =====
            // Simplified for brevity in this replacement, keeping core structure
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top: Canvas
                    CockpitPanel(
                        modifier = Modifier
                            .weight(0.75f)
                            .fillMaxWidth(),
                        title = "Clinical Canvas",
                        isMain = true
                    ) {
                        InfiniteCanvasPanel(
                            patientName = currentPatient.name,
                            encounterId = currentEncounterId,
                            patientId = currentPatientId,
                            module = module,
                            onContentChange = { viewModel.analyzeNoteWithAi(it) }
                        )
                    }
                    
                    // Bottom: Context
                    CockpitPanel(
                        modifier = Modifier
                            .weight(0.25f)
                            .fillMaxWidth(),
                        title = "Patient Context"
                    ) {
                        ContextPanel(
                            patient = currentPatient, 
                            module = module,
                            onSignNote = handleSignNote
                        )
                    }
                }
                
                // AI Sidebar (Overlay or split)
                if (isAISidebarExpanded) {
                    CockpitPanel(
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight(),
                        title = "NeuroHIS AI",
                        isAi = true
                    ) {
                        AISidebarPanel(
                            onCollapse = { isAISidebarExpanded = false },
                            module = module,
                            revenueAlerts = revenueAlerts,
                            icd10Suggestions = aiSuggestions,
                            onAddDiagnosis = { code -> 
                                android.widget.Toast.makeText(context, "Added Diagnosis: ${code.code}", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
             // FAB to open AI when collapsed
            if (!isAISidebarExpanded) {
                 FloatingActionButton(
                    onClick = { isAISidebarExpanded = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    containerColor = Tertiary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Psychology, "AI Assistant")
                }
            }
        }
    }
}

@Composable
private fun CockpitPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    isMain: Boolean = false,
    isAi: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isMain) 4.dp else 2.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = if (isAi) Tertiary.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.2f)
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = if (isAi) androidx.compose.foundation.BorderStroke(1.dp, Tertiary.copy(alpha = 0.3f)) 
                 else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (title != null) {
                // Panel Header
                Surface(
                    color = if (isAi) Tertiary.copy(alpha = 0.05f) 
                           else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isAi) {
                           Icon(
                               Icons.Default.Psychology, 
                               null, 
                               tint = Tertiary, 
                               modifier = Modifier.size(16.dp)
                           ) 
                           Spacer(modifier = Modifier.width(8.dp))
                        }
                        
                        Text(
                            text = title.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAi) Tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = 1.sp
                        )
                    }
                }
                HorizontalDivider(
                    color = if (isAi) Tertiary.copy(alpha = 0.1f) 
                            else MaterialTheme.colorScheme.outlineVariant
                )
            }
            
            // Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
            ) {
                content()
            }
        }
    }
}

// Mock data classes - will be replaced with FHIR models
data class MockPatientContext(
    val id: String,
    val name: String,
    val mrn: String,
    val age: Int,
    val gender: String,
    val chiefComplaint: String,
    val vitals: List<Vital>,
    val allergies: List<String>,
    val activeMedications: List<String>,
    val encounterId: String
)

data class Vital(
    val name: String,
    val value: String,
    val unit: String,
    val status: VitalStatus
)

enum class VitalStatus {
    Normal, Elevated, Low, Critical
}
