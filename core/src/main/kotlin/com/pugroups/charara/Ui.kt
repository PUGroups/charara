package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.graphics.g2d.NinePatch
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.glutils.HdpiUtils
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Disposable
import com.badlogic.gdx.utils.viewport.ExtendViewport
import com.pugroups.charara.logic.Arabic
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

enum class Al { L, C, R }

/** The game's colours: the dark attic palette of the web version. */
object Pal {
    private val cache = HashMap<String, Color>()
    /** Shared colour objects: never modify one. */
    fun hex(s: String): Color = cache.getOrPut(s) { Color.valueOf(s) }
    val BG = hex("#140d08")
    val PANEL = hex("#22160e")
    val PANEL2 = hex("#2e1f14")
    val LINE = hex("#432e1d")
    val INK = hex("#f4e7c9")
    val MUTED = hex("#b8a583")
    val GOLD = hex("#e9bb62")
    val GOLD2 = hex("#c8952e")
    val TEAL = hex("#43bdae")
    val RED = hex("#e0644d")
    val BLACK = hex("#000000")
    val WHITE = hex("#ffffff")
    val STAGE = hex("#0d0805")
}

/** One finger, in design units (x from the left of the 720-wide column, y from the top). */
class Pointer {
    var down = false
    var x = 0f
    var y = 0f
    var downX = 0f
    var downY = 0f
    var downAt = 0L
    /** Set for exactly one frame. */
    var pressed = false
    var released = false
    var tap = false
    var tapX = 0f
    var tapY = 0f
    /** Movement since the previous frame. */
    var dx = 0f
    var dy = 0f
    var lastX = 0f
    var lastY = 0f
    var travel = 0f
    var wheel = 0f
    /** Second finger (pinch). */
    var down2 = false
    var x2 = 0f
    var y2 = 0f
}

/**
 * Immediate-mode drawing on a 720-wide design column (more height on tall phones, more width on wide screens).
 * y grows downwards like the web version's layout; every primitive converts to libGDX's y-up world.
 */
class Ui : InputAdapter(), Disposable {
    val camera = OrthographicCamera()
    val viewport = ExtendViewport(DW, DH, camera)
    lateinit var batch: SpriteBatch
    val art = Art()
    val fonts = Fonts()
    val ptr = Pointer()
    /** Width and height of the whole visible area in design units; the column is `ox` from the left. */
    var w = DW
    var h = DH
    var ox = 0f
    /** While false, taps do not hit anything (a modal is above). */
    var enabled = true
    var time = 0f
    var onBack: (() -> Unit)? = null

    // the drawing shapes live in the sprite atlas (tools/add-shapes.py), so shapes and sprites are drawn from one texture
    private lateinit var white: TextureRegion
    private lateinit var circleR: TextureRegion
    private lateinit var ringR: TextureRegion
    private lateinit var softR: TextureRegion
    private lateinit var rr: NinePatch
    private lateinit var rrReg: TextureRegion
    private val bakeProj = Matrix4()
    private val gl = GlyphLayout()
    private val visCache = HashMap<String, String>()
    private val tmp = Vector2()
    private val quadV = FloatArray(20)

    fun create() {
        batch = SpriteBatch()
        art.load()
        // the middle of the white block only: its edge would blend with the clear gap around it
        val w0 = art.r("shape_white")
        white = TextureRegion(w0.texture, w0.regionX + 2, w0.regionY + 2, 4, 4)
        circleR = art.r("shape_circle")
        ringR = art.r("shape_ring")
        softR = art.r("shape_soft")
        rrReg = art.r("shape_rr")
        rr = NinePatch(rrReg, 60, 60, 60, 60)
        Gdx.input.inputProcessor = this
        Gdx.input.setCatchKey(Input.Keys.BACK, true)
    }

    // ---------- frame ----------
    /** Pixels left empty at the top of the screen for the phone's camera. The game is drawn below them. */
    var inset = 0
        private set

    fun resize(width: Int, height: Int, top: Int = inset) {
        inset = top.coerceIn(0, height / 2)
        // the viewport starts at the bottom of the screen, so a lower one leaves the strip at the top
        viewport.update(width, height - inset, true)
        w = viewport.worldWidth
        h = viewport.worldHeight
        ox = (w - DW) / 2f
        fonts.pxPerUnit = viewport.screenWidth.toFloat() / w
    }

