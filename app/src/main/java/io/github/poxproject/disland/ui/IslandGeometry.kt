/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
// Modified for Disland by POX Project, 2026

package io.github.poxproject.disland.ui

import io.github.poxproject.disland.data.DislandSettings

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

    fun hasCompanion(settings: DislandSettings, notificationCount: Int): Boolean =
        settings.splitIslandEnabled && notificationCount >= 2

    fun collapsed(
        settings: DislandSettings,
        containerWidth: Float,
        hasCompanion: Boolean
    ): Collapsed {
        val companionSpace = if (hasCompanion) COMPANION_GAP + settings.height else 0f
        val groupWidth = settings.width + companionSpace
        // The main pill stays where it was placed (usually over the camera) and the companion
        // sits beside it; only the screen edges move the group. A pinched notch never moves.
        val maxShift = (containerWidth / 2f - EDGE_PADDING - groupWidth / 2f).coerceAtLeast(0f)
        val wanted = settings.xOffset + companionSpace / 2f
        val groupCenter = if (settings.pinchNotchEnabled) wanted else wanted.coerceIn(-maxShift, maxShift)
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

    fun expandedWidth(settings: DislandSettings, containerWidth: Float): Float =
        (containerWidth - settings.expandedScreenMargin * 2f)
            .coerceAtMost(MAX_EXPANDED_WIDTH)
            .coerceAtLeast(MIN_EXPANDED_WIDTH.coerceAtMost(containerWidth))

    data class Area(val left: Float, val top: Float, val right: Float, val bottom: Float)

    /**
     * The parts of the screen that belong to the island. Touches anywhere else go to the app
     * underneath, so this follows the visible shapes and not the box around them.
     */
    fun touchAreas(
        settings: DislandSettings,
        containerWidth: Float,
        expanded: Boolean,
        cardHeight: Float,
        notificationCount: Int
    ): List<Area> {
        val companion = hasCompanion(settings, notificationCount)
        if (!expanded) {
            val pill = collapsed(settings, containerWidth, companion)
            return listOf(
                Area(
                    pill.groupLeft - TOUCH_PADDING, pill.top - TOUCH_PADDING,
                    pill.groupRight + TOUCH_PADDING, pill.top + pill.height + TOUCH_PADDING
                )
            )
        }
        val halfCard = expandedWidth(settings, containerWidth) / 2f
        val cardBottom = settings.expandedTopMargin + cardHeight
        val card = Area(-halfCard, settings.expandedTopMargin, halfCard, cardBottom)
        if (!companion) return listOf(card)
        // Two notifications: one pill below the card. More: a pill and a circle.
        val rowWidth = settings.width + if (notificationCount > 2) COMPANION_GAP + settings.height else 0f
        val rowTop = cardBottom + COMPANION_GAP
        return listOf(
            card,
            Area(
                -rowWidth / 2f - TOUCH_PADDING, rowTop - TOUCH_PADDING,
                rowWidth / 2f + TOUCH_PADDING, rowTop + settings.height + TOUCH_PADDING
            )
        )
    }

    /** The other notifications sit in a row below the card in split mode. */
    fun expandedBottom(settings: DislandSettings, cardHeight: Float, hasCompanion: Boolean): Float =
        settings.expandedTopMargin.coerceAtLeast(0f) + cardHeight + EXPANDED_BOTTOM_SLOP +
            if (hasCompanion) COMPANION_GAP + settings.height else 0f
}
