package com.neurohis.security

/**
 * Role-Based Access Control (RBAC) System
 * 
 * Defines roles, permissions, and access control for clinical workflows.
 * Permissions are granular to the button/action level.
 */

/**
 * Clinical roles in the system
 */
enum class ClinicalRole(
    val displayName: String,
    val level: Int,  // Higher = more permissions
    val canSign: Boolean
) {
    ADMIN("Administrator", 100, false),
    ATTENDING("Attending Physician", 90, true),
    FELLOW("Fellow", 80, true),
    RESIDENT("Resident", 70, true),
    INTERN("Intern", 60, false),  // Can draft but not sign
    NURSE_PRACTITIONER("Nurse Practitioner", 55, true),
    PHYSICIAN_ASSISTANT("Physician Assistant", 55, true),
    REGISTERED_NURSE("Registered Nurse", 50, false),
    LICENSED_PRACTICAL_NURSE("LPN", 40, false),
    MEDICAL_ASSISTANT("Medical Assistant", 30, false),
    PHARMACIST("Pharmacist", 45, false),
    LAB_TECHNICIAN("Lab Technician", 35, false),
    RADIOLOGY_TECHNICIAN("Radiology Technician", 35, false),
    RECEPTIONIST("Receptionist", 20, false),
    BILLING("Billing Staff", 25, false);
    
    companion object {
        fun fromString(value: String): ClinicalRole {
            return entries.find { it.name == value } ?: RECEPTIONIST
        }
    }
}

/**
 * Granular permissions for actions
 */
enum class Permission(val description: String) {
    // Patient
    PATIENT_VIEW("View patient records"),
    PATIENT_CREATE("Register new patients"),
    PATIENT_EDIT("Edit patient demographics"),
    PATIENT_DELETE("Delete patient records"),
    PATIENT_MERGE("Merge duplicate patients"),
    
    // Encounter
    ENCOUNTER_VIEW("View encounters"),
    ENCOUNTER_CREATE("Create new encounters"),
    ENCOUNTER_EDIT("Edit encounter details"),
    ENCOUNTER_CLOSE("Close/discharge encounters"),
    
    // Clinical Notes
    NOTE_VIEW("View clinical notes"),
    NOTE_CREATE("Create clinical notes"),
    NOTE_EDIT_OWN("Edit own notes"),
    NOTE_EDIT_ANY("Edit any notes"),
    NOTE_SIGN("Sign/attest notes"),
    NOTE_COSIGN("Co-sign notes"),
    NOTE_ADDENDUM("Add addendum to signed notes"),
    
    // Orders
    ORDER_VIEW("View orders"),
    ORDER_CREATE_DRAFT("Draft orders"),
    ORDER_SIGN("Sign/activate orders"),
    ORDER_CANCEL("Cancel orders"),
    ORDER_MODIFY("Modify existing orders"),
    
    // Medications
    MEDICATION_VIEW("View medications"),
    MEDICATION_PRESCRIBE_DRAFT("Draft prescriptions"),
    MEDICATION_PRESCRIBE_SIGN("Sign prescriptions"),
    MEDICATION_DISPENSE("Dispense medications"),
    MEDICATION_ADMINISTER("Administer medications"),
    
    // Lab/Results
    LAB_VIEW("View lab results"),
    LAB_ORDER("Order lab tests"),
    LAB_RESULT_ENTER("Enter lab results"),
    LAB_RESULT_VERIFY("Verify lab results"),
    
    // Vitals
    VITALS_VIEW("View vitals"),
    VITALS_RECORD("Record vitals"),
    
    // Admin
    USER_MANAGE("Manage users"),
    ROLE_MANAGE("Manage roles"),
    AUDIT_VIEW("View audit logs"),
    SYSTEM_CONFIG("System configuration"),
    
    // Billing
    BILLING_VIEW("View billing info"),
    BILLING_CHARGE("Create charges"),
    BILLING_MODIFY("Modify billing"),
    
    // Reports
    REPORT_CLINICAL("Run clinical reports"),
    REPORT_FINANCIAL("Run financial reports"),
    REPORT_OPERATIONAL("Run operational reports")
}

/**
 * Default permission sets by role
 */
object RolePermissions {
    
