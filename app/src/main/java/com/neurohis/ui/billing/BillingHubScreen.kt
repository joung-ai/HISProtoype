package com.neurohis.ui.billing

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight

/**
 * Billing Hub Screen
 *
 * Central hub for all billing/financial operations with tab navigation:
 * - Revenue Dashboard
 * - PhilHealth CF4 Claims (real data from PendingClaimDao)
 * - Charge Capture
 * - Insurance Verification
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingHubScreen(
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }

    val tabs = listOf(
        TabItem("Dashboard", Icons.Default.Dashboard),
        TabItem("CF4 Claims", Icons.Default.Description),
        TabItem("Charges", Icons.Default.Receipt),
        TabItem("Insurance", Icons.Default.HealthAndSafety)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Billing & Revenue",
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
            // Tab Row - ScrollableTabRow for 4 tabs on tablet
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
                0 -> RevenueDashboardScreen()
                1 -> CF4ClaimsScreen()
                2 -> ChargeCaptureScreen()
                3 -> InsuranceVerificationScreen()
            }
        }
    }
}

private data class TabItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