    fun begin(dt: Float) {
        time += dt
        Gdx.gl.glClearColor(Pal.BG.r, Pal.BG.g, Pal.BG.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        viewport.apply()
        batch.projectionMatrix = camera.combined
        batch.begin()
        enabled = true
        val p = ptr
        p.dx = 0f; p.dy = 0f
        if (p.down) {
            p.dx = p.x - p.lastX; p.dy = p.y - p.lastY
            p.lastX = p.x; p.lastY = p.y
            p.travel = maxOf(p.travel, hypot(p.x - p.downX, p.y - p.downY))
        }
    }

    /**
     * Draws with `draw` into a frame buffer instead of the screen. The buffer shows the design space [0, wd] x [0, ht] (y down, as
     * everywhere), `scale` pixels per unit. This is how the pictures that never change (the maps) are kept as textures. The
     * buffer comes out with v = 0 at the bottom: draw it with `image(..., v = 1f, v2 = 0f)`.
     */
    fun renderTo(fb: FrameBuffer, wd: Float, ht: Float, scale: Float, draw: () -> Unit) {
        batch.end()
        val oldW = w; val oldH = h; val oldOx = ox; val oldPx = fonts.pxPerUnit
        fb.begin()
        Gdx.gl.glClearColor(0f, 0f, 0f, 0f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        bakeProj.setToOrtho2D(0f, 0f, wd, ht)
        batch.projectionMatrix = bakeProj
        w = wd; h = ht; ox = 0f; fonts.pxPerUnit = scale
        batch.begin()
        // the alpha channel must add up like the colours do, or the soft edges would come out see-through
        batch.setBlendFunctionSeparate(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, GL20.GL_ONE, GL20.GL_ONE_MINUS_SRC_ALPHA)
        try {
            draw()
        } finally {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA)
            batch.end()
            fb.end()
            w = oldW; h = oldH; ox = oldOx; fonts.pxPerUnit = oldPx
            viewport.apply()
            batch.projectionMatrix = camera.combined
            batch.begin()
        }
    }

    /**
     * Runs `draw` with GL set up for 3D inside a rectangle of the design column (depth test, back faces culled, drawing clipped to
     * the rectangle). The 2D batch is paused meanwhile and restored afterwards.
     */
    fun scene3d(x: Float, y: Float, wd: Float, ht: Float, draw: () -> Unit) {
        batch.end()
        val k = viewport.screenWidth / w
        val px = Math.round(viewport.screenX + (ox + x) * k)
        val py = Math.round(viewport.screenY + (h - y - ht) * k)
        val pw = Math.max(1, Math.round(wd * k))
        val ph = Math.max(1, Math.round(ht * k))
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST)
        HdpiUtils.glScissor(px, py, pw, ph)
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT)
        HdpiUtils.glViewport(px, py, pw, ph)
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL)
        Gdx.gl.glEnable(GL20.GL_CULL_FACE)
        Gdx.gl.glCullFace(GL20.GL_BACK)
        try {
            draw()
        } finally {
            Gdx.gl.glDisable(GL20.GL_CULL_FACE)
            Gdx.gl.glDisable(GL20.GL_DEPTH_TEST)
            Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST)
            viewport.apply()
            batch.projectionMatrix = camera.combined
            batch.begin()
        }
    }

    fun end() {
        batch.end()
        val p = ptr
        p.pressed = false; p.released = false; p.tap = false; p.wheel = 0f
    }

    // ---------- input ----------
    private fun design(sx: Int, sy: Int, out: Pointer, second: Boolean) {
        tmp.set(sx.toFloat(), sy.toFloat())
        viewport.unproject(tmp)
        val x = tmp.x - ox
        val y = h - tmp.y
        if (second) { out.x2 = x; out.y2 = y } else { out.x = x; out.y = y }
    }

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        val p = ptr
        if (pointer == 0) {
            design(screenX, screenY, p, false)
            p.down = true; p.pressed = true
            p.downX = p.x; p.downY = p.y; p.lastX = p.x; p.lastY = p.y; p.travel = 0f
            p.downAt = System.currentTimeMillis()
        } else if (pointer == 1) {
            design(screenX, screenY, p, true); p.down2 = true
        }
        return true
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        if (pointer == 0) design(screenX, screenY, ptr, false) else if (pointer == 1) design(screenX, screenY, ptr, true)
        return true
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        val p = ptr
        if (pointer == 0) {
            design(screenX, screenY, p, false)
            p.travel = maxOf(p.travel, hypot(p.x - p.downX, p.y - p.downY))
            p.released = true
            if (p.travel < 26f && System.currentTimeMillis() - p.downAt < 700) { p.tap = true; p.tapX = p.x; p.tapY = p.y }
            p.down = false
        } else if (pointer == 1) p.down2 = false
        return true
    }

    override fun scrolled(amountX: Float, amountY: Float): Boolean { ptr.wheel += amountY; return true }

    override fun keyDown(keycode: Int): Boolean {
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) { onBack?.invoke(); return true }
        return false
    }

    fun inside(px: Float, py: Float, x: Float, y: Float, w: Float, h: Float) = px >= x && px <= x + w && py >= y && py <= y + h

    /** True on the frame a tap lands inside the rectangle. */
    fun tapped(x: Float, y: Float, w: Float, h: Float) = enabled && ptr.tap && inside(ptr.tapX, ptr.tapY, x, y, w, h)

    /** True while a finger that started inside the rectangle is still on it. */
    fun held(x: Float, y: Float, w: Float, h: Float) = enabled && ptr.down && inside(ptr.downX, ptr.downY, x, y, w, h) && inside(ptr.x, ptr.y, x, y, w, h)

    // ---------- shapes ----------
    private fun col(c: Color, a: Float) { batch.setColor(c.r, c.g, c.b, c.a * a) }

    fun fillScreen(c: Color, a: Float = 1f) { col(c, a); batch.draw(white, 0f, 0f, w, h) }

    fun rect(x: Float, y: Float, wd: Float, ht: Float, c: Color, a: Float = 1f) {
        col(c, a); batch.draw(white, ox + x, h - y - ht, wd, ht)
    }

    fun rrect(x: Float, y: Float, wd: Float, ht: Float, r: Float, c: Color, a: Float = 1f) {
        col(c, a)
        val rad = min(r, min(wd, ht) / 2f)
        rr.leftWidth = rad; rr.rightWidth = rad; rr.topHeight = rad; rr.bottomHeight = rad
        rr.draw(batch, ox + x, h - y - ht, wd, ht)
    }

    /** A rounded rectangle whose colour runs from `top` to `bottom` (nine slices, each with its own corner colours). */
    fun rrectV(x: Float, y: Float, wd: Float, ht: Float, r: Float, top: Color, bottom: Color, a: Float = 1f) {
        val rad = min(r, min(wd, ht) / 2f)
        val xs = floatArrayOf(x, x + rad, x + wd - rad, x + wd)
        val ys = floatArrayOf(y, y + rad, y + ht - rad, y + ht)
        val reg = rrReg
        val fr = floatArrayOf(0f, 60f / 128f, 68f / 128f, 1f)
        val us = FloatArray(4) { reg.u + (reg.u2 - reg.u) * fr[it] }
        val vs = FloatArray(4) { reg.v + (reg.v2 - reg.v) * fr[it] }
        fun at(yy: Float): Float {
            val k = if (ht <= 0f) 0f else ((yy - y) / ht).coerceIn(0f, 1f)
            return Color.toFloatBits(top.r + (bottom.r - top.r) * k, top.g + (bottom.g - top.g) * k, top.b + (bottom.b - top.b) * k, (top.a + (bottom.a - top.a) * k) * a)
        }
        val v = quadV
        for (j in 0 until 3) for (i in 0 until 3) {
            val ct = at(ys[j])
            val cb = at(ys[j + 1])
            v[0] = ox + xs[i]; v[1] = h - ys[j]; v[2] = ct; v[3] = us[i]; v[4] = vs[j]
            v[5] = ox + xs[i + 1]; v[6] = h - ys[j]; v[7] = ct; v[8] = us[i + 1]; v[9] = vs[j]
            v[10] = ox + xs[i + 1]; v[11] = h - ys[j + 1]; v[12] = cb; v[13] = us[i + 1]; v[14] = vs[j + 1]
            v[15] = ox + xs[i]; v[16] = h - ys[j + 1]; v[17] = cb; v[18] = us[i]; v[19] = vs[j + 1]
            batch.draw(reg.texture, v, 0, 20)
        }
    }

    /** A rounded rectangle with a border of `bw` units (the fill must be opaque for this to look right). */
    fun card(x: Float, y: Float, wd: Float, ht: Float, r: Float, fill: Color, border: Color, bw: Float = 2f, a: Float = 1f) {
        rrect(x, y, wd, ht, r, border, a)
        rrect(x + bw, y + bw, wd - 2 * bw, ht - 2 * bw, maxOf(0f, r - bw), fill, a)
    }

    fun circle(cx: Float, cy: Float, r: Float, c: Color, a: Float = 1f) {
        col(c, a); batch.draw(circleR, ox + cx - r, h - cy - r, 2 * r, 2 * r)
    }

    fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, a: Float = 1f) {
        col(c, a); batch.draw(circleR, ox + cx - rx, h - cy - ry, 2 * rx, 2 * ry)
    }

    /** A ring whose thickness is 6/64 of the radius. */
    fun ring(cx: Float, cy: Float, r: Float, c: Color, a: Float = 1f) {
        col(c, a); batch.draw(ringR, ox + cx - r, h - cy - r, 2 * r, 2 * r)
    }

    /** A soft round glow (alpha falls off smoothly to the edge). */
    fun glow(cx: Float, cy: Float, r: Float, c: Color, a: Float = 1f) {
        col(c, a); batch.draw(softR, ox + cx - r, h - cy - r, 2 * r, 2 * r)
    }

    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, c: Color, a: Float = 1f) {
        col(c, a)
        val len = hypot(x2 - x1, y2 - y1)
        if (len < 0.01f) return
        val ang = atan2(-(y2 - y1), x2 - x1) * MathUtils.radiansToDegrees
        // y-up world: the segment starts at (x1, h - y1)
        batch.draw(white, ox + x1, h - y1 - width / 2f, 0f, width / 2f, len, width, 1f, 1f, ang)
    }

    /** A four-cornered shape with a colour per corner (clockwise from the top left, design coordinates). */
    fun quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float,
             c1: Color, c2: Color, c3: Color, c4: Color, a: Float = 1f) {
        val v = quadV
        val u = (white.u + white.u2) / 2f
        val t = (white.v + white.v2) / 2f
        fun put(i: Int, x: Float, y: Float, c: Color) {
            v[i] = ox + x; v[i + 1] = h - y
            v[i + 2] = Color.toFloatBits(c.r, c.g, c.b, c.a * a)
            v[i + 3] = u; v[i + 4] = t
        }
        put(0, x1, y1, c1); put(5, x2, y2, c2); put(10, x3, y3, c3); put(15, x4, y4, c4)
        batch.draw(white.texture, v, 0, 20)
    }

    fun gradV(x: Float, y: Float, wd: Float, ht: Float, top: Color, bottom: Color, a: Float = 1f) =
        quad(x, y, x + wd, y, x + wd, y + ht, x, y + ht, top, top, bottom, bottom, a)

    // ---------- sprites ----------
    /** A sprite of the atlas, centred at (cx, cy), `wd` x `ht` units, turned clockwise by `rot` degrees. */
    fun sprite(name: String, cx: Float, cy: Float, wd: Float, ht: Float = wd, rot: Float = 0f, c: Color = Pal.WHITE, a: Float = 1f, sx: Float = 1f, sy: Float = 1f) {
        col(c, a)
        batch.draw(art.r(name), ox + cx - wd / 2f, h - cy - ht / 2f, wd / 2f, ht / 2f, wd, ht, sx, sy, -rot)
    }

    /** A white icon tinted with `c`, centred at (cx, cy). */
    fun icon(name: String, cx: Float, cy: Float, size: Float, c: Color = Pal.GOLD, a: Float = 1f) = sprite("icon_$name", cx, cy, size, size, 0f, c, a)

    fun region(r: TextureRegion, x: Float, y: Float, wd: Float, ht: Float, c: Color = Pal.WHITE, a: Float = 1f) {
        col(c, a); batch.draw(r, ox + x, h - y - ht, wd, ht)
    }

    /**
     * A whole picture (or the part of it between (u, v) and (u2, v2), where v = 0 is the TOP row of the file), upright.
     * SpriteBatch.draw(texture, x, y, w, h, u, v, u2, v2) gives (u, v) to the bottom-left corner of the quad, so
     * the rows must be swapped here or every picture comes out upside down.
     */
    fun image(t: Texture, x: Float, y: Float, wd: Float, ht: Float, c: Color = Pal.WHITE, a: Float = 1f, u: Float = 0f, v: Float = 0f, u2: Float = 1f, v2: Float = 1f) {
        col(c, a)
        batch.draw(t, ox + x, h - y - ht, wd, ht, u, v2, u2, v)
    }

    // ---------- text ----------
    private fun vis(s: String): String = visCache.getOrPut(s) { if (Arabic.hasArabic(s)) Arabic.visual(s) else s }

    fun textW(s: String, size: Float, weight: Int = Fonts.BOLD): Float {
        val f = fonts.get(weight, size)
        gl.setText(f, vis(s))
        return gl.width
    }

    /** One line. (x, y) is the anchor: the left, centre or right edge, and the vertical middle of the letters. */
    fun text(s: String, x: Float, y: Float, size: Float, c: Color = Pal.INK, al: Al = Al.R, weight: Int = Fonts.BOLD, a: Float = 1f) {
        if (s.isEmpty() || size < 0.75f) return
        val f = fonts.get(weight, size)
        f.setColor(c.r, c.g, c.b, c.a * a)
        gl.setText(f, vis(s))
        val tx = when (al) { Al.L -> x; Al.C -> x - gl.width / 2f; Al.R -> x - gl.width }
        f.draw(batch, gl, ox + tx, h - y + f.capHeight / 2f)
    }

    /** Breaks `s` into lines no wider than `maxW`, at spaces and at '\n'. */
    fun wrap(s: String, size: Float, maxW: Float, weight: Int = Fonts.BOLD): List<String> {
        val out = ArrayList<String>()
        for (para in s.split('\n')) {
            var line = ""
            for (word in para.split(' ')) {
                if (word.isEmpty()) continue
                val t = if (line.isEmpty()) word else "$line $word"
                if (line.isNotEmpty() && textW(t, size, weight) > maxW) { out.add(line); line = word } else line = t
            }
            out.add(line)
        }
        return out
    }

    /** Wrapped text whose first line is centred on y. Returns the height used. */
    fun paragraph(s: String, x: Float, y: Float, maxW: Float, size: Float, c: Color = Pal.INK, al: Al = Al.R, weight: Int = Fonts.MED, lineH: Float = size * 1.5f, a: Float = 1f): Float {
        val lines = wrap(s, size, maxW, weight)
        for ((i, ln) in lines.withIndex()) text(ln, x, y + i * lineH, size, c, al, weight, a)
        return lines.size * lineH
    }

    // ---------- widgets ----------
    /**
     * A raised button: gold when it is the main one, green when it is paid for with coins (`price`), brown otherwise, red-brown for
     * something that cannot be taken back (`grave`). `icon` is a sign of [BtnIcons] before the label. Returns true when tapped.
     */
    fun button(x: Float, y: Float, wd: Float, ht: Float, label: String, main: Boolean = false, enabled: Boolean = true, size: Float = 26f,
               icon: String = "", price: Int = 0, grave: Boolean = false): Boolean {
        val down = held(x, y, wd, ht) && enabled
        val lip = if (ht > 60f) 6f else 4f
        val dy = if (down) lip - 1f else 0f
        val r = min(22f, ht * 0.3f)
        val face = ht - lip
        val edge: Color; val top: Color; val low: Color; val ink: Color
        when {
            !enabled -> { edge = Pal.hex("#241810"); top = Pal.hex("#3a2c20"); low = Pal.hex("#33261b"); ink = Pal.hex("#8d7c62") }
            main -> { edge = Pal.hex("#8a5a14"); top = Pal.hex("#ffdf8e"); low = Pal.hex("#dda33a"); ink = Pal.hex("#3a2106") }
            price > 0 -> { edge = Pal.hex("#1d5c3c"); top = Pal.hex("#4fbf7d"); low = Pal.hex("#2f9560"); ink = Pal.WHITE }
            grave -> { edge = Pal.hex("#3c120d"); top = Pal.hex("#7d3328"); low = Pal.hex("#63241b"); ink = Pal.hex("#ffd9cf") }
            else -> { edge = Pal.hex("#2a1a0e"); top = Pal.hex("#6f4d30"); low = Pal.hex("#553822"); ink = Pal.hex("#fff0d2") }
        }
        rrect(x, y + lip, wd, face, r, edge)
        rrectV(x, y + dy, wd, face, r, top, low)
        // a light along the upper edge
        rrect(x + r * 0.7f, y + dy + 3f, wd - r * 1.4f, 3f, 1.5f, Pal.WHITE, if (enabled) 0.28f else 0.08f)
        val cy = y + dy + face / 2f
        val sign = if (icon.isEmpty()) 0f else min(size * 1.25f, face * 0.62f)
        val gap = if (icon.isEmpty() || label.isEmpty()) 0f else 10f
        val coin = if (price > 0) size * 1.05f else 0f
        val cost = if (price > 0) price.toString() else ""
        val costW = if (price > 0) textW(cost, size * 0.95f) + coin + 34f else 0f
        // a label too long for its button is written smaller
        var s = size
        var tw = if (label.isEmpty()) 0f else textW(label, s)
        val room = wd - 24f - sign - gap - costW
        if (tw > room && room > 0f) { s = maxOf(15f, size * room / tw); tw = textW(label, s) }
        var rx = x + (wd + sign + gap + tw + costW) / 2f
        if (sign > 0f) { BtnIcons.draw(this, icon, rx - sign / 2f, cy, sign, ink, mix(top, low, 0.5f)); rx -= sign + gap }
        if (label.isNotEmpty()) { text(label, rx, cy, s, ink, Al.R); rx -= tw }
        if (price > 0) {
            val cw = costW - 12f
            rrect(rx - 12f - cw, cy - coin * 0.68f, cw, coin * 1.36f, coin * 0.68f, Pal.BLACK, 0.28f)
            Kit.coin(UiPainter(this), rx - 12f - coin * 0.68f, cy, coin, if (enabled) 1f else 0.5f)
            text(cost, rx - 12f - cw + 10f, cy, size * 0.95f, if (enabled) Pal.hex("#ffe9a0") else ink, Al.L)
        }
        return enabled && tapped(x, y, wd, ht)
    }

    /** A square icon button as in the web header. */
    fun iconButton(name: String, x: Float, y: Float, size: Float = 64f, tint: Color = Pal.GOLD): Boolean {
        val down = held(x, y, size, size)
        card(x, y + (if (down) 2f else 0f), size, size, 18f, Pal.PANEL2, Pal.LINE, 2f)
        BtnIcons.draw(this, name, x + size / 2f, y + size / 2f + (if (down) 2f else 0f), size * 0.55f, tint)
        return tapped(x, y, size, size)
    }

    /** Stars of a result: `on` of `total` lit. */
    fun stars(on: Int, total: Int, cx: Float, cy: Float, size: Float, gap: Float = size * 0.1f, litScale: Float = 1f) {
        val tw = total * size + (total - 1) * gap
        for (i in 0 until total) {
            val x = cx - tw / 2f + size / 2f + i * (size + gap)
            icon("star", x, cy, size, if (i < on) Pal.GOLD else Pal.hex("#4a3a28"), 1f)
            if (i < on && litScale != 1f) icon("star", x, cy, size * litScale, Pal.hex("#fff3c4"), 0.0f)
        }
    }

    /** The dark scrim behind a modal card. */
    fun scrim(a: Float = 0.72f) = fillScreen(Pal.BLACK, a)

    override fun dispose() {
        batch.dispose()
        art.dispose()
        fonts.dispose()
    }

    companion object {
        const val DW = 720f
        const val DH = 1280f
    }
}
