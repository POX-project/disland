/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.di

import android.content.Context
import io.github.poxproject.disland.data.INotificationHistoryRepository
import io.github.poxproject.disland.data.INotificationRepository
import io.github.poxproject.disland.data.NotificationHistoryRepository
import io.github.poxproject.disland.data.DislandNotificationRepository
import io.github.poxproject.disland.data.DislandSettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSettingsRepository(
        @ApplicationContext context: Context
    ): DislandSettingsRepository = DislandSettingsRepository(context)

    @Provides
    @Singleton
    fun provideNotificationRepository(): INotificationRepository =
        DislandNotificationRepository()

    @Provides
    @Singleton
    fun provideNotificationHistoryRepository(
        @ApplicationContext context: Context
    ): INotificationHistoryRepository = NotificationHistoryRepository(context)
}
