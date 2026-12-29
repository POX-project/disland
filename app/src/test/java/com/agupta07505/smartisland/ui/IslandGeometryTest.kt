/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.ui

import com.agupta07505.smartisland.data.SmartIslandSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandGeometryTest {
    private val base = SmartIslandSettings.Default

    @Test fun `single pill follows the offset`() {
        val pill = IslandGeometry.collapsed(base.copy(xOffset = 20f), 412f, hasCompanion = false)
        assertEquals(20f, pill.mainCenter, 0.01f)
        assertEquals(base.width, pill.groupWidth, 0.01f)
    }

    @Test fun `group stays on screen at both extremes`() {
        listOf(-300f, 300f).forEach { x ->
            val pill = IslandGeometry.collapsed(base.copy(xOffset = x), 360f, hasCompanion = true)
            assertTrue(pill.groupLeft >= -180f)
            assertTrue(pill.groupRight <= 180f)
        }
    }

    @Test fun `notch pill never moves for the companion`() {
        val settings = base.copy(pinchNotchEnabled = true, xOffset = 0f)
        assertEquals(0f, IslandGeometry.collapsed(settings, 412f, hasCompanion = true).mainCenter, 0.01f)
    }

    @Test fun `negative vertical offset is kept`() {
        assertEquals(-10f, IslandGeometry.collapsed(base.copy(yOffset = -10f), 412f, false).top, 0.01f)
    }

    @Test fun `card width is capped on wide screens`() {
        assertEquals(IslandGeometry.MAX_EXPANDED_WIDTH, IslandGeometry.expandedWidth(base, 1000f), 0.01f)
    }

    @Test fun `placed pill never moves for the companion`() {
        val alone = IslandGeometry.collapsed(base.copy(xOffset = 0f), 412f, hasCompanion = false)
        val split = IslandGeometry.collapsed(base.copy(xOffset = 0f), 412f, hasCompanion = true)
        assertEquals(alone.mainCenter, split.mainCenter, 0.01f)
    }

    @Test fun `open card leaves the space around it to the app`() {
        val split = base.copy(splitIslandEnabled = true)
        fun hit(x: Float, y: Float, count: Int) = IslandGeometry.touchAreas(split, 412f, true, 100f, count)
            .any { x > it.left && x < it.right && y > it.top && y < it.bottom }
        val below = base.expandedTopMargin + 100f + IslandGeometry.COMPANION_GAP + base.height / 2f
        assertTrue(hit(0f, base.expandedTopMargin + 50f, 1))
        assertTrue("companion pill", hit(0f, below, 2))
        assertTrue("beside the companion", !hit(150f, below, 2))
        assertTrue("below a single card", !hit(0f, below, 1))
        assertTrue("circle of three", hit(split.width / 2f + 10f, below, 3))
    }

    @Test fun `companion row extends the touch area`() {
        val without = IslandGeometry.expandedBottom(base, 100f, hasCompanion = false)
        val with = IslandGeometry.expandedBottom(base, 100f, hasCompanion = true)
        assertEquals(base.height + IslandGeometry.COMPANION_GAP, with - without, 0.01f)
    }
}
