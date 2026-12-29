/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import com.agupta07505.smartisland.data.SmartIslandSettings

/**
 * Single source of truth for where the island sits on screen.
 *
 * The Compose view draws the island while the overlay service decides which part of the
 * window receives touches. Both must agree, otherwise taps miss the pill or the overlay
 * swallows touches meant for the app underneath. All values are in dp and horizontal
 * positions are offsets from the centre of the container.
 */
internal object IslandGeometry {
    const val COMPANION_GAP = 8f
    const val EDGE_PADDING = 8f
    const val TOUCH_PADDING = 6f
    const val MIN_EXPANDED_WIDTH = 120f

    /** Keeps the card readable on tablets, foldables and in landscape. */
    const val MAX_EXPANDED_WIDTH = 480f

    /** Space kept around the pill when the window only wraps the pill (fallback mode). */
    const val FALLBACK_WINDOW_PADDING = 16f

    /** Room below the expanded card for its shadow and the spring overshoot. */
    const val EXPANDED_BOTTOM_SLOP = 36f

    data class Collapsed(
        val mainCenter: Float,
        val companionCenter: Float,
        val groupCenter: Float,
        val groupWidth: Float,
        val top: Float,
        val height: Float
    ) {
        val groupLeft: Float get() = groupCenter - groupWidth / 2f
        val groupRight: Float get() = groupCenter + groupWidth / 2f
    }

    fun hasCompanion(settings: SmartIslandSettings, notificationCount: Int): Boolean =
        settings.splitIslandEnabled && notificationCount >= 2

    fun collapsed(
        settings: SmartIslandSettings,
        containerWidth: Float,
        hasCompanion: Boolean
    ): Collapsed {
        val companionSpace = if (hasCompanion) COMPANION_GAP + settings.height else 0f
        val groupWidth = settings.width + companionSpace
        // A pinched notch is tied to the hardware cutout, so the main pill never moves for the
        // companion bubble or the screen edges; otherwise the whole group is kept on screen.
        val maxShift = (containerWidth / 2f - EDGE_PADDING - groupWidth / 2f).coerceAtLeast(0f)
        val groupCenter = if (settings.pinchNotchEnabled) {
            settings.xOffset + companionSpace / 2f
        } else {
            settings.xOffset.coerceIn(-maxShift, maxShift)
        }
        val groupLeft = groupCenter - groupWidth / 2f
        return Collapsed(
            mainCenter = groupLeft + settings.width / 2f,
            companionCenter = groupLeft + settings.width + COMPANION_GAP + settings.height / 2f,
            groupCenter = groupCenter,
            groupWidth = groupWidth,
            top = settings.yOffset,
            height = settings.height
        )
    }

    fun expandedWidth(settings: SmartIslandSettings, containerWidth: Float): Float =
        (containerWidth - settings.expandedScreenMargin * 2f)
            .coerceAtMost(MAX_EXPANDED_WIDTH)
            .coerceAtLeast(MIN_EXPANDED_WIDTH.coerceAtMost(containerWidth))

    /** The other notifications sit in a row below the card in split mode. */
    fun expandedBottom(settings: SmartIslandSettings, cardHeight: Float, hasCompanion: Boolean): Float =
        settings.expandedTopMargin.coerceAtLeast(0f) + cardHeight + EXPANDED_BOTTOM_SLOP +
            if (hasCompanion) COMPANION_GAP + settings.height else 0f
}
