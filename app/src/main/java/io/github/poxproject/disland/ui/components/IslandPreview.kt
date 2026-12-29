/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.components

import io.github.poxproject.disland.ui.InAppIsland
import androidx.lifecycle.compose.LifecycleResumeEffect
import android.widget.Toast
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.poxproject.disland.R
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.ui.IslandOverlayView
import io.github.poxproject.disland.ui.DislandTheme

/** The settings the in-app island is drawn with: exactly where the overlay is, and never hidden. */
internal fun DislandSettings.onCanvas(): DislandSettings = copy(
    autoHidePill = false,
    hideWhenIdle = false
)

/**
 * The real island, drawn inside the app over the full canvas. Its size never depends on the
 * island, so opening a card does not move anything else on screen.
 */
@Composable
fun IslandPreview(
    settings: DislandSettings,
    notifications: List<IslandNotification>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        InAppIsland.isShown.value = true
        onPauseOrDispose { InAppIsland.isShown.value = false }
    }
    val canvasSettings = remember(settings) { settings.onCanvas() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // Same theme as the overlay window
        DislandTheme(darkTheme = true) {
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
