/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Home
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.agupta07505.smartisland.ui.components.StudioRowDivider
import com.agupta07505.smartisland.ui.components.StudioRow
import com.agupta07505.smartisland.ui.components.StudioGroupTitle
import com.agupta07505.smartisland.ui.components.StudioChip
import com.agupta07505.smartisland.ui.components.StudioCard
import com.agupta07505.smartisland.ui.components.NavItem
import com.agupta07505.smartisland.ui.components.IslandNavigationBar
import com.agupta07505.smartisland.ui.components.HomeStage
import com.agupta07505.smartisland.ui.components.DemoActivities
import com.agupta07505.smartisland.util.safeStartActivity
import com.agupta07505.smartisland.ui.components.IslandPreview
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.INotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.di.SmartIslandRepositories
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.ui.sections.AboutSection
import com.agupta07505.smartisland.ui.sections.AppShortcutsSection
import com.agupta07505.smartisland.ui.sections.CustomizationsSection
import com.agupta07505.smartisland.ui.sections.GesturesSection
import com.agupta07505.smartisland.ui.sections.NotificationHistorySection
import com.agupta07505.smartisland.ui.sections.NotificationsAndPrivacySection
import com.agupta07505.smartisland.ui.sections.PermissionsSection
import com.agupta07505.smartisland.ui.sections.PositionsSection
import com.agupta07505.smartisland.ui.sections.ProfilesSection
import com.agupta07505.smartisland.ui.sections.SupportSection
import com.agupta07505.smartisland.util.SystemServiceRecovery
import com.agupta07505.smartisland.util.runCatchingLogged
import kotlinx.coroutines.launch

private enum class StudioTab {
    Studio,
    Position,
    Settings
}

private enum class FeatureDetailSection {
    NotificationRules,
    AppShortcuts,
    NotificationHistory,
    ColorStudio,
    GesturesGuide,
    PermissionsCenter,
    AboutApp,
    SupportCommunity,
    ProfilesManager
}

