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
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.ui.SmartIslandHomeScreen
import com.agupta07505.smartisland.ui.SmartIslandTheme
import com.agupta07505.smartisland.ui.sections.*
import androidx.compose.foundation.layout.height
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.agupta07505.smartisland.R
import android.content.ComponentName
import android.os.PowerManager
import android.provider.Settings
import com.agupta07505.smartisland.service.SmartIslandNotificationListenerService
import com.agupta07505.smartisland.service.SmartIslandOverlayService
import org.robolectric.Shadows.shadowOf
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertTrue
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h900dp-xhdpi", application = android.app.Application::class)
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

    private fun home(name: String, dark: Boolean = false, allowed: Boolean = false, vararg labels: Int) {
        runBlocking {
            repo.setWelcomeDialogShown(true)
            repo.setEnabled(allowed)
            // The stored settings outlive a test
            repo.resetPosition()
            repo.resetVisualStyles()
            repo.setSplitIslandEnabled(false)
        }
        if (allowed) allowEverything()
        rule.mainClock.autoAdvance = false
        rule.setContent { SmartIslandTheme(darkTheme = dark) { SmartIslandHomeScreen(repo, SmartIslandNotificationRepository()) } }
        shoot(name)
        labels.forEach { id ->
            val label = rule.activity.getString(id)
            val node = rule.onNode(hasClickAction() and (hasText(label) or hasContentDescription(label)))
            // performScrollTo waits for a clock that these tests keep paused
            if (!node.isDisplayed()) {
                rule.onRoot().performTouchInput { swipeUp(startY = height * 0.95f, endY = height * 0.65f) }
                shoot(name)
            }
            node.performClick()
            shoot(name)
        }
    }

    private fun allowEverything() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings.Secure.putString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ComponentName(context, SmartIslandOverlayService::class.java).flattenToString()
        )
        Settings.Secure.putString(
            context.contentResolver, "enabled_notification_listeners",
            ComponentName(context, SmartIslandNotificationListenerService::class.java).flattenToString()
        )
        shadowOf(context.getSystemService(PowerManager::class.java)).setIgnoringBatteryOptimizations(context.packageName, true)
    }

    private val s = SmartIslandSettings.Default

    @Test fun homeSetup() = home("home_setup")
    @Test fun homeOn() = home("home_on", allowed = true)
    @Test fun homeCall() = home("home_call", allowed = true, labels = intArrayOf(R.string.mode_incoming_call))
    @Test fun homeLiveDark() = home("home_live_dark", dark = true, allowed = true, labels = intArrayOf(R.string.mode_live_activity))
    @Test fun editPlace() = home("edit_place", labels = intArrayOf(R.string.home_edit))
    @Test fun editPlacePreset() {
        home("edit_place_preset", labels = intArrayOf(R.string.home_edit, R.string.preset_wide_island))
        val stored = runBlocking { repo.settings.first() }
        assertTrue("width=${stored.width}", stored.width > SmartIslandSettings.Default.width)
    }
    @Test fun editLook() = home("edit_look", labels = intArrayOf(R.string.home_edit, R.string.tool_look, R.string.level_edge))
    @Test fun editLookDark() = home("edit_look_dark", dark = true, labels = intArrayOf(R.string.home_edit, R.string.tool_look, R.string.theme_cyber_glow))
    @Test fun editCard() = home("edit_card", labels = intArrayOf(R.string.home_edit, R.string.tool_card, R.string.toggle_split_island_title))
    @Test fun editMotion() = home("edit_motion", dark = true, labels = intArrayOf(R.string.home_edit, R.string.tool_motion))
    @Test fun settings() = home("settings", labels = intArrayOf(R.string.tab_settings))
    @Test fun settingsDark() = home("settings_dark", dark = true, allowed = true, labels = intArrayOf(R.string.tab_settings))
    @Test fun settingsPage() = home("settings_page", labels = intArrayOf(R.string.tab_settings, R.string.card_gestures_guide_title))

    @Test @Config(qualifiers = "pt-rBR-w320dp-h640dp-xhdpi", fontScale = 1.3f)
    fun smallHome() = home("small_home", allowed = true)
    @Test @Config(qualifiers = "pt-rBR-w320dp-h640dp-xhdpi", fontScale = 1.3f)
    fun smallEdit() = home("small_edit", labels = intArrayOf(R.string.home_edit))
    @Test @Config(qualifiers = "zh-rCN-w360dp-h740dp-night-xhdpi")
    fun chineseSettings() = home("small_zh", dark = true, labels = intArrayOf(R.string.tab_settings))
    @Test @Config(qualifiers = "w800dp-h360dp-land-xhdpi")
    fun landscapeHome() = home("land_home", allowed = true)

    @Test @Config(qualifiers = TALL) fun rules() = section("sec_rules") { NotificationsAndPrivacySection(s.copy(autoHidePill = true), repo) }
    @Test @Config(qualifiers = TALL) fun shortcuts() = section("sec_shortcuts") { AppShortcutsSection(s, repo) }
    @Test @Config(qualifiers = TALL) fun history() = section("sec_history") { NotificationHistorySection(s, repo) }
    @Test @Config(qualifiers = TALL) fun gestures() = section("sec_gestures") { GesturesSection() }
    @Test @Config(qualifiers = TALL) fun perms() = section("sec_perms") { PermissionsSection(false, true, false, {}, {}, {}, {}) }
    @Test @Config(qualifiers = TALL) fun about() = section("sec_about", true) { AboutSection(s, repo) }
    @Test @Config(qualifiers = TALL) fun support() = section("sec_support") { SupportSection() }
    @Test @Config(qualifiers = TALL) fun profiles() = section("sec_profiles") { ProfilesSection(repo, s) }

    private companion object {
        const val TALL = "w412dp-h2400dp-xhdpi"
    }
}
