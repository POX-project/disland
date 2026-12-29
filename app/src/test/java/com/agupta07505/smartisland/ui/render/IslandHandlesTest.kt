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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.ui.SmartIslandTheme
import com.agupta07505.smartisland.ui.canvas.IslandHandles
import com.agupta07505.smartisland.ui.components.snapToStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Placing the island by hand: 400 dp wide canvas, 30 dp status bar, pill centred at (200, y). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w400dp-h800dp-mdpi", application = android.app.Application::class)
class IslandHandlesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private var settings by mutableStateOf(SmartIslandSettings.Default.copy(width = 100f, height = 40f, xOffset = 0f, yOffset = 10f, cornerRadius = 10f))
    private var releases = 0

    private fun drag(from: Offset, by: Offset) {
        rule.onRoot().performTouchInput { dragBy(from, by) }
        rule.waitForIdle()
    }

    private fun TouchInjectionScope.dragBy(from: Offset, by: Offset) {
        down(from)
        repeat(20) { moveBy(by / 20f) }
        up()
    }

    private fun show() = rule.setContent {
        SmartIslandTheme { IslandHandles(settings, 30.dp, onDrag = { settings = it(settings) }, onRelease = { releases++ }) }
    }

    @Test
    fun draggingAnywhereMovesTheIsland() {
        show()
        drag(Offset(200f, 300f), Offset(60f, 40f))
        assertTrue("x=${settings.xOffset}", settings.xOffset in 35f..60f)
        assertTrue("y=${settings.yOffset}", settings.yOffset in 25f..50f)
        assertEquals(100f, settings.width)
        assertEquals("saved once, on release", 1, releases)
        assertEquals("whole values", settings.xOffset, settings.xOffset.toInt().toFloat())
    }

    @Test
    fun settlesOnTheCentre() {
        settings = settings.copy(xOffset = 40f)
        show()
        drag(Offset(200f, 300f), Offset(-20f, 0f))
        drag(Offset(200f, 300f), Offset(-(settings.xOffset + 18f + 2f), 0f))
        assertEquals(0f, settings.xOffset)
    }

    @Test
    fun widthDotFollowsTheFinger() {
        show()
        drag(Offset(200f + 50f + 18f, 60f), Offset(50f, 0f))
        assertTrue("width=${settings.width}", settings.width in 150f..200f)
        assertEquals(0f, settings.xOffset)
    }

    @Test
    fun heightAndCornerDots() {
        show()
        drag(Offset(200f, 80f + 18f), Offset(0f, 60f))
        assertEquals("limited to the maximum", SmartIslandSettings.MAX_HEIGHT, settings.height)
        settings = settings.copy(height = 40f)
        rule.waitForIdle()
        drag(Offset(150f, 98f), Offset(80f, 0f))
        assertEquals("fully round at half the height", 20f, settings.cornerRadius)
    }

    @Test
    fun dotsSwapSidesNearTheRightEdge() {
        settings = settings.copy(xOffset = 140f)
        show()
        // Pill centre 340, left edge 290: the width dot is at 272 and grows the pill to the left
        drag(Offset(272f, 60f), Offset(-30f, 0f))
        assertTrue("width=${settings.width}", settings.width > 110f)
        assertEquals(140f, settings.xOffset)
    }

    @Test
    fun levelsMoveInSteps() {
        assertEquals(0.4f, snapToStep(0.47f, 0f..4f, 0.2f), 0.001f)
        assertEquals(4f, snapToStep(9f, 0f..4f, 0.2f), 0.001f)
        assertEquals(-16f, snapToStep(-30f, -16f..20f, 1f), 0.001f)
    }
}
