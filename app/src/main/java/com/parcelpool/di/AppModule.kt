package com.parcelpool.di

import com.parcelpool.data.repository.AuthRepository
import com.parcelpool.data.repository.BookingRepository
import com.parcelpool.data.repository.MessageRepository
import com.parcelpool.data.repository.TripRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAuthRepository(client: SupabaseClient): AuthRepository =
        AuthRepository(client)

    @Provides
    @Singleton
    fun provideTripRepository(client: SupabaseClient): TripRepository =
        TripRepository(client)

    @Provides
    @Singleton
    fun provideBookingRepository(client: SupabaseClient): BookingRepository =
        BookingRepository(client)

    @Provides
    @Singleton
    fun provideMessageRepository(client: SupabaseClient): MessageRepository =
        MessageRepository(client)
}
