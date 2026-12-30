/*
 * Disland (2026)
 * © POX Project — github.com/POX-project
 * Licensed under the GNU GPL v3 License
 * Based on Smart Island by Animesh Gupta
 */

package io.github.poxproject.disland.service

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Process
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.poxproject.disland.data.DislandNotificationRepository
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.data.DislandSettingsRepository
import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.util.NotificationFilter
import io.github.poxproject.disland.util.toIslandMode
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Runs real notifications through the real listener, the way Android calls it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NotificationListenerFlowTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val repository = DislandNotificationRepository()
    private lateinit var listener: DislandNotificationListenerService

    @Before
    fun setUp() {
        listener = Robolectric.buildService(DislandNotificationListenerService::class.java).get()
        listener.repository = mockk<DislandSettingsRepository>(relaxed = true) {
            every { settings } returns flowOf(DislandSettings.Default.copy(enabled = true))
        }
        listener.notificationRepository = repository
        listener.historyRepository = mockk(relaxed = true)
    }

    private fun builder(title: String = "Ana", text: String = "Hello") =
        Notification.Builder(context, "channel").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title).setContentText(text).setWhen(1_000L)

    private fun sbn(id: Int, notification: Notification, pkg: String = "com.example.shop") = StatusBarNotification(
        pkg, pkg, id, null, 10_001, 1, 0, notification, Process.myUserHandle(), System.currentTimeMillis()
    )

    private fun waitFor(what: String, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 5_000
        while (!condition()) {
            if (System.currentTimeMillis() > end) throw AssertionError("$what, island has " +
                repository.notifications.value.map { it.title })
            Thread.sleep(10)
        }
    }

    private fun post(sbn: StatusBarNotification) {
        listener.onNotificationPosted(sbn)
        waitFor("not shown") { repository.notifications.value.any { it.key == sbn.key } }
    }

    private val titles get() = repository.notifications.value.map { it.title }

    @Test
    fun ownCancelKeepsTheIslandCopyAndTheAppRemovesIt() {
        val offer = sbn(1, builder().build())
        post(offer)
        listener.onNotificationRemoved(offer, null, NotificationListenerService.REASON_LISTENER_CANCEL)
        Thread.sleep(600)
        assertEquals(1, repository.notifications.value.size)
        assertFalse(repository.notifications.value.single().isInShade)

        listener.onNotificationRemoved(offer, null, NotificationListenerService.REASON_APP_CANCEL)
        waitFor("not removed") { repository.notifications.value.isEmpty() }
    }

    @Test
    fun aMessageDismissedOnAWatchLeavesTheIsland() {
        val message = sbn(1, builder().setCategory(Notification.CATEGORY_MESSAGE).build(), "com.example.chat")
        post(message)
        assertTrue(repository.notifications.value.single().isInShade)
        listener.onNotificationRemoved(message, null, NotificationListenerService.REASON_LISTENER_CANCEL)
        waitFor("not removed") { repository.notifications.value.isEmpty() }
    }

    @Test
    fun aGroupIsShownOnceInEitherOrder() {
        val child = sbn(1, builder("Offer").setGroup("g").build())
        val summary = sbn(2, builder("1 new offer").setGroup("g").setGroupSummary(true).build())
        post(child)
        listener.onNotificationPosted(summary)
        Thread.sleep(300)
        assertEquals(listOf("Offer"), titles)

        repository.removeNotification(child.key)
        post(summary)
        post(child)
        waitFor("summary stays") { titles == listOf("Offer") }
    }

    @Test
    fun anUpdateTheIslandDoesNotShowRemovesTheOldText() {
        val chat = "com.example.chat"
        post(sbn(1, builder().setCategory(Notification.CATEGORY_MESSAGE).build(), chat))
        listener.onNotificationPosted(sbn(1, builder("Chat", "Checking for new messages").setOngoing(true).build(), chat))
        waitFor("old text stays") { repository.notifications.value.isEmpty() }
    }

    @Test
    fun wordsInAMessageDoNotHideIt() {
        val pm = context.packageManager
        val message = sbn(1, builder("Ana", "Bring a torch").setCategory(Notification.CATEGORY_MESSAGE).build(), "com.example.chat")
        assertFalse(NotificationFilter.shouldSuppressFromIsland(message, pm))
        assertFalse(NotificationFilter.shouldSuppressFromIsland(sbn(2, builder("Sale", "Torch 50% off").build()), pm))
        assertTrue(NotificationFilter.shouldSuppressFromIsland(sbn(3, builder("Torch", "On").setOngoing(true).build()), pm))
    }

    @Test
    fun anInviteIsNotACall() {
        val intent = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)
        fun invite() = builder("Team meeting", "Friday")
            .addAction(Notification.Action.Builder(null, "Accept", intent).build())
            .addAction(Notification.Action.Builder(null, "Decline", intent).build())
        assertEquals(IslandMode.Notification, invite().build().toIslandMode())
        assertEquals(IslandMode.IncomingCall, invite().setOngoing(true).build().toIslandMode())
    }

    @Test
    fun anythingWithAReplyFieldIsAMessage() {
        val intent = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_MUTABLE)
        val reply = Notification.Action.Builder(null, "Reply", intent)
            .addRemoteInput(RemoteInput.Builder("text").build()).build()
        assertTrue(NotificationFilter.isMessagingNotification(builder().addAction(reply).build(), "org.unknown.chat"))
        assertFalse(NotificationFilter.isMessagingNotification(builder().build(), "org.unknown.chat"))
    }
}
