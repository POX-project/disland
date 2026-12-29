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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.poxproject.disland.R
import io.github.poxproject.disland.data.DislandCommand
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.di.DislandRepositories
import io.github.poxproject.disland.model.IslandNotification
import io.github.poxproject.disland.ui.triggerHapticVibration
import io.github.poxproject.disland.util.formatNotificationTime

@Composable
fun DownloadExpanded(
    notification: IslandNotification,
    bottomPadding: Dp,
    onOpenNotification: () -> Unit,
    onCollapse: () -> Unit,
    settings: DislandSettings = DislandSettings.Default
) {
    val context = LocalContext.current
    val isDone = remember(notification) { notification.isDownloadDone }
    val textCombined = remember(notification) { "${notification.title} ${notification.text}".lowercase() }
    val uploadKeywords = listOf("upload", "uploading", "sending", "posting", "exporting", "backing up", "backup")
    val isUpload = remember(textCombined) { uploadKeywords.any { textCombined.contains(it) } }

    val accentColor = if (isDone) Color(0xFF10B981) else Color(settings.transferColor)
    val containerBadgeBg = accentColor.copy(alpha = 0.2f)

    val progressFraction = remember(notification.progress, notification.progressMax, isDone) {
        if (isDone) {
            1f
        } else if (notification.progressMax > 0) {
            (notification.progress.toFloat() / notification.progressMax.toFloat()).coerceIn(0f, 1f)
        } else {
            null // Unknown size: show an indeterminate bar instead of a made-up percentage.
        }
    }

    val pctText = remember(notification.progress, notification.progressMax, isDone) {
        if (isDone) {
            "100%"
        } else if (notification.progressMax > 0) {
            "${((progressFraction ?: 0f) * 100).toInt()}%"
        } else {
            ""
        }
    }

    // Strip out duplicate percentage text from subtitle so percentage is displayed ONCE on the right side
    val cleanSubtitle = remember(notification.text, isDone, isUpload) {
        val cleaned = notification.text
            .replace(Regex("""\s*[•·-]?\s*\d+%\s*"""), "")
            .replace(Regex("""\s*\d+%\s*[•·-]?\s*"""), "")
            .trim()
        if (cleaned.isNotBlank()) {
            cleaned
        } else if (isDone) {
            if (isUpload) "Upload complete" else "Download complete"
        } else {
            if (isUpload) "Uploading..." else "Downloading..."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clickable {
                if (notification.contentIntent != null) {
                    onOpenNotification()
                } else {
                    onCollapse()
                }
            }
            .padding(
                start = settings.expandedContentHorizontalPadding.dp,
                top = settings.expandedContentVerticalPadding.dp,
                end = settings.expandedContentHorizontalPadding.dp,
                bottom = bottomPadding
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Row matching NotificationExpanded alignment
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // App Icon (42.dp matching NotificationExpanded)
            val largeIcon = notification.largeIcon
            val icon = notification.icon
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
                        .background(accentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = notification.appName.firstOrNull()?.uppercase() ?: "D",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Title & Subtitle Column matching NotificationExpanded font sizes
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notification.title.ifBlank { if (isUpload) "Uploading file" else "Downloading file" },
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 17.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = cleanSubtitle,
                    color = Color(0xFFD5DAE0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                )
            }

            // Right side: Badge Tag & Timestamp
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(containerBadgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isUpload) "Uploaded" else "Complete",
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            CustomBadgeTransferIcon(
                                isUpload = isUpload,
                                color = accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isUpload) "Uploading" else "Downloading",
                                color = accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text(
                    text = formatNotificationTime(notification.timeMillis),
                    color = Color(0xFFB7C0CA),
                    fontSize = 11.sp
                )
            }
        }

        // Progress Bar & Percentage Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val barModifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
            if (progressFraction != null) {
                Box(modifier = barModifier.background(Color(0x33FFFFFF))) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accentColor)
                    )
                }
            } else {
                LinearProgressIndicator(
                    modifier = barModifier,
                    color = accentColor,
                    trackColor = Color(0x33FFFFFF)
                )
            }

            if (pctText.isNotEmpty()) {
                Text(
                    text = pctText,
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Action Intents & Dismiss Button
        val showBottomRow = notification.actionIntents.isNotEmpty() || isDone || notification.contentIntent != null
        if (showBottomRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isDone) {
                        IslandActionChip(
                            text = stringResource(R.string.expanded_action_dismiss),
                            icon = Icons.Rounded.Close,
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White,
                            onClick = {
                                triggerHapticVibration(context)
                                val repo = DislandRepositories.notificationRepository(context)
                                repo.removeNotification(notification.key)
                                repo.sendCommand(DislandCommand.CancelNotification(notification.key))
                                onCollapse()
                            }
                        )

                        // Open Action (if contentIntent is available and no explicit open action exists)
                        val hasOpenAction = notification.actionIntents.any {
                            it.title.equals("open", ignoreCase = true) ||
                            it.title.equals("abrir", ignoreCase = true) ||
                            it.title.equals("打开", ignoreCase = true)
                        }
                        if (!hasOpenAction && notification.contentIntent != null) {
                            IslandActionChip(
                                text = stringResource(R.string.expanded_action_open),
                                onClick = {
                                    triggerHapticVibration(context)
                                    onOpenNotification()
                                }
                            )
                        }
                    }

                    // Relevant Action Intents
                    val relevantActions = if (isDone) {
                        notification.actionIntents.filter { action ->
                            val title = action.title.lowercase()
                            !title.contains("pause") && !title.contains("cancel") && !title.contains("stop")
                        }
                    } else {
                        notification.actionIntents
                    }

                    relevantActions.forEach { action ->
                        IslandActionChip(
                            text = action.title,
                            onClick = { performOngoingAction(context, notification, action, onCollapse) }
                        )
                    }
                }

                IslandOpenAppButton(onClick = {
                    triggerHapticVibration(context)
                    onOpenNotification()
                })
            }
        }
    }
}

@Composable
private fun CustomBadgeTransferIcon(
    isUpload: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val strokeWidth = 1.6.dp.toPx()
        val arrowHeadWidth = 3f.dp.toPx()
        val arrowHeadHeight = 3f.dp.toPx()
        val shaftLength = 5.dp.toPx()

        val tipY = if (isUpload) cy - shaftLength / 2f else cy + shaftLength / 2f
        val tailY = if (isUpload) cy + shaftLength / 2f else cy - shaftLength / 2f

        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(cx, tailY),
            end = androidx.compose.ui.geometry.Offset(cx, tipY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        val wingY = if (isUpload) tipY + arrowHeadHeight else tipY - arrowHeadHeight
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx - arrowHeadWidth, wingY)
            lineTo(cx, tipY)
            lineTo(cx + arrowHeadWidth, wingY)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        )
    }
}
