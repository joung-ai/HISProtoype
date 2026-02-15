package com.neurohis.di

import com.neurohis.data.repository.IcdRepository
import com.neurohis.data.repository.IcdRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindIcdRepository(
        impl: IcdRepositoryImpl
    ): IcdRepository
}
