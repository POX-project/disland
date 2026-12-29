/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.components

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** One adjustable property of the island. [onChange] previews, [onDone] saves. */
class Level(
    val label: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val step: Float,
    val format: (Float) -> String,
    val onChange: (Float) -> Unit,
    val onDone: () -> Unit
)

/**
 * Pick a property, then drag the one bar below. Only used next to the live island, so the
 * effect of every movement is visible while it happens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelPicker(
    levels: List<Level>,
    modifier: Modifier = Modifier,
    below: @Composable (selected: Int) -> Unit = {}
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val index = selected.coerceIn(levels.indices)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            levels.forEachIndexed { i, level ->
                StudioChip(label = level.label, selected = i == index, onClick = { selected = i })
            }
        }
        LevelBar(levels[index])
        below(index)
    }
}

/** An island-shaped bar that fills up. Drag anywhere on it, or tap a point. */
@Composable
fun LevelBar(level: Level, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val current by rememberUpdatedState(level)
    var widthPx by remember { mutableFloatStateOf(1f) }
    var raw by remember { mutableFloatStateOf(level.value) }
    val span = level.range.endInclusive - level.range.start
    val fraction = ((level.value - level.range.start) / span).coerceIn(0f, 1f)

    fun set(value: Float) {
        val snapped = snapToStep(value, current.range, current.step)
        if (snapped != current.value) current.onChange(snapped)
    }

    val dragState = rememberDraggableState { delta ->
        val range = current.range
        raw = (raw + delta / widthPx * (range.endInclusive - range.start)).coerceIn(range)
        set(raw)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1).toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val range = current.range
                    set(range.start + offset.x / widthPx * (range.endInclusive - range.start))
                    current.onDone()
                }
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                onDragStarted = { raw = current.value },
                onDragStopped = { current.onDone() }
            )
            .clearAndSetSemantics {
                contentDescription = level.label
                stateDescription = level.format(level.value)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    level.value.coerceIn(level.range), level.range,
                    ((span / level.step).roundToInt() - 1).coerceAtLeast(0)
                )
                setProgress { target ->
                    set(target)
                    current.onDone()
                    true
                }
            }
    ) {
        BarText(level, scheme.onSurface)
        // The same text in the inverse colour, revealed together with the filled part
        Box(
            Modifier
                .matchParentSize()
                .drawWithContent {
                    val filled = RoundRect(0f, 0f, size.width * fraction, size.height, CornerRadius(size.height / 2f))
                    clipPath(Path().apply { addRoundRect(filled) }) {
                        drawRect(scheme.primary)
                        this@drawWithContent.drawContent()
                    }
                }
        ) {
            BarText(level, scheme.onPrimary)
        }
    }
}

internal fun snapToStep(value: Float, range: ClosedFloatingPointRange<Float>, step: Float): Float =
    (range.start + ((value - range.start) / step).roundToInt() * step).coerceIn(range)

@Composable
private fun BarText(level: Level, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(level.label, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, modifier = Modifier.weight(1f))
        Text(
            level.format(level.value),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = 1
        )
    }
}
