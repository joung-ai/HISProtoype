package com.neurohis.ui.clinical

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.neurohis.ui.beds.BedManagementScreen
import com.neurohis.ui.bodymap.BodyMapScreen
import com.neurohis.ui.imaging.DicomViewerScreen
import com.neurohis.ui.prescribing.EPrescribingScreen
import com.neurohis.ui.results.ResultsReviewScreen

/**
 * Clinical Hub Screen
 *
 * Central hub for clinical operations with tab navigation:
 * - Encounters (real data from Room)
 * - Orders & Prescriptions (PNDF-aware)
 * - Results (lab with sparklines)
 * - Imaging (DICOM viewer)
 * - Body Map (anatomical annotation)
 * - Bed Management (inpatient)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicalHubScreen(
    onOpenEncounter: (encounterId: String, patientId: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }

    val tabs = listOf(
        TabItem("Encounters", Icons.AutoMirrored.Filled.Assignment),
        TabItem("Prescribing", Icons.Default.Medication),
        TabItem("Results", Icons.Default.Analytics),
        TabItem("Imaging", Icons.Default.Image),
        TabItem("Body Map", Icons.Default.Accessibility),
        TabItem("Beds", Icons.Default.Hotel)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Clinical Modules",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Tab Row
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(tab.title) },
                        icon = { Icon(tab.icon, contentDescription = null) }
                    )
                }
            }

            // Content
            when (selectedTab) {
                0 -> ActiveEncounterListScreen(
                    onEncounterClick = onOpenEncounter
                )
                1 -> EPrescribingScreen()
                2 -> ResultsReviewScreen()
                3 -> DicomViewerScreen()
                4 -> BodyMapScreen()
                5 -> BedManagementScreen()
            }
        }
    }
}

private data class TabItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
