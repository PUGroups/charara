package com.pugroups.charara

import kotlin.math.abs

/**
 * Horizontal drag-to-pan with a little inertia, inside a rectangle. `pos` is the content coordinate at the left edge of the view.
 * `target` (when set) glides the view to a place, used to focus on something.
 */
class HScroll {
    var pos = 0f
    private var vel = 0f
    private var armed = false
    var dragging = false
        private set
    var target = -1f

    fun update(ui: Ui, dt: Float, x: Float, y: Float, w: Float, h: Float, content: Float, view: Float, active: Boolean = true) {
        val max = maxOf(0f, content - view)
        val p = ui.ptr
        if (active && ui.enabled && p.pressed && ui.inside(p.x, p.y, x, y, w, h)) { armed = true; dragging = false; vel = 0f; target = -1f }
        if (armed && p.down && active) {
            if (dragging || abs(p.x - p.downX) > 14f) {
                dragging = true
                pos -= p.dx
                vel = -p.dx / maxOf(dt, 0.001f)
            }
        } else {
            armed = false
            dragging = false
            if (target >= 0f) {
                pos += (target - pos) * (1f - Math.pow(0.004, dt.toDouble()).toFloat())
                if (abs(target - pos) < 0.5f) { pos = target; target = -1f }
            } else {
                pos += vel * dt
                vel *= Math.pow(0.02, dt.toDouble()).toFloat()
                if (abs(vel) < 8f) vel = 0f
            }
        }
        if (active && ui.enabled && p.wheel != 0f && ui.inside(p.x, p.y, x, y, w, h)) pos += p.wheel * 60f
        if (pos < 0f) { pos = 0f; vel = 0f }
        if (pos > max) { pos = max; vel = 0f }
        if (target > max) target = max
    }

    /** Glides to show content coordinate `c` in the middle of a view `view` wide. */
    fun focus(c: Float, view: Float, content: Float) { target = (c - view / 2f).coerceIn(0f, maxOf(0f, content - view)) }
}
