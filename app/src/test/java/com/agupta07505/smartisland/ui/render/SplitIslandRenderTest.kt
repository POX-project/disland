/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.ui.IslandGeometry
import com.agupta07505.smartisland.ui.IslandOverlayView
import com.agupta07505.smartisland.ui.SmartIslandTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h400dp-xhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SplitIslandRenderTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val modes = listOf(IslandMode.Notification, IslandMode.Battery, IslandMode.Music)

    private fun render(name: String, settings: SmartIslandSettings, expanded: Boolean, count: Int): Bitmap {
        val repository = SmartIslandNotificationRepository()
        modes.take(count).forEach { repository.showDemo(it) }
        val list = repository.notifications.value
        rule.mainClock.autoAdvance = false
        rule.setContent {
            SmartIslandTheme(darkTheme = true) {
                Box(Modifier.fillMaxSize().background(Color(0xFF9DB4FF))) {
                    IslandOverlayView(settings, expanded, list, list.lastIndex, emptyList(), {}, {}, {}, {}, {}, {}, 24f)
                }
            }
        }
        rule.mainClock.advanceTimeBy(1500)
        val image = rule.runOnUiThread {
            val content = rule.activity.findViewById<View>(android.R.id.content)
            Bitmap.createBitmap(content.width, content.height, Bitmap.Config.ARGB_8888)
                .also { content.draw(Canvas(it)) }
        }
        System.getProperty("smartisland.screenshots")?.let { dir ->
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return image
    }

    /** Leftmost and rightmost column, in dp, that differs from the plain background at [yDp]. */
    private fun Bitmap.drawnSpan(yDp: Float): Pair<Float, Float> {
        val density = rule.activity.resources.displayMetrics.density
        val y = (yDp * density).toInt()
        val drawn = (0 until width).filter { x ->
            val p = getPixel(x, y)
            android.graphics.Color.red(p) + android.graphics.Color.green(p) + android.graphics.Color.blue(p) < 200
        }
        return drawn.first() / density to drawn.last() / density
    }

    @Test fun splitPillMatchesTheTouchGeometry() {
        val settings = SmartIslandSettings.Default.copy(splitIslandEnabled = true)
        val image = render("split_collapsed_2", settings, expanded = false, count = 2)
        val geometry = IslandGeometry.collapsed(settings, 412f, hasCompanion = true)
        val (left, right) = image.drawnSpan(settings.yOffset + settings.height / 2f)
        assertEquals(206f + geometry.groupLeft, left, 1.5f)
        assertEquals(206f + geometry.groupRight, right, 1.5f)
    }

    @Test fun splitPillAtTheScreenEdgeStaysOnScreen() {
        val settings = SmartIslandSettings.Default.copy(splitIslandEnabled = true, xOffset = 180f)
        val image = render("split_collapsed_edge", settings, expanded = false, count = 3)
        val (_, right) = image.drawnSpan(settings.yOffset + settings.height / 2f)
        assertEquals(412f - 8f, right, 1.5f)
    }

    private val noShadow = SmartIslandSettings.Default.copy(splitIslandEnabled = true, enableShadow = false)

    /** The companions need their own row: nothing but background directly under the card. */
    private fun assertCompanionsBelowCard(image: Bitmap) {
        val density = rule.activity.resources.displayMetrics.density
        val plain = image.getPixel(2, image.height - 2)
        val column = (206f * density).toInt()
        var y = ((noShadow.expandedTopMargin + 4f) * density).toInt()
        while (y < image.height - 1 && image.getPixel(column, y) != plain) y++
        val rowCentre = y / density + IslandGeometry.COMPANION_GAP + noShadow.height / 2f
        val (left, right) = image.drawnSpan(rowCentre)
        assertTrue("companions are narrower than the card", left > 100f && right < 312f)
        assertEquals("row is centred under the card", 206f, (left + right) / 2f, 3f)
    }

    @Test fun expandedWithTwo() = assertCompanionsBelowCard(render("split_expanded_2", noShadow, true, 2))

    @Test fun expandedWithThree() = assertCompanionsBelowCard(render("split_expanded_3", noShadow, true, 3))
}
