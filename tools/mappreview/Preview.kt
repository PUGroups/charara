package com.pugroups.charara.tools

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.Al
import com.pugroups.charara.MapArt
import com.pugroups.charara.MapLayout
import com.pugroups.charara.MapState
import com.pugroups.charara.Painter
import com.pugroups.charara.logic.Arabic
import com.pugroups.charara.logic.LevelType
import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Font
import java.awt.GradientPaint
import java.awt.Graphics2D
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.geom.Line2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Draws the level map with Java2D so that its picture can be looked at without building the game (a development tool). */
class AwtPainter(private val g: Graphics2D, override val viewH: Float, override var time: Float) : Painter {
    override var oy = 0f
    private val fonts = arrayOf("Tajawal-Regular", "Tajawal-Medium", "Tajawal-Bold").map {
        Font.createFont(Font.TRUETYPE_FONT, File("/home/claude/charara/assets/fonts/$it.ttf"))
    }

    private fun col(c: Color, a: Float) = java.awt.Color(c.r, c.g, c.b, (c.a * a).coerceIn(0f, 1f))

    override fun rect(x: Float, y: Float, w: Float, h: Float, c: Color, a: Float) { g.color = col(c, a); g.fill(java.awt.geom.Rectangle2D.Float(x, y + oy, w, h)) }
    override fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, a: Float) {
        val rad = minOf(r, minOf(w, h) / 2f) * 2f
        g.color = col(c, a); g.fill(RoundRectangle2D.Float(x, y + oy, w, h, rad, rad))
    }
    override fun circle(cx: Float, cy: Float, r: Float, c: Color, a: Float) { g.color = col(c, a); g.fill(Ellipse2D.Float(cx - r, cy + oy - r, 2 * r, 2 * r)) }
    override fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float, c: Color, a: Float) { g.color = col(c, a); g.fill(Ellipse2D.Float(cx - rx, cy + oy - ry, 2 * rx, 2 * ry)) }
    override fun ring(cx: Float, cy: Float, r: Float, c: Color, a: Float) {
        val t = r * 6f / 64f
        g.color = col(c, a); g.stroke = BasicStroke(t)
        g.draw(Ellipse2D.Float(cx - r + t / 2, cy + oy - r + t / 2, 2 * r - t, 2 * r - t))
    }
    override fun glow(cx: Float, cy: Float, r: Float, c: Color, a: Float) {
        val c0 = col(c, a); val c1 = java.awt.Color(c.r, c.g, c.b, 0f)
        g.paint = RadialGradientPaint(cx, cy + oy, r, floatArrayOf(0f, 1f), arrayOf(c0, c1))
        g.fill(Ellipse2D.Float(cx - r, cy + oy - r, 2 * r, 2 * r))
    }
    override fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, c: Color, a: Float) {
        g.color = col(c, a); g.stroke = BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER)
        g.draw(Line2D.Float(x1, y1 + oy, x2, y2 + oy))
    }
    override fun quad(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float, x4: Float, y4: Float, c1: Color, c2: Color, c3: Color, c4: Color, a: Float) {
        val p = Path2D.Float()
        p.moveTo(x1, y1 + oy); p.lineTo(x2, y2 + oy); p.lineTo(x3, y3 + oy); p.lineTo(x4, y4 + oy); p.closePath()
        if (c1 == c2 && c3 == c4 && c1 != c3) g.paint = GradientPaint(x1, y1 + oy, col(c1, a), x4, y4 + oy, col(c3, a))
        else g.color = col(Color((c1.r + c2.r + c3.r + c4.r) / 4, (c1.g + c2.g + c3.g + c4.g) / 4, (c1.b + c2.b + c3.b + c4.b) / 4, 1f), a)
        g.fill(p)
    }
    override fun gradV(x: Float, y: Float, w: Float, h: Float, top: Color, bottom: Color, a: Float) {
        g.paint = GradientPaint(x, y + oy, col(top, a), x, y + oy + h, col(bottom, a))
        g.fill(java.awt.geom.Rectangle2D.Float(x, y + oy, w, h))
    }
    private fun glyphs(s: String, size: Float, weight: Int): java.awt.font.GlyphVector {
        val str = if (Arabic.hasArabic(s)) Arabic.visual(s) else s
        val f = fonts[weight.coerceIn(0, 2)].deriveFont(size)
        return f.createGlyphVector(g.fontRenderContext, str)
    }
    override fun text(s: String, x: Float, y: Float, size: Float, c: Color, al: Al, weight: Int, a: Float) {
        if (s.isEmpty()) return
        val gv = glyphs(s, size, weight)
        val w = gv.logicalBounds.width.toFloat()
        val tx = when (al) { Al.L -> x; Al.C -> x - w / 2f; Al.R -> x - w }
        g.color = col(c, a)
        g.drawGlyphVector(gv, tx, y + oy + size * 0.36f)
    }
    override fun textW(s: String, size: Float, weight: Int): Float = if (s.isEmpty()) 0f else glyphs(s, size, weight).logicalBounds.width.toFloat()
    override fun star(cx: Float, cy: Float, size: Float, c: Color, a: Float) {
        val p = Path2D.Float()
        val ro = size * 0.5f; val ri = ro * 0.45f
        for (i in 0 until 10) {
            val ang = Math.PI * i / 5.0 - Math.PI / 2
            val r = if (i % 2 == 0) ro else ri
            val px = cx + (Math.cos(ang) * r).toFloat(); val py = cy + oy + (Math.sin(ang) * r).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.closePath()
        g.color = col(c, a); g.fill(p)
    }
}

