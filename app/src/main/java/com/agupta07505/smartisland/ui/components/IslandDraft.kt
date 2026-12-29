/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.agupta07505.smartisland.data.SmartIslandSettings
import com.agupta07505.smartisland.data.SmartIslandSettingsRepository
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
    initial: SmartIslandSettings,
    private val repository: SmartIslandSettingsRepository,
    private val scope: CoroutineScope
) {
    var value by mutableStateOf(initial)
        private set
    private var dragging = false
    private var writes = 0

    fun preview(change: (SmartIslandSettings) -> SmartIslandSettings) {
        dragging = true
        value = change(value)
    }

    fun save(write: suspend SmartIslandSettingsRepository.(SmartIslandSettings) -> Unit) {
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

    fun onStored(settings: SmartIslandSettings) {
        if (writes == 0 && !dragging) value = settings
    }
}
