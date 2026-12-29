/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.service

import android.app.Activity
import android.graphics.Region
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class TouchRegionTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()

    private fun View.windowRegion(): Region? {
        val root = rootSurfaceControl!!
        return root.javaClass.getDeclaredField("mTouchableRegion").apply { isAccessible = true }.get(root) as Region?
    }

    @Test
    fun windowOnlyTakesTouchesOnTheIsland() {
        val view = View(activity).also { activity.setContentView(it) }
        var right = 100
        val region = TouchRegion(view) { it.set(0, 0, right, 40) }
        assertTrue(region.start())
        assertEquals(Region(0, 0, 100, 40), view.windowRegion())

        right = 300
        view.viewTreeObserver.dispatchOnPreDraw()
        assertEquals("follows the island", Region(0, 0, 300, 40), view.windowRegion())

        region.stop()
        right = 10
        view.viewTreeObserver.dispatchOnPreDraw()
        assertEquals(Region(0, 0, 300, 40), view.windowRegion())
    }

    @Test
    fun onlyOutsideTouchesClose() {
        val view = View(activity).also { activity.setContentView(it) }
        var closed = 0
        view.onTouchOutside { closed++ }
        fun send(action: Int) = MotionEvent.obtain(SystemClock.uptimeMillis(), SystemClock.uptimeMillis(), action, 5f, 5f, 0)
            .let { view.dispatchTouchEvent(it); it.recycle() }
        send(MotionEvent.ACTION_DOWN)
        send(MotionEvent.ACTION_UP)
        assertEquals(0, closed)
        send(MotionEvent.ACTION_OUTSIDE)
        assertEquals(1, closed)
    }
}