private val TYPES = "MATCH3 MATCH3 WORDS MATCH3 RIDDLE WORDS MATCH3 ATTIC MATCH3 WORDS RIDDLE MATCH3 HIDDEN WORDS MATCH3 RIDDLE " +
    "MATCH3 WORDS HIDDEN MATCH3 RIDDLE WORDS MATCH3 HIDDEN MATCH3 RIDDLE WORDS MATCH3 HIDDEN WORDS MATCH3 RIDDLE"

fun state(doneCount: Int, starsPattern: IntArray): MapState {
    val types = TYPES.split(" ").map { LevelType.valueOf(it) }.toTypedArray()
    val done = BooleanArray(32) { it < doneCount }
    val stars = IntArray(32) { if (it < doneCount) starsPattern[it % starsPattern.size] else 0 }
    val cs = IntArray(4) { k -> (0 until 8).sumOf { stars[k * 8 + it] } }
    val open = BooleanArray(4) { k -> k == 0 || done[k * 8 - 1] }
    return MapState(types, stars, done, if (doneCount >= 32) -1 else doneCount, cs, open, arrayOf("المجلس", "المكتبة", "الفناء", "غرفة النوم"))
}

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "/tmp/mapprev" }); out.mkdirs()
    val time = args.getOrElse(1) { "3.7" }.toFloat()
    val layout = MapLayout.shared
    val scenarios = listOf("mid" to state(12, intArrayOf(3, 2, 3, 1, 3, 3, 2, 3, 3, 3, 2, 3)), "fresh" to state(0, intArrayOf(0)), "all" to state(32, intArrayOf(3, 3, 2, 3)))
    for ((name, st) in scenarios) {
        val h = layout.h.toInt()
        val img = BufferedImage(720, h, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        MapArt(layout).draw(AwtPainter(g, h.toFloat(), time), st)
        g.dispose()
        ImageIO.write(img, "png", File(out, "full_$name.png"))
        // an overview at 40% and the parts at full size
        val small = BufferedImage(288, (h * 0.4f).toInt(), BufferedImage.TYPE_INT_ARGB)
        val sg = small.createGraphics()
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        sg.drawImage(img.getScaledInstance(288, (h * 0.4f).toInt(), java.awt.Image.SCALE_SMOOTH), 0, 0, null)
        sg.dispose()
        ImageIO.write(small, "png", File(out, "over_$name.png"))
        var y = 0; var i = 0
        while (y < h) {
            val hh = minOf(1280, h - y)
            ImageIO.write(img.getSubimage(0, y, 720, hh), "png", File(out, "part_${name}_${i}.png"))
            y += 1200; i++
        }
    }
    println("layout h=${layout.h} nodes: " + (0 until 32).joinToString(" ") { "%d:(%d,%d)".format(it + 1, layout.nodes[it][0].toInt(), layout.nodes[it][1].toInt()) })
    println("islands: " + layout.islands.joinToString(" | ") { "ch${it.ch} y=${it.y0.toInt()}..${it.y1.toInt()} landmark=(${it.lx.toInt()},${it.ly.toInt()}) props=${it.props.size}" })
}
