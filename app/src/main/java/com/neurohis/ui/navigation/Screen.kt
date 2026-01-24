package com.neurohis.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Navigation Routes for NeuroHIS
 * 
 * High-level module switching via the global navigation rail.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Inpatient : Screen(
        route = "inpatient",
        title = "Inpatient",
        icon = Icons.Default.Hotel
    )
    
    data object Outpatient : Screen(
        route = "outpatient",
        title = "Outpatient",
        icon = Icons.Default.MedicalServices
    )
    
    data object Clinical : Screen(
        route = "clinical",
        title = "Clinical",
        icon = Icons.Default.LocalHospital
    )
    
    data object Laboratory : Screen(
        route = "laboratory",
        title = "Laboratory",
        icon = Icons.Default.Biotech
    )
    
    data object Billing : Screen(
        route = "billing",
        title = "Billing",
        icon = Icons.Default.AttachMoney
    )
    
    data object Admin : Screen(
        route = "admin",
        title = "Admin",
        icon = Icons.Default.AdminPanelSettings
    )
    
    companion object {
        val allScreens = listOf(Inpatient, Outpatient, Clinical, Laboratory, Billing, Admin)
    }
}

// Nested routes for patient encounters
sealed class PatientRoute(val route: String) {
    data object List : PatientRoute("patients")
    data object Detail : PatientRoute("patient/{patientId}") {
        fun createRoute(patientId: String) = "patient/$patientId"
    }
    data object Encounter : PatientRoute("encounter/{encounterId}") {
        fun createRoute(encounterId: String) = "encounter/$encounterId"
    }
}

// Nested routes for billing module
sealed class BillingRoute(val route: String) {
    data object Dashboard : BillingRoute("billing/dashboard")
    data object ChargeCapture : BillingRoute("billing/charges")
    data object Insurance : BillingRoute("billing/insurance")
}
