package com.neurohis.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.ui.graphics.vector.ImageVector
import com.neurohis.security.ClinicalRole
import com.neurohis.security.Permission

/**
 * Navigation Routes for NeuroHIS
 *
 * High-level module switching via the global navigation rail.
 * Now with role-based visibility for Input-Centric design.
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val requiredPermissions: Set<Permission> = emptySet(),
    val visibleToRoles: Set<ClinicalRole>? = null // null = visible to all roles
) {
    // ========== ROLE-ADAPTIVE DASHBOARD ==========

    /**
     * Dashboard - Role-adaptive home screen
     * Shows different tiles based on user role (Nurse Mode vs Doctor Mode)
     */
    data object Dashboard : Screen(
        route = "dashboard",
        title = "Dashboard",
        icon = Icons.Default.Dashboard,
        requiredPermissions = emptySet(), // All authenticated users
        visibleToRoles = null // Visible to all roles
    )

    // ========== NURSE-FOCUSED SCREENS ==========

    /**
     * Vitals Flowsheet - Primary screen for nurses
     * Shows patients with quick vitals entry cards
     */
    data object VitalsFlowsheet : Screen(
        route = "vitals_flowsheet",
        title = "Vitals",
        icon = Icons.Default.MonitorHeart,
        requiredPermissions = setOf(Permission.VITALS_RECORD),
        visibleToRoles = setOf(
            ClinicalRole.REGISTERED_NURSE,
            ClinicalRole.LICENSED_PRACTICAL_NURSE,
            ClinicalRole.MEDICAL_ASSISTANT,
            ClinicalRole.NURSE_PRACTITIONER
        )
    )

    /**
     * Triage - Patient intake and assessment
     */
    data object Triage : Screen(
        route = "triage",
        title = "Triage",
        icon = Icons.AutoMirrored.Filled.Assignment,
        requiredPermissions = setOf(Permission.ENCOUNTER_CREATE),
        visibleToRoles = setOf(
            ClinicalRole.REGISTERED_NURSE,
            ClinicalRole.NURSE_PRACTITIONER,
            ClinicalRole.PHYSICIAN_ASSISTANT
        )
    )

    // ========== SHARED CLINICAL SCREENS ==========

    data object Inpatient : Screen(
        route = "inpatient",
        title = "Inpatient",
        icon = Icons.Default.Hotel,
        requiredPermissions = setOf(Permission.ENCOUNTER_VIEW)
    )

    data object Outpatient : Screen(
        route = "outpatient",
        title = "Outpatient",
        icon = Icons.Default.MedicalServices,
        requiredPermissions = setOf(Permission.ENCOUNTER_VIEW)
    )

    /**
     * Clinical Hub - Infinite Canvas + PNDF Prescription
     * Primary screen for doctors
     */
    data object Clinical : Screen(
        route = "clinical",
        title = "Clinical",
        icon = Icons.Default.LocalHospital,
        requiredPermissions = setOf(Permission.NOTE_CREATE)
    )

    data object Laboratory : Screen(
        route = "laboratory",
        title = "Laboratory",
        icon = Icons.Default.Biotech,
        requiredPermissions = setOf(Permission.LAB_VIEW)
    )

    // ========== RESTRICTED SCREENS ==========

    data object Billing : Screen(
        route = "billing",
        title = "Billing",
        icon = Icons.Default.AttachMoney,
        requiredPermissions = setOf(Permission.BILLING_VIEW),
        visibleToRoles = setOf(
            ClinicalRole.ADMIN,
            ClinicalRole.BILLING
        )
    )

    /**
     * Admin Hub - System configuration, diagnostics, user management
     * Hidden from all non-admin roles
     */
    data object Admin : Screen(
        route = "admin",
        title = "Admin",
        icon = Icons.Default.AdminPanelSettings,
        requiredPermissions = setOf(Permission.USER_MANAGE, Permission.SYSTEM_CONFIG),
        visibleToRoles = setOf(ClinicalRole.ADMIN)
    )

    /**
     * Logout placeholder screen
     */
    data object Logout : Screen(
        route = "logout",
        title = "Logout",
        icon = Icons.AutoMirrored.Filled.ExitToApp
    )

    companion object {
        /**
         * All screens in display order
         */
        val allScreens = listOf(
            Dashboard,
            VitalsFlowsheet,
            Triage,
            Inpatient,
            Outpatient,
            Clinical,
            Laboratory,
            Billing,
            Admin
        )

        /**
         * Get screens visible to a specific role with given permissions.
         * Filters based on both role visibility and permission requirements.
         */
        fun getScreensForRole(role: ClinicalRole, permissions: Set<Permission>): List<Screen> {
            return allScreens.filter { screen ->
                // Check role visibility (null means visible to all)
                val roleVisible = screen.visibleToRoles?.contains(role) ?: true

                // Check permission requirements (empty means no permission required)
                val hasPermission = screen.requiredPermissions.isEmpty() ||
                    screen.requiredPermissions.any { it in permissions }

                roleVisible && hasPermission
            }
        }

        /**
         * Get the default home screen for a role.
         * All clinical roles now go to the role-adaptive Dashboard.
         * Admin goes to Admin Hub.
         */
        fun getHomeScreenForRole(role: ClinicalRole): Screen {
            return when (role) {
                // Admin → Admin Hub (not clinical)
                ClinicalRole.ADMIN -> Admin

                // All clinical roles → Role-adaptive Dashboard
                // The Dashboard will show Nurse Mode or Doctor Mode based on role
                ClinicalRole.REGISTERED_NURSE,
                ClinicalRole.LICENSED_PRACTICAL_NURSE,
                ClinicalRole.MEDICAL_ASSISTANT,
                ClinicalRole.NURSE_PRACTITIONER,
                ClinicalRole.ATTENDING,
                ClinicalRole.FELLOW,
                ClinicalRole.RESIDENT,
                ClinicalRole.INTERN,
                ClinicalRole.PHYSICIAN_ASSISTANT,
                ClinicalRole.LAB_TECHNICIAN,
                ClinicalRole.RADIOLOGY_TECHNICIAN,
                ClinicalRole.PHARMACIST -> Dashboard

                // Non-clinical staff → Outpatient (patient registration)
                ClinicalRole.BILLING -> Billing
                ClinicalRole.RECEPTIONIST -> Outpatient
            }
        }

        /**
         * Check if a role should see a specific screen
         */
        fun isScreenVisibleToRole(screen: Screen, role: ClinicalRole, permissions: Set<Permission>): Boolean {
            val roleVisible = screen.visibleToRoles?.contains(role) ?: true
            val hasPermission = screen.requiredPermissions.isEmpty() ||
                screen.requiredPermissions.any { it in permissions }
            return roleVisible && hasPermission
        }
    }
}

// Nested routes for patient encounters
sealed class PatientRoute(val route: String) {
    data object List : PatientRoute("patients")
    data object Register : PatientRoute("patients/register")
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

// Nested routes for vitals flowsheet
sealed class VitalsRoute(val route: String) {
    data object Flowsheet : VitalsRoute("vitals/flowsheet")
    data object Entry : VitalsRoute("vitals/entry/{patientId}") {
        fun createRoute(patientId: String) = "vitals/entry/$patientId"
    }
    data object History : VitalsRoute("vitals/history/{patientId}") {
        fun createRoute(patientId: String) = "vitals/history/$patientId"
    }
}

// Nested routes for triage
sealed class TriageRoute(val route: String) {
    data object Queue : TriageRoute("triage/queue")
    data object Assessment : TriageRoute("triage/assessment/{encounterId}") {
        fun createRoute(encounterId: String) = "triage/assessment/$encounterId"
    }
}

// Nested routes for clinical cockpit (encounter workspace)
sealed class ClinicalRoute(val route: String) {
    data object Cockpit : ClinicalRoute("cockpit/{encounterId}/{patientId}") {
        fun createRoute(encounterId: String, patientId: String) = "cockpit/$encounterId/$patientId"
    }
}
