package com.pugroups.charara

import kotlin.math.abs

/** Vertical drag-to-scroll with a little inertia. */
class Scroller {
    var offset = 0f
    private var vel = 0f
    var isDragging = false
        private set

    /** `allow` is false while the movement of the finger belongs to something else (a sideways swipe between countries). */
    fun update(ui: Ui, dt: Float, content: Float, view: Float, allow: Boolean = true) {
        val max = maxOf(0f, content - view)
        val p = ui.ptr
        if (allow && ui.enabled && p.down && (isDragging || p.travel > 14f) && p.downY > 0f) {
            isDragging = true
            offset -= p.dy
            vel = -p.dy / maxOf(dt, 0.001f)
        } else {
            isDragging = false
            offset += vel * dt
            vel *= Math.pow(0.02, dt.toDouble()).toFloat()
            if (abs(vel) < 8f) vel = 0f
        }
        if (allow && p.wheel != 0f && ui.enabled) offset += p.wheel * 60f
        if (offset < 0f) { offset = 0f; vel = 0f }
        if (offset > max) { offset = max; vel = 0f }
    }

    /** Stops any glide (before moving the view by hand). */
    fun stop() { vel = 0f }
}