@SuppressLint("BatteryLife")
@Composable
fun SmartIslandHomeScreen(
    repository: SmartIslandSettingsRepository? = null,
    notificationRepository: INotificationRepository? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val resolvedRepository = remember(repository, context) {
        repository ?: runCatching {
            SmartIslandRepositories.settingsRepository(context)
        }.getOrElse {
            SmartIslandSettingsRepository(context.applicationContext)
        }
    }
    val resolvedNotificationRepository = remember(notificationRepository, context) {
        notificationRepository ?: runCatching {
            SmartIslandRepositories.notificationRepository(context)
        }.getOrNull()
    }

    val settings by resolvedRepository.settings.collectAsStateWithLifecycle(initialValue = SmartIslandSettings.Default)
    val scope = rememberCoroutineScope()

    var showWelcomeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!resolvedRepository.isWelcomeDialogShown()) {
            showWelcomeDialog = true
        }
    }

    if (showWelcomeDialog) {
        WelcomeDialog(
            onDismiss = {
                showWelcomeDialog = false
                scope.launch { resolvedRepository.setWelcomeDialogShown(true) }
            },
            onStarClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/agupta07505/SmartIsland"))
                runCatching { context.startActivity(intent) }
            },
            onJoinCommunityClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://telegram.me/SmartIslandApp"))
                runCatching { context.startActivity(intent) }
            }
        )
    }

    var overlayGranted by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var notificationGranted by remember { mutableStateOf(isNotificationListenerEnabled(context)) }
    var batteryIgnored by remember { mutableStateOf(isBatteryOptimizationIgnored(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                overlayGranted = isAccessibilityServiceEnabled(context)
                notificationGranted = isNotificationListenerEnabled(context)
                batteryIgnored = isBatteryOptimizationIgnored(context)
                SystemServiceRecovery.requestRecovery(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedTab by rememberSaveable { mutableStateOf(StudioTab.Studio) }
    var activeDetailSection by rememberSaveable { mutableStateOf<FeatureDetailSection?>(null) }
    var transitionDirection by remember { mutableStateOf(1) } // 1 = forward, -1 = backward

    // Active preview mode for interactive live preview
    var previewMode by rememberSaveable { mutableStateOf(IslandMode.Music) }
    var previewRequest by remember { mutableStateOf(0) }
    val demoRepository = resolvedNotificationRepository ?: remember { SmartIslandNotificationRepository() }
    val allNotifications by demoRepository.notifications.collectAsStateWithLifecycle()
    val demoNotifications = remember(allNotifications) { allNotifications.filter { it.key.startsWith("demo_") } }
    // Shown until the first demo is started. Kept out of the shared repository so that opening
    // the app does not put a demo on the real island.
    var sampleNotifications by remember {
        mutableStateOf(SmartIslandNotificationRepository().apply { showDemo(IslandMode.Music) }.notifications.value)
    }

    // One scroll position per tab, kept while a detail screen is open
    val tabScrollStates = StudioTab.entries.associateWith { tab -> key(tab) { rememberScrollState() } }

    val canEnable = overlayGranted && notificationGranted && batteryIgnored

    BackHandler(enabled = activeDetailSection != null) {
        transitionDirection = -1
        activeDetailSection = null
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val openSection = { section: FeatureDetailSection ->
        transitionDirection = 1
        activeDetailSection = section
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = activeDetailSection,
            transitionSpec = {
                val direction = transitionDirection
                (slideInHorizontally { it * direction / 4 } + fadeIn())
                    .togetherWith(slideOutHorizontally { -it * direction / 4 } + fadeOut())
            },
            label = "ScreenTransition"
        ) { detailSection ->
            if (detailSection != null) {
                DetailScreenHost(
                    section = detailSection,
                    settings = settings,
                    repository = resolvedRepository,
                    overlayGranted = overlayGranted,
                    notificationGranted = notificationGranted,
                    batteryIgnored = batteryIgnored,
                    onBack = {
                        transitionDirection = -1
                        activeDetailSection = null
                    },
                    onRefreshPermissions = {
                        overlayGranted = isAccessibilityServiceEnabled(context)
                        notificationGranted = isNotificationListenerEnabled(context)
                        batteryIgnored = isBatteryOptimizationIgnored(context)
                    }
                )
            } else {
                // Leaves room for the floating navigation bar
                val bottomPadding = navInset + 64.dp + 12.dp + 28.dp
                when (selectedTab) {
                    StudioTab.Studio -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(tabScrollStates.getValue(selectedTab))
                            .padding(bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(28.dp)
                    ) {
                        val allowed = listOf(overlayGranted, notificationGranted, batteryIgnored)
                        HomeStage(
                            mode = previewMode,
                            title = stringResource(
                                when {
                                    settings.enabled && canEnable -> R.string.home_on
                                    canEnable -> R.string.home_off
                                    else -> R.string.home_setup
                                }
                            ),
                            subtitle = when {
                                !canEnable -> stringResource(R.string.home_setup_desc, allowed.count { it }, allowed.size)
                                settings.enabled -> stringResource(R.string.home_on_desc)
                                else -> stringResource(R.string.home_off_desc)
                            },
                            enabled = settings.enabled,
                            canEnable = canEnable,
                            onEnabledChange = { turnOn ->
                                if (turnOn) SystemServiceRecovery.requestRecovery(context)
                                scope.launch { resolvedRepository.setEnabled(turnOn) }
                            },
                            onSetupClick = { openSection(FeatureDetailSection.PermissionsCenter) }
                        ) {
                            IslandPreview(
                                settings = settings,
                                notifications = demoNotifications.ifEmpty { sampleNotifications },
                                expandRequest = previewRequest,
                                topInset = topInset,
                                onDismiss = { notification ->
                                    demoRepository.removeNotification(notification.key)
                                    if (demoNotifications.isEmpty()) sampleNotifications = emptyList()
                                },
                                onDismissAll = {
                                    demoRepository.clearTestNotifications()
                                    sampleNotifications = emptyList()
                                }
                            )
                        }

                        ActivityPicker(
                            selected = previewMode,
                            onSelect = { mode ->
                                previewMode = mode
                                demoRepository.showDemo(mode)
                                previewRequest++
                            },
                            onClear = {
                                demoRepository.clearTestNotifications()
                                Toast.makeText(context, context.getString(R.string.toast_cleared_test_notifications), Toast.LENGTH_SHORT).show()
                            }
                        )

                        if (!canEnable) {
                            PermissionChecklist(
                                overlayGranted = overlayGranted,
                                notificationGranted = notificationGranted,
                                batteryIgnored = batteryIgnored,
                                onOpen = { openSection(FeatureDetailSection.PermissionsCenter) }
                            )
                        }
                    }

                    StudioTab.Position -> PositionsSection(
                        settings = settings,
                        repository = resolvedRepository,
                        scrollState = tabScrollStates.getValue(selectedTab),
                        topInset = topInset,
                        bottomPadding = bottomPadding,
                        onNavigateToProfiles = { openSection(FeatureDetailSection.ProfilesManager) }
                    )

                    StudioTab.Settings -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(tabScrollStates.getValue(selectedTab))
                            .padding(start = 16.dp, end = 16.dp, top = topInset + 32.dp, bottom = bottomPadding)
                    ) {
                        SettingsOverview(settings = settings, canEnable = canEnable, onNavigateTo = openSection)
                    }
                }
            }
        }

        if (activeDetailSection == null) {
            IslandNavigationBar(
                items = listOf(
                    NavItem(stringResource(R.string.tab_studio), Icons.Rounded.Home),
                    NavItem(stringResource(R.string.tab_position), Icons.Rounded.Tune),
                    NavItem(stringResource(R.string.tab_settings), Icons.Rounded.Settings)
                ),
                selectedIndex = selectedTab.ordinal,
                onSelect = { selectedTab = StudioTab.entries[it] },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navInset + 12.dp)
            )
        }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityPicker(
    selected: IslandMode,
    onSelect: (IslandMode) -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_try_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
                    .semantics { heading() }
            )
            TextButton(onClick = onClear) { Text(stringResource(R.string.island_preview_clear)) }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DemoActivities.forEach { activity ->
                StudioChip(
                    label = stringResource(activity.label),
                    icon = activity.icon,
                    selected = activity.mode == selected,
                    containerColor = MaterialTheme.colorScheme.surface,
                    onClick = { onSelect(activity.mode) }
                )
            }
        }
    }
}

