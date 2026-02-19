package com.neurohis.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.neurohis.data.local.converter.Converters
import com.neurohis.data.local.converter.StringListConverter
import com.neurohis.data.local.dao.*
import com.neurohis.data.local.entity.*
import com.neurohis.philhealth.cf4.PendingClaim
import com.neurohis.philhealth.cf4.PendingClaimDao
import com.neurohis.philhealth.pndf.PNDFDrug
import com.neurohis.philhealth.pndf.PNDFDrugDao
import com.neurohis.philhealth.pndf.HospitalFormularyItem
import com.neurohis.philhealth.pndf.FormularyConfig
import com.neurohis.philhealth.pndf.HospitalFormularyDao
import com.neurohis.philhealth.konsulta.FPERecord
import com.neurohis.philhealth.konsulta.FPERecordDao
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import androidx.sqlite.db.SupportSQLiteDatabase
import com.neurohis.data.local.migration.MIGRATION_3_4
import com.neurohis.data.local.migration.MIGRATION_4_5
import com.neurohis.data.local.migration.MIGRATION_5_6
import com.neurohis.data.local.migration.MIGRATION_6_7
import com.neurohis.data.local.migration.MIGRATION_7_8

/**
 * NeuroHIS Room Database
 * 
 * Encrypted local-first database using SQLCipher for HIPAA compliance.
 * All clinical data is encrypted at rest with AES-256.
 */
@Database(
    entities = [
        PatientEntity::class,
        EncounterEntity::class,
        ObservationEntity::class,
        MedicationRequestEntity::class,
        ClinicalNoteEntity::class,
        AuditLogEntity::class,
        UserEntity::class,
        ServiceRequestEntity::class,
        // PhilHealth entities
        PendingClaim::class,
        PNDFDrug::class,
        FPERecord::class,
        com.neurohis.philhealth.ref.Icd10Code::class,
        com.neurohis.philhealth.ref.RvsCode::class,
        // Hospital Formulary
        HospitalFormularyItem::class,
        FormularyConfig::class
    ],
    version = 8,
    exportSchema = true
)
@TypeConverters(Converters::class, StringListConverter::class)
abstract class NeuroHISDatabase : RoomDatabase() {
    
    // Core DAOs
    abstract fun patientDao(): PatientDao
    abstract fun encounterDao(): EncounterDao
    abstract fun observationDao(): ObservationDao
    abstract fun medicationRequestDao(): MedicationRequestDao
    abstract fun clinicalNoteDao(): ClinicalNoteDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun serviceRequestDao(): ServiceRequestDao
    
    // PhilHealth DAOs
    abstract fun pendingClaimDao(): PendingClaimDao
    abstract fun pndfDrugDao(): PNDFDrugDao
    abstract fun fpeRecordDao(): FPERecordDao
    abstract fun icd10Dao(): com.neurohis.philhealth.ref.Icd10Dao
    abstract fun rvsDao(): com.neurohis.philhealth.ref.RvsDao
    abstract fun hospitalFormularyDao(): HospitalFormularyDao
    
