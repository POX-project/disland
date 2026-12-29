/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.components

import androidx.compose.ui.unit.Dp
import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.ui.IslandGeometry
import com.agupta07505.smartisland.ui.IslandOverlayView
import com.agupta07505.smartisland.ui.SmartIslandTheme

/**
 * The real island drawn inside the app, so settings and demo cards can be tried before the
 * overlay permission is granted.
 *
 * @param expandRequest changes whenever the preview should open by itself; 0 keeps it collapsed.
 */
@Composable
fun IslandPreview(
    settings: SmartIslandSettings,
    notifications: List<IslandNotification>,
    onDismiss: (IslandNotification) -> Unit,
    onDismissAll: () -> Unit,
    modifier: Modifier = Modifier,
    expandRequest: Int = 0,
    /** Height of the status bar when the preview reaches the top of the screen. */
    topInset: Dp = 0.dp
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var cardHeight by remember { mutableFloatStateOf(0f) }
    var handledRequest by remember { mutableIntStateOf(expandRequest) }

    LaunchedEffect(expandRequest) {
        if (expandRequest != handledRequest) {
            handledRequest = expandRequest
            selectedKey = notifications.lastOrNull()?.key
            expanded = true
        }
    }

    val previewSettings = remember(settings, topInset) {
        settings.copy(
            yOffset = topInset.value + settings.yOffset.coerceAtLeast(0f),
            expandedTopMargin = topInset.value + settings.expandedTopMargin,
            autoHidePill = false,
            hideWhenIdle = false
        )
    }
    val selectedIndex = notifications.indexOfFirst { it.key == selectedKey }
        .takeIf { it >= 0 } ?: notifications.lastIndex.coerceAtLeast(0)
    val collapsedSpace = previewSettings.yOffset + settings.height + BOTTOM_SPACE
    val companionSpace = if (IslandGeometry.hasCompanion(settings, notifications.size)) settings.height + 12f else 0f
    val previewHeight by animateDpAsState(
        targetValue = (if (expanded) previewSettings.expandedTopMargin + cardHeight + companionSpace + BOTTOM_SPACE else collapsedSpace).dp,
        label = "previewHeight"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(previewHeight)
    ) {
        // Same theme as the overlay window
        SmartIslandTheme(darkTheme = true) {
            IslandOverlayView(
                settings = previewSettings,
                expanded = expanded,
                notifications = notifications,
                selectedIndex = selectedIndex,
                launcherApps = emptyList(),
                onPageSelected = { index -> selectedKey = notifications.getOrNull(index)?.key },
                onOpenNotification = { notification ->
                    Toast.makeText(context, context.getString(R.string.island_demo_action, notification.appName), Toast.LENGTH_SHORT).show()
                    expanded = false
                },
                onLaunchApp = {},
                onToggleExpanded = { expanded = !expanded },
                onDismissNotification = {
                    notifications.getOrNull(selectedIndex)?.let(onDismiss)
                    expanded = false
                },
                onDismissAllNotifications = {
                    onDismissAll()
                    expanded = false
                },
                onOpenFloatingWindow = { expanded = false },
                statusBarHeight = 0f,
                onExpandedHeightChanged = { cardHeight = it },
                containerWidth = maxWidth
            )
        }
    }
}

private const val BOTTOM_SPACE = 12f
