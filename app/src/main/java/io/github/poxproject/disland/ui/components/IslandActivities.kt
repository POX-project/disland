/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.poxproject.disland.R
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.data.DislandSettingsRepository
import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.ui.isDarkScheme

/** An activity that can be tried out from the home screen. */
class DemoActivity(val mode: IslandMode, val label: Int, val icon: ImageVector)

val DemoActivities = listOf(
    DemoActivity(IslandMode.Music, R.string.mode_music_player, Icons.Rounded.MusicNote),
    DemoActivity(IslandMode.IncomingCall, R.string.mode_incoming_call, Icons.Rounded.Call),
    DemoActivity(IslandMode.Notification, R.string.mode_notification, Icons.Rounded.Notifications),
    DemoActivity(IslandMode.Battery, R.string.mode_battery_charge, Icons.Rounded.BatteryChargingFull),
    DemoActivity(IslandMode.LiveActivity, R.string.mode_live_activity, Icons.Rounded.DirectionsCar),
    DemoActivity(IslandMode.Navigation, R.string.mode_turn_navigation, Icons.Rounded.Explore),
    DemoActivity(IslandMode.DownloadUpload, R.string.mode_file_transfer, Icons.Rounded.FileDownload),
    DemoActivity(IslandMode.Hotspot, R.string.mode_hotspot_share, Icons.Rounded.WifiTethering),
    DemoActivity(IslandMode.Bluetooth, R.string.mode_bluetooth, Icons.Rounded.BluetoothConnected),
    DemoActivity(IslandMode.Flashlight, R.string.mode_flashlight, Icons.Rounded.FlashlightOn),
    DemoActivity(IslandMode.ScreenRecording, R.string.mode_screen_recording, Icons.Rounded.Videocam),
    DemoActivity(IslandMode.Timer, R.string.mode_timer, Icons.Rounded.HourglassBottom),
    DemoActivity(IslandMode.Stopwatch, R.string.mode_stopwatch, Icons.Rounded.Timer)
)

/** The colour the user gave an activity. */
fun DislandSettings.accentOf(mode: IslandMode): Long = when (mode) {
    IslandMode.Music -> musicVisualizerColor
    IslandMode.IncomingCall -> callColor
    IslandMode.Notification, IslandMode.Empty -> notificationDotColor
    IslandMode.Battery -> batteryColor
    IslandMode.LiveActivity -> liveActivityColor
    IslandMode.Navigation -> navigationColor
    IslandMode.DownloadUpload -> transferColor
    IslandMode.Hotspot -> hotspotColor
    IslandMode.Bluetooth -> bluetoothColor
    IslandMode.Flashlight -> flashlightColor
    IslandMode.ScreenRecording -> screenRecordingColor
    IslandMode.Timer -> timerColor
    IslandMode.Stopwatch -> stopwatchColor
}

/** The same settings with another colour for [mode], for showing it before it is stored. */
fun DislandSettings.withAccent(mode: IslandMode, color: Long): DislandSettings = when (mode) {
    IslandMode.Music -> copy(musicVisualizerColor = color)
    IslandMode.IncomingCall -> copy(callColor = color)
    IslandMode.Notification, IslandMode.Empty -> copy(notificationDotColor = color)
    IslandMode.Battery -> copy(batteryColor = color)
    IslandMode.LiveActivity -> copy(liveActivityColor = color)
    IslandMode.Navigation -> copy(navigationColor = color)
    IslandMode.DownloadUpload -> copy(transferColor = color)
    IslandMode.Hotspot -> copy(hotspotColor = color)
    IslandMode.Bluetooth -> copy(bluetoothColor = color)
    IslandMode.Flashlight -> copy(flashlightColor = color)
    IslandMode.ScreenRecording -> copy(screenRecordingColor = color)
    IslandMode.Timer -> copy(timerColor = color)
    IslandMode.Stopwatch -> copy(stopwatchColor = color)
}

suspend fun DislandSettingsRepository.resetAccents() {
    DemoActivities.forEach { setAccent(it.mode, DislandSettings.Default.accentOf(it.mode)) }
}

suspend fun DislandSettingsRepository.setAccent(mode: IslandMode, color: Long) = when (mode) {
    IslandMode.Music -> setMusicVisualizerColor(color)
    IslandMode.IncomingCall -> setCallColor(color)
    IslandMode.Notification, IslandMode.Empty -> setNotificationDotColor(color)
    IslandMode.Battery -> setBatteryColor(color)
    IslandMode.LiveActivity -> setLiveActivityColor(color)
    IslandMode.Navigation -> setNavigationColor(color)
    IslandMode.DownloadUpload -> setTransferColor(color)
    IslandMode.Hotspot -> setHotspotColor(color)
    IslandMode.Bluetooth -> setBluetoothColor(color)
    IslandMode.Flashlight -> setFlashlightColor(color)
    IslandMode.ScreenRecording -> setScreenRecordingColor(color)
    IslandMode.Timer -> setTimerColor(color)
    IslandMode.Stopwatch -> setStopwatchColor(color)
}

/** Full-screen background: a soft version of the activity's colour that text stays readable on. */
@Composable
fun canvasColor(accent: Long): Color {
    val base = Color(accent)
    val target = if (isDarkScheme()) lerp(base, Color(0xFF0B0B0C), 0.70f) else lerp(base, Color.White, 0.58f)
    val color by animateColorAsState(target, tween(450), label = "canvasColor")
    return color
}
