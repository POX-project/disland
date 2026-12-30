/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.service

import io.github.poxproject.disland.util.ProgressTextDetector
import io.github.poxproject.disland.util.isCallEnded
import io.github.poxproject.disland.util.isDownloadComplete
import io.github.poxproject.disland.util.isScreenRecordingComplete
import io.github.poxproject.disland.util.runCatchingLogged
import io.github.poxproject.disland.util.runSuspendCatchingLogged
import io.github.poxproject.disland.util.toIslandMode
import io.github.poxproject.disland.util.NotificationContentExtractor
import android.app.Notification
import android.app.NotificationManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import io.github.poxproject.disland.data.INotificationHistoryRepository
import io.github.poxproject.disland.data.INotificationRepository
import io.github.poxproject.disland.data.NotificationHistoryEntry
import io.github.poxproject.disland.data.DislandCommand
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.data.DislandSettingsRepository
import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.model.IslandNotificationAction
import io.github.poxproject.disland.service.lyrics.LrcLibLyricsService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@AndroidEntryPoint
class DislandNotificationListenerService : NotificationListenerService() {
    // Keys we have canceled ourselves to make island-only. Keeps island copy alive.
    private val suppressedKeys = ConcurrentHashMap<String, Long>()
    @Volatile private var currentSettings = DislandSettings.Default
    /** Until then nothing may be taken out of the shade: the user may have turned that off. */
    @Volatile private var settingsLoaded = false
    private val coroutineExceptionHandler = CoroutineExceptionHandler { _, error ->
        android.util.Log.e(TAG, "Unhandled notification-listener coroutine failure", error)
    }
    // One at a time: two quick updates of the same notification must be applied in order.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val serviceScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1) + coroutineExceptionHandler)
    /** Ongoing notifications the user swiped away; their progress updates must not bring them back. */
    private val dismissedOngoingKeys: MutableSet<String> = ConcurrentHashMap.newKeySet()
    private val mainScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + coroutineExceptionHandler)

    @Inject lateinit var repository: DislandSettingsRepository
    @Inject lateinit var notificationRepository: INotificationRepository
    @Inject lateinit var historyRepository: INotificationHistoryRepository
    private var lastHistoryCleanupTime = 0L

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            runSuspendCatchingLogged(TAG, "Settings collector failed") {
                repository.settings.collect { settings ->
                    currentSettings = settings
                    settingsLoaded = true
                    if (!settings.enabled || !settings.hideFromNotificationShade) {
                        suppressedKeys.clear()
                    } else {
                        cleanupSuppressedKeys()
                    }
                    if (settings.disabledNotificationPackages.isNotEmpty()) {
                        val currentIslandNotifications = notificationRepository.notifications.value
                        currentIslandNotifications
                            .filter { it.packageName in settings.disabledNotificationPackages }
                            .forEach { notificationRepository.removeNotification(it.key) }
                    }
                }
            }
        }
        serviceScope.launch {
            runSuspendCatchingLogged(TAG, "Command collector failed") {
                notificationRepository.commands.collect { command ->
                    runCatchingLogged(TAG, "Notification command failed") {
                        when (command) {
                            is DislandCommand.CancelNotification -> {
                                forceCancelNotification(command.key)
                            }
                            is DislandCommand.SeekTo -> {
                                bestControllerFor(command.packageName)
                                    ?.transportControls
                                    ?.seekTo(command.positionMs)
                            }
                            DislandCommand.SyncWithShade -> dropNotificationsGoneFromShade()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        isSystemConnected = false
        pendingRemovals.values.forEach { it.cancel() }
        pendingRemovals.clear()
        pendingSuppressionJobs.values.forEach { it.cancel() }
        pendingSuppressionJobs.clear()
        suppressedKeys.clear()
        iconCache.evictAll()
        serviceScope.cancel()
        mainScope.cancel()
        super.onDestroy()
    }

    private val pendingRemovals = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Job>()
    private val pendingSuppressionJobs = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.Job>()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        runCatchingLogged(TAG, "onNotificationPosted callback failed") {
        if (sbn.packageName == packageName) return@runCatchingLogged

        val notification = sbn.notification

        // ── Group summary handling ────────────────────────────────────────────────────────────
        // Apps like WhatsApp post two kinds of notifications per conversation:
        //   1. Child notifications  (individual messages) — these are cancelled via the block below
        //   2. A group SUMMARY notification (FLAG_GROUP_SUMMARY) — this is what causes WhatsApp to
        //      still appear in the system shade even after all children have been cancelled.
        //
        // `shouldSuppressFromIsland` correctly returns true for group summaries (so they're never
        // added to the island), but that also prevents the cancellation block below from running,
        // leaving the summary untouched in the system shade.
        //
        // Fix: intercept group summaries for third-party apps and cancel them from the system shade
        // immediately, BEFORE falling through to the normal island-or-ignore logic.
        val isGroupSummary = (notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY) != 0
        if (isGroupSummary) {
            // Check if there are active non-summary child notifications from the same package/group
            val hasActiveChildren = runCatchingLogged(TAG, "Failed checking active children") {
                activeNotifications?.any { other ->
                    other.key != sbn.key &&
                    other.packageName == sbn.packageName &&
                    other.groupKey == sbn.groupKey &&
                    (other.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY) == 0
                }
            } == true || hasIslandChildren(sbn)

            if (hasActiveChildren) {
                // There are active child notifications for this group; this summary is just an umbrella container.
                val isMessagingGroupSummary = io.github.poxproject.disland.util.NotificationFilter
                    .isMessagingNotification(notification, sbn.packageName)
                if (!isMessagingGroupSummary &&
                    settingsLoaded &&
                    currentSettings.enabled &&
                    currentSettings.hideFromNotificationShade &&
                    sbn.packageName !in currentSettings.disabledNotificationPackages &&
                    io.github.poxproject.disland.util.NotificationFilter.isThirdPartyApp(
                        sbn.packageName,
                        packageManager
                    )
                ) {
                    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Cancelling redundant group summary from system shade: ${sbn.key} pkg=${sbn.packageName}")
                    suppressSystemNotification(sbn.key)
                }
                pendingRemovals.remove(sbn.key)?.cancel()
                return@runCatchingLogged
            }
            // There are NO active child notifications. This summary is the standalone notification
            // (e.g. multi-line digest like Gmail, single grouped alert, or Instagram activity summary).
            // Fall through to process it for the island!
            if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Processing standalone group summary for island: ${sbn.key} pkg=${sbn.packageName}")
        }

        // ── Regular notification: suppress from system shade if it belongs in the island ──────
        // We do this synchronously — before the coroutine is even scheduled — so the notification
        // never appears in the system shade. cancelNotification() is used exclusively;
        // snoozeNotification() is deliberately avoided because it moves to a "snoozed" shade
        // section instead of removing the notification entirely.
        try {
            if (settingsLoaded &&
                currentSettings.enabled &&
                currentSettings.hideFromNotificationShade &&
                !io.github.poxproject.disland.util.NotificationFilter.shouldSuppressFromIsland(
                    sbn,
                    packageManager,
                    currentSettings.liveActivitiesEnabled,
                    currentSettings.navigationEnabled,
                    currentSettings.disabledNotificationPackages,
                    currentSettings.deviceType
                )
            ) {
                val modeQuick = notification.toIslandMode(
                    sbn,
                    currentSettings.liveActivitiesEnabled,
                    currentSettings.navigationEnabled,
                    currentSettings.deviceType
                )
                if (shouldBeIslandOnly(notification, modeQuick, sbn.packageName)) {
                    markSuppressed(sbn.key)
                    runCatchingLogged(TAG, "Immediate cancel failed") { cancelNotification(sbn.key) }
                    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Immediate island-only suppress: ${sbn.key}")
                }
            }
        } catch (e: Exception) {
            if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.w(TAG, "Immediate suppress exception", e)
        }

        // Cancel any pending removal job for this key to keep island copy
        pendingRemovals.remove(sbn.key)?.cancel()

        serviceScope.launch {
            runSuspendCatchingLogged(TAG, "NotificationPosted async failed") {
                if (shouldSuppressFromIsland(sbn)) {
                    // An update can turn into something the island does not show; the old text is stale.
                    notificationRepository.removeNotification(sbn.key)
                    return@runSuspendCatchingLogged
                }

                val settings = repository.settings.first()
                currentSettings = settings
                if (!settings.enabled) return@runSuspendCatchingLogged

                if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Processing island-only async: key=${sbn.key}")
                handleNotificationPosted(sbn, settings)
            }
        }
        }
    }

    /**
     * Use the reason-aware overload so we can distinguish between:
     *  - REASON_LISTENER_CANCEL: we suppressed it ourselves → keep island copy, keep suppressedKeys
     *  - Any other reason (user dismissed, app canceled, etc.) → remove from island and suppressedKeys
     */
    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap?, reason: Int) {
        runCatchingLogged(TAG, "onNotificationRemoved callback failed") {
        if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "onNotificationRemoved: key=${sbn.key} pkg=${sbn.packageName} reason=$reason")

        if (keepsIslandCopy(reason, isSuppressed(sbn.key))) {
            // Disland suppressed this notification from system shade. A removal that is already
            // planned, like the one of a finished download, has to stay planned.
            if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Listener-cancel suppression, preserving island copy: ${sbn.key}")
            return@runCatchingLogged
        }

        pendingRemovals.remove(sbn.key)?.cancel()

        dismissedOngoingKeys.remove(sbn.key)
        val job = serviceScope.launch {
            runSuspendCatchingLogged(TAG, "NotificationRemoved handling failed") {
                delay(350L)
                if (sbn.packageName == packageName) return@runSuspendCatchingLogged

                // Removed by posting app, user in system shade, or framework timeout.
                if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Genuinely removed, cleaning up: ${sbn.key}")
                clearSuppressed(sbn.key)
                notificationRepository.removeNotification(sbn.key)
            }
            coroutineContext[Job]?.let { pendingRemovals.remove(sbn.key, it) }
        }
        pendingRemovals[sbn.key] = job
        }
    }

    // Keep the no-arg override as a fallback (some OEMs may only call this one).
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        runCatchingLogged(TAG, "onNotificationRemoved fallback callback failed") {
        if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "onNotificationRemoved (no reason): key=${sbn.key} pkg=${sbn.packageName}")

        pendingRemovals.remove(sbn.key)?.cancel()

        val job = serviceScope.launch {
            runSuspendCatchingLogged(TAG, "NotificationRemoved (no reason) handling failed") {
                delay(350L)
                if (sbn.packageName == packageName) return@runSuspendCatchingLogged

                if (isSuppressed(sbn.key)) {
                    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Suppressed key, keeping island: ${sbn.key}")
                    return@runSuspendCatchingLogged
                }

                if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Removing from island repo: ${sbn.key}")
                clearSuppressed(sbn.key)
                notificationRepository.removeNotification(sbn.key)
            }
            coroutineContext[Job]?.let { pendingRemovals.remove(sbn.key, it) }
        }
        pendingRemovals[sbn.key] = job
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isSystemConnected = true
        runCatchingLogged(TAG, "onListenerConnected callback failed") {
            if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "onListenerConnected")
            serviceScope.launch {
                runSuspendCatchingLogged(TAG, "ListenerConnected failed") {
                    val settings = repository.settings.first()
                    currentSettings = settings
                    if (!settings.enabled) return@runSuspendCatchingLogged

                    val overlayReady = ensureOverlayServiceRunning()
                    dropNotificationsGoneFromShade()
                    val allActive = runCatchingLogged(TAG, "Failed to get active notifications") {
                        activeNotifications?.toList()
                    }
                    val active = allActive?.filter { it.packageName != packageName }
                        ?.filterNot { shouldSuppressFromIsland(it) }
                        .orEmpty()

                    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "ListenerConnected: ${active.size} active, overlayReady=$overlayReady")

                    // Children first, so that a summary knows it is not needed.
                    active.sortedBy { it.notification.isGroupSummary() }.forEach { sbn ->
                        val mode = sbn.notification.toIslandMode(
                            sbn,
                            settings.liveActivitiesEnabled,
                            settings.navigationEnabled,
                            settings.deviceType
                        )
                        if (settings.hideFromNotificationShade &&
                            shouldBeIslandOnly(sbn.notification, mode, sbn.packageName)
                        ) {
                            suppressSystemNotification(sbn.key)
                        }
                        handleNotificationPosted(sbn, settings, isReplay = true)
                    }
                }
            }
        }
    }

    /**
     * Removes what was read, dismissed or ended without Android telling us, for example while the
     * listener was not connected. Notifications the island took out of the shade are not affected.
     */
    private fun dropNotificationsGoneFromShade() {
        // Taken before the lookup, so that one arriving in between is not mistaken for a missing one.
        val shown = notificationRepository.notifications.value.filter { it.isInShade }
        if (shown.isEmpty()) return
        // Null means the lookup failed, which says nothing about what is still active.
        val activeKeys = runCatchingLogged(TAG, "Failed to get active notifications") {
            activeNotifications?.mapTo(HashSet()) { it.key }
        } ?: return
        shown.filter { it.key !in activeKeys }.forEach { notificationRepository.removeNotification(it.key) }
    }

    private fun Notification.isGroupSummary(): Boolean = (flags and Notification.FLAG_GROUP_SUMMARY) != 0

    /** The island already shows the notifications this summary only repeats. */
    private fun hasIslandChildren(summary: StatusBarNotification): Boolean =
        notificationRepository.notifications.value.any {
            it.key != summary.key && !it.isGroupSummary && it.groupKey == summary.groupKey
        }

    override fun onListenerDisconnected() {
        isSystemConnected = false
        super.onListenerDisconnected()
        runCatchingLogged(TAG, "Notification-listener self-rebind failed") {
            requestRebind(
                android.content.ComponentName(
                    this,
                    DislandNotificationListenerService::class.java
                )
            )
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = android.content.ComponentName(this, DislandOverlayService::class.java)
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val splitter = android.text.TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            val cn = android.content.ComponentName.unflattenFromString(splitter.next())
            if (cn != null && cn == expected) return true
        }
        return false
    }

    private fun ensureOverlayServiceRunning(): Boolean {
        return isAccessibilityServiceEnabled() || Settings.canDrawOverlays(this)
    }

    private fun handleNotificationPosted(
        sbn: StatusBarNotification,
        settings: DislandSettings,
        /** Already-active notification re-read after a reconnect: show it quietly. */
        isReplay: Boolean = false
    ) {
        if (sbn.packageName == packageName) return
        if (sbn.key in dismissedOngoingKeys) return
        val notification = sbn.notification
        if (shouldSuppressFromIsland(sbn)) return
        if (notification.isGroupSummary() && hasIslandChildren(sbn)) {
            notificationRepository.removeNotification(sbn.key)
            return
        }

        val extras = notification.extras
        val mode = notification.toIslandMode(
            sbn,
            settings.liveActivitiesEnabled,
            settings.navigationEnabled,
            settings.deviceType
        )
        if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "handleNotificationPosted: mode=$mode key=${sbn.key}")

        val shouldIslandOnly = shouldBeIslandOnly(notification, mode, sbn.packageName)

        if (settings.hideFromNotificationShade && shouldIslandOnly) {
            // Ensure the notification is removed from the system shade.
            // - If posted via onNotificationPosted, the synchronous cancel already ran; this
            //   triggers the async retry loop inside suppressSystemNotification for reliability.
            // - If arriving via onListenerConnected, this is the first (and only) suppress call.
            suppressSystemNotification(sbn.key)
        }

        val mediaInfo = if (mode == IslandMode.Music) findMediaInfo(notification, sbn.packageName) else null
        val appName = runCatchingLogged(TAG, "GetApplicationInfo failed") {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } ?: sbn.packageName

        val ranking = Ranking()
        val hasRanking = currentRanking?.getRanking(sbn.key, ranking) == true
        val channel = if (hasRanking) ranking.channel else null
        val channelIsConversation = when {
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S -> channel?.isConversation == true
            // isConversation does not exist on Android 11
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R -> channel?.conversationId != null
            else -> false
        }

        val extracted = NotificationContentExtractor.extract(sbn, this, appName, channelIsConversation)
        val actions = extracted.actions
        val isMessaging = extracted.isConversation
        val existingNotif = notificationRepository.notifications.value.find {
            it.key == sbn.key ||
                (it.mode == IslandMode.IncomingCall && it.packageName == sbn.packageName) ||
                (isMessaging && it.isMessaging && it.packageName == sbn.packageName && it.title.isNotBlank() && it.title.equals(extracted.title, ignoreCase = true))
        }
        val callState = if (mode == IslandMode.IncomingCall) {
            io.github.poxproject.disland.util.CallStateParser.parseCallState(actions, extracted.title, extracted.text, extracted.bigText, extras)
        } else null
        val isNowRinging = callState == io.github.poxproject.disland.util.CallState.RINGING
        val isNowDialing = callState == io.github.poxproject.disland.util.CallState.DIALING
        val isNowActive = mode == IslandMode.IncomingCall && callState == io.github.poxproject.disland.util.CallState.ACTIVE

        val computedTimeMillis = when {
            mode == IslandMode.IncomingCall && isNowActive -> {
                val callWasActive = existingNotif != null &&
                    existingNotif.mode == IslandMode.IncomingCall &&
                    existingNotif.isCallActive
                if (callWasActive && existingNotif.timeMillis > 0L) {
                    existingNotif.timeMillis
                } else {
                    // Call JUST started! Check if chronometer or when provides the exact connect time
                    val showChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) ||
                        extras.getBoolean("android.showChronometer", false)
                    val whenTime = notification.`when`
                    if (showChronometer && whenTime in 1..System.currentTimeMillis() &&
                        (System.currentTimeMillis() - whenTime) < 3600_000L) {
                        whenTime
                    } else {
                        System.currentTimeMillis()
                    }
                }
            }
            mode == IslandMode.IncomingCall -> {
                // Not active yet (calling/dialing or ringing). Call has not started.
                System.currentTimeMillis()
            }
            mode == IslandMode.Timer -> {
                val remSec = io.github.poxproject.disland.util.TimerStopwatchParser.parseTimerRemainingSeconds(notification)
                if (remSec != null && remSec > 0) {
                    System.currentTimeMillis() + remSec * 1000L
                } else if (notification.`when` > System.currentTimeMillis()) {
                    notification.`when`
                } else {
                    System.currentTimeMillis()
                }
            }
            mode == IslandMode.Stopwatch -> {
                val elSec = io.github.poxproject.disland.util.TimerStopwatchParser.parseStopwatchElapsedSeconds(notification)
                if (elSec != null && elSec > 0) {
                    System.currentTimeMillis() - elSec * 1000L
                } else if (existingNotif != null && existingNotif.mode == IslandMode.Stopwatch && existingNotif.timeMillis > 0) {
                    existingNotif.timeMillis
                } else if (notification.`when` in 1..System.currentTimeMillis()) {
                    notification.`when`
                } else {
                    System.currentTimeMillis()
                }
            }
            notification.`when` != 0L -> notification.`when`
            else -> sbn.postTime
        }

        val safeTitle = when {
            mode == IslandMode.Stopwatch -> "Stopwatch"
            mode == IslandMode.Timer -> "Timer"
            extracted.title.isNotBlank() -> extracted.title
            else -> appName
        }
        val safeText = when {
            mode == IslandMode.Stopwatch -> "Running"
            mode == IslandMode.Timer -> "Running"
            extracted.text.isNotBlank() -> extracted.text
            extracted.picture != null -> "[Photo]"
            else -> ""
        }
        val safeBigText = when {
            mode == IslandMode.Stopwatch -> "Running"
            mode == IslandMode.Timer -> "Running"
            extracted.bigText.isNotBlank() -> extracted.bigText
            safeText.isNotBlank() -> safeText
            else -> safeTitle
        }

        val progressVal = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progressMaxVal = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val hasProgressIndicator = progressMaxVal > 0 ||
            mode == IslandMode.DownloadUpload ||
            mode == IslandMode.ScreenRecording ||
            mode == IslandMode.Timer ||
            mode == IslandMode.Stopwatch ||
            mode == IslandMode.Music

        val autoExpand = settings.autoExpandOnNotification && !hasProgressIndicator && !isReplay

        val posted = notificationRepository.postNotification(
            IslandNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = safeTitle,
                text = safeText,
                bigText = safeBigText,
                timeMillis = computedTimeMillis,
                icon = loadAppIconBitmap(sbn.packageName),
                largeIcon = mediaInfo?.artwork ?: notification.loadLargeIconBitmap(),
                actionIntents = actions,
                category = notification.category,
                progress = progressVal,
                progressMax = progressMaxVal,
                mediaPositionMs = mediaInfo?.positionMs,
                mediaDurationMs = mediaInfo?.durationMs,
                mediaIsPlaying = mediaInfo?.isPlaying == true,
                mediaToken = runCatchingLogged(TAG, "GetMediaToken failed") {
                    val ex = notification.extras
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        ex.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        ex.getParcelable(Notification.EXTRA_MEDIA_SESSION)
                    }
                },
                mode = mode,
                contentIntent = notification.contentIntent,
                picture = extracted.picture,
                messages = extracted.messages,
                isConversation = extracted.isConversation,
                isCallActiveExplicit = if (mode == IslandMode.IncomingCall) isNowActive else null,
                isInShade = !(settings.hideFromNotificationShade && shouldIslandOnly && sbn.isClearable),
                isOngoing = !sbn.isClearable,
                isAutoCancel = (notification.flags and Notification.FLAG_AUTO_CANCEL) != 0,
                groupKey = sbn.groupKey,
                isGroupSummary = notification.isGroupSummary()
            ),
            autoExpand = autoExpand
        )
        // Already read or dismissed: no sound and no history entry either.
        if (!posted) return

        if (!notification.isGroupSummary()) {
            notificationRepository.notifications.value
                .filter { it.isGroupSummary && it.groupKey == sbn.groupKey }
                .forEach { notificationRepository.removeNotification(it.key) }
        }

        if (mode == IslandMode.Music && safeTitle.isNotBlank() && settings.allowNetworkChecks) {
            LrcLibLyricsService.prefetch(
                trackName = safeTitle,
                artistName = safeText,
                durationSeconds = mediaInfo?.durationMs?.let { it / 1000.0 }
            )
        }

        if (settings.enableNotificationHistory && mode != IslandMode.Music) {
            serviceScope.launch {
                runSuspendCatchingLogged(TAG, "Failed to record notification history") {
                    historyRepository.saveEntry(
                        NotificationHistoryEntry(
                            notificationKey = sbn.key,
                            packageName = sbn.packageName,
                            appName = appName,
                            title = safeTitle,
                            text = safeText,
                            subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
                            postTimeMillis = computedTimeMillis,
                            category = notification.category,
                            channelId = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) notification.channelId else null,
                            mode = mode.name,
                            actionTitles = actions.map { it.title }
                        )
                    )
                    val now = System.currentTimeMillis()
                    if (now - lastHistoryCleanupTime > 15 * 60 * 1000L) {
                        lastHistoryCleanupTime = now
                        historyRepository.cleanupOldEntries(settings.notificationHistoryRetentionHours)
                    }
                }
            }
        }

        val isProgressOrTimeUpdate = hasProgressIndicator ||
            (!isMessaging && ProgressTextDetector.isProgressText(safeText))

        val contentChanged = existingNotif == null ||
            (existingNotif.text != safeText && !isProgressOrTimeUpdate) ||
            existingNotif.title != safeTitle ||
            (computedTimeMillis > existingNotif.timeMillis && computedTimeMillis - existingNotif.timeMillis > 1000L && !hasProgressIndicator)
        // The system already plays the sound for notifications that stay in the shade. Removing one
        // from the shade also cuts its sound off, so only then does the island play it instead.
        val removedFromShade = settings.hideFromNotificationShade && shouldIslandOnly
        val alreadyAlerted = existingNotif != null &&
            (notification.flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0
        val allowedByDnd = !hasRanking || ranking.matchesInterruptionFilter()
        if (removedFromShade && !isReplay && !alreadyAlerted && allowedByDnd &&
            contentChanged && !isProgressOrTimeUpdate
        ) {
            playNotificationSound(sbn)
        }

        if (mode == IslandMode.Music) {
            val existing = notificationRepository.notifications.value
            existing.filter { it.mode == IslandMode.Music && it.packageName == sbn.packageName && it.key != sbn.key }
                .forEach { notificationRepository.removeNotification(it.key) }
        }

        if (mode == IslandMode.IncomingCall) {
            val existing = notificationRepository.notifications.value
            existing.filter { it.mode == IslandMode.IncomingCall && it.packageName == sbn.packageName && it.key != sbn.key }
                .forEach { notificationRepository.removeNotification(it.key) }

            val isEnded = notification.isCallEnded()
            if (isEnded) {
                pendingRemovals.remove(sbn.key)?.cancel()
                clearSuppressed(sbn.key)
                notificationRepository.removeNotification(sbn.key)
            }
        }

        if (mode == IslandMode.DownloadUpload) {
            val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
            val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
            val isDone = notification.isDownloadComplete() || (progressMax > 0 && progress >= progressMax)
            if (isDone) {
                pendingRemovals.remove(sbn.key)?.cancel()
                val job = serviceScope.launch {
                    delay(60_000L)
                    clearSuppressed(sbn.key)
                    notificationRepository.removeNotification(sbn.key)
                }
                pendingRemovals[sbn.key] = job
            }
        }

        if (mode == IslandMode.ScreenRecording) {
            val isDone = notification.isScreenRecordingComplete()
            if (isDone) {
                pendingRemovals.remove(sbn.key)?.cancel()
                val job = serviceScope.launch {
                    delay(3500L)
                    clearSuppressed(sbn.key)
                    notificationRepository.removeNotification(sbn.key)
                }
                pendingRemovals[sbn.key] = job
            }
        }

        if (mode == IslandMode.Timer) {
            val isDone = io.github.poxproject.disland.util.TimerStopwatchParser.isTimerFinished(notification, sbn.packageName)
            if (isDone) {
                pendingRemovals.remove(sbn.key)?.cancel()
                val job = serviceScope.launch {
                    delay(5000L)
                    clearSuppressed(sbn.key)
                    notificationRepository.removeNotification(sbn.key)
                }
                pendingRemovals[sbn.key] = job
            }
        }
    }

    internal fun shouldSuppressFromIsland(sbn: StatusBarNotification): Boolean {
        return io.github.poxproject.disland.util.NotificationFilter.shouldSuppressFromIsland(
            sbn,
            packageManager,
            currentSettings.liveActivitiesEnabled,
            currentSettings.navigationEnabled,
            currentSettings.disabledNotificationPackages,
            currentSettings.deviceType
        )
    }

    internal fun shouldBeIslandOnly(notification: Notification, mode: IslandMode, packageName: String = ""): Boolean {
        // Calls always keep their system notification: cancelling a ringing one can decline it or
        // leave the phone ringing without any way to answer from the shade.
        if (mode == IslandMode.IncomingCall) return false
        // Music, Navigation, Timer & Stopwatch must keep their system shade notification
        if (mode == IslandMode.Music || mode == IslandMode.Navigation || mode == IslandMode.Timer || mode == IslandMode.Stopwatch) {
            return false
        }
        // Messaging notifications (Instagram, WhatsApp, Telegram, Discord, etc.) must NEVER be
        // island-only. They peek in the island AND stay in the system shade permanently so the
        // user can: read long messages, play voice/audio messages, use inline reply, and access
        // the full conversation. This mirrors how Apple's Dynamic Island handles iMessages.
        if (io.github.poxproject.disland.util.NotificationFilter.isMessagingNotification(
                notification, packageName
            )) {
            return false
        }
        // All others: island-only (removed from system shade)
        return true
    }

    // Kept for tests
    internal fun isHighPriorityNotification(sbn: StatusBarNotification, notification: Notification): Boolean {
        val ranking = Ranking()
        val rankingMap = currentRanking
        val isHigh = rankingMap != null && rankingMap.getRanking(sbn.key, ranking) && ranking.importance >= android.app.NotificationManager.IMPORTANCE_HIGH
        return isHigh || notification.fullScreenIntent != null
    }

    /**
     * Suppress a notification from the system shade so it only appears in the island.
     *
     * Uses ONLY cancelNotification() — snoozeNotification() is deliberately avoided
     * because it moves the notification to a "snoozed" section in the system shade
     * rather than removing it, which causes notifications to appear in both the
     * system shade AND the island.
     *
     * Retries up to 3 times with increasing delays for reliability on devices where
     * the first cancel attempt may not take effect immediately.
     */
    private fun suppressSystemNotification(key: String) {
        if (!currentSettings.enabled || !currentSettings.hideFromNotificationShade) return
        val activeSbn = runCatchingLogged(TAG, "Failed to get active notifications for key lookup") {
            activeNotifications.find { it.key == key }
        }
        if (activeSbn != null && activeSbn.packageName in currentSettings.disabledNotificationPackages) return

        val now = SystemClock.elapsedRealtime()
        val lastSuppressedTime = suppressedKeys[key] ?: 0L
        val isRecentlySuppressed = (now - lastSuppressedTime) < 300L

        markSuppressed(key)

        // Cancel any pending suppression retry job for this key
        pendingSuppressionJobs.remove(key)?.cancel()

        // Synchronous attempt for fastest possible suppression (if not throttled)
        if (!isRecentlySuppressed) {
            runCatchingLogged(TAG, "sync cancel failed") { cancelNotification(key) }
        }

        // Asynchronous retry with delays for reliability
        val job = mainScope.launch {
            runSuspendCatchingLogged(TAG, "Notification suppression retries failed") {
                repeat(3) { attempt ->
                    delay(100L * (attempt + 1)) // 100, 200, 300ms
                    if (!currentSettings.enabled ||
                        !currentSettings.hideFromNotificationShade
                    ) {
                        clearSuppressed(key)
                        return@runSuspendCatchingLogged
                    }
                    val stillActive = runCatchingLogged(TAG, "Failed checking stillActive") {
                        activeNotifications?.any { it.key == key }
                    } ?: false
                    if (!stillActive) {
                        if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Successfully suppressed after ${attempt + 1} attempts: $key")
                        return@runSuspendCatchingLogged
                    }
                    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d(TAG, "Still active after attempt ${attempt + 1}, retrying: $key")
                    runCatchingLogged(TAG, "cancel retry $attempt failed") {
                        cancelNotification(key)
                    }
                }
                if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.w(TAG, "Failed to suppress after retries: $key")
            }
            coroutineContext[Job]?.let { pendingSuppressionJobs.remove(key, it) }
        }
        pendingSuppressionJobs[key] = job
    }

    private fun forceCancelNotification(key: String) {
        // This is an explicit user action, so the island copy must disappear as well.
        clearSuppressed(key)
        val ongoing = runCatchingLogged(TAG, "Failed to look up dismissed notification") {
            activeNotifications?.find { it.key == key && !it.isClearable }
        }
        // The island has usually dropped its copy already, so the mode comes from the system one.
        val mode = ongoing?.let {
            it.notification.toIslandMode(
                it,
                currentSettings.liveActivitiesEnabled,
                currentSettings.navigationEnabled,
                currentSettings.deviceType
            )
        }
        // Android refuses to cancel ongoing notifications, so remember the dismissal ourselves.
        // Calls and music come back on purpose when their state changes.
        if (ongoing != null && mode != IslandMode.IncomingCall && mode != IslandMode.Music) {
            dismissedOngoingKeys.add(key)
        }
        runCatchingLogged(TAG, "forceCancel failed") { cancelNotification(key) }
        notificationRepository.removeNotification(key)
    }

    private fun playNotificationSound(sbn: StatusBarNotification) {
        if (currentSettings.disabledSoundPackages.contains(sbn.packageName)) return
        runCatchingLogged(TAG, "Failed to play notification sound for ${sbn.packageName}") {
            val audioManager = getSystemService(android.content.Context.AUDIO_SERVICE) as? AudioManager
            if (audioManager == null || audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

            val notification = sbn.notification
            var soundUri: Uri? = null
            var audioAttributes: AudioAttributes? = null

            // 1. Check Notification Channel (Android 8.0+, API 26+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ranking = Ranking()
                val hasRanking = currentRanking?.getRanking(sbn.key, ranking) == true
                val channel = if (hasRanking) ranking.channel else null

                if (channel != null) {
                    // Silent channels (IMPORTANCE_NONE, IMPORTANCE_MIN, IMPORTANCE_LOW) must not play sound
                    if (channel.importance < NotificationManager.IMPORTANCE_DEFAULT) {
                        return
                    }
                    val chSound = channel.sound
                    if (chSound == null || chSound == Uri.EMPTY || chSound.toString().isEmpty()) {
                        // Channel is explicitly configured without sound (Silent)
                        return
                    }
                    soundUri = chSound
                    audioAttributes = channel.audioAttributes
                }
            }

            // 2. Fallback to notification payload if channel was not present
            if (soundUri == null) {
                @Suppress("DEPRECATION")
                val notifSound = notification.sound
                @Suppress("DEPRECATION")
                val defaults = notification.defaults

                if (notifSound != null && notifSound != Uri.EMPTY && notifSound.toString().isNotEmpty()) {
                    soundUri = notifSound
                } else if ((defaults and Notification.DEFAULT_SOUND) != 0) {
                    soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                audioAttributes = notification.audioAttributes
            }

            if (soundUri == null) {
                return
            }

            // 3. Resolve and play the exact notification sound
            var ringtone: Ringtone? = runCatching {
                RingtoneManager.getRingtone(applicationContext, soundUri)
            }.getOrNull()

            // Fallback to default tone if custom URI failed to load
            if (ringtone == null) {
                val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ringtone = runCatching {
                    RingtoneManager.getRingtone(applicationContext, fallbackUri)
                }.getOrNull()
            }

            if (ringtone != null) {
                val attrs = audioAttributes ?: AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .build()
                ringtone.audioAttributes = attrs
                ringtone.play()
            }
        }
    }

    private fun markSuppressed(key: String) {
        val now = SystemClock.elapsedRealtime()
        suppressedKeys[key] = now
        cleanupSuppressedKeys(now)
    }

    private fun isSuppressed(key: String): Boolean {
        cleanupSuppressedKeys()
        return suppressedKeys.containsKey(key)
    }

    private fun clearSuppressed(key: String) {
        pendingSuppressionJobs.remove(key)?.cancel()
        suppressedKeys.remove(key)
    }

    private fun cleanupSuppressedKeys(now: Long = SystemClock.elapsedRealtime()) {
        val cutoff = now - SUPPRESSED_KEY_TTL_MS
        suppressedKeys.entries.forEach { entry ->
            if (entry.value < cutoff) {
                suppressedKeys.remove(entry.key, entry.value)
            }
        }
        val overflow = suppressedKeys.size - MAX_SUPPRESSED_KEYS
        if (overflow > 0) {
            suppressedKeys.entries
                .sortedBy { it.value }
                .take(overflow)
                .forEach { suppressedKeys.remove(it.key, it.value) }
        }
    }

    private val iconCache = android.util.LruCache<String, Bitmap>(50)

    private fun loadAppIconBitmap(packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return runCatchingLogged(TAG, "LoadAppIconBitmap failed") {
            val drawable = packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = ICON_BITMAP_SIZE, height = ICON_BITMAP_SIZE).also { iconCache.put(packageName, it) }
        }
    }

    private fun Notification.loadLargeIconBitmap(): Bitmap? {
        val extraLarge = extras.get(Notification.EXTRA_LARGE_ICON)
        extraLarge.toBitmapOrNull()?.let { return it.downsampleIfLarge(256) }
        val extraLargeBig = extras.get(Notification.EXTRA_LARGE_ICON_BIG)
        extraLargeBig.toBitmapOrNull()?.let { return it.downsampleIfLarge(256) }
        val largeIconObj = getLargeIcon()
        runCatchingLogged(TAG, "LoadLargeIconBitmap failed") {
            largeIconObj?.loadDrawable(this@DislandNotificationListenerService)
                ?.toBitmap(width = LARGE_ICON_BITMAP_SIZE, height = LARGE_ICON_BITMAP_SIZE)
                ?.downsampleIfLarge(256)
        }?.let { return it }
        return runCatchingLogged(TAG, "LoadMessagingStyleAvatar failed") {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
                if (!messages.isNullOrEmpty()) {
                    val lastMessageBundle = messages.lastOrNull() as? android.os.Bundle
                    val senderPerson = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        lastMessageBundle?.getParcelable("sender_person", android.app.Person::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        lastMessageBundle?.getParcelable("sender_person") as? android.app.Person
                    }
                    senderPerson?.icon?.loadDrawable(this@DislandNotificationListenerService)
                        ?.toBitmap(width = LARGE_ICON_BITMAP_SIZE, height = LARGE_ICON_BITMAP_SIZE)
                        ?.downsampleIfLarge(256)
                } else null
            } else null
        }
    }

    private fun Bitmap.downsampleIfLarge(maxDimension: Int = 256): Bitmap {
        if (width <= maxDimension && height <= maxDimension) return this
        val scale = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)
        return runCatchingLogged(TAG, "downsampleIfLarge failed") {
            Bitmap.createScaledBitmap(this, targetWidth, targetHeight, true)
        } ?: this
    }

    private fun Any?.toBitmapOrNull(): Bitmap? {
        return when (this) {
            is Bitmap -> this.downsampleIfLarge(256)
            is Icon -> runCatchingLogged(TAG, "Icon toBitmapOrNull failed") {
                loadDrawable(this@DislandNotificationListenerService)
                    ?.toBitmap(width = 128, height = 128)
                    ?.downsampleIfLarge(256)
            }
            else -> null
        }
    }

    private fun controllersFor(packageName: String): List<MediaController> =
        activeMediaControllers.filter { it.packageName == packageName }

    private fun bestControllerFor(packageName: String): MediaController? {
        val matches = controllersFor(packageName)
        return matches.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: matches.firstOrNull()
    }

    private fun findMediaInfo(notification: Notification, packageName: String): MediaInfo? {
        notification.mediaSessionController()?.extractMediaInfo()?.let { return it }
        val controller = bestControllerFor(packageName) ?: return null
        return controller.extractMediaInfo()
    }

    private fun Notification.mediaSessionController(): MediaController? {
        val token = runCatchingLogged(TAG, "GetMediaSessionToken failed") {
            val ex = extras
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                ex.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
            } else {
                @Suppress("DEPRECATION")
                ex.getParcelable(Notification.EXTRA_MEDIA_SESSION)
            }
        } ?: return null
        return runCatchingLogged(TAG, "MediaController init failed") { MediaController(this@DislandNotificationListenerService, token) }
    }

    private fun MediaController.extractMediaInfo(): MediaInfo {
        val metadata = this.metadata
        val playbackState = this.playbackState
        val durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.takeIf { it > 0 }
        val positionMs = playbackState?.estimatedPosition()
        val rawArtwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val artwork = rawArtwork?.downsampleIfLarge(256)
        return MediaInfo(artwork, positionMs, durationMs, playbackState?.state == PlaybackState.STATE_PLAYING)
    }

    private val activeMediaControllers: List<MediaController>
        get() = runCatchingLogged(TAG, "GetActiveSessions failed") {
            val mgr = mediaSessionManager ?: return emptyList()
            val componentName = android.content.ComponentName(this, DislandNotificationListenerService::class.java)
            mgr.getActiveSessions(componentName)
        } ?: emptyList()

    private val mediaSessionManager: android.media.session.MediaSessionManager? by lazy {
        runCatching { getSystemService(MEDIA_SESSION_SERVICE) as? android.media.session.MediaSessionManager }.getOrNull()
    }

    private fun PlaybackState.estimatedPosition(): Long? {
        if (position < 0) return null
        if (state != PlaybackState.STATE_PLAYING) return position
        val elapsed = android.os.SystemClock.elapsedRealtime() - lastPositionUpdateTime
        return (position + (elapsed * playbackSpeed).toLong()).coerceAtLeast(0L)
    }

    private data class MediaInfo(val artwork: Bitmap?, val positionMs: Long?, val durationMs: Long?, val isPlaying: Boolean)

    companion object {
        @Volatile
        var isSystemConnected: Boolean = false
            private set

        private const val TAG = "DislandNotificationListener"
        private const val ICON_BITMAP_SIZE = 96
        private const val LARGE_ICON_BITMAP_SIZE = 128
        private const val MAX_SUPPRESSED_KEYS = 100
        private const val SUPPRESSED_KEY_TTL_MS = 10 * 60 * 1000L

        /**
         * Only our own cancel means "moved to the island". Any other reason, such as the app ending a
         * call or a watch dismissing a message, has to clear the island too. A watch or another
         * notification app reports the same reason as we do, but we never suppressed that key.
         */
        internal fun keepsIslandCopy(reason: Int, isSuppressed: Boolean): Boolean = when (reason) {
            REASON_LISTENER_CANCEL, REASON_LISTENER_CANCEL_ALL,
            // Cancelling a group summary takes its children down with it.
            REASON_GROUP_SUMMARY_CANCELED -> isSuppressed
            else -> false
        }
    }
}
