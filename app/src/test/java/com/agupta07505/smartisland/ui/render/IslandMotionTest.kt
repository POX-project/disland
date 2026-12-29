/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.render

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.ui.IslandOverlayView
import com.agupta07505.smartisland.ui.SmartIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h900dp-xhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IslandMotionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun frame() {
        rule.mainClock.advanceTimeByFrame()
        ShadowLooper.idleMainLooper()
    }

    private fun settle() = repeat(60) { frame() }

    /** The card must be measured at its final width, or its height jumps while it opens. */
    @Test
    fun cardHeightIsStableWhileOpening() {
        val modes = listOf(IslandMode.Notification, IslandMode.LiveActivity, IslandMode.Navigation, IslandMode.DownloadUpload)
        var mode by mutableStateOf(modes.first())
        var expanded by mutableStateOf(false)
        val heights = mutableListOf<Float>()
        val byMode = modes.associateWith { SmartIslandNotificationRepository().apply { showDemo(it) }.notifications.value }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            SmartIslandTheme(darkTheme = true) {
                androidx.compose.runtime.key(mode) {
                    IslandOverlayView(
                        settings = SmartIslandSettings.Default, expanded = expanded,
                        notifications = byMode.getValue(mode), selectedIndex = 0, launcherApps = emptyList(),
                        onPageSelected = {}, onOpenNotification = {}, onLaunchApp = {}, onToggleExpanded = {},
                        onDismissNotification = {}, onOpenFloatingWindow = {}, statusBarHeight = 0f,
                        onExpandedHeightChanged = { heights += it }
                    )
                }
            }
        }
        modes.forEach { next ->
            rule.runOnUiThread { expanded = false; mode = next }
            settle()
            heights.clear()
            rule.runOnUiThread { expanded = true }
            repeat(60) { frame() }
            // An estimate may come first; after that only the real height
            println("$next $heights")
            assertEquals("$next heights: $heights", 1, heights.drop(1).distinct().size.coerceAtLeast(1))
            rule.runOnUiThread { expanded = false }
            settle()
        }
    }
}
