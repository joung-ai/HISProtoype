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
import com.neurohis.philhealth.konsulta.FPERecord
import com.neurohis.philhealth.konsulta.FPERecordDao
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import androidx.sqlite.db.SupportSQLiteDatabase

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
        com.neurohis.philhealth.ref.RvsCode::class
    ],
    version = 3,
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
                .fallbackToDestructiveMigration() // TODO: Proper migrations in production
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-seed data on first creation
                        db.execSQL("INSERT INTO icd10_codes (code, description, keywords) VALUES ('I10', 'Essential (primary) hypertension', 'hypertension high blood pressure'), ('J00', 'Acute nasopharyngitis [common cold]', 'cold colds'), ('E11', 'Type 2 diabetes mellitus', 'diabetes type 2 dm');")
                        
                        // Seed PNDF Drugs (Top 5 common)
                        db.execSQL("INSERT INTO pndf_drugs (pndfCode, genericName, brandName, strength, form, unitPrice, isEssentialDrug, lastUpdated) VALUES " +
                                "('PNDF-PAR-500', 'Paracetamol', 'Biogesic', '500mg', 'Tablet', 5.00, 1, '2026-01-01')," +
                                "('PNDF-AMX-500', 'Amoxicillin', 'Amoxil', '500mg', 'Capsule', 15.00, 1, '2026-01-01')," +
                                "('PNDF-MET-500', 'Metformin', 'Glucophage', '500mg', 'Tablet', 10.00, 1, '2026-01-01')," +
                                "('PNDF-LOS-50', 'Losartan', 'Cozaar', '50mg', 'Tablet', 12.00, 1, '2026-01-01')," +
                                "('PNDF-SAL-2', 'Salbutamol', 'Ventolin', '2mg/ml', 'Nebule', 25.00, 1, '2026-01-01');")
                                
                        // Seed Demo Patient
                        db.execSQL("INSERT INTO patients (id, mrn, givenName, familyName, gender, birthDate, isActive, syncStatus, lastModified) VALUES " +
                                "('PAT-001', 'MRN-2026-001', 'John', 'Doe', 'Male', '1980-01-01', 1, 'PENDING', '2026-01-27T00:00:00');")
                                
                        // Seed Demo Encounter
                        db.execSQL("INSERT INTO encounters (id, patientId, encounterType, startDateTime, status, syncStatus, lastModified, localVersion, serverVersion) VALUES " +
                                "('ENC-001', 'PAT-001', 'Inpatient', '2026-01-26T09:00:00', 'IN_PROGRESS', 'PENDING', '2026-01-27T00:00:00', 1, 0);")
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
