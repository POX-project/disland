/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.expanded

import io.github.poxproject.disland.util.ActionMatcher
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import io.github.poxproject.disland.di.DislandRepositories
import io.github.poxproject.disland.model.IslandMode
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.data.DislandCommand
import io.github.poxproject.disland.util.runCatchingLogged

fun IslandNotification?.sendFirstAction(context: Context, vararg keywords: String) {
    if (this == null) return
    val action = ActionMatcher.find(this.actionIntents, keywords.toList()) ?: return
    if (action.pendingIntent != null) {
        triggerAction(context, this.packageName, action.pendingIntent, action.title, this.contentIntent)
        val notificationRepository = DislandRepositories.notificationRepository(context)
        notificationRepository.resetTimer()
        val isAnswerAction = ActionMatcher.find(listOf(action), ActionMatcher.ANSWER) != null
        if (this.mode == IslandMode.Music) {
            // prune stale music keys immediately
            notificationRepository.notifications.value
                .filter { it.mode == IslandMode.Music && it.packageName == this.packageName && it.key != this.key }
                .forEach { notificationRepository.removeNotification(it.key) }
        } else if (!isAnswerAction) {
            notificationRepository.removeNotification(this.key)
            notificationRepository.sendCommand(DislandCommand.CancelNotification(this.key))
        }
    }
}

/**
 * Answers or declines a call. If the dialer labels its buttons in a way we do not know, its own call
 * screen is opened so the user is never left with a dead button.
 */
internal fun IslandNotification?.sendCallAction(context: Context, keywords: List<String>) {
    if (this == null) return
    if (ActionMatcher.find(actionIntents, keywords) != null) {
        sendFirstAction(context, *keywords.toTypedArray())
    } else {
        contentIntent?.let { sendIntentWithOptions(context, it) }
    }
}

fun formatDuration(valueMs: Long?): String {
    val totalSeconds = valueMs?.takeIf { it >= 0 }?.div(1000) ?: return "--:--"
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

fun triggerAction(context: Context, packageName: String, actionIntent: PendingIntent?, actionTitle: String, contentIntent: PendingIntent?) {
    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d("ExpandedActions", "triggerAction: actionTitle=$actionTitle, hasActionIntent=${actionIntent != null}, hasContentIntent=${contentIntent != null}")
    if (actionIntent == null) return

    // If it is a Reply action, since typing inside the overlay window is blocked by focus rules,
    // trigger the main notification's content intent to open the target chat directly!
    if (actionTitle.contains("reply", ignoreCase = true) && contentIntent != null) {
        if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d("ExpandedActions", "triggerAction: Firing contentIntent (reply fallback)")
        sendIntentWithOptions(context, contentIntent)
    } else {
        if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d("ExpandedActions", "triggerAction: Firing actionIntent")
        sendIntentWithOptions(context, actionIntent)
    }
}

fun sendIntentWithOptions(context: Context, pendingIntent: PendingIntent): Boolean {
    if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.d("ExpandedActions", "sendIntentWithOptions: sending pendingIntent=$pendingIntent")
    var sent = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        try {
            val options = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
            pendingIntent.send(context, 0, null, null, null, null, options)
            sent = true
        } catch (e: Exception) {
            if (io.github.poxproject.disland.BuildConfig.DEBUG) android.util.Log.w("ExpandedActions", "pendingIntent.send with ActivityOptions failed: ${e.message}, attempting direct send fallback")
        }
    }
    if (!sent) {
        try {
            pendingIntent.send(context, 0, null)
            sent = true
        } catch (e: Exception) {
            try {
                pendingIntent.send()
                sent = true
            } catch (e2: Exception) {
                android.util.Log.e("ExpandedActions", "All attempts to send PendingIntent failed", e2)
            }
        }
    }
    return sent
}
