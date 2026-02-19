package com.neurohis.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Database Migrations for NeuroHIS
 *
 * This file contains all Room database migrations.
 * Each migration transforms the database schema from one version to the next.
 *
 * IMPORTANT: Never modify existing migrations once released to production.
 * Always create new migrations for schema changes.
 */

/**
 * Migration 3 → 4: Input-Centric Refactor
 *
 * Adds transmission lock fields for Store-and-Forward architecture:
 * - transmissionStatus: LOCAL, PENDING_TRANSMISSION, TRANSMITTED, LOCKED
 * - transmittedAt: Timestamp when transmitted
 * - transmittedBy: User who transmitted
 * - isEditable: Boolean flag for UI lock
 *
 * Also creates PNDF FTS table for fast drug search.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // ========== ENCOUNTERS TABLE ==========
        db.execSQL("""
            ALTER TABLE encounters
            ADD COLUMN transmissionStatus TEXT NOT NULL DEFAULT 'LOCAL'
        """)
        db.execSQL("""
            ALTER TABLE encounters
            ADD COLUMN transmittedAt TEXT DEFAULT NULL
        """)
        db.execSQL("""
            ALTER TABLE encounters
            ADD COLUMN transmittedBy TEXT DEFAULT NULL
        """)
        db.execSQL("""
            ALTER TABLE encounters
            ADD COLUMN isEditable INTEGER NOT NULL DEFAULT 1
        """)

        // ========== CLINICAL NOTES TABLE ==========
        db.execSQL("""
            ALTER TABLE clinical_notes
            ADD COLUMN transmissionStatus TEXT NOT NULL DEFAULT 'LOCAL'
        """)
        db.execSQL("""
            ALTER TABLE clinical_notes
            ADD COLUMN transmittedAt TEXT DEFAULT NULL
        """)
        db.execSQL("""
            ALTER TABLE clinical_notes
            ADD COLUMN isEditable INTEGER NOT NULL DEFAULT 1
        """)

        // ========== OBSERVATIONS TABLE ==========
        db.execSQL("""
            ALTER TABLE observations
            ADD COLUMN transmissionStatus TEXT NOT NULL DEFAULT 'LOCAL'
        """)
        db.execSQL("""
            ALTER TABLE observations
            ADD COLUMN transmittedAt TEXT DEFAULT NULL
        """)
        db.execSQL("""
            ALTER TABLE observations
            ADD COLUMN isEditable INTEGER NOT NULL DEFAULT 1
        """)

        // ========== MEDICATION REQUESTS TABLE ==========
        db.execSQL("""
            ALTER TABLE medication_requests
            ADD COLUMN transmissionStatus TEXT NOT NULL DEFAULT 'LOCAL'
        """)
        db.execSQL("""
            ALTER TABLE medication_requests
            ADD COLUMN transmittedAt TEXT DEFAULT NULL
        """)
        db.execSQL("""
            ALTER TABLE medication_requests
            ADD COLUMN isEditable INTEGER NOT NULL DEFAULT 1
        """)

        // ========== PNDF FTS TABLE ==========
        // Create FTS4 virtual table for fast drug search
        db.execSQL("""
            CREATE VIRTUAL TABLE IF NOT EXISTS pndf_drugs_fts USING fts4(
                content="pndf_drugs",
                genericName,
                brandEquivalents,
                therapeuticCategory,
                searchTerms
            )
        """)

        // Populate FTS table from existing data
        db.execSQL("""
            INSERT INTO pndf_drugs_fts(pndf_drugs_fts) VALUES('rebuild')
        """)

        // ========== INDEXES FOR TRANSMISSION STATUS ==========
        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_encounters_transmission
            ON encounters(transmissionStatus)
        """)
        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_clinical_notes_transmission
            ON clinical_notes(transmissionStatus)
        """)
        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_observations_transmission
            ON observations(transmissionStatus)
        """)
        db.execSQL("""
            CREATE INDEX IF NOT EXISTS idx_medications_transmission
            ON medication_requests(transmissionStatus)
        """)
    }
}

/**
 * Migration 4 → 5: No-op migration
 *
 * Intermediate version with no schema changes.
 * Required to provide a complete migration path from 3 → 6.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // No schema changes in this version
    }
}

/**
 * Migration 5 → 6: Hospital Formulary
 *
 * Adds hospital-specific formulary tables:
 * - hospital_formulary: Hospital's drug list (linked to PNDF or standalone)
 * - formulary_config: Hospital-wide formulary settings
 *
 * This enables each hospital to have their own drug list that may:
 * - Include all/some PNDF drugs (reimbursable)
 * - Include non-PNDF drugs (not reimbursable)
 * - Have hospital-specific pricing and stock levels
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // ========== CLINICAL NOTES - Add signature fields (if not exists) ==========
        // SQLite doesn't support IF NOT EXISTS for columns, so we use try-catch
        fun addColumnIfNotExists(table: String, column: String, type: String) {
            try {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $type")
            } catch (e: Exception) {
                // Column already exists, ignore
            }
        }

        addColumnIfNotExists("clinical_notes", "signerName", "TEXT DEFAULT NULL")
        addColumnIfNotExists("clinical_notes", "signerRole", "TEXT DEFAULT NULL")
        addColumnIfNotExists("clinical_notes", "signatureType", "TEXT DEFAULT NULL")
        addColumnIfNotExists("clinical_notes", "signatureId", "TEXT DEFAULT NULL")
        addColumnIfNotExists("clinical_notes", "signatureHash", "TEXT DEFAULT NULL")
        addColumnIfNotExists("clinical_notes", "signatureData", "TEXT DEFAULT NULL")

        // ========== HOSPITAL FORMULARY TABLE ==========
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS hospital_formulary (
                id TEXT NOT NULL PRIMARY KEY,
                facilityId TEXT NOT NULL,
                facilityName TEXT NOT NULL,
                pndfCode TEXT DEFAULT NULL,
                drugCode TEXT NOT NULL,
                genericName TEXT NOT NULL,
                brandName TEXT DEFAULT NULL,
                strength TEXT NOT NULL,
                form TEXT NOT NULL,
                route TEXT NOT NULL,
                therapeuticCategory TEXT NOT NULL,
                therapeuticSubcategory TEXT DEFAULT NULL,
                atcCode TEXT DEFAULT NULL,
                isPNDFListed INTEGER NOT NULL,
                maxReimbursablePrice REAL DEFAULT NULL,
                hospitalPrice REAL NOT NULL,
                acquisitionCost REAL DEFAULT NULL,
                isActive INTEGER NOT NULL DEFAULT 1,
                isInStock INTEGER NOT NULL DEFAULT 1,
                parLevel INTEGER DEFAULT NULL,
                currentStock INTEGER DEFAULT NULL,
                requiresSpecialAuth INTEGER NOT NULL DEFAULT 0,
                isControlled INTEGER NOT NULL DEFAULT 0,
                restrictedToDepartments TEXT DEFAULT NULL,
                prescribingNotes TEXT DEFAULT NULL,
                preferredSupplier TEXT DEFAULT NULL,
                alternateSuppliers TEXT DEFAULT NULL,
                searchTerms TEXT NOT NULL,
                lastUpdated TEXT NOT NULL,
                syncStatus TEXT NOT NULL DEFAULT 'PENDING',
                serverVersion INTEGER NOT NULL DEFAULT 0
            )
        """)

        // Create indexes for hospital_formulary
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_formulary_facility ON hospital_formulary(facilityId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_formulary_pndf ON hospital_formulary(pndfCode)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_formulary_generic ON hospital_formulary(genericName)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_formulary_active ON hospital_formulary(isActive)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_formulary_search ON hospital_formulary(searchTerms)")

        // ========== FORMULARY CONFIG TABLE ==========
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS formulary_config (
                facilityId TEXT NOT NULL PRIMARY KEY,
                facilityName TEXT NOT NULL,
                formularyVersion TEXT NOT NULL,
                lastSyncedAt TEXT DEFAULT NULL,
                totalDrugs INTEGER NOT NULL DEFAULT 0,
                activeDrugs INTEGER NOT NULL DEFAULT 0,
                pndfDrugs INTEGER NOT NULL DEFAULT 0,
                nonPndfDrugs INTEGER NOT NULL DEFAULT 0,
                allowNonFormularyPrescribing INTEGER NOT NULL DEFAULT 0,
                requireJustificationForNonPNDF INTEGER NOT NULL DEFAULT 1,
                showPricesOnSearch INTEGER NOT NULL DEFAULT 1,
                showStockLevels INTEGER NOT NULL DEFAULT 1,
                syncStatus TEXT NOT NULL DEFAULT 'PENDING',
                serverFormularyUrl TEXT DEFAULT NULL
            )
        """)

        // ========== SEED DEFAULT FORMULARY CONFIG ==========
        db.execSQL("""
            INSERT OR IGNORE INTO formulary_config (
                facilityId, facilityName, formularyVersion,
                allowNonFormularyPrescribing, requireJustificationForNonPNDF,
                showPricesOnSearch, showStockLevels, syncStatus
            ) VALUES (
                'DEFAULT', 'Demo Hospital', '2026-Q1',
                1, 1, 1, 1, 'SYNCED'
            )
        """)

        // ========== SEED SAMPLE FORMULARY ITEMS ==========
        // Import a few common PNDF drugs as hospital formulary items
        db.execSQL("""
            INSERT OR IGNORE INTO hospital_formulary (
                id, facilityId, facilityName, pndfCode, drugCode,
                genericName, brandName, strength, form, route,
                therapeuticCategory, isPNDFListed, maxReimbursablePrice,
                hospitalPrice, isActive, isInStock, searchTerms, lastUpdated
            ) VALUES
            ('HF-001', 'DEFAULT', 'Demo Hospital', 'PNDF-PAR-500', 'MED-PAR500',
             'Paracetamol', 'Biogesic', '500mg', 'tablet', 'oral',
             'Analgesics', 1, 5.00, 6.00, 1, 1, 'paracetamol biogesic analgesic pain fever', datetime('now')),
            ('HF-002', 'DEFAULT', 'Demo Hospital', 'PNDF-AMX-500', 'MED-AMX500',
             'Amoxicillin', 'Amoxil', '500mg', 'capsule', 'oral',
             'Antibiotics', 1, 15.00, 18.00, 1, 1, 'amoxicillin amoxil antibiotic infection', datetime('now')),
            ('HF-003', 'DEFAULT', 'Demo Hospital', 'PNDF-MET-500', 'MED-MET500',
             'Metformin', 'Glucophage', '500mg', 'tablet', 'oral',
             'Antidiabetics', 1, 10.00, 12.00, 1, 1, 'metformin glucophage diabetes blood sugar', datetime('now')),
            ('HF-004', 'DEFAULT', 'Demo Hospital', NULL, 'MED-VIT001',
             'Multivitamins', 'Centrum', '1 tablet', 'tablet', 'oral',
             'Supplements', 0, NULL, 25.00, 1, 1, 'multivitamins centrum vitamins supplement', datetime('now'))
        """)
    }
}

/**
 * Migration 6 → 7: Backend Integration Fields
 *
 * Adds fields required for full backend API integration:
 * - MedicationRequestEntity: PNDF fields, cancellation tracking
 * - ObservationEntity: codeSystem, deviceId
 * - EncounterEntity: roomNumber, dischargeDisposition
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Helper function for safe column addition
        fun addColumnIfNotExists(table: String, column: String, type: String) {
            try {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $type")
            } catch (e: Exception) {
                // Column already exists, ignore
            }
        }

        // ========== MEDICATION REQUESTS - PNDF & Cancellation Fields ==========
        addColumnIfNotExists("medication_requests", "genericName", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "brandName", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "isPNDF", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfNotExists("medication_requests", "pndfCode", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "instructions", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "cancellationReason", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "cancelledBy", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "cancelledAt", "TEXT DEFAULT NULL")

        // ========== OBSERVATIONS - Device Tracking ==========
        addColumnIfNotExists("observations", "codeSystem", "TEXT DEFAULT 'LOINC'")
        addColumnIfNotExists("observations", "deviceId", "TEXT DEFAULT NULL")

        // ========== ENCOUNTERS - Location & Discharge ==========
        addColumnIfNotExists("encounters", "roomNumber", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "dischargeDisposition", "TEXT DEFAULT NULL")

        // ========== INDEXES ==========
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_medication_pndf ON medication_requests(isPNDF)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_medication_pndf_code ON medication_requests(pndfCode)")
    }
}

/**
 * Migration 7 → 8: Entity Field Completeness
 *
 * Adds remaining fields required by entity definitions:
 * - MedicationRequestEntity: signature, dosing details, validity, reason
 * - EncounterEntity: encounter type, triage, location, timing
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        fun addColumnIfNotExists(table: String, column: String, type: String) {
            try {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $type")
            } catch (e: Exception) {
                // Column already exists, ignore
            }
        }

        // ========== MEDICATION REQUESTS - Signature Fields ==========
        addColumnIfNotExists("medication_requests", "isSigned", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfNotExists("medication_requests", "signedAt", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "signedBy", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "signatureData", "TEXT DEFAULT NULL")

        // ========== MEDICATION REQUESTS - Dosing Details ==========
        addColumnIfNotExists("medication_requests", "priority", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "medicationSystem", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "doseValue", "REAL DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "doseUnit", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "patientInstructions", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "asNeeded", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfNotExists("medication_requests", "asNeededReason", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "dispenseUnit", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "numberOfRefills", "INTEGER DEFAULT NULL")

        // ========== MEDICATION REQUESTS - Validity & Reason ==========
        addColumnIfNotExists("medication_requests", "validityStart", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "validityEnd", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "reasonCode", "TEXT DEFAULT NULL")
        addColumnIfNotExists("medication_requests", "reasonDisplay", "TEXT DEFAULT NULL")

        // ========== ENCOUNTERS - Type, Triage & Location ==========
        addColumnIfNotExists("encounters", "encounterType", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "chiefComplaint", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "triageLevel", "INTEGER DEFAULT NULL")
        addColumnIfNotExists("encounters", "triageNotes", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "locationId", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "bedNumber", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "departmentCode", "TEXT DEFAULT NULL")
        addColumnIfNotExists("encounters", "endDateTime", "TEXT DEFAULT NULL")

        // ========== OBSERVATIONS - Additional Fields ==========
        addColumnIfNotExists("observations", "issuedDateTime", "TEXT DEFAULT NULL")
    }
}

/**
 * All migrations list for database builder
 */
val ALL_MIGRATIONS = arrayOf(
    MIGRATION_3_4,
    MIGRATION_4_5,
    MIGRATION_5_6,
    MIGRATION_6_7,
    MIGRATION_7_8
)