@Composable
private fun PermissionChecklist(
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    batteryIgnored: Boolean,
    onOpen: () -> Unit
) {
    val rows = listOf(
        stringResource(R.string.perm_accessibility_title) to overlayGranted,
        stringResource(R.string.perm_notification_title) to notificationGranted,
        stringResource(R.string.perm_battery_title) to batteryIgnored
    )
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.home_permissions_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier
                .padding(start = 8.dp)
                .semantics { heading() }
        )
        StudioCard {
            rows.forEachIndexed { index, (title, granted) ->
                if (index > 0) StudioRowDivider()
                StudioRow(
                    title = title,
                    icon = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    value = stringResource(if (granted) R.string.perm_status_granted else R.string.perm_status_action_required),
                    valueColor = if (granted) StatusColors.positive else StatusColors.warning,
                    onClick = onOpen
                )
            }
        }
    }
}

@Composable
private fun SettingsOverview(
    settings: SmartIslandSettings,
    canEnable: Boolean,
    onNavigateTo: (FeatureDetailSection) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier
                .padding(start = 8.dp, bottom = 8.dp)
                .semantics { heading() }
        )

        StudioGroupTitle(stringResource(R.string.category_behaviors_launcher))
        StudioCard {
            StudioRow(
                title = stringResource(R.string.card_notifications_privacy_title),
                icon = Icons.Rounded.Notifications,
                value = stringResource(
                    if (settings.showOnLockScreen) R.string.card_notifications_privacy_status_lock
                    else R.string.card_notifications_privacy_status_standard
                ),
                onClick = { onNavigateTo(FeatureDetailSection.NotificationRules) }
            )
            StudioRowDivider()
            StudioRow(
                title = stringResource(R.string.card_app_shortcuts_title),
                icon = Icons.Rounded.Apps,
                value = stringResource(R.string.card_app_shortcuts_status, settings.shortcutPackages.size),
                onClick = { onNavigateTo(FeatureDetailSection.AppShortcuts) }
            )
            StudioRowDivider()
            StudioRow(
                title = stringResource(R.string.card_notification_history_title),
                icon = Icons.Rounded.History,
                value = stringResource(
                    if (settings.enableNotificationHistory) R.string.card_notification_history_status_active
                    else R.string.card_notification_history_status_disabled
                ),
                onClick = { onNavigateTo(FeatureDetailSection.NotificationHistory) }
            )
        }

        StudioGroupTitle(stringResource(R.string.category_appearance_controls))
        StudioCard {
            StudioRow(
                title = stringResource(R.string.card_profiles_title),
                icon = Icons.Rounded.Bookmarks,
                onClick = { onNavigateTo(FeatureDetailSection.ProfilesManager) }
            )
            StudioRowDivider()
            StudioRow(
                title = stringResource(R.string.card_color_studio_title),
                icon = Icons.Rounded.Palette,
                value = stringResource(R.string.card_color_studio_status, (settings.opacity * 100).toInt()),
                onClick = { onNavigateTo(FeatureDetailSection.ColorStudio) }
            )
            StudioRowDivider()
            StudioRow(
                title = stringResource(R.string.card_gestures_guide_title),
                icon = Icons.Rounded.Gesture,
                onClick = { onNavigateTo(FeatureDetailSection.GesturesGuide) }
            )
        }

        StudioGroupTitle(stringResource(R.string.category_system_core))
        StudioCard {
            StudioRow(
                title = stringResource(R.string.card_permissions_setup_title),
                icon = Icons.Rounded.Shield,
                value = stringResource(
                    if (canEnable) R.string.card_permissions_setup_status_all else R.string.status_action_required
                ),
                valueColor = if (canEnable) StatusColors.positive else StatusColors.warning,
                onClick = { onNavigateTo(FeatureDetailSection.PermissionsCenter) }
            )
            StudioRowDivider()
            StudioRow(
                title = stringResource(R.string.card_about_app_title),
                icon = Icons.Rounded.Info,
                value = "v${com.agupta07505.smartisland.BuildConfig.VERSION_NAME}",
                onClick = { onNavigateTo(FeatureDetailSection.AboutApp) }
            )
            StudioRowDivider()
            StudioRow(
                title = stringResource(R.string.card_support_requests_title),
                icon = Icons.Rounded.People,
                onClick = { onNavigateTo(FeatureDetailSection.SupportCommunity) }
            )
        }

        Text(
            text = stringResource(R.string.made_by),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )
    }
}

