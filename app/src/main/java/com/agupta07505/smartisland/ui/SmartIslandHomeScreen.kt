/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import com.agupta07505.smartisland.service.SmartIslandOverlayService
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.agupta07505.smartisland.data.SmartIslandNotificationRepository
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
import com.agupta07505.smartisland.di.SmartIslandRepositories
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.model.IslandNotification
import com.agupta07505.smartisland.ui.canvas.CanvasHome
import com.agupta07505.smartisland.ui.canvas.EditTool
import com.agupta07505.smartisland.ui.canvas.EditorActions
import com.agupta07505.smartisland.ui.canvas.EditorPanel
import com.agupta07505.smartisland.ui.canvas.IslandHandles
import com.agupta07505.smartisland.ui.canvas.IslandStatus
import com.agupta07505.smartisland.ui.canvas.SettingsGrid
import com.agupta07505.smartisland.ui.canvas.SettingsTile
import com.agupta07505.smartisland.ui.canvas.SoftPill
import com.agupta07505.smartisland.ui.canvas.savePlace
import com.agupta07505.smartisland.ui.components.IslandDraft
import com.agupta07505.smartisland.ui.components.IslandPreview
import com.agupta07505.smartisland.ui.components.StudioCard
import com.agupta07505.smartisland.ui.components.accentOf
import com.agupta07505.smartisland.ui.components.canvasColor
import com.agupta07505.smartisland.ui.components.resetAccents
import com.agupta07505.smartisland.ui.components.setAccent
import com.agupta07505.smartisland.ui.components.withAccent
import com.agupta07505.smartisland.ui.sections.AboutSection
import com.agupta07505.smartisland.ui.sections.AppShortcutsSection
import com.agupta07505.smartisland.ui.sections.GesturesSection
import com.agupta07505.smartisland.ui.sections.NotificationHistorySection
import com.agupta07505.smartisland.ui.sections.NotificationsAndPrivacySection
import com.agupta07505.smartisland.ui.sections.PermissionsSection
import com.agupta07505.smartisland.ui.sections.ProfilesSection
import com.agupta07505.smartisland.ui.sections.SupportSection
import com.agupta07505.smartisland.util.SystemServiceRecovery
import com.agupta07505.smartisland.util.runCatchingLogged
import com.agupta07505.smartisland.util.safeStartActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class FeatureDetailSection {
    NotificationRules,
    AppShortcuts,
    NotificationHistory,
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

    val stored by resolvedRepository.settings.collectAsStateWithLifecycle(initialValue = null)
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

    // Drawing defaults first made the island jump to its real place a moment after launch
    val settings = stored
    if (settings == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    val draft = remember { IslandDraft(settings, resolvedRepository, scope) }
    LaunchedEffect(settings) { draft.onStored(settings) }

    var editing by rememberSaveable { mutableStateOf(false) }
    var tool by rememberSaveable { mutableStateOf(EditTool.Place) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<FeatureDetailSection?>(null) }
    // Opened straight from the canvas: back returns there, not to the settings overview
    var detailIsDirect by rememberSaveable { mutableStateOf(false) }
    val sheetState = remember { MutableTransitionState(settingsOpen) }
    sheetState.targetState = settingsOpen

    var requestedMode by rememberSaveable { mutableStateOf(IslandMode.Music) }
    var shownMode by rememberSaveable { mutableStateOf(IslandMode.Music) }
    var expanded by remember { mutableStateOf(false) }
    var playRequest by remember { mutableStateOf(0) }
    // An activity was picked: the app plays it, and gives way to the real island once it is closed
    var trying by rememberSaveable { mutableStateOf(false) }

    val sharedNotifications = resolvedNotificationRepository ?: remember { SmartIslandNotificationRepository() }
    val allNotifications by sharedNotifications.notifications.collectAsStateWithLifecycle()
    val shownOnScreen = allNotifications.any { it.key.startsWith("demo_") }
    val hasTemplate by resolvedRepository.hasSavedTemplate.collectAsStateWithLifecycle(initialValue = false)

    // Close, change, open: the way the island itself moves from one activity to the next
    LaunchedEffect(requestedMode) {
        if (requestedMode != shownMode) {
            if (expanded) {
                expanded = false
                delay(CLOSE_MS)
            }
            shownMode = requestedMode
            delay(SWAP_MS)
            expanded = !editing || tool == EditTool.Card
        }
    }
    LaunchedEffect(editing, tool) {
        if (editing) expanded = tool == EditTool.Card
    }
    LaunchedEffect(trying, expanded, editing) {
        if (trying && !expanded && !editing) {
            // Longer than the pause between two activities
            delay(CLOSE_MS + SWAP_MS * 3)
            trying = false
        }
    }
    LaunchedEffect(playRequest) {
        if (playRequest > 0) {
            expanded = false
            delay(CLOSE_MS)
            expanded = true
            delay(HOLD_MS)
            if (editing && tool == EditTool.Motion) expanded = false
        }
    }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val overlayShows = settings.enabled && overlayGranted && SmartIslandOverlayService.isSystemConnected &&
        (allNotifications.isNotEmpty() || !settings.hideWhenIdle) && (!isLandscape || settings.showInLandscape)
    val isCallComing = allNotifications.any { it.mode == IslandMode.IncomingCall && !it.key.startsWith("demo_") }
    // Never two islands: the overlay hides while the app shows one. A real call always wins.
    val showInApp = !isCallComing && (editing || trying || !overlayShows)

    val status = IslandStatus(
        enabled = settings.enabled,
        allowed = listOf(overlayGranted, notificationGranted, batteryIgnored).count { it },
        required = 3
    )
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    fun openDirect(section: FeatureDetailSection) {
        detail = section
        detailIsDirect = true
        settingsOpen = true
    }

    fun back() {
        when {
            settingsOpen && detail != null && !detailIsDirect -> detail = null
            settingsOpen -> settingsOpen = false
            editing -> {
                editing = false
                expanded = false
            }
        }
    }
    BackHandler(enabled = settingsOpen || editing, onBack = ::back)

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasColor(draft.value.accentOf(requestedMode)))
                // Like the overlay: touching anything else closes the card
                .pointerInput(editing) { if (!editing) detectTapGestures { expanded = false } }
        ) {
            val screenWidth = maxWidth
            val panelHeight = maxHeight * 0.54f
            val canvasCovered = sheetState.isIdle && sheetState.currentState
            if (!canvasCovered) {
                AnimatedContent(
                    targetState = editing,
                    transitionSpec = {
                        (slideInVertically(tween(320)) { it / 3 } + fadeIn(tween(220)))
                            .togetherWith(slideOutVertically(tween(260)) { it / 3 } + fadeOut(tween(160)))
                            .using(null)
                    },
                    contentAlignment = Alignment.BottomCenter,
                    label = "canvasMode"
                ) { isEditing ->
                    if (isEditing) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                            EditorPanel(
                                tool = tool,
                                onToolChange = { tool = it },
                                draft = draft,
                                screenWidth = screenWidth,
                                hasTemplate = hasTemplate,
                                navInset = navInset,
                                actions = EditorActions(
                                    onDone = ::back,
                                    onPlay = { playRequest++ },
                                    onShowMusic = { requestedMode = IslandMode.Music },
                                    onProfiles = { openDirect(FeatureDetailSection.ProfilesManager) },
                                    onSaveTemplate = {
                                        scope.launch { resolvedRepository.saveCurrentAsTemplate() }
                                        Toast.makeText(context, context.getString(R.string.toast_template_saved), Toast.LENGTH_SHORT).show()
                                    },
                                    onApplyTemplate = {
                                        draft.save { applySavedTemplate() }
                                        Toast.makeText(context, context.getString(R.string.toast_template_applied), Toast.LENGTH_SHORT).show()
                                    }
                                ),
                                modifier = Modifier
                                    .widthIn(max = 640.dp)
                                    .height(panelHeight)
                            )
                        }
                    } else {
                        CanvasHome(
                            mode = requestedMode,
                            accent = draft.value.accentOf(requestedMode),
                            status = status,
                            shownOnScreen = shownOnScreen,
                            navInset = navInset,
                            onModeChange = {
                                trying = true
                                if (it == shownMode) expanded = true
                                requestedMode = it
                            },
                            onAccentChange = { color ->
                                val target = requestedMode
                                draft.preview { it.withAccent(target, color) }
                                draft.save { setAccent(target, color) }
                            },
                            onPower = { turnOn ->
                                if (turnOn) SystemServiceRecovery.requestRecovery(context)
                                scope.launch { resolvedRepository.setEnabled(turnOn) }
                            },
                            onSetup = { openDirect(FeatureDetailSection.PermissionsCenter) },
                            onShowOnScreen = { show ->
                                sharedNotifications.clearTestNotifications()
                                if (show) {
                                    trying = false
                                    expanded = false
                                    sharedNotifications.showDemo(requestedMode)
                                }
                            },
                            onEdit = { editing = true },
                            onSettings = {
                                detail = null
                                detailIsDirect = false
                                settingsOpen = true
                            }
                        )
                    }
                }

                val withCompanion = editing && tool == EditTool.Card && draft.value.splitIslandEnabled
                if (showInApp) IslandPreview(
                    settings = draft.value,
                    notifications = remember(shownMode, withCompanion) { sampleNotifications(shownMode, withCompanion) },
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                )

                if (showInApp && editing && tool == EditTool.Place && !expanded) {
                    IslandHandles(
                        settings = draft.value,
                        onDrag = draft::preview,
                        onRelease = { draft.save { savePlace(it) } },
                        modifier = Modifier.height(maxHeight - panelHeight)
                    )
                }
            }

            AnimatedVisibility(
                visibleState = sheetState,
                enter = slideInVertically(tween(380, easing = FastOutSlowInEasing)) { it },
                exit = slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { it }
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    val overviewScroll = rememberScrollState()
                    AnimatedContent(
                        targetState = detail,
                        transitionSpec = {
                            val direction = if (targetState != null) 1 else -1
                            (slideInHorizontally(tween(300)) { it * direction / 5 } + fadeIn(tween(220, delayMillis = 60)))
                                .togetherWith(slideOutHorizontally(tween(300)) { -it * direction / 5 } + fadeOut(tween(120)))
                                .using(null)
                        },
                        label = "settingsPage"
                    ) { section ->
                        if (section == null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(overviewScroll)
                                    .padding(start = 16.dp, end = 16.dp, top = topInset + 12.dp, bottom = navInset + 28.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                SettingsOverview(
                                    settings = settings,
                                    canEnable = status.ready,
                                    onClose = ::back,
                                    onNavigateTo = { detail = it },
                                    onResetColors = { scope.launch { resolvedRepository.resetAccents() } }
                                )
                            }
                        } else {
                            DetailScreenHost(
                                section = section,
                                settings = settings,
                                repository = resolvedRepository,
                                overlayGranted = overlayGranted,
                                notificationGranted = notificationGranted,
                                batteryIgnored = batteryIgnored,
                                onBack = ::back,
                                onRefreshPermissions = {
                                    overlayGranted = isAccessibilityServiceEnabled(context)
                                    notificationGranted = isNotificationListenerEnabled(context)
                                    batteryIgnored = isBatteryOptimizationIgnored(context)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val CLOSE_MS = 300L
private const val SWAP_MS = 180L
private const val HOLD_MS = 1500L

/** What the in-app island shows. Kept apart from the real island's notifications. */
private fun sampleNotifications(mode: IslandMode, withCompanion: Boolean): List<IslandNotification> {
    fun sample(of: IslandMode) = SmartIslandNotificationRepository().apply { showDemo(of) }.notifications.value
    val companion = if (mode == IslandMode.Notification) IslandMode.Music else IslandMode.Notification
    return if (withCompanion) sample(mode) + sample(companion) else sample(mode)
}

@Composable
private fun SettingsOverview(
    settings: SmartIslandSettings,
    canEnable: Boolean,
    onClose: () -> Unit,
    onNavigateTo: (FeatureDetailSection) -> Unit,
    onResetColors: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
                .semantics { heading() }
        )
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.btn_close))
        }
    }
    @Composable
    fun tile(title: Int, icon: ImageVector, section: FeatureDetailSection, value: String? = null, urgent: Boolean = false) =
        SettingsTile(stringResource(title), icon, value, urgent) { onNavigateTo(section) }

    val permissions = tile(
        R.string.card_permissions_setup_title, Icons.Rounded.Shield, FeatureDetailSection.PermissionsCenter,
        stringResource(if (canEnable) R.string.card_permissions_setup_status_all else R.string.status_action_required),
        urgent = !canEnable
    )
    val rest = listOf(
        tile(
            R.string.card_notifications_privacy_title, Icons.Rounded.Notifications, FeatureDetailSection.NotificationRules,
            stringResource(
                if (settings.showOnLockScreen) R.string.card_notifications_privacy_status_lock
                else R.string.card_notifications_privacy_status_standard
            )
        ),
        tile(
            R.string.card_app_shortcuts_title, Icons.Rounded.Apps, FeatureDetailSection.AppShortcuts,
            stringResource(R.string.card_app_shortcuts_status, settings.shortcutPackages.size)
        ),
        tile(
            R.string.card_notification_history_title, Icons.Rounded.History, FeatureDetailSection.NotificationHistory,
            stringResource(
                if (settings.enableNotificationHistory) R.string.card_notification_history_status_active
                else R.string.card_notification_history_status_disabled
            )
        ),
        tile(R.string.card_profiles_title, Icons.Rounded.Bookmarks, FeatureDetailSection.ProfilesManager),
        tile(R.string.card_gestures_guide_title, Icons.Rounded.Gesture, FeatureDetailSection.GesturesGuide),
        tile(R.string.card_support_requests_title, Icons.Rounded.People, FeatureDetailSection.SupportCommunity),
        tile(
            R.string.card_about_app_title, Icons.Rounded.Info, FeatureDetailSection.AboutApp,
            "v${com.agupta07505.smartisland.BuildConfig.VERSION_NAME}"
        )
    )
    // First while something is missing, last once it is done
    SettingsGrid(if (canEnable) rest + permissions else listOf(permissions) + rest)
    SoftPill(stringResource(R.string.btn_reset_colors), onResetColors, Modifier.fillMaxWidth())
    Text(
        text = stringResource(R.string.made_by),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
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
