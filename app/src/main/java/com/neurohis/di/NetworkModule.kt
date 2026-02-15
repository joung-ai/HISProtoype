package com.neurohis.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.neurohis.data.remote.ClaimsApi
import com.neurohis.data.remote.api.*
import com.neurohis.security.AuthInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class HISSystemRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ICD10Retrofit

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val HIS_SYSTEM_BASE_URL = "http://localhost:3000/api/v1/"
    private const val TIMEOUT_SECONDS = 30L

    @Provides
    @Singleton
    fun provideGson(): Gson {
        return GsonBuilder()
            .setLenient()
            .create()
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @HISSystemRetrofit
    fun provideHISSystemRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit {
        return Retrofit.Builder()
            .baseUrl(HIS_SYSTEM_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    // ==================== HISSystem API Interfaces ====================

    @Provides
    @Singleton
    fun provideAuthApi(@HISSystemRetrofit retrofit: Retrofit): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    fun providePatientApi(@HISSystemRetrofit retrofit: Retrofit): PatientApi {
        return retrofit.create(PatientApi::class.java)
    }

    @Provides
    @Singleton
    fun provideEncounterApi(@HISSystemRetrofit retrofit: Retrofit): EncounterApi {
        return retrofit.create(EncounterApi::class.java)
    }

    @Provides
    @Singleton
    fun provideObservationApi(@HISSystemRetrofit retrofit: Retrofit): ObservationApi {
        return retrofit.create(ObservationApi::class.java)
    }

    @Provides
    @Singleton
    fun provideMedicationApi(@HISSystemRetrofit retrofit: Retrofit): MedicationApi {
        return retrofit.create(MedicationApi::class.java)
    }

    @Provides
    @Singleton
    fun provideClinicalNoteApi(@HISSystemRetrofit retrofit: Retrofit): ClinicalNoteApi {
        return retrofit.create(ClinicalNoteApi::class.java)
    }

    @Provides
    @Singleton
    fun provideClaimApi(@HISSystemRetrofit retrofit: Retrofit): ClaimApi {
        return retrofit.create(ClaimApi::class.java)
    }

    @Provides
    @Singleton
    fun provideSyncApi(@HISSystemRetrofit retrofit: Retrofit): SyncApi {
        return retrofit.create(SyncApi::class.java)
    }

    @Provides
    @Singleton
    fun provideReferenceDataApi(@HISSystemRetrofit retrofit: Retrofit): ReferenceDataApi {
        return retrofit.create(ReferenceDataApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAuditApi(@HISSystemRetrofit retrofit: Retrofit): AuditApi {
        return retrofit.create(AuditApi::class.java)
    }

    // ==================== Legacy Claims API (keep for backward compatibility) ====================

    @Provides
    @Singleton
    fun provideClaimsApi(@HISSystemRetrofit retrofit: Retrofit): ClaimsApi {
        return retrofit.create(ClaimsApi::class.java)
    }

    // ==================== ICD-10 External API ====================

    @Provides
    @Singleton
    @ICD10Retrofit
    fun provideIcd10Retrofit(gson: Gson): Retrofit {
        var baseUrl = com.neurohis.BuildConfig.ICD10_API_BASE_URL

        // Safety check to prevent crash if placeholder is used
        if (!baseUrl.startsWith("http")) {
            baseUrl = "https://placeholder-url-configured-in-local-properties-needed.com/"
        }

        // Ensure trailing slash
        if (!baseUrl.endsWith("/")) {
            baseUrl += "/"
        }

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideIcd10Api(@ICD10Retrofit retrofit: Retrofit): com.neurohis.data.remote.Icd10Api {
        return retrofit.create(com.neurohis.data.remote.Icd10Api::class.java)
    }
}
