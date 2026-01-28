package com.neurohis.di

import android.content.Context
import com.neurohis.philhealth.sync.EClaimsCloudAPI
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

/**
 * Hilt Module for PhilHealth dependencies
 */
@Module
@InstallIn(SingletonComponent::class)
object PhilHealthModule {

    private const val ECLAIMS_BASE_URL = "https://eclaims.philhealth.gov.ph/"
    
    @Provides
    @Singleton
    fun provideEClaimsAPI(): EClaimsCloudAPI {
        return Retrofit.Builder()
            .baseUrl(ECLAIMS_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(EClaimsCloudAPI::class.java)
    }
    


    @Provides
    @Singleton
    fun provideNoteCompletionService(impl: com.neurohis.philhealth.cf4.CF4ClaimService): com.neurohis.philhealth.NoteCompletionService {
        return impl
    }
}
