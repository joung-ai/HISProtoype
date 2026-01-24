package com.neurohis.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.neurohis.ui.admin.AdminHubScreen
import com.neurohis.ui.billing.BillingHubScreen
import com.neurohis.ui.clinical.ClinicalHubScreen
import com.neurohis.ui.cockpit.CockpitScreen
import com.neurohis.ui.navigation.Screen

/**
 * NeuroHIS Main App Composable
 * 
 * Implements the "Clinician Ecosystem" layout:
 * - Collapsible navigation rail on the left
 * - Main content area with three-panel cockpit
 */
@Composable
fun NeuroHISApp(
    navController: NavHostController = rememberNavController()
) {
    var isNavRailExpanded by remember { mutableStateOf(false) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Global Navigation Rail
        NavigationRail(
            isExpanded = isNavRailExpanded,
            onExpandToggle = { isNavRailExpanded = !isNavRailExpanded },
            currentRoute = currentRoute,
            onNavigate = { screen ->
                navController.navigate(screen.route) {
                    popUpTo(navController.graph.startDestinationId) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        )
        
        // Main Content Area
        NavHost(
            navController = navController,
            startDestination = Screen.Inpatient.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp)
        ) {
            composable(Screen.Inpatient.route) {
                CockpitScreen(module = "Inpatient")
            }
            composable(Screen.Outpatient.route) {
                CockpitScreen(module = "Outpatient")
            }
            composable(Screen.Clinical.route) {
                ClinicalHubScreen()
            }
            composable(Screen.Laboratory.route) {
                CockpitScreen(module = "Laboratory")
            }
            composable(Screen.Billing.route) {
                BillingHubScreen()
            }
            composable(Screen.Admin.route) {
                AdminHubScreen()
            }
        }
    }
}

/**
 * Collapsible Navigation Rail
 * 
 * Provides high-level module switching. Collapses to icons only, 
 * expands to show labels on tap.
 */
@Composable
private fun NavigationRail(
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    currentRoute: String?,
    onNavigate: (Screen) -> Unit
) {
    val railWidth = if (isExpanded) 180.dp else 72.dp
    
    Surface(
        modifier = Modifier
            .fillMaxHeight()
            .width(railWidth),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // App Logo / Collapse Toggle
            IconButton(
                onClick = onExpandToggle,
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            
            Divider(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .fillMaxWidth(),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            
            // Navigation Items
            Screen.allScreens.forEach { screen ->
                NavigationRailItem(
                    screen = screen,
                    isSelected = currentRoute == screen.route,
                    isExpanded = isExpanded,
                    onClick = { onNavigate(screen) }
                )
            }
            
            Spacer(modifier = Modifier.weight(1f))
            
            // Version indicator at bottom
            if (isExpanded) {
                Text(
                    text = "v1.0.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun NavigationRailItem(
    screen: Screen,
    isSelected: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
    }
    
    Row(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = screen.icon,
            contentDescription = screen.title,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        
        AnimatedVisibility(
            visible = isExpanded,
            enter = slideInHorizontally(),
            exit = slideOutHorizontally()
        ) {
            Text(
                text = screen.title,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}
