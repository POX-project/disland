/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.expanded

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poxproject.disland.R
import io.github.poxproject.disland.data.DislandCommand
import io.github.poxproject.disland.di.DislandRepositories
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.model.IslandNotificationAction
import io.github.poxproject.disland.ui.bounceClick
import io.github.poxproject.disland.ui.triggerHapticVibration
import io.github.poxproject.disland.util.ActionMatcher

/** Button used in the action row of every expanded card. */
@Composable
internal fun IslandActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = Color(0xFFF5F5F7),
    contentColor: Color = Color(0xFF0B0B0C)
) {
    Row(
        modifier = modifier
            .bounceClick(onClick = onClick)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
        }
        Text(
            text = text,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Round arrow at the end of the action row that opens the app behind the card. */
@Composable
internal fun IslandOpenAppButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .bounceClick(onClick = onClick)
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.island_open_app),
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Runs an action of an ongoing activity. The card only goes away for actions that end the
 * activity; pausing a download or muting navigation must leave it on the island.
 */
internal fun performOngoingAction(
    context: Context,
    notification: IslandNotification,
    action: IslandNotificationAction,
    onCollapse: () -> Unit
) {
    triggerHapticVibration(context)
    if (action.pendingIntent != null) {
        triggerAction(context, notification.packageName, action.pendingIntent, action.title, notification.contentIntent)
    } else {
        Toast.makeText(context, context.getString(R.string.island_demo_action, action.title), Toast.LENGTH_SHORT).show()
    }
    val repository = DislandRepositories.notificationRepository(context)
    if (ActionMatcher.isTerminal(action.title)) {
        repository.removeNotification(notification.key)
        repository.sendCommand(DislandCommand.CancelNotification(notification.key))
        onCollapse()
    } else {
        repository.resetTimer()
    }
}
