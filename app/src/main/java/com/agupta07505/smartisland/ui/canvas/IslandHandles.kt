/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.ui.IslandGeometry
import com.agupta07505.smartisland.ui.components.onCanvas
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class Grip { Body, Width, Height, Corner }

/** Applies a drag of ([dx], [dy]) dp to what the finger is holding. */
internal fun SmartIslandSettings.dragged(grip: Grip, dx: Float, dy: Float): SmartIslandSettings = when (grip) {
    Grip.Body -> copy(
        xOffset = (xOffset + dx).coerceIn(SmartIslandSettings.MIN_X_OFFSET, SmartIslandSettings.MAX_X_OFFSET),
        yOffset = (yOffset + dy).coerceIn(SmartIslandSettings.MIN_Y_OFFSET, SmartIslandSettings.MAX_Y_OFFSET)
    )
    // The pill grows from its centre, so the edge under the finger moves half as much
    Grip.Width -> copy(width = (width + dx * 2f).coerceIn(SmartIslandSettings.MIN_WIDTH, SmartIslandSettings.MAX_WIDTH))
    Grip.Height -> copy(height = (height + dy).coerceIn(SmartIslandSettings.MIN_HEIGHT, SmartIslandSettings.MAX_HEIGHT))
    Grip.Corner -> copy(
        // More than half the height looks the same, so the handle would seem stuck beyond it
        cornerRadius = (cornerRadius.coerceAtMost(height / 2f) + dx)
            .coerceIn(SmartIslandSettings.MIN_CORNER_RADIUS, height / 2f)
    )
}

/** Settles on whole values, and on the exact centre when close to it. */
internal fun SmartIslandSettings.settled(): SmartIslandSettings = copy(
    width = width.roundToInt().toFloat(),
    height = height.roundToInt().toFloat(),
    xOffset = if (abs(xOffset) < CENTER_SNAP) 0f else xOffset.roundToInt().toFloat(),
    yOffset = yOffset.roundToInt().toFloat(),
    cornerRadius = cornerRadius.roundToInt().toFloat()
)

private const val CENTER_SNAP = 5f

/**
 * Lies over the canvas while the island is being placed. Dragging anywhere moves the island;
 * the three dots around it change width, height and corners.
 */
