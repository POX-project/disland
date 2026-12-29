/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui.expanded

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.util.LiveActivityParser

@Composable
fun LiveActivityExpanded(
    notification: IslandNotification?,
    bottomPadding: Dp,
    onOpenNotification: () -> Unit = {},
    onCollapse: () -> Unit = {},
    settings: DislandSettings = DislandSettings.Default
) {
    val context = LocalContext.current

    val brandColor = remember(notification?.packageName, settings.liveActivityColor) {
        if (notification != null) {
            LiveActivityParser.getBrandColor(notification.packageName)?.let { Color(it) } ?: Color(settings.liveActivityColor)
        } else {
            Color(settings.liveActivityColor)
        }
    }

    val (etaText, progressRatio, statusTitle, subStatusText) = remember(notification) {
        if (notification == null) {
            Tuple4("Active", null, "Live Tracking", "Tracking in real-time")
        } else {
            val text = "${notification.title} ${notification.text}"
            val matcher = java.util.regex.Pattern.compile("(\\d+)\\s*(?:mins?|minutes?|min|m)\\b", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text)
            val eta = if (matcher.find()) "${matcher.group(1)} min" else "Active"
            val pct = if (notification.progressMax > 0) (notification.progress.toFloat() / notification.progressMax.toFloat()).coerceIn(0f, 1f) else null
            val title = if (notification.title.isNotBlank()) notification.title else notification.appName
            val sub = if (notification.text.isNotBlank()) notification.text else "Live activity update"
            Tuple4(eta, pct, title, sub)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(
                start = settings.expandedContentHorizontalPadding.dp,
                top = settings.expandedContentVerticalPadding.dp,
                end = settings.expandedContentHorizontalPadding.dp,
                bottom = bottomPadding
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Section: Icon on Left (42.dp like NotificationExpanded) + Title/Text in Middle + ETA Badge on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val largeIcon = notification?.largeIcon
            val icon = notification?.icon
            val mainIcon = largeIcon ?: icon

            if (mainIcon != null) {
                val clipShape = if (largeIcon != null) CircleShape else RoundedCornerShape(8.dp)
                Box(modifier = Modifier.size(42.dp)) {
                    Image(
                        bitmap = mainIcon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(clipShape)
                    )
                    if (largeIcon != null && icon != null) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .align(Alignment.BottomEnd)
                                .background(Color.Black, CircleShape)
                                .padding(1.5.dp)
                        ) {
                            Image(
                                bitmap = icon.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(brandColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = notification?.appName?.firstOrNull()?.uppercase() ?: "L",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }

            // Middle Column: Title & Text (Matching NotificationExpanded layout)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusTitle,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subStatusText,
                    color = Color(0xFFD5DAE0),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            }

            // Right: ETA Status Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(brandColor.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = etaText,
                    color = brandColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Progress is only drawn when the app reports it; many live activities never do.
        if (progressRatio != null) Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val cy = size.height / 2f
                    val strokeWidth = 4.dp.toPx()

                    // Background path line
                    drawLine(
                        color = Color(0x33FFFFFF),
                        start = Offset(6.dp.toPx(), cy),
                        end = Offset(width - 6.dp.toPx(), cy),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )

                    // Traveled progress fill line
                    val currentX = (6.dp.toPx() + (width - 12.dp.toPx()) * progressRatio).coerceIn(6.dp.toPx(), width - 6.dp.toPx())
                    drawLine(
                        color = brandColor,
                        start = Offset(6.dp.toPx(), cy),
                        end = Offset(currentX, cy),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )

                    // Start node dot (Origin)
                    drawCircle(color = brandColor, radius = 4.dp.toPx(), center = Offset(6.dp.toPx(), cy))

                    // Current position dot (Traveled position)
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(currentX, cy))
                    drawCircle(color = brandColor, radius = 4.dp.toPx(), center = Offset(currentX, cy))

                    // Destination node dot
                    drawCircle(color = Color(0xFF64748B), radius = 4.dp.toPx(), center = Offset(width - 6.dp.toPx(), cy))
                }
            }

            Text(
                text = "${(progressRatio * 100).toInt()}%",
                color = brandColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Action Buttons Row & Collapse Arrow (Matching NotificationExpanded)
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

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
