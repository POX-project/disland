/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.data

import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.model.IslandNotification
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface INotificationRepository {
    val notifications: StateFlow<List<IslandNotification>>
    val autoExpandEvent: SharedFlow<String>
    val resetTimerEvent: SharedFlow<Unit>
    val commands: SharedFlow<DislandCommand>

    fun postNotification(notification: IslandNotification, autoExpand: Boolean = false)
    fun removeNotification(key: String)
    fun removeNotificationsForPackage(packageName: String)
    fun removeAllNotifications()
    fun resetTimer()
    fun sendCommand(command: DislandCommand)
    fun showDemo(mode: IslandMode)
    fun clearTestNotifications()
    fun appendUserReply(key: String, replyText: String) {}
}