    private val attendingPermissions = setOf(
        Permission.PATIENT_VIEW, Permission.PATIENT_CREATE, Permission.PATIENT_EDIT,
        Permission.ENCOUNTER_VIEW, Permission.ENCOUNTER_CREATE, Permission.ENCOUNTER_EDIT, Permission.ENCOUNTER_CLOSE,
        Permission.NOTE_VIEW, Permission.NOTE_CREATE, Permission.NOTE_EDIT_OWN, Permission.NOTE_SIGN, Permission.NOTE_COSIGN, Permission.NOTE_ADDENDUM,
        Permission.ORDER_VIEW, Permission.ORDER_CREATE_DRAFT, Permission.ORDER_SIGN, Permission.ORDER_CANCEL, Permission.ORDER_MODIFY,
        Permission.MEDICATION_VIEW, Permission.MEDICATION_PRESCRIBE_DRAFT, Permission.MEDICATION_PRESCRIBE_SIGN,
        Permission.LAB_VIEW, Permission.LAB_ORDER,
        Permission.VITALS_VIEW, Permission.VITALS_RECORD,
        Permission.REPORT_CLINICAL
    )
    
    private val internPermissions = setOf(
        Permission.PATIENT_VIEW, Permission.PATIENT_CREATE, Permission.PATIENT_EDIT,
        Permission.ENCOUNTER_VIEW, Permission.ENCOUNTER_CREATE, Permission.ENCOUNTER_EDIT,
        Permission.NOTE_VIEW, Permission.NOTE_CREATE, Permission.NOTE_EDIT_OWN,  // Can draft but NOT sign
        Permission.ORDER_VIEW, Permission.ORDER_CREATE_DRAFT,  // Can draft but NOT sign
        Permission.MEDICATION_VIEW, Permission.MEDICATION_PRESCRIBE_DRAFT,
        Permission.LAB_VIEW, Permission.LAB_ORDER,
        Permission.VITALS_VIEW, Permission.VITALS_RECORD
    )
    
    private val nursePermissions = setOf(
        Permission.PATIENT_VIEW,
        Permission.ENCOUNTER_VIEW, Permission.ENCOUNTER_CREATE,
        Permission.NOTE_VIEW, Permission.NOTE_CREATE, Permission.NOTE_EDIT_OWN,
        Permission.ORDER_VIEW,
        Permission.MEDICATION_VIEW, Permission.MEDICATION_ADMINISTER,
        Permission.LAB_VIEW,
        Permission.VITALS_VIEW, Permission.VITALS_RECORD
    )
    
    private val adminPermissions = Permission.entries.toSet()
    
    fun getPermissions(role: ClinicalRole): Set<Permission> {
        return when (role) {
            ClinicalRole.ADMIN -> adminPermissions
            ClinicalRole.ATTENDING, ClinicalRole.FELLOW -> attendingPermissions
            ClinicalRole.RESIDENT -> attendingPermissions - Permission.NOTE_COSIGN
            ClinicalRole.INTERN -> internPermissions
            ClinicalRole.NURSE_PRACTITIONER, ClinicalRole.PHYSICIAN_ASSISTANT -> attendingPermissions
            ClinicalRole.REGISTERED_NURSE -> nursePermissions
            ClinicalRole.LICENSED_PRACTICAL_NURSE -> nursePermissions - Permission.MEDICATION_ADMINISTER
            ClinicalRole.MEDICAL_ASSISTANT -> setOf(Permission.PATIENT_VIEW, Permission.VITALS_VIEW, Permission.VITALS_RECORD)
            ClinicalRole.PHARMACIST -> setOf(Permission.PATIENT_VIEW, Permission.MEDICATION_VIEW, Permission.MEDICATION_DISPENSE, Permission.ORDER_VIEW)
            ClinicalRole.LAB_TECHNICIAN -> setOf(Permission.PATIENT_VIEW, Permission.LAB_VIEW, Permission.LAB_RESULT_ENTER)
            ClinicalRole.RADIOLOGY_TECHNICIAN -> setOf(Permission.PATIENT_VIEW, Permission.ORDER_VIEW)
            ClinicalRole.RECEPTIONIST -> setOf(Permission.PATIENT_VIEW, Permission.PATIENT_CREATE, Permission.ENCOUNTER_VIEW, Permission.ENCOUNTER_CREATE)
            ClinicalRole.BILLING -> setOf(Permission.PATIENT_VIEW, Permission.ENCOUNTER_VIEW, Permission.BILLING_VIEW, Permission.BILLING_CHARGE, Permission.BILLING_MODIFY)
        }
    }
}
