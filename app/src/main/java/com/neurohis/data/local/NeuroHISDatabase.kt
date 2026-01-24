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
        FPERecord::class
    ],
    version = 2,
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
