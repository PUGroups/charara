package com.pugroups.charara

import com.badlogic.gdx.graphics.Color

/**
 * The few 2D drawing calls that the map picture needs. The game draws them through `Ui` (`UiPainter`); a small desktop tool
 * (tools/mappreview) draws the same picture with Java2D, so the map can be looked at and tuned without building the game.
 * Coordinates are design units, y grows downwards; `oy` is added to every y (the scroll of the map).
 */
interface Painter {
    /** Added to every y that is drawn. */
    var oy: Float
    /** Added to every x that is drawn (slides a whole map sideways); painters that cannot do it ignore it. */
    var ox: Float
        get() = 0f
        set(_) {}
    /** Height of the visible area, in design units (for skipping what is off the screen). */
    val viewH: Float
    /** Seconds since the screen opened (for things that move). */
    val time: Float

    fun rect(x: Float, y: Float, w: Float, h: Float, c: Color, a: Float = 1f)
    fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, a: Float = 1f)
    fun circle(cx: Float, cy: Float, r: Float, c: Color, a: Float = 1f)
    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, a: Float = 1f)
    /** A circle outline whose thickness is 6/64 of the radius. */
    fun ring(cx: Float, cy: Float, r: Float, c: Color, a: Float = 1f)
    /** A soft round glow: the alpha falls off smoothly to the edge. */
    fun glow(cx: Float, cy: Float, r: Float, c: Color, a: Float = 1f)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, c: Color, a: Float = 1f)
    /** Four corners clockwise from the top left, one colour each (a triangle: repeat a corner). */
    fun quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float,
             c1: Color, c2: Color, c3: Color, c4: Color, a: Float = 1f)
    fun gradV(x: Float, y: Float, w: Float, h: Float, top: Color, bottom: Color, a: Float = 1f)
    /** A convex polygon (x0, y0, x1, y1, ...) in one colour. The default is a fan of triangles. */
    fun poly(pts: FloatArray, c: Color, a: Float = 1f) {
        var i = 4
        while (i + 1 < pts.size) {
            quad(pts[0], pts[1], pts[i - 2], pts[i - 1], pts[i], pts[i + 1], pts[i], pts[i + 1], c, c, c, c, a)
            i += 2
        }
    }
    /** One line of text; (x, y) is the anchor as in `Ui.text`. */
    fun text(s: String, x: Float, y: Float, size: Float, c: Color, al: Al, weight: Int, a: Float = 1f)
    fun textW(s: String, size: Float, weight: Int): Float
    fun star(cx: Float, cy: Float, size: Float, c: Color, a: Float = 1f)
    /** A picture of the atlas (an `item_...` name), centred, `size` units square. The preview tool draws it too; a painter without pictures ignores it. */
    fun sprite(name: String, cx: Float, cy: Float, size: Float, a: Float = 1f) {}
}

/** `Painter` on top of the game's `Ui`. */
class UiPainter(private val ui: Ui) : Painter {
    override var oy = 0f
    override var ox = 0f
    override val viewH: Float get() = ui.h
    override val time: Float get() = ui.time

    override fun rect(x: Float, y: Float, w: Float, h: Float, c: Color, a: Float) = ui.rect(x + ox, y + oy, w, h, c, a)
    override fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, a: Float) = ui.rrect(x + ox, y + oy, w, h, r, c, a)
    override fun circle(cx: Float, cy: Float, r: Float, c: Color, a: Float) = ui.circle(cx + ox, cy + oy, r, c, a)
    override fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, a: Float) = ui.ellipse(cx + ox, cy + oy, rx, ry, c, a)
    override fun ring(cx: Float, cy: Float, r: Float, c: Color, a: Float) = ui.ring(cx + ox, cy + oy, r, c, a)
    override fun glow(cx: Float, cy: Float, r: Float, c: Color, a: Float) = ui.glow(cx + ox, cy + oy, r, c, a)
    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, c: Color, a: Float) = ui.line(x1 + ox, y1 + oy, x2 + ox, y2 + oy, width, c, a)
    override fun quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float,
                      c1: Color, c2: Color, c3: Color, c4: Color, a: Float) =
        ui.quad(x1 + ox, y1 + oy, x2 + ox, y2 + oy, x3 + ox, y3 + oy, x4 + ox, y4 + oy, c1, c2, c3, c4, a)
    override fun gradV(x: Float, y: Float, w: Float, h: Float, top: Color, bottom: Color, a: Float) = ui.gradV(x + ox, y + oy, w, h, top, bottom, a)
    override fun text(s: String, x: Float, y: Float, size: Float, c: Color, al: Al, weight: Int, a: Float) = ui.text(s, x + ox, y + oy, size, c, al, weight, a)
    override fun textW(s: String, size: Float, weight: Int) = ui.textW(s, size, weight)
    override fun star(cx: Float, cy: Float, size: Float, c: Color, a: Float) = ui.icon("star", cx + ox, cy + oy, size, c, a)
    override fun sprite(name: String, cx: Float, cy: Float, size: Float, a: Float) = ui.sprite(name, cx + ox, cy + oy, size, size, 0f, Pal.WHITE, a)
}
