/*
 * Smart Island (2026)
 * Copyright Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import io.github.poxproject.disland.service.DislandNotificationListenerService
import io.github.poxproject.disland.service.DislandOverlayService
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Reconnects system-managed services after the package leaves Android's force-stopped state.
 *
 * NotificationListenerService provides an official rebind API. AccessibilityService does not,
 * so for an already-authorized service we issue a harmless component-state change between
 * DEFAULT and ENABLED. Both states leave the manifest-enabled component available, while the
 * package-change signal gives AccessibilityManager/OEM managers a chance to bind it again.
 */
object SystemServiceRecovery {
    private val accessibilityRefreshAttempted = AtomicBoolean(false)
    private val firstRebindRequestAt = AtomicLong(0L)
    private val lastListenerToggleAt = AtomicLong(0L)

    fun requestRecovery(context: Context) {
        runCatchingLogged(TAG, "System-service recovery failed") {
            val appContext = context.applicationContext
            requestNotificationListenerRebind(appContext)

            if (!DislandOverlayService.isSystemConnected &&
                isAccessibilityPermissionGranted(appContext) &&
                accessibilityRefreshAttempted.compareAndSet(false, true)
            ) {
                refreshAccessibilityComponent(appContext)
            }
        }
    }

    private fun requestNotificationListenerRebind(context: Context) {
        if (!isNotificationListenerPermissionGranted(context) ||
            DislandNotificationListenerService.isSystemConnected
        ) {
            firstRebindRequestAt.set(0L)
            return
        }

        runCatchingLogged(TAG, "Notification-listener rebind failed") {
            val component = ComponentName(context, DislandNotificationListenerService::class.java)
            // The official API is enough in nearly all cases.
            NotificationListenerService.requestRebind(component)

            // Toggling the component drops a binding that is still in progress, so it is only a
            // fallback for systems that ignored the rebind, and never repeated in quick succession.
            val now = SystemClock.elapsedRealtime()
            val firstRequest = firstRebindRequestAt.updateAndGet { if (it == 0L) now else it }
            if (now - firstRequest < REBIND_GRACE_MS) return@runCatchingLogged
            val lastToggle = lastListenerToggleAt.get()
            if (lastToggle != 0L && now - lastToggle < TOGGLE_INTERVAL_MS) return@runCatchingLogged
            if (!lastListenerToggleAt.compareAndSet(lastToggle, now)) return@runCatchingLogged

            val pm = context.packageManager
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            NotificationListenerService.requestRebind(component)
        }
    }

    private fun refreshAccessibilityComponent(context: Context) {
        runCatchingLogged(TAG, "Accessibility component refresh failed") {
            val component = ComponentName(context, DislandOverlayService::class.java)
            val packageManager = context.packageManager
            val currentState = packageManager.getComponentEnabledSetting(component)
            val refreshedState = when (currentState) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ->
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED ->
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                else -> return@runCatchingLogged
            }
            packageManager.setComponentEnabledSetting(
                component,
                refreshedState,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    private fun isAccessibilityPermissionGranted(context: Context): Boolean {
        val expected = ComponentName(context, DislandOverlayService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':').any {
            ComponentName.unflattenFromString(it) == expected
        }
    }

    private fun isNotificationListenerPermissionGranted(context: Context): Boolean {
        val expected = ComponentName(context, DislandNotificationListenerService::class.java)
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabledListeners.split(':').any {
            ComponentName.unflattenFromString(it) == expected
        }
    }

    private const val TAG = "SystemServiceRecovery"
    private const val REBIND_GRACE_MS = 15_000L
    private const val TOGGLE_INTERVAL_MS = 5 * 60_000L
}
