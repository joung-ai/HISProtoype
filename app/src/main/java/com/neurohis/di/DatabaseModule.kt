package com.neurohis.di

import android.content.Context
import com.neurohis.data.local.NeuroHISDatabase
import com.neurohis.data.local.dao.*
import com.neurohis.philhealth.cf4.PendingClaimDao
import com.neurohis.philhealth.ref.Icd10Dao
import com.neurohis.philhealth.pndf.PNDFDrugDao
import com.neurohis.philhealth.pndf.HospitalFormularyDao
import com.neurohis.philhealth.konsulta.FPERecordDao
import com.neurohis.security.KeyStoreManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt Module for Database dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        keyStoreManager: KeyStoreManager
    ): NeuroHISDatabase {
        val passphrase = keyStoreManager.getDatabasePassphrase()
        return NeuroHISDatabase.getInstance(context, passphrase)
    }
    
    @Provides
    fun providePatientDao(database: NeuroHISDatabase): PatientDao {
        return database.patientDao()
    }
    
    @Provides
    fun provideEncounterDao(database: NeuroHISDatabase): EncounterDao {
        return database.encounterDao()
    }
    
    @Provides
    fun provideObservationDao(database: NeuroHISDatabase): ObservationDao {
        return database.observationDao()
    }
    
    @Provides
    fun provideMedicationRequestDao(database: NeuroHISDatabase): MedicationRequestDao {
        return database.medicationRequestDao()
    }
    
    @Provides
    fun provideClinicalNoteDao(database: NeuroHISDatabase): ClinicalNoteDao {
        return database.clinicalNoteDao()
    }
    
    @Provides
    fun provideAuditLogDao(database: NeuroHISDatabase): AuditLogDao {
        return database.auditLogDao()
    }
    
    @Provides
    fun provideServiceRequestDao(database: NeuroHISDatabase): ServiceRequestDao {
        return database.serviceRequestDao()
    }
    
    // PhilHealth DAOs
    @Provides
    fun providePendingClaimDao(database: NeuroHISDatabase): PendingClaimDao {
        return database.pendingClaimDao()
    }
    
    @Provides
    fun providePNDFDrugDao(database: NeuroHISDatabase): PNDFDrugDao {
        return database.pndfDrugDao()
    }
    
    @Provides
    fun provideFPERecordDao(database: NeuroHISDatabase): FPERecordDao {
        return database.fpeRecordDao()
    }


    @Provides
    fun provideIcd10Dao(database: NeuroHISDatabase): com.neurohis.philhealth.ref.Icd10Dao {
        return database.icd10Dao()
    }

    @Provides
    fun provideHospitalFormularyDao(database: NeuroHISDatabase): HospitalFormularyDao {
        return database.hospitalFormularyDao()
    }

    @Provides
    fun provideRvsDao(database: NeuroHISDatabase): com.neurohis.philhealth.ref.RvsDao {
        return database.rvsDao()
    }
}
