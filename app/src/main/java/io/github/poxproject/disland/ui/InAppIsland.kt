/*
 * Disland (2026)
 * © POX Project — github.com/POX-project
 * Licensed under the GNU GPL v3 License
 * Based on Smart Island by Animesh Gupta
 */

package io.github.poxproject.disland.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** The app and the overlay draw the same island in the same place, so only one may show it. */
internal object InAppIsland {
    /** True while the app shows its own island; the overlay steps aside. */
    val isShown = MutableStateFlow(false)
}
