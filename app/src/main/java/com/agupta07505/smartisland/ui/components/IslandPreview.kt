/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.ui.IslandOverlayView
import com.agupta07505.smartisland.ui.SmartIslandTheme

/**
 * The settings the in-app island is drawn with: below the status bar and never hidden.
 */
internal fun SmartIslandSettings.onCanvas(topInset: Dp): SmartIslandSettings = copy(
    yOffset = (topInset.value + yOffset).coerceAtLeast(0f),
    expandedTopMargin = topInset.value + expandedTopMargin,
    autoHidePill = false,
    hideWhenIdle = false
)

/**
 * The real island, drawn inside the app over the full canvas. Its size never depends on the
 * island, so opening a card does not move anything else on screen.
 */
@Composable
fun IslandPreview(
    settings: SmartIslandSettings,
    notifications: List<IslandNotification>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    topInset: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val canvasSettings = remember(settings, topInset) { settings.onCanvas(topInset) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Same theme as the overlay window
        SmartIslandTheme(darkTheme = true) {
            IslandOverlayView(
                settings = canvasSettings,
                expanded = expanded,
                notifications = notifications,
                selectedIndex = 0,
                launcherApps = emptyList(),
                onPageSelected = {},
                onOpenNotification = { notification ->
                    Toast.makeText(context, context.getString(R.string.island_demo_action, notification.appName), Toast.LENGTH_SHORT).show()
                    onExpandedChange(false)
                },
                onLaunchApp = {},
                onToggleExpanded = { onExpandedChange(!expanded) },
                onDismissNotification = { onExpandedChange(false) },
                onDismissAllNotifications = { onExpandedChange(false) },
                onOpenFloatingWindow = { onExpandedChange(false) },
                statusBarHeight = 0f,
                containerWidth = maxWidth
            )
        }
    }
}
