/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.expanded

import io.github.poxproject.disland.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.util.NavigationParser
import io.github.poxproject.disland.util.TurnDirection

@Composable
fun NavigationExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    onOpenNotification: () -> Unit = {},
    onCollapse: () -> Unit = {},
    settings: DislandSettings = DislandSettings.Default
) {
    val context = LocalContext.current
    val navColor = Color(settings.navigationColor)

    val guidance = remember(notification?.title, notification?.text) {
        NavigationParser.describe(notification?.title.orEmpty(), notification?.text.orEmpty())
    }
    val turnDirection = guidance.turnDirection

    val angle = when (turnDirection) {
        TurnDirection.LEFT -> -90f
        TurnDirection.RIGHT -> 90f
        TurnDirection.SLIGHT_LEFT -> -45f
        TurnDirection.SLIGHT_RIGHT -> 45f
        TurnDirection.U_TURN -> 180f
        else -> 0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clickable { onOpenNotification() }
            .padding(
                start = settings.expandedContentHorizontalPadding.dp,
                top = settings.expandedContentVerticalPadding.dp,
                end = settings.expandedContentHorizontalPadding.dp,
                bottom = bottomPadding
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Maneuver first: this is read at a glance while driving
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(navColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (turnDirection == TurnDirection.DESTINATION) Icons.Rounded.LocationOn else Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = navColor,
                    modifier = Modifier
                        .size(30.dp)
                        .rotate(angle)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                if (guidance.distance != null) {
                    Text(
                        text = guidance.distance,
                        color = navColor,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Text(
                    text = guidance.maneuver.ifBlank { notification?.appName ?: stringResource(R.string.island_navigation) },
                    color = Color.White,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (guidance.status.isNotBlank()) {
                    Text(
                        text = guidance.status,
                        color = Color(0xFFB7C0CA),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            notification?.icon?.let { appIcon ->
                Image(
                    bitmap = appIcon.asImageBitmap(),
                    contentDescription = notification.appName,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }

        // Action Buttons Row & Collapse Arrow
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (notification != null && notification.actionIntents.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                ) {
                    notification.actionIntents.take(3).forEach { action ->
                        IslandActionChip(
                            text = action.title,
                            onClick = { performOngoingAction(context, notification, action, onCollapse) }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            IslandOpenAppButton(onClick = onOpenNotification)
        }
    }
}
