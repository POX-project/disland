/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** The app and the overlay draw the same island in the same place, so only one may show it. */
internal object InAppIsland {
    /** True while the app shows its own island; the overlay steps aside. */
    val isShown = MutableStateFlow(false)
}
