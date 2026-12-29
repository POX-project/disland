/*
 * Smart Island (2026)
 * © Animesh Gupta — github.com/agupta07505
 * Licensed under the GNU GPL v3 License
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.agupta07505.smartisland.service

import android.annotation.SuppressLint
import android.graphics.Region
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import androidx.annotation.RequiresApi

/**
 * Keeps the touchable part of an overlay window equal to what [compute] describes, through the
 * public API of Android 13. The window can then cover the whole screen and never has to be
 * resized: a resized window is moved a few frames after its content was drawn for the new size,
 * which showed as the island jumping sideways.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class TouchRegion(private val view: View, private val compute: (Region) -> Unit) :
    ViewTreeObserver.OnPreDrawListener {
    private var applied: Region? = null
    private var observer: ViewTreeObserver? = null

    /** [view] must be attached. Returns false when the window cannot limit its touches. */
    fun start(): Boolean {
        if (view.rootSurfaceControl == null) return false
        update()
        observer = view.viewTreeObserver.also { it.addOnPreDrawListener(this) }
        return true
    }

    fun stop() {
        observer?.takeIf { it.isAlive }?.removeOnPreDrawListener(this)
        observer = null
    }

    // Everything that moves the island also draws it
    override fun onPreDraw(): Boolean {
        update()
        return true
    }

    private fun update() {
        val region = Region().also(compute)
        if (region == applied) return
        view.rootSurfaceControl?.setTouchableRegion(region) ?: return
        applied = region
    }
}

/** Calls [action] when the screen is touched outside the window. That touch still reaches the app. */
@SuppressLint("ClickableViewAccessibility")
internal fun View.onTouchOutside(action: () -> Unit) = setOnTouchListener { _, event ->
    if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) action()
    false
}
