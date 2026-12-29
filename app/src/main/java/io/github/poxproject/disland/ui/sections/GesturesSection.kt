/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.sections

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.poxproject.disland.R
import io.github.poxproject.disland.ui.components.StudioCard
import io.github.poxproject.disland.ui.components.StudioRowDivider

private class GestureGuide(
    val title: String,
    val result: String,
    val icon: ImageVector,
    val overview: String,
    val steps: List<String>,
    val proTip: String
)

/** What each gesture does; tapping one opens its instructions in place. */
@Composable
fun GesturesSection() {
    var openIndex by rememberSaveable { mutableIntStateOf(0) }
    val guides = listOf(
        GestureGuide(
                title = stringResource(R.string.gesture_1_tap_title),
                result = stringResource(R.string.gesture_1_tap_sub),
                icon = Icons.Rounded.TouchApp,
                overview = stringResource(R.string.gesture_1_tap_desc),
                steps = listOf(
                    "Touch Position: Tap once anywhere on the black collapsed island pill at the top of your screen.",
                    "Finger Motion: Tap cleanly without dragging or swiping.",
                    "Visual Response: The pill smoothly expands into the full card showing notification details, action buttons, and media scrubber.",
                    "To Collapse Back: Touch anywhere outside the card, tap an empty area of it, swipe it up, or wait 5 seconds. A touch outside also reaches the app you are using."
                ),
                proTip = "When 'Hide when idle' is enabled, tapping the camera cutout region still awakens the pill and opens your favorite app shortcuts."
            ),
GestureGuide(
                title = stringResource(R.string.gesture_2_swipe_up_title),
                result = stringResource(R.string.gesture_2_swipe_up_sub),
                icon = Icons.Rounded.ArrowUpward,
                overview = stringResource(R.string.gesture_2_swipe_up_desc),
                steps = listOf(
                    "Touch Position: Touch anywhere on the expanded card.",
                    "Finger Motion: Quickly flick or swipe your finger upward toward the top bezel of your device.",
                    "Release: Let go once the card has clearly moved up with your finger.",
                    "Visual Response: The card shrinks back into the pill. The notification stays on the island, so you can open it again."
                ),
                proTip = "To remove the notification instead, use its Dismiss button or swipe the collapsed pill sideways."
            ),
GestureGuide(
                title = stringResource(R.string.gesture_3_hold_swipe_up_title),
                result = stringResource(R.string.gesture_3_hold_swipe_up_sub),
                icon = Icons.Rounded.DeleteSweep,
                overview = stringResource(R.string.gesture_3_hold_swipe_up_desc),
                steps = listOf(
                    "Touch Position: Touch and hold the pill, or an empty area of the expanded card.",
                    "Hold Duration: Keep your finger down for 300ms until you feel a distinct haptic vibration pulse.",
                    "Finger Motion: As soon as you feel the vibration, immediately swipe your finger upward toward the top of the screen and release.",
                    "Visual Response: All pending notifications in the stack are dismissed simultaneously, and the island collapses cleanly."
                ),
                proTip = "The haptic vibration confirms that 'Clear All' mode is engaged. Swiping up before the vibration only collapses the card."
            ),
GestureGuide(
                title = stringResource(R.string.gesture_4_swipe_down_title),
                result = stringResource(R.string.gesture_4_swipe_down_sub),
                icon = Icons.Rounded.ArrowDownward,
                overview = stringResource(R.string.gesture_4_swipe_down_desc),
                steps = listOf(
                    "Touch Position: Touch the expanded notification card.",
                    "Finger Motion: Drag or swipe downward toward the center of your screen.",
                    "Release: Let go once the card has clearly moved down with your finger.",
                    "Visual Response: Disland triggers a freeform floating window for the target application over your current app."
                ),
                proTip = "Freeform floating window mode works best when Shizuku service is running or on Android ROMs with native freeform multi-window enabled."
            ),
GestureGuide(
                title = stringResource(R.string.gesture_5_swipe_horizontal_title),
                result = stringResource(R.string.gesture_5_swipe_horizontal_sub),
                icon = Icons.Rounded.Swipe,
                overview = stringResource(R.string.gesture_5_swipe_horizontal_desc),
                steps = listOf(
                    "Switch Cards: With 2 or more notifications, expand the island and swipe the card LEFT for the next one or RIGHT for the previous one.",
                    "Dismiss: Swipe the collapsed pill LEFT or RIGHT until it slides away to dismiss the notification it shows.",
                    "Visual Response: Cards snap into place; a dismissed pill slides off and the next notification takes over."
                ),
                proTip = "Let go early and the pill springs back without dismissing anything."
            )
    )

    StudioCard {
        guides.forEachIndexed { index, guide ->
            if (index > 0) StudioRowDivider()
            GestureRow(
                guide = guide,
                open = index == openIndex,
                onToggle = { openIndex = if (index == openIndex) -1 else index }
            )
        }
    }
}

@Composable
private fun GestureRow(guide: GestureGuide, open: Boolean, onToggle: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(guide.icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                Text(guide.result, style = MaterialTheme.typography.titleMedium)
                Text(guide.title, style = MaterialTheme.typography.bodySmall, color = muted)
            }
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = muted,
                modifier = Modifier.rotate(if (open) 180f else 0f)
            )
        }
        AnimatedVisibility(visible = open) {
            Column(
                modifier = Modifier.padding(start = 60.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(guide.overview, style = MaterialTheme.typography.bodyMedium)
                guide.steps.forEachIndexed { index, step ->
                    Row {
                        Text("${index + 1}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(24.dp))
                        Text(step, style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                }
                Text(guide.proTip, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
