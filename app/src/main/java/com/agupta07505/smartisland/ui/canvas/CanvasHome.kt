/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.canvas

import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.model.IslandMode
import com.agupta07505.smartisland.ui.components.ColorDots
import com.agupta07505.smartisland.ui.components.DemoActivities
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Whether the island runs, and what is missing if it can't. */
class IslandStatus(val enabled: Boolean, val allowed: Int, val required: Int) {
    val ready: Boolean get() = allowed == required
    val running: Boolean get() = enabled && ready
}

/**
 * The canvas at rest. Swiping it changes the activity the island plays; everything about that
 * activity, including its colour, is set right here.
 */
@Composable
fun CanvasHome(
    mode: IslandMode,
    accent: Long,
    status: IslandStatus,
    shownOnScreen: Boolean,
    navInset: Dp,
    onModeChange: (IslandMode) -> Unit,
    onAccentChange: (Long) -> Unit,
    onPower: (Boolean) -> Unit,
    onSetup: () -> Unit,
    onShowOnScreen: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onSettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(
        initialPage = DemoActivities.indexOfFirst { it.mode == mode }.coerceAtLeast(0),
        pageCount = { DemoActivities.size }
    )
    val currentOnModeChange by rememberUpdatedState(onModeChange)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1)
            .collect { currentOnModeChange(DemoActivities[it].mode) }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val controlsLimit = maxHeight * 0.68f
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pager,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val away = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue
                            alpha = 1f - away.coerceIn(0f, 1f) * 0.8f
                        }
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = stringResource(DemoActivities[page].label),
                        style = MaterialTheme.typography.displayLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
            Column(
                modifier = Modifier
                    .heightIn(max = controlsLimit)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = navInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ActivityStrip(
                    selected = pager.targetPage,
                    onSelect = { scope.launch { pager.animateScrollToPage(it) } }
                )
                ColorDots(
                    selected = accent,
                    onSelect = onAccentChange,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (status.ready) PowerPill(status.enabled, onPower) else SetupPill(status, onSetup)
                    if (status.running) {
                        SoftPill(
                            text = stringResource(if (shownOnScreen) R.string.home_hide else R.string.home_show),
                            onClick = { onShowOnScreen(!shownOnScreen) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SoftPill(stringResource(R.string.home_edit), onEdit, Modifier.weight(1f))
                        IconButton(
                            onClick = onSettings,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.tab_settings))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityStrip(selected: Int, onSelect: (Int) -> Unit) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (selected - 2).coerceAtLeast(0))
    LaunchedEffect(selected) { list.animateScrollToItem((selected - 2).coerceAtLeast(0)) }
    LazyRow(
        state = list,
        modifier = Modifier.selectableGroup(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(DemoActivities) { index, activity ->
            val isSelected = index == selected
            val ink = MaterialTheme.colorScheme.onBackground
            // The chosen one stretches like the island does
            val width by animateDpAsState(if (isSelected) 76.dp else 48.dp, label = "activityWidth")
            val fill by animateColorAsState(if (isSelected) ink else ink.copy(alpha = 0.08f), label = "activityFill")
            val label = stringResource(activity.label)
            Box(
                modifier = Modifier
                    .width(width)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(fill)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    activity.icon,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.background else ink,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/** The main switch, shaped like the island: filled when the island is on, an outline when off. */
@Composable
private fun PowerPill(enabled: Boolean, onPower: (Boolean) -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    val fill by animateColorAsState(if (enabled) ink else Color.Transparent, label = "powerFill")
    val content by animateColorAsState(if (enabled) MaterialTheme.colorScheme.background else ink, label = "powerContent")
    BigPill(
        title = stringResource(if (enabled) R.string.home_on else R.string.home_off),
        icon = Icons.Rounded.PowerSettingsNew,
        fill = fill,
        content = content,
        modifier = Modifier
            .border(2.dp, ink, CircleShape)
            .toggleable(value = enabled, role = Role.Switch, onValueChange = onPower)
    )
}

@Composable
private fun SetupPill(status: IslandStatus, onSetup: () -> Unit) {
    BigPill(
        title = stringResource(R.string.home_setup),
        detail = stringResource(R.string.home_setup_desc, status.allowed, status.required),
        icon = Icons.AutoMirrored.Rounded.ArrowForward,
        fill = MaterialTheme.colorScheme.onBackground,
        content = MaterialTheme.colorScheme.background,
        modifier = Modifier.clickable(role = Role.Button, onClick = onSetup)
    )
}

@Composable
private fun BigPill(
    title: String,
    icon: ImageVector,
    fill: Color,
    content: Color,
    modifier: Modifier,
    detail: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(fill)
            .then(modifier)
            .defaultMinSize(minHeight = 72.dp)
            .padding(start = 28.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = content)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.8f))
        }
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(content),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (content == MaterialTheme.colorScheme.background) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.background,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun SoftPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(ink.copy(alpha = 0.08f))
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = ink, textAlign = TextAlign.Center)
    }
}
