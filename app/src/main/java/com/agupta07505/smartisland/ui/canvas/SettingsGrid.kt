/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

class SettingsTile(
    val title: String,
    val icon: ImageVector,
    val value: String? = null,
    /** Drawn inverted: this one needs the user. */
    val urgent: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun SettingsGrid(tiles: List<SettingsTile>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { Tile(it, Modifier.weight(1f).fillMaxHeight()) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Tile(tile: SettingsTile, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val content = if (tile.urgent) scheme.onPrimary else scheme.onSurface
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(if (tile.urgent) scheme.primary else scheme.surface)
            .clickable(role = Role.Button, onClick = tile.onClick)
            .defaultMinSize(minHeight = 136.dp)
            .padding(18.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Icon(tile.icon, contentDescription = null, tint = content, modifier = Modifier.size(28.dp))
        Spacer(Modifier.weight(1f).defaultMinSize(minHeight = 24.dp))
        Text(tile.title, style = MaterialTheme.typography.titleMedium, color = content)
        if (tile.value != null) {
            Text(tile.value, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.72f))
        }
    }
}
