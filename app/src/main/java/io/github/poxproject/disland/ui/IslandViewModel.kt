/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.poxproject.disland.data.INotificationRepository
import io.github.poxproject.disland.data.DislandCommand
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.data.DislandSettingsRepository
import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.util.NotificationFilter
import io.github.poxproject.disland.util.runSuspendCatchingLogged
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class IslandViewModel(
    private val settingsRepo: DislandSettingsRepository,
    val notificationRepo: INotificationRepository
) : ViewModel() {

    val settings = settingsRepo.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DislandSettings.Default
    )

    val notifications = notificationRepo.notifications
    val foregroundPackage = MutableStateFlow<String?>(null)

    val visibleNotifications: StateFlow<List<IslandNotification>> = combine(
        notifications,
        foregroundPackage
    ) { list, fgPkg ->
        if (fgPkg.isNullOrEmpty()) {
            list
        } else {
            list.filterNot { notif ->
                notif.mode == IslandMode.Music && notif.packageName == fgPkg
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    val expanded = MutableStateFlow(false)
    val expandedHeightDp = MutableStateFlow(150f)
    val selectedIndex = MutableStateFlow(0)
    val isLocked = MutableStateFlow(false)
    val isInputActive = MutableStateFlow(false)
    val isFullWidth = MutableStateFlow(true)

    val mode: StateFlow<IslandMode> = combine(visibleNotifications, selectedIndex) { list, idx ->
        list.getOrNull(idx)?.mode ?: IslandMode.Empty
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = IslandMode.Empty
    )

    private var autoCollapseJob: Job? = null

    init {
        var previousKeys = emptyList<String>()
        viewModelScope.launch {
            runSuspendCatchingLogged(TAG, "Notifications collector failed") {
                visibleNotifications.collect { list ->
                    val keys = list.map { it.key }
                    selectedIndex.update { current ->
                        resolveSelectedIndex(previousKeys, keys, current, isInputActive.value)
                    }
                    previousKeys = keys
                }
            }
        }
        viewModelScope.launch {
            runSuspendCatchingLogged(TAG, "Auto-expand collector failed") {
                notificationRepo.autoExpandEvent.collect { key ->
                    var list = visibleNotifications.value
                    var index = list.indexOfFirst { it.key == key }
                    if (index < 0) {
                        delay(25L)
                        list = visibleNotifications.value
                        index = list.indexOfFirst { it.key == key }
                    }
                    // Never pull the card away from someone who is typing a reply.
                    if (index >= 0 && !isInputActive.value) {
                        selectedIndex.value = index
                        val delayMs = settings.value.animationDelayMs.toLong()
                        if (delayMs > 0) {
                            delay(delayMs)
                        }
                        expand()
                        resetAutoCollapseTimer()
                    }
                }
            }
        }
        viewModelScope.launch {
            runSuspendCatchingLogged(TAG, "Timer-reset collector failed") {
                notificationRepo.resetTimerEvent.collect {
                    resetAutoCollapseTimer()
                }
            }
        }
        viewModelScope.launch {
            runSuspendCatchingLogged(TAG, "Expanded-state collector failed") {
                expanded.collect { isExpanded ->
                    if (isExpanded) {
                        if (!isInputActive.value) {
                            startAutoCollapseTimer()
                        }
                    } else {
                        stopAutoCollapseTimer()
                        isInputActive.value = false
                    }
                }
            }
        }
        viewModelScope.launch {
            runSuspendCatchingLogged(TAG, "Input-active collector failed") {
                isInputActive.collect { active ->
                    if (active) {
                        stopAutoCollapseTimer()
                    } else if (expanded.value) {
                        startAutoCollapseTimer()
                    }
                }
            }
        }
    }

    fun expand() {
        expanded.value = true
    }

    fun collapse() {
        isInputActive.value = false
        expanded.value = false
    }

    fun setInputActive(active: Boolean) {
        if (isInputActive.value != active) {
            isInputActive.value = active
        }
    }

    fun updateExpandedHeight(heightDp: Float) {
        if (kotlin.math.abs(expandedHeightDp.value - heightDp) > 1f) {
            expandedHeightDp.value = heightDp
        }
    }

    private var lastToggleTimeMs = 0L

    fun toggleExpanded() {
        val now = System.currentTimeMillis()
        if (now - lastToggleTimeMs < 350L) return
        lastToggleTimeMs = now
        expanded.update { !it }
    }

    private fun startAutoCollapseTimer() {
        autoCollapseJob?.cancel()
        if (isInputActive.value) return
        autoCollapseJob = viewModelScope.launch {
            delay(AUTO_COLLAPSE_DELAY_MS)
            collapse()
        }
    }

    private fun stopAutoCollapseTimer() {
        autoCollapseJob?.cancel()
        autoCollapseJob = null
    }

    fun resetAutoCollapseTimer() {
        if (expanded.value) {
            startAutoCollapseTimer()
        }
    }

    fun setSelectedNotificationIndex(index: Int) {
        val list = visibleNotifications.value
        if (index in list.indices) {
            selectedIndex.value = index
            resetAutoCollapseTimer()
        }
    }

    fun dismissCurrentNotification() {
        val list = visibleNotifications.value
        val index = selectedIndex.value
        if (index in list.indices) {
            val notification = list[index]
            notificationRepo.dismissNotification(notification.key)
            if (!NotificationFilter.isMessagingPackage(notification.packageName)) {
                notificationRepo.sendCommand(DislandCommand.CancelNotification(notification.key))
            }
        }
        collapse()
    }

    fun dismissAllNotifications() {
        val list = visibleNotifications.value
        for (notification in list) {
            if (!NotificationFilter.isMessagingPackage(notification.packageName)) {
                notificationRepo.sendCommand(DislandCommand.CancelNotification(notification.key))
            }
        }
        notificationRepo.removeAllNotifications()
        collapse()
    }

    companion object {
        private const val TAG = "IslandViewModel"
        private const val AUTO_COLLAPSE_DELAY_MS = 5000L

        /**
         * A newly posted notification takes the selection. Otherwise the selection follows the
         * selected notification by key, because its index shifts when an earlier one goes away.
         */
        internal fun resolveSelectedIndex(
            previousKeys: List<String>,
            keys: List<String>,
            current: Int,
            isInputActive: Boolean
        ): Int {
            val lastIndex = (keys.size - 1).coerceAtLeast(0)
            if (!isInputActive) {
                val newest = keys.indexOfLast { it !in previousKeys }
                if (newest >= 0) return newest
            }
            val selectedKey = previousKeys.getOrNull(current)
            val followed = if (selectedKey != null) keys.indexOf(selectedKey) else -1
            return if (followed >= 0) followed else current.coerceIn(0, lastIndex)
        }

        fun provideFactory(
            settingsRepo: DislandSettingsRepository,
            notificationRepo: INotificationRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return IslandViewModel(settingsRepo, notificationRepo) as T
            }
        }
    }
}