@SuppressLint("BatteryLife")
@Composable
private fun DetailScreenHost(
    section: FeatureDetailSection,
    settings: SmartIslandSettings,
    repository: SmartIslandSettingsRepository,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    batteryIgnored: Boolean,
    onBack: () -> Unit,
    onRefreshPermissions: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isScrollableParent = section != FeatureDetailSection.NotificationHistory
    val scrollModifier = if (isScrollableParent) Modifier.verticalScroll(rememberScrollState()) else Modifier

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(scrollModifier)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 12.dp,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                    if (isScrollableParent) 28.dp else 12.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back)
                )
            }
            val title = when (section) {
                FeatureDetailSection.NotificationRules -> stringResource(R.string.card_notifications_privacy_title)
                FeatureDetailSection.AppShortcuts -> stringResource(R.string.card_app_shortcuts_title)
                FeatureDetailSection.NotificationHistory -> stringResource(R.string.card_notification_history_title)
                FeatureDetailSection.ColorStudio -> stringResource(R.string.card_color_studio_title)
                FeatureDetailSection.GesturesGuide -> stringResource(R.string.card_gestures_guide_title)
                FeatureDetailSection.PermissionsCenter -> stringResource(R.string.card_permissions_setup_title)
                FeatureDetailSection.AboutApp -> stringResource(R.string.card_about_app_title)
                FeatureDetailSection.SupportCommunity -> stringResource(R.string.card_support_requests_title)
                FeatureDetailSection.ProfilesManager -> stringResource(R.string.card_profiles_title)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier
                    .padding(start = 8.dp, bottom = 4.dp)
                    .semantics { heading() }
            )
        }

        when (section) {
            FeatureDetailSection.NotificationRules -> {
                NotificationsAndPrivacySection(settings = settings, repository = repository)
            }
            FeatureDetailSection.AppShortcuts -> {
                AppShortcutsSection(settings = settings, repository = repository)
            }
            FeatureDetailSection.NotificationHistory -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    NotificationHistorySection(settings = settings, repository = repository)
                }
            }
            FeatureDetailSection.ColorStudio -> {
                CustomizationsSection(settings = settings, repository = repository)
            }
            FeatureDetailSection.GesturesGuide -> {
                GesturesSection()
            }
            FeatureDetailSection.PermissionsCenter -> {
                PermissionsSection(
                    overlayGranted = overlayGranted,
                    notificationGranted = notificationGranted,
                    batteryIgnored = batteryIgnored,
                    onOverlayClick = {
                        context.safeStartActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onNotificationClick = {
                        val detailIntent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS").apply {
                            val component = ComponentName(context, com.agupta07505.smartisland.service.SmartIslandNotificationListenerService::class.java)
                            putExtra("android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME", component.flattenToString())
                        }
                        context.safeStartActivity(
                            detailIntent,
                            fallbackIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        )
                    },
                    onBatteryClick = {
                        context.safeStartActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                .setData(Uri.parse("package:${context.packageName}")),
                            fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        )
                    },
                    onRefreshPermissions = onRefreshPermissions
                )
            }
            FeatureDetailSection.AboutApp -> {
                AboutSection(settings = settings, repository = repository)
            }
            FeatureDetailSection.SupportCommunity -> {
                SupportSection()
            }
            FeatureDetailSection.ProfilesManager -> {
                ProfilesSection(repository = repository, settings = settings)
            }
        }
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    )
    return enabled?.split(":")?.any {
        ComponentName.unflattenFromString(it)?.packageName == context.packageName
    } == true
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expectedComponentName = ComponentName(context, com.agupta07505.smartisland.service.SmartIslandOverlayService::class.java)
    val enabledServicesSetting = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val colonSplitter = android.text.TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServicesSetting)
    while (colonSplitter.hasNext()) {
        val componentNameString = colonSplitter.next()
        val enabledService = ComponentName.unflattenFromString(componentNameString)
        if (enabledService != null && enabledService == expectedComponentName) {
            return true
        }
    }
    return false
}

