/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.agupta07505.smartisland.R

val AccentColors = listOf(0xFF10B981L, 0xFF38BDF8L, 0xFF6366F1L, 0xFFFF6B9AL, 0xFFEF4444L, 0xFFF59E0BL, 0xFF8B5CF6L)
val LightColors = listOf(0xFFFFFFFFL, 0xFF000000L, 0xFF38BDF8L, 0xFF10B981L, 0xFFF59E0BL, 0xFFFF6B9AL, 0xFF8B5CF6L)
val IslandColors = listOf(0xFF000000L, 0xFF18181BL, 0xFF1E293BL, 0xFF172554L, 0xFF3B0764L, 0xFF450A0AL, 0xFF052E16L)

private val Rainbow = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)

/** Row of colours; the last dot opens a picker for any other colour. */
@Composable
fun ColorDots(
    selected: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Long> = AccentColors
) {
    var picking by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth().widthIn(max = 420.dp)) {
        colors.forEach { value ->
            Dot(
                selected = value == selected,
                description = hex(value),
                brush = Brush.linearGradient(listOf(Color(value), Color(value))),
                onClick = { onSelect(value) },
                modifier = Modifier.weight(1f)
            )
        }
        Dot(
            selected = selected !in colors,
            description = stringResource(R.string.dialog_color_picker_title),
            brush = Brush.sweepGradient(Rainbow),
            onClick = { picking = true },
            modifier = Modifier.weight(1f)
        )
    }
    if (picking) {
        ColorPickerDialog(
            initial = selected,
            onDismiss = { picking = false },
            onSave = {
                picking = false
                onSelect(it)
            }
        )
    }
}

@Composable
private fun Dot(selected: Boolean, description: String, brush: Brush, onClick: () -> Unit, modifier: Modifier) {
    val ring = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(36.dp)
                .then(if (selected) Modifier.border(2.5.dp, ring, CircleShape) else Modifier)
        )
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(brush)
                .border(1.dp, ring.copy(alpha = 0.18f), CircleShape)
        )
    }
}

private fun hex(value: Long) = "#%06X".format(value and 0xFFFFFFL)

/** Touch a field of shades and a strip of hues instead of mixing red, green and blue. */
@Composable
private fun ColorPickerDialog(initial: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    val start = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toInt(), it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var saturation by remember { mutableFloatStateOf(start[1]) }
    var brightness by remember { mutableFloatStateOf(start[2]) }
    val color = Color.hsv(hue.coerceIn(0f, 360f), saturation, brightness)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_color_picker_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        hex(color.toArgb().toLong()),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (color.luminance() > 0.4f) Color.Black else Color.White
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .touchFraction { x, y ->
                            saturation = x
                            brightness = 1f - y
                        }
                        .drawBehind {
                            drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f))))
                            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                            marker(Offset(saturation * size.width, (1f - brightness) * size.height), color)
                        }
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .touchFraction { x, _ -> hue = x * 360f }
                        .drawBehind {
                            drawRect(Brush.horizontalGradient(Rainbow))
                            marker(Offset(hue / 360f * size.width, size.height / 2f), Color.hsv(hue.coerceIn(0f, 360f), 1f, 1f))
                        }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(color.toArgb().toLong() and 0xFFFFFFFFL) }) { Text(stringResource(R.string.btn_save_color)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) } }
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.marker(center: Offset, fill: Color) {
    val r = 13.dp.toPx()
    val at = Offset(center.x.coerceIn(r, size.width - r), center.y.coerceIn(r, size.height - r))
    drawCircle(fill, r, at)
    drawCircle(Color.White, r, at, style = Stroke(3.dp.toPx()))
}

@Composable
private fun Modifier.touchFraction(onTouch: (Float, Float) -> Unit): Modifier {
    val current by rememberUpdatedState(onTouch)
    return pointerInput(Unit) {
        fun report(position: Offset) =
            current((position.x / size.width).coerceIn(0f, 1f), (position.y / size.height).coerceIn(0f, 1f))
        awaitEachGesture {
            val down = awaitFirstDown()
            down.consume()
            report(down.position)
            drag(down.id) {
                it.consume()
                report(it.position)
            }
        }
    }
}