@Composable
fun IslandHandles(
    settings: SmartIslandSettings,
    topInset: Dp,
    onDrag: ((SmartIslandSettings) -> SmartIslandSettings) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(settings)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnRelease by rememberUpdatedState(onRelease)
    var held by remember { mutableStateOf<Grip?>(null) }
    // Fixed for the length of a drag, so crossing the centre does not reverse it
    var mirrored by remember { mutableStateOf(false) }

    fun nudge(change: (SmartIslandSettings) -> SmartIslandSettings): Boolean {
        onDrag { change(it).settledSize() }
        onRelease()
        return true
    }

    val actions = listOf(
        CustomAccessibilityAction(stringResource(R.string.act_left)) { nudge { it.dragged(Grip.Body, -NUDGE, 0f) } },
        CustomAccessibilityAction(stringResource(R.string.act_right)) { nudge { it.dragged(Grip.Body, NUDGE, 0f) } },
        CustomAccessibilityAction(stringResource(R.string.act_up)) { nudge { it.dragged(Grip.Body, 0f, -NUDGE) } },
        CustomAccessibilityAction(stringResource(R.string.act_down)) { nudge { it.dragged(Grip.Body, 0f, NUDGE) } },
        CustomAccessibilityAction(stringResource(R.string.act_wider)) { nudge { it.dragged(Grip.Width, NUDGE / 2, 0f) } },
        CustomAccessibilityAction(stringResource(R.string.act_narrower)) { nudge { it.dragged(Grip.Width, -NUDGE / 2, 0f) } },
        CustomAccessibilityAction(stringResource(R.string.act_taller)) { nudge { it.dragged(Grip.Height, 0f, NUDGE / 2) } },
        CustomAccessibilityAction(stringResource(R.string.act_shorter)) { nudge { it.dragged(Grip.Height, 0f, -NUDGE / 2) } }
    )
    val description = stringResource(R.string.place_canvas)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics {
                contentDescription = description
                stateDescription = "${settings.width.roundToInt()} × ${settings.height.roundToInt()}"
                customActions = actions
            }
    ) {
        val containerWidth = maxWidth.value
        fun frame(of: SmartIslandSettings) = PillFrame(of.onCanvas(topInset), containerWidth)

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(containerWidth, topInset) {
                    detectDragGestures(
                        onDragStart = { at ->
                            val pill = frame(current)
                            mirrored = pill.mirrored
                            held = pill.gripAt(at.x.toDp().value, at.y.toDp().value)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragEnd = {
                            currentOnDrag { it.settled() }
                            currentOnRelease()
                            held = null
                        },
                        onDragCancel = {
                            currentOnDrag { it.settled() }
                            currentOnRelease()
                            held = null
                        }
                    ) { change, amount ->
                        change.consume()
                        val grip = held ?: return@detectDragGestures
                        val wasCentered = abs(current.xOffset) < CENTER_SNAP
                        val sign = if (grip != Grip.Body && mirrored) -1f else 1f
                        currentOnDrag { it.dragged(grip, sign * amount.x.toDp().value, amount.y.toDp().value) }
                        if (grip == Grip.Body && wasCentered != abs(current.xOffset) < CENTER_SNAP) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
        ) {
            val pill = frame(settings)
            if (held == Grip.Body) {
                val centered = abs(settings.xOffset) < CENTER_SNAP
                drawLine(
                    color = ink.copy(alpha = if (centered) 0.9f else 0.3f),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = if (centered) null else PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
                )
            }
            Grip.entries.filter { it != Grip.Body }.forEach { grip ->
                val (x, y) = pill.dot(grip)
                val at = Offset(x.dp.toPx(), y.dp.toPx())
                drawCircle(ink, (if (held == grip) 11 else 8).dp.toPx(), at)
                drawCircle(if (held == grip) ink else androidx.compose.ui.graphics.Color.White, 4.dp.toPx(), at)
            }
        }
        val pill = frame(settings)
        Text(
            text = when (held) {
                Grip.Body -> "${settings.xOffset.roundToInt()}, ${settings.yOffset.roundToInt()}"
                Grip.Corner -> "${settings.cornerRadius.roundToInt()}"
                else -> "${settings.width.roundToInt()} × ${settings.height.roundToInt()}"
            },
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            color = ink,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (pill.bottom + 40f).dp)
        )
    }
}

private fun SmartIslandSettings.settledSize() = copy(
    cornerRadius = cornerRadius.coerceAtMost(SmartIslandSettings.MAX_CORNER_RADIUS)
)

private const val NUDGE = 4f

/** Where the pill and its dots are on the canvas, in dp. */
internal class PillFrame(settings: SmartIslandSettings, containerWidth: Float) {
    private val geometry = IslandGeometry.collapsed(settings, containerWidth, hasCompanion = false)
    private val centerX = containerWidth / 2f + geometry.mainCenter
    private val halfWidth = settings.width / 2f
    private val top = geometry.top

    /** On the right half of the screen the dots swap sides, so none ends up off screen. */
    val mirrored = geometry.mainCenter > 1f
    private val side = if (mirrored) -1f else 1f
    val bottom = top + geometry.height

    fun dot(grip: Grip): Pair<Float, Float> = when (grip) {
        Grip.Width -> centerX + side * (halfWidth + DOT_GAP) to top + geometry.height / 2f
        Grip.Height -> centerX to bottom + DOT_GAP
        Grip.Corner -> centerX - side * halfWidth to bottom + DOT_GAP
        Grip.Body -> centerX to top + geometry.height / 2f
    }

    fun gripAt(x: Float, y: Float): Grip = listOf(Grip.Width, Grip.Height, Grip.Corner)
        .map { it to dot(it).let { (dx, dy) -> kotlin.math.hypot(x - dx, y - dy) } }
        .filter { it.second <= TOUCH_RADIUS }
        .minByOrNull { it.second }?.first ?: Grip.Body

    private companion object {
        const val DOT_GAP = 18f
        const val TOUCH_RADIUS = 26f
    }
}
