/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.ui.isDarkScheme

/** An activity that can be tried out from the home screen. */
class DemoActivity(val mode: IslandMode, val label: Int, val icon: ImageVector, val color: Color)

val DemoActivities = listOf(
    DemoActivity(IslandMode.Music, R.string.mode_music_player, Icons.Rounded.MusicNote, Color(0xFFFF4F81)),
    DemoActivity(IslandMode.IncomingCall, R.string.mode_incoming_call, Icons.Rounded.Call, Color(0xFF1FB85A)),
    DemoActivity(IslandMode.Notification, R.string.mode_notification, Icons.Rounded.Notifications, Color(0xFF2F7BFF)),
    DemoActivity(IslandMode.Battery, R.string.mode_battery_charge, Icons.Rounded.BatteryChargingFull, Color(0xFF63C132)),
    DemoActivity(IslandMode.LiveActivity, R.string.mode_live_activity, Icons.Rounded.DirectionsCar, Color(0xFF12A5D8)),
    DemoActivity(IslandMode.Navigation, R.string.mode_turn_navigation, Icons.Rounded.Explore, Color(0xFF00A88F)),
    DemoActivity(IslandMode.DownloadUpload, R.string.mode_file_transfer, Icons.Rounded.FileDownload, Color(0xFF00AFC4)),
    DemoActivity(IslandMode.Hotspot, R.string.mode_hotspot_share, Icons.Rounded.WifiTethering, Color(0xFFFF8A1F)),
    DemoActivity(IslandMode.Bluetooth, R.string.mode_bluetooth, Icons.Rounded.BluetoothConnected, Color(0xFF4B6BFF)),
    DemoActivity(IslandMode.Flashlight, R.string.mode_flashlight, Icons.Rounded.FlashlightOn, Color(0xFFFFC21A)),
    DemoActivity(IslandMode.ScreenRecording, R.string.mode_screen_recording, Icons.Rounded.Videocam, Color(0xFFF0443A)),
    DemoActivity(IslandMode.Timer, R.string.mode_timer, Icons.Rounded.HourglassBottom, Color(0xFFFFA51F)),
    DemoActivity(IslandMode.Stopwatch, R.string.mode_stopwatch, Icons.Rounded.Timer, Color(0xFF14B8C4))
)

/** Background behind the previewed island: the colour of the activity it is showing. */
@Composable
fun stageColor(mode: IslandMode): Color {
    val base = DemoActivities.firstOrNull { it.mode == mode }?.color ?: MaterialTheme.colorScheme.outline
    val target = if (isDarkScheme()) lerp(base, Color(0xFF0B0B0C), 0.66f) else lerp(base, Color.White, 0.58f)
    val color by animateColorAsState(target, tween(450), label = "stageColor")
    return color
}

val StageShape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)

/** Top of the home screen: the live island, and whether it is running. */
@Composable
fun HomeStage(
    mode: IslandMode,
    title: String,
    subtitle: String,
    enabled: Boolean,
    canEnable: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onSetupClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(StageShape)
            .background(stageColor(mode))
    ) {
        preview()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f)
                )
            }
            if (canEnable || enabled) {
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        uncheckedTrackColor = Color.Transparent,
                        uncheckedBorderColor = MaterialTheme.colorScheme.onBackground,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .semantics { contentDescription = title }
                )
            }
        }
        if (!canEnable) {
            Button(
                onClick = onSetupClick,
                shape = CircleShape,
                contentPadding = ButtonDefaults.ContentPadding,
                modifier = Modifier
                    .padding(start = 24.dp, end = 24.dp, bottom = 28.dp)
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(stringResource(R.string.home_setup_button), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

class NavItem(val label: String, val icon: ImageVector)

/** Bottom navigation shaped like the island; the open tab is the part that is "expanded". */
@Composable
fun IslandNavigationBar(
    items: List<NavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val bar = if (isDarkScheme()) Color(0xFF2C2C31) else Color(0xFF0B0B0C)
    Row(
        modifier = modifier
            .widthIn(max = 420.dp)
            .clip(CircleShape)
            .background(bar)
            .padding(6.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            Row(
                modifier = Modifier
                    // Only the open tab shrinks, so the others stay reachable with long labels
                    .then(if (selected) Modifier.weight(1f, fill = false) else Modifier)
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label.takeUnless { selected },
                    tint = if (selected) Color(0xFF0B0B0C) else Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
                if (selected) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF0B0B0C),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
