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
import io.github.poxproject.disland.data.DislandSettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DislandRepositoriesEntryPoint {
    fun settingsRepository(): DislandSettingsRepository
    fun notificationRepository(): INotificationRepository
    fun notificationHistoryRepository(): INotificationHistoryRepository
}

object DislandRepositories {
    fun settingsRepository(context: Context): DislandSettingsRepository =
        entryPoint(context).settingsRepository()

    fun notificationRepository(context: Context): INotificationRepository =
        entryPoint(context).notificationRepository()

    fun historyRepository(context: Context): INotificationHistoryRepository =
        entryPoint(context).notificationHistoryRepository()

    private fun entryPoint(context: Context): DislandRepositoriesEntryPoint =
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            DislandRepositoriesEntryPoint::class.java
        )
}
