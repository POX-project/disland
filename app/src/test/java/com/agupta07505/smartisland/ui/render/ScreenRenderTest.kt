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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.ui.SmartIslandHomeScreen
import com.agupta07505.smartisland.ui.SmartIslandTheme
import com.agupta07505.smartisland.ui.sections.*
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h2400dp-xhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenRenderTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val repo by lazy { SmartIslandSettingsRepository(ApplicationProvider.getApplicationContext()) }

    private fun shoot(name: String) {
        repeat(6) { rule.mainClock.advanceTimeBy(300); Thread.sleep(60); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        val bmp = rule.runOnUiThread {
            val content = rule.activity.findViewById<View>(android.R.id.content)
            Bitmap.createBitmap(content.width, content.height, Bitmap.Config.ARGB_8888).also { content.draw(Canvas(it)) }
        }
        System.getProperty("smartisland.screenshots")?.let { dir ->
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun section(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            SmartIslandTheme(darkTheme = dark) {
                Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(20.dp)) { content() }
            }
        }
        shoot(name)
    }

    private fun home(dark: Boolean, tab: String?, name: String) {
        runBlocking { repo.setWelcomeDialogShown(true) }
        rule.mainClock.autoAdvance = false
        rule.setContent { SmartIslandTheme(darkTheme = dark) { SmartIslandHomeScreen(repo, SmartIslandNotificationRepository()) } }
        shoot(name)
        if (tab != null) { rule.onAllNodesWithText(tab).onFirst().performClick(); shoot(name) }
    }

    private val s = SmartIslandSettings.Default
    @Test fun studioLight() = home(false, null, "home_studio_light")
    @Test fun studioDark() = home(true, null, "home_studio_dark")
    @Test fun position() = home(false, "Notch & Layout", "home_position_light")
    @Test fun positionDark() = home(true, "Notch & Layout", "home_position_dark")
    @Test fun settings() = home(false, "Settings", "home_settings_light")
    @Test fun rules() = section("sec_rules") { NotificationsAndPrivacySection(s, repo) }
    @Test fun shortcuts() = section("sec_shortcuts") { AppShortcutsSection(s, repo) }
    @Test fun history() = section("sec_history") { NotificationHistorySection(s, repo) }
    @Test fun colors() = section("sec_colors") { CustomizationsSection(s, repo) }
    @Test fun gestures() = section("sec_gestures") { GesturesSection() }
    @Test fun perms() = section("sec_perms") { PermissionsSection(false, true, false, {}, {}, {}, {}) }
    @Test fun about() = section("sec_about", true) { AboutSection(s, repo) }
    @Test fun support() = section("sec_support") { SupportSection() }
    @Test fun profiles() = section("sec_profiles") { ProfilesSection(repo, s) }
}
