/*
 * Disland (2026)
 * © POX Project — github.com/POX-project
 * Licensed under the GNU GPL v3 License
 * Based on Smart Island by Animesh Gupta
 */

package io.github.poxproject.disland.util

import io.github.poxproject.disland.model.IslandNotificationAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionAndProgressTextTest {
    private fun actions(vararg titles: String) = titles.map { IslandNotificationAction(it, pendingIntent = null) }

    @Test fun `call actions are found regardless of order and language`() {
        assertEquals("Answer", ActionMatcher.find(actions("Decline", "Answer"), ActionMatcher.ANSWER)?.title)
        assertEquals("Decline", ActionMatcher.find(actions("Answer", "Decline"), ActionMatcher.DECLINE)?.title)
        assertEquals("接听", ActionMatcher.find(actions("拒绝", "接听"), ActionMatcher.ANSWER)?.title)
        assertEquals("Recusar", ActionMatcher.find(actions("Atender", "Recusar"), ActionMatcher.DECLINE)?.title)
    }

    @Test fun `unrelated actions never answer or decline`() {
        assertNull(ActionMatcher.find(actions("Mute", "Speaker"), ActionMatcher.ANSWER))
        assertNull(ActionMatcher.find(actions("Mute", "Speaker"), ActionMatcher.DECLINE))
    }

    @Test fun `keywords match whole words only`() {
        assertFalse(ActionMatcher.isTerminal("Send message"))
        assertTrue(ActionMatcher.isTerminal("End"))
        assertTrue(ActionMatcher.isTerminal("Cancel"))
    }

    @Test fun `progress text is told apart from messages`() {
        assertTrue(ProgressTextDetector.isProgressText("12 min left"))
        assertTrue(ProgressTextDetector.isProgressText("Downloading update"))
        assertFalse(ProgressTextDetector.isProgressText("Hey, are we still meeting for lunch?"))
        assertFalse(ProgressTextDetector.isProgressText("I left the keys at home"))
    }
}
