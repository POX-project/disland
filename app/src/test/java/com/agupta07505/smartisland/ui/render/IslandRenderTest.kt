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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import android.graphics.Color as AndroidColor
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.ui.IslandOverlayView
import com.agupta07505.smartisland.ui.SmartIslandTheme
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h400dp-xhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IslandRenderTest(private val modeName: String) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(name: String, settings: SmartIslandSettings, expanded: Boolean, list: List<IslandNotification>): Bitmap {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            SmartIslandTheme(darkTheme = true) {
                Box(Modifier.fillMaxWidth().height(400.dp).background(Brush.verticalGradient(listOf(Color(0xFF6D8BFF), Color(0xFFE6C4D8))))) {
                    IslandOverlayView(settings, expanded, list, list.lastIndex.coerceAtLeast(0), emptyList(), {}, {}, {}, {}, {}, {}, 24f)
                }
            }
        }
        rule.mainClock.advanceTimeBy(1500)
        // Drawn directly: captureToImage() waits for idle, which infinite animations never reach.
        val bmp = rule.runOnUiThread {
            val content = rule.activity.findViewById<View>(android.R.id.content)
            Bitmap.createBitmap(content.width, content.height, Bitmap.Config.ARGB_8888)
                .also { content.draw(Canvas(it)) }
        }
        System.getProperty("smartisland.screenshots")?.let { dir ->
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return bmp
    }

    private fun Bitmap.isIslandAt(xDp: Float, yDp: Float): Boolean {
        val density = rule.activity.resources.displayMetrics.density
        val pixel = getPixel((xDp * density).toInt(), (yDp * density).toInt())
        return AndroidColor.red(pixel) + AndroidColor.green(pixel) + AndroidColor.blue(pixel) < 200
    }

    private fun demo(mode: IslandMode) = SmartIslandNotificationRepository().apply { showDemo(mode) }.notifications.value

    @Test fun expanded() {
        val image = render("expanded_$modeName", SmartIslandSettings.Default, true, demo(IslandMode.valueOf(modeName)))
        // Just inside the left edge of the card, and well below it
        assertTrue(image.isIslandAt(SmartIslandSettings.Default.expandedScreenMargin + 4f, SmartIslandSettings.Default.expandedTopMargin + 40f))
        assertFalse("card must stay clear of the bottom", image.isIslandAt(206f, 396f))
    }

    @Test fun collapsed() {
        val s = SmartIslandSettings.Default
        val image = render("collapsed_$modeName", s, false, demo(IslandMode.valueOf(modeName)))
        assertTrue(image.isIslandAt(206f + s.xOffset, s.yOffset + 2f))
        assertFalse(image.isIslandAt(206f + s.xOffset + s.width / 2f + 6f, s.yOffset + s.height / 2f))
        assertFalse(image.isIslandAt(206f + s.xOffset, s.yOffset + s.height + 6f))
    }

    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun modes() = IslandMode.entries.map { arrayOf(it.name) }
    }
}