private fun isBatteryOptimizationIgnored(context: Context): Boolean {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return true
    val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
    return pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
}

@Composable
private fun WelcomeDialog(
    onDismiss: () -> Unit,
    onStarClick: () -> Unit,
    onJoinCommunityClick: () -> Unit
) {
    val context = LocalContext.current
    val appIcon = remember(context) {
        runCatchingLogged("WelcomeDialog", "Failed to get app icon") {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 144
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 144
            val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StudioCard(modifier = Modifier.fillMaxWidth(0.9f)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = "Smart Island Logo",
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(18.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("SI", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Text(
                    text = stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.welcome_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onStarClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GithubIcon(tint = MaterialTheme.colorScheme.onSecondary)
                        Text(
                            stringResource(R.string.star_on_github),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }

                OutlinedButton(
                    onClick = onJoinCommunityClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            stringResource(R.string.join_telegram),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                ElevatedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.btn_get_started), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun GithubIcon(tint: Color = Color.Black) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val scaleX = size.width / 24f
        val scaleY = size.height / 24f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(12f * scaleX, 2f * scaleY)
            cubicTo(6.477f * scaleX, 2f * scaleY, 2f * scaleX, 6.477f * scaleX, 2f * scaleX, 12f * scaleY)
            cubicTo(2f * scaleX, 16.42f * scaleY, 4.865f * scaleX, 20.166f * scaleY, 8.839f * scaleX, 21.489f * scaleY)
            cubicTo(9.339f * scaleX, 21.581f * scaleY, 9.521f * scaleX, 21.272f * scaleY, 9.521f * scaleX, 21.007f * scaleY)
            cubicTo(9.521f * scaleX, 20.77f * scaleY, 9.513f * scaleX, 20.141f * scaleY, 9.508f * scaleX, 19.307f * scaleY)
            cubicTo(6.726f * scaleX, 19.91f * scaleY, 6.139f * scaleX, 17.97f * scaleY, 6.139f * scaleX, 17.97f * scaleY)
            cubicTo(5.685f * scaleX, 16.814f * scaleY, 5.029f * scaleX, 16.506f * scaleY, 5.029f * scaleX, 16.506f * scaleY)
            cubicTo(4.121f * scaleX, 15.886f * scaleY, 5.098f * scaleX, 15.898f * scaleY, 5.098f * scaleX, 15.898f * scaleY)
            cubicTo(6.101f * scaleX, 15.968f * scaleY, 6.629f * scaleX, 16.928f * scaleY, 6.629f * scaleX, 16.928f * scaleY)
            cubicTo(7.521f * scaleX, 18.457f * scaleY, 8.97f * scaleX, 18.015f * scaleY, 9.539f * scaleX, 17.759f * scaleY)
            cubicTo(9.631f * scaleX, 17.113f * scaleY, 9.889f * scaleX, 16.673f * scaleY, 10.175f * scaleX, 16.423f * scaleY)
            cubicTo(7.955f * scaleX, 16.17f * scaleY, 5.62f * scaleX, 15.313f * scaleY, 5.62f * scaleX, 11.48f * scaleY)
            cubicTo(5.62f * scaleX, 10.389f * scaleY, 6.01f * scaleX, 9.496f * scaleY, 6.649f * scaleX, 8.797f * scaleY)
            cubicTo(6.546f * scaleX, 8.544f * scaleY, 6.203f * scaleX, 7.527f * scaleY, 6.747f * scaleX, 6.15f * scaleY)
            cubicTo(6.747f * scaleX, 6.15f * scaleY, 7.587f * scaleX, 5.881f * scaleY, 9.497f * scaleX, 7.175f * scaleY)
            cubicTo(10.295f * scaleX, 6.953f * scaleY, 11.15f * scaleX, 6.842f * scaleY, 12f * scaleX, 6.838f * scaleY)
            cubicTo(12.85f * scaleX, 6.842f * scaleY, 13.705f * scaleX, 6.953f * scaleY, 14.503f * scaleX, 7.175f * scaleY)
            cubicTo(16.413f * scaleX, 5.881f * scaleY, 17.253f * scaleX, 6.15f * scaleY, 17.253f * scaleX, 6.15f * scaleY)
            cubicTo(17.797f * scaleX, 7.527f * scaleY, 17.454f * scaleX, 8.544f * scaleY, 17.351f * scaleX, 8.797f * scaleY)
            cubicTo(17.99f * scaleX, 9.496f * scaleY, 18.38f * scaleX, 10.389f * scaleY, 18.38f * scaleX, 11.48f * scaleY)
            cubicTo(18.38f * scaleX, 15.323f * scaleY, 16.041f * scaleX, 16.168f * scaleY, 13.813f * scaleX, 16.415f * scaleY)
            cubicTo(14.172f * scaleX, 16.724f * scaleY, 14.491f * scaleX, 17.334f * scaleY, 14.491f * scaleX, 18.267f * scaleY)
            cubicTo(14.491f * scaleX, 19.603f * scaleY, 14.479f * scaleX, 20.682f * scaleY, 14.479f * scaleX, 21.01f * scaleY)
            cubicTo(14.479f * scaleX, 21.277f * scaleY, 14.659f * scaleX, 21.589f * scaleY, 15.167f * scaleX, 21.489f * scaleY)
            cubicTo(19.141f * scaleX, 20.16f * scaleY, 22f * scaleX, 12f * scaleY, 22f * scaleX, 12f * scaleY)
            cubicTo(22f * scaleX, 6.477f * scaleY, 17.523f * scaleY, 2f * scaleY, 12f * scaleY, 2f * scaleY)
            close()
        }
        drawPath(path, color = tint)
    }
}

@Preview(showBackground = true, name = "Light Mode")
@Composable
fun SmartIslandHomeScreenLightPreview() {
    SmartIslandTheme(darkTheme = false) {
        SmartIslandHomeScreen()
    }
}

@Preview(showBackground = true, name = "Dark Mode")
@Composable
fun SmartIslandHomeScreenDarkPreview() {
    SmartIslandTheme(darkTheme = true) {
        SmartIslandHomeScreen()
    }
}
