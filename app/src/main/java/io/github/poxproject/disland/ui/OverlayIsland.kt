/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.poxproject.disland.data.AppShortcutProvider
import io.github.poxproject.disland.data.LaunchableApp
import io.github.poxproject.disland.model.IslandNotification
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun OverlayIsland(
    viewModel: IslandViewModel,
    statusBarHeight: Float,
    onOpenNotification: (IslandNotification) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenFloatingWindow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsState()
    val expanded by viewModel.expanded.collectAsState()
    val notifications by viewModel.visibleNotifications.collectAsState()
    val selectedIndex by viewModel.selectedIndex.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()
    val isInputActive by viewModel.isInputActive.collectAsState()
    val isFullWidthState by viewModel.isFullWidth.collectAsState()
    val context = LocalContext.current

    val isContentRedacted = isLocked && settings.lockScreenPrivacy == "AppIconOnly"
    val processedNotifications = remember(notifications, isContentRedacted) {
        if (isContentRedacted) {
            notifications.map { notif ->
                // AppIconOnly: hide text content for ALL modes (music titles, nav ETA,
                // timer labels all leak PII on lockscreen). Keep app identity + icon so
                // the pill remains useful. FullContent path below is untouched.
                notif.copy(
                    title = notif.appName,
                    text = "Contents hidden",
                    bigText = "Contents hidden",
                    messages = emptyList(),
                    picture = null,
                    largeIcon = null,
                    actionIntents = emptyList()
                )
            }
        } else {
            notifications
        }
    }

    val launcherVisible = expanded && notifications.isEmpty()
    // Null means "still loading". Reloaded every time the launcher opens, because the recent
    // apps change constantly; the previous list stays visible meanwhile.
    var launcherApps by remember { mutableStateOf<List<LaunchableApp>?>(null) }
    LaunchedEffect(settings.shortcutPackages, settings.showRecentApps, launcherVisible) {
        launcherApps = withContext(Dispatchers.IO) {
            AppShortcutProvider.shortcuts(
                context = context,
                selectedPackages = settings.shortcutPackages,
                includeRecent = settings.showRecentApps
            )
        }
    }

    IslandOverlayView(
        settings = settings,
        expanded = expanded,
        notifications = processedNotifications,
        selectedIndex = selectedIndex,
        launcherApps = launcherApps,
        onPageSelected = { index -> viewModel.setSelectedNotificationIndex(index) },
        onOpenNotification = onOpenNotification,
        onLaunchApp = onLaunchApp,
        onToggleExpanded = { viewModel.toggleExpanded() },
        onDismissNotification = { viewModel.dismissCurrentNotification() },
        onDismissAllNotifications = { viewModel.dismissAllNotifications() },
        onOpenFloatingWindow = onOpenFloatingWindow,
        statusBarHeight = statusBarHeight,
        isInputActive = isInputActive,
        onReplyStateChanged = { viewModel.setInputActive(it) },
        isFullWidth = isFullWidthState,
        onExpandedHeightChanged = { viewModel.updateExpandedHeight(it) },
        modifier = modifier
    )
}
