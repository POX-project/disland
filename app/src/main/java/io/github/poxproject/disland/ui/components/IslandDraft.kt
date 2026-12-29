/*
 * Disland (2026)
 * © POX Project — github.com/POX-project
 * Licensed under the GNU GPL v3 License
 * Based on Smart Island by Animesh Gupta
 */

package io.github.poxproject.disland.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.poxproject.disland.data.DislandSettings
import io.github.poxproject.disland.data.DislandSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * What the island in the app looks like right now, ahead of what is stored.
 *
 * Stored values are ignored while something is being dragged or written; taking them in
 * between made the island jump back and forth.
 */
@Stable
class IslandDraft(
    initial: DislandSettings,
    private val repository: DislandSettingsRepository,
    private val scope: CoroutineScope
) {
    var value by mutableStateOf(initial)
        private set
    private var dragging = false
    private var writes = 0

    fun preview(change: (DislandSettings) -> DislandSettings) {
        dragging = true
        value = change(value)
    }

    fun save(write: suspend DislandSettingsRepository.(DislandSettings) -> Unit) {
        dragging = false
        writes++
        val target = value
        scope.launch {
            try {
                repository.write(target)
            } finally {
                writes--
            }
            if (writes == 0 && !dragging) value = repository.settings.first()
        }
    }

    fun onStored(settings: DislandSettings) {
        if (writes == 0 && !dragging) value = settings
    }
}
