/*
 * Disland (2026)
 * © POX Project — github.com/POX-project
 * Licensed under the GNU GPL v3 License
 * Based on Smart Island by Animesh Gupta
 */

package io.github.poxproject.disland.data

import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.model.IslandNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadNotificationsTest {
    private val repository = DislandNotificationRepository()

    private fun note(
        key: String, pkg: String = "com.chat", text: String = "Hi", time: Long = 1_000L,
        mode: IslandMode = IslandMode.Notification, ongoing: Boolean = false
    ) = IslandNotification(
        key = key, packageName = pkg, appName = "App", title = "Ana", text = text,
        timeMillis = time, mode = mode, isOngoing = ongoing
    )

    private val keys get() = repository.notifications.value.map { it.key }

    @Test
    fun openingAnAppClearsOnlyWhatItWantedToTell() {
        repository.postNotification(note("message"))
        repository.postNotification(note("done", mode = IslandMode.DownloadUpload, text = "Download complete"))
        repository.postNotification(note("running", mode = IslandMode.DownloadUpload, text = "Downloading 40%"))
        repository.postNotification(note("music", mode = IslandMode.Music))
        repository.postNotification(note("call", mode = IslandMode.IncomingCall))
        repository.postNotification(note("workout", ongoing = true))
        repository.postNotification(note("other", pkg = "com.other"))

        repository.markPackageRead("com.chat")

        assertEquals(listOf("running", "music", "call", "workout", "other"), keys)
    }

    @Test
    fun aReadMessageDoesNotComeBackWhenItsAppPostsItAgain() {
        repository.postNotification(note("a"))
        repository.markPackageRead("com.chat")
        assertFalse(repository.postNotification(note("a"), autoExpand = true))
        assertTrue(keys.isEmpty())
    }

    @Test
    fun aNewMessageIsShownAlsoWithTheSameWords() {
        repository.postNotification(note("a"))
        repository.dismissNotification("a")
        assertTrue(repository.postNotification(note("a", time = 9_000L)))
        repository.dismissNotification("a")
        assertTrue(repository.postNotification(note("a", text = "Are you there?", time = 9_000L)))
        assertEquals(listOf("a"), keys)
    }

    @Test
    fun clearingEverythingAlsoRemembersIt() {
        repository.postNotification(note("a"))
        repository.removeAllNotifications()
        assertFalse(repository.postNotification(note("a")))
    }

    @Test
    fun removalByTheAppDoesNotBlockTheNextOne() {
        repository.postNotification(note("a"))
        repository.removeNotification("a")
        assertTrue(repository.postNotification(note("a")))
    }
}
