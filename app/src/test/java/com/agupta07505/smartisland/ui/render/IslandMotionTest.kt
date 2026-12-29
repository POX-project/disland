/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.render

import org.junit.Assert.assertTrue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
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

    /** Swiping from a small card to a tall one: the card grows with the finger, not afterwards. */
    @Test
    fun cardGrowsWhileSwitchingPages() {
        val list = SmartIslandNotificationRepository().apply {
            showDemo(IslandMode.ScreenRecording); showDemo(IslandMode.Music)
        }.notifications.value.sortedBy { it.mode == IslandMode.Music }
        var selected by mutableStateOf(0)
        var target = 0f
        val settings = SmartIslandSettings.Default.copy(enableShadow = false, xOffset = 0f)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            SmartIslandTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Box(
                    androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.White)
                ) {
                    IslandOverlayView(
                        settings = settings, expanded = true, notifications = list, selectedIndex = selected,
                        launcherApps = emptyList(), onPageSelected = {}, onOpenNotification = {}, onLaunchApp = {},
                        onToggleExpanded = {}, onDismissNotification = {}, onOpenFloatingWindow = {},
                        statusBarHeight = 0f, onExpandedHeightChanged = { target = it }
                    )
                }
            }
        }
        repeat(90) { frame() }
        val small = drawnHeight(settings)
        rule.runOnUiThread { selected = 1 }
        var worstLag = 0f
        repeat(90) {
            val expected = target
            frame()
            worstLag = maxOf(worstLag, kotlin.math.abs(drawnHeight(settings) - expected))
        }
        assertTrue("music is taller", drawnHeight(settings) > small + 40f)
        assertTrue("drawn card lags $worstLag dp behind the swipe", worstLag < 24f)
    }

    /** Height in dp of the card, measured in a column near its left edge. */
    private fun drawnHeight(settings: SmartIslandSettings): Float = rule.runOnUiThread {
        val view = rule.activity.findViewById<android.view.View>(android.R.id.content)
        val image = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(image))
        val x = view.width / 2
        var y = image.height - 1
        while (y > 0 && image.getPixel(x, y) == android.graphics.Color.WHITE) y--
        y / view.resources.displayMetrics.density - settings.expandedTopMargin
    }
}
