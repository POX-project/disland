/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.expanded

import io.github.poxproject.disland.util.ActionMatcher
import io.github.poxproject.disland.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.ui.bounceClick

@Composable
fun IncomingCallExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    onCollapse: () -> Unit,
    settings: DislandSettings = DislandSettings.Default
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .heightIn(min = 64.dp)
            .padding(
                start = settings.expandedContentHorizontalPadding.dp,
                top = settings.expandedContentVerticalPadding.dp,
                end = settings.expandedContentHorizontalPadding.dp,
                bottom = bottomPadding
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isRinging = notification?.isCallRinging == true
        val isDialing = notification?.isCallDialing == true
        val isActive = notification?.isCallActive == true

        CallerAvatar(notification = notification, accent = Color(settings.callColor))

        androidx.compose.foundation.layout.Column(
            modifier = Modifier.weight(1f)
        ) {
            val contactName = notification?.title?.takeIf { it.isNotBlank() }
            val statusText = when {
                isRinging -> stringResource(R.string.island_call_incoming)
                isDialing -> notification.text.takeIf { it.isNotBlank() && it != contactName } ?: stringResource(R.string.island_call_calling)
                else -> stringResource(R.string.island_call_active)
            }
            Text(
                text = contactName ?: statusText,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isActive) {
                val time = notification.timeMillis
                io.github.poxproject.disland.ui.CallTimer(
                    postTimeMillis = time,
                    color = Color(settings.callColor)
                )
            } else {
                Text(
                    text = statusText,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        CircleActionButton(
            color = Color(0xFFE11D48),
            icon = Icons.Rounded.CallEnd,
            description = stringResource(if (isRinging) R.string.island_call_decline else R.string.island_call_hang_up),
            onClick = {
                notification.sendCallAction(context, ActionMatcher.DECLINE)
                onCollapse()
            }
        )
        if (isRinging) {
            CircleActionButton(
                color = Color(settings.callColor),
                icon = Icons.Rounded.Call,
                description = stringResource(R.string.island_call_answer),
                onClick = {
                    notification.sendCallAction(context, ActionMatcher.ANSWER)
                    onCollapse()
                }
            )
        }
    }
}

@Composable
private fun CallerAvatar(notification: IslandNotification?, accent: Color) {
    val photo = notification?.largeIcon
    if (photo != null) {
        Image(
            bitmap = photo.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
        )
        return
    }
    val initial = notification?.title?.trim()?.firstOrNull()?.takeIf { it.isLetter() }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        if (initial != null) {
            Text(initial.uppercase(), color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Rounded.Person, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun CircleActionButton(
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(color)
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}