    companion object {
        private const val DATABASE_NAME = "neurohis_database"
        
        @Volatile
        private var INSTANCE: NeuroHISDatabase? = null
        
        /**
         * Get the database instance with encryption.
         * 
         * @param context Application context
         * @param passphrase Encryption passphrase (from secure storage)
         */
        fun getInstance(context: Context, passphrase: CharArray): NeuroHISDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context, passphrase).also { INSTANCE = it }
            }
        }
        
        private fun buildDatabase(context: Context, passphrase: CharArray): NeuroHISDatabase {
            // Initialize SQLCipher
            SQLiteDatabase.loadLibs(context)
            
            // Create encryption factory
            val factory = SupportFactory(SQLiteDatabase.getBytes(passphrase))
            
            return Room.databaseBuilder(
                context.applicationContext,
                NeuroHISDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .fallbackToDestructiveMigration() // Enable to allow schema upgrades during dev
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-seed data on first creation
                        db.execSQL("INSERT INTO icd10_codes (code, description) VALUES ('I10', 'Essential (primary) hypertension'), ('J00', 'Acute nasopharyngitis [common cold]'), ('E11', 'Type 2 diabetes mellitus');")

                        // Seed PNDF Drugs (Top 5 common) - uses ||| delimiter for List<String> columns
                        db.execSQL("""
                            INSERT INTO pndf_drugs (pndfCode, genericName, brandEquivalents, strengthForms, therapeuticCategory, therapeuticSubcategory, maxReimbursablePrice, unitOfMeasure, isEssentialDrug, isControlled, requiresSpecialAuth, route, atcCode, searchTerms) VALUES
                            ('PNDF-PAR-500', 'Paracetamol', 'Biogesic|||Tempra', '500mg tablet', 'Analgesics', 'Non-opioid', 5.00, 'tablet', 1, 0, 0, 'oral', 'N02BE01', 'paracetamol biogesic tempra analgesic'),
                            ('PNDF-AMX-500', 'Amoxicillin', 'Amoxil|||Himox', '500mg capsule', 'Antibiotics', 'Penicillins', 15.00, 'capsule', 1, 0, 0, 'oral', 'J01CA04', 'amoxicillin amoxil himox antibiotic'),
                            ('PNDF-MET-500', 'Metformin', 'Glucophage|||Diabetmin', '500mg tablet', 'Antidiabetics', 'Biguanides', 10.00, 'tablet', 1, 0, 0, 'oral', 'A10BA02', 'metformin glucophage diabetes'),
                            ('PNDF-LOS-50', 'Losartan', 'Cozaar|||Lifezar', '50mg tablet', 'Antihypertensives', 'ARBs', 12.00, 'tablet', 1, 0, 0, 'oral', 'C09CA01', 'losartan cozaar hypertension'),
                            ('PNDF-SAL-2', 'Salbutamol', 'Ventolin', '2mg/ml nebule', 'Bronchodilators', 'Beta2 Agonists', 25.00, 'nebule', 1, 0, 0, 'inhalation', 'R03AC02', 'salbutamol ventolin asthma bronchodilator')
                        """)

                        // Create FTS table for drug search (also created in migration for upgrades)
                        db.execSQL("""
                            CREATE VIRTUAL TABLE IF NOT EXISTS pndf_drugs_fts USING fts4(
                                content="pndf_drugs",
                                genericName,
                                brandEquivalents,
                                therapeuticCategory,
                                searchTerms
                            )
                        """)
                        db.execSQL("INSERT INTO pndf_drugs_fts(pndf_drugs_fts) VALUES('rebuild')")

                        // Seed Demo Patient (must include ALL NOT NULL columns - Kotlin defaults don't apply to raw SQL)
                        db.execSQL("""
                            INSERT INTO patients (
                                id, mrn, givenName, familyName, gender, birthDate,
                                allergiesJson, isActive, syncStatus, localVersion, serverVersion,
                                lastModified, isDeleted
                            ) VALUES (
                                'PAT-001', 'MRN-2026-001', 'John', 'Doe', 'Male', '1980-01-01',
                                '[]', 1, 'PENDING', 1, 0,
                                '2026-01-27T00:00:00', 0
                            )
                        """)

                        // Seed Demo Encounter (must include ALL NOT NULL columns)
                        db.execSQL("""
                            INSERT INTO encounters (
                                id, patientId, encounterClass, encounterType, startDateTime, status,
                                providersJson, diagnosisCodesJson, clinicalNotesJson,
                                syncStatus, localVersion, serverVersion, lastModified, isDeleted,
                                transmissionStatus, isEditable
                            ) VALUES (
                                'ENC-001', 'PAT-001', 'IMP', 'Inpatient', '2026-01-26T09:00:00', 'IN_PROGRESS',
                                '[]', '[]', '{}',
                                'PENDING', 1, 0, '2026-01-27T00:00:00', 0,
                                'LOCAL', 1
                            )
                        """)
                    }
                })
                .build()
        }
        
        /**
         * Create an in-memory database for testing (unencrypted)
         */
        fun createInMemoryDatabase(context: Context): NeuroHISDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                NeuroHISDatabase::class.java
            )
                .allowMainThreadQueries() // Only for testing
                .build()
        }
    }
}
