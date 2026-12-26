package com.pugroups.charara.tools

import com.badlogic.gdx.graphics.Color
import com.pugroups.charara.Al
import com.pugroups.charara.Painter
import com.pugroups.charara.logic.Arabic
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
    override fun poly(pts: FloatArray, c: Color, a: Float) {
        val path = Path2D.Float()
        var i = 0
        while (i < pts.size) { if (i == 0) path.moveTo(pts[0], pts[1] + oy) else path.lineTo(pts[i], pts[i + 1] + oy); i += 2 }
        path.closePath(); g.color = col(c, a); g.fill(path)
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

    private val atlasImg: BufferedImage? by lazy { runCatching { ImageIO.read(File("/home/claude/charara/assets/art/atlas.png")) }.getOrNull() }
    private val atlasRects: Map<String, IntArray> by lazy {
        val m = HashMap<String, IntArray>()
        val text = File("/home/claude/charara/assets/art/atlas.json").readText()
        Regex("\"([A-Za-z0-9_]+)\":\\{(?:\"half\":\\d+,)?\"r\":\\[(\\d+),(\\d+),(\\d+),(\\d+)\\]").findAll(text).forEach {
            m[it.groupValues[1]] = intArrayOf(it.groupValues[2].toInt(), it.groupValues[3].toInt(), it.groupValues[4].toInt(), it.groupValues[5].toInt())
        }
        m
    }
    override fun sprite(name: String, cx: Float, cy: Float, size: Float, a: Float) {
        val img = atlasImg ?: return
        val r = atlasRects[name] ?: return
        val old = g.composite
        g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a.coerceIn(0f, 1f))
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        g.drawImage(img.getSubimage(r[0], r[1], r[2], r[3]), (cx - size / 2f).toInt(), (cy + oy - size / 2f).toInt(), size.toInt(), size.toInt(), null)
        g.composite = old
    }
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

private fun graphics(img: BufferedImage): Graphics2D {
    val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    return g
}

fun main(args: Array<String>) {
    when (args.getOrElse(0) { "sheet" }) {
        "bounds" -> bounds(args)
        "map" -> mapMain(args)
        "birds" -> birdsMain(args)
        "boards" -> boardsMain(args)
        "one" -> oneMain(args)
        "how" -> howMain(args)
        else -> sheetMain(args)
    }
}

/** `bounds`: prints core/.../LandmarkBounds.kt: how far each landmark reaches from its base point, found by drawing it. */
private fun bounds(args: Array<String>) {
    val names = com.pugroups.charara.LandmarksAll.names()
    val w = 1400; val h = 1000; val bx = 700f; val by = 760f
    val sb = StringBuilder()
    sb.append("package com.pugroups.charara\n\n")
    sb.append("/** How far each landmark reaches from its base point: left, right, top (negative) and bottom. Written by `tools/mappreview bounds`. */\n")
    sb.append("internal object LandmarkBounds {\n    val all: Map<String, FloatArray> = mapOf(\n")
    for ((i, n) in names.withIndex()) {
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = graphics(img)
        val painter = AwtPainter(g, h.toFloat(), 0f)
        com.pugroups.charara.LandmarksAll.draw(painter, n, bx, by)
        g.dispose()
        var x0 = w; var x1 = 0; var y0 = h; var y1 = 0
        for (yy in 0 until h) for (xx in 0 until w) {
            val a = (img.getRGB(xx, yy) ushr 24) and 255
            if (a >= 110) { if (xx < x0) x0 = xx; if (xx > x1) x1 = xx; if (yy < y0) y0 = yy; if (yy > y1) y1 = yy }
        }
        sb.append("        \"$n\" to floatArrayOf(${(x0 - bx).toInt()}f, ${(x1 - bx).toInt()}f, ${(y0 - by).toInt()}f, ${(y1 - by).toInt()}f)")
        sb.append(if (i < names.size - 1) ",\n" else "\n")
    }
    sb.append("    )\n\n    fun of(kind: String): FloatArray = all[kind] ?: floatArrayOf(-120f, 120f, -200f, 20f)\n}\n")
    File(args.getOrElse(1) { "/tmp/LandmarkBounds.kt" }).writeText(sb.toString())
    println("bounds of ${names.size} landmarks written")
}

/** `sheet <out dir> [prefix]`: every landmark (whose name starts with the prefix) on a plain background, 3 to a row. */
private fun sheetMain(args: Array<String>) {
    val out = File(args.getOrElse(1) { "/tmp/mapprev" }); out.mkdirs()
    val prefix = args.getOrElse(2) { "" }
    val names = com.pugroups.charara.LandmarksAll.names().filter { n -> prefix.split(",").any { n.startsWith(it) } }
    val cw = 520; val ch = 500
    val per = if (names.size > 12) 5 else 3; val rows = (names.size + per - 1) / per
    val img = BufferedImage(cw * per, ch * rows, BufferedImage.TYPE_INT_ARGB)
    val g = graphics(img)
    val painter = AwtPainter(g, ch.toFloat(), 3.7f)
    for ((i, n) in names.withIndex()) {
        val x0 = (i % per) * cw; val y0 = (i / per) * ch
        g.setClip(x0, y0, cw, ch)
        g.paint = java.awt.GradientPaint(0f, y0.toFloat(), java.awt.Color(0x9fd8f0), 0f, y0 + ch * 0.6f, java.awt.Color(0xe6f5fb)); g.fillRect(x0, y0, cw, ch)
        g.color = java.awt.Color(0x8cbf5a); g.fillRect(x0, y0 + (ch * 0.78f).toInt(), cw, ch)
        painter.oy = y0.toFloat()
        com.pugroups.charara.LandmarksAll.draw(painter, n, x0 + cw / 2f, ch * 0.80f)
        painter.oy = 0f
        g.color = java.awt.Color(0, 0, 0, 120); g.font = java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14); g.drawString(n, x0 + 8, y0 + 18)
    }
    g.dispose()
    ImageIO.write(img, "png", File(out, "sheet_${prefix.ifEmpty { "all" }}.png"))
    println("sheet of ${names.size}: " + names.joinToString(" "))
}

/** `one <out dir> <landmark> [zoom]`: one landmark, bigger, on a plain sky and lawn. */
private fun oneMain(args: Array<String>) {
    val out = File(args.getOrElse(1) { "/tmp/mapprev" }); out.mkdirs()
    val kind = args.getOrElse(2) { "palestine.aqsa" }
    val zoom = args.getOrElse(3) { "2" }.toFloat()
    val w = 720; val h = 470
    val img = BufferedImage((w * zoom).toInt(), (h * zoom).toInt(), BufferedImage.TYPE_INT_ARGB)
    val g = graphics(img)
    g.scale(zoom.toDouble(), zoom.toDouble())
    g.paint = java.awt.GradientPaint(0f, 0f, java.awt.Color(0x9fd8f0), 0f, h * 0.7f, java.awt.Color(0xe6f5fb)); g.fillRect(0, 0, w, h)
    g.color = java.awt.Color(0x8cbf5a); g.fillRect(0, (h * 0.8f).toInt(), w, h)
    val painter = AwtPainter(g, h.toFloat(), 3.7f)
    com.pugroups.charara.LandmarksAll.draw(painter, kind, w / 2f, h * 0.84f)
    g.dispose()
    ImageIO.write(img, "png", File(out, "one_$kind.png"))
    println("one $kind")
}

/** `map <out dir> <country index, or -1 for all> [levels] [done] [seconds]`: the whole map of a country as one picture. */
private fun mapMain(args: Array<String>) {
    val out = File(args.getOrElse(1) { "/tmp/mapprev" }); out.mkdirs()
    val idx = args.getOrElse(2) { "0" }.toInt()
    val n = args.getOrElse(3) { "8" }.toInt()
    val done = args.getOrElse(4) { "3" }.toInt()
    val secs = args.getOrElse(5) { "4" }.toFloat()
    val h = com.pugroups.charara.MapPreviewApi.mapHeight(n).toInt()
    val list = if (idx < 0) (0 until com.pugroups.charara.MapPreviewApi.themeCount()).toList() else listOf(idx)
    for (ci in list) {
        val img = BufferedImage(720, h, BufferedImage.TYPE_INT_ARGB)
        val g = graphics(img)
        val painter = AwtPainter(g, h.toFloat(), secs)
        com.pugroups.charara.MapPreviewApi.render(painter, ci, n, done, secs)
        g.dispose()
        val id = com.pugroups.charara.MapPreviewApi.themeId(ci)
        ImageIO.write(img, "png", File(out, "map_$id.png"))
        var y = 0; var k = 0
        while (y < h) {
            val hh = minOf(1280, h - y)
            ImageIO.write(img.getSubimage(0, y, 720, hh), "png", File(out, "map_${id}_$k.png"))
            y += 1100; k++
        }
        println("map $id: 720x$h, $k screens")
    }
}

/** `birds <out dir>`: every bird in three wing positions, flying right and left. */
private fun birdsMain(args: Array<String>) {
    val out = File(args.getOrElse(1) { "/tmp/mapprev" }); out.mkdirs()
    val names = com.pugroups.charara.MapPreviewApi.birdNames()
    val cw = 240; val ch = 150
    val img = BufferedImage(cw * 4, ch * 2 * 2, BufferedImage.TYPE_INT_ARGB)
    val g = graphics(img)
    g.paint = java.awt.GradientPaint(0f, 0f, java.awt.Color(0x9fd8f0), 0f, img.height.toFloat(), java.awt.Color(0xe6f5fb)); g.fillRect(0, 0, img.width, img.height)
    val painter = AwtPainter(g, img.height.toFloat(), 0f)
    for ((i, n) in names.withIndex()) {
        val col = i % 4; val row = i / 4
        for (v in 0..1) {
            val x0 = col * cw; val y0 = (row * 2 + v) * ch
            val ph = if (v == 0) 1.1f else 4.3f
            com.pugroups.charara.MapPreviewApi.bird(painter, i, x0 + cw / 2f, y0 + ch * 0.45f, if (v == 0) 1f else -1f, 1.5f, ph)
        }
        g.color = java.awt.Color(0, 0, 0, 140); g.font = java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14); g.drawString(n, col * cw + 8, row * 2 * ch + 16)
    }
    g.dispose()
    ImageIO.write(img, "png", File(out, "birds.png"))
    println("birds: " + names.joinToString(" "))
}

/** `boards <out dir> [name]`: sample screens of the puzzle boards (several variants of each) side by side. */
private fun boardsMain(args: Array<String>) {
    val out = File(args.getOrElse(1) { "/tmp/boardprev" }); out.mkdirs()
    val only = args.getOrNull(2)
    for (name in com.pugroups.charara.BoardsPreviewApi.names()) {
        if (only != null && only != name) continue
        val n = 4
        val sheet = BufferedImage(360 * n, 640, BufferedImage.TYPE_INT_ARGB)
        val sg = sheet.createGraphics()
        for (v in 0 until n) {
            val img = BufferedImage(720, 1280, BufferedImage.TYPE_INT_ARGB)
            val g = graphics(img)
            val painter = AwtPainter(g, 1280f, 1.2f)
            com.pugroups.charara.BoardsPreviewApi.render(painter, name, v)
            g.dispose()
            ImageIO.write(img, "png", File(out, "${name}_$v.png"))
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            sg.drawImage(img.getScaledInstance(360, 640, java.awt.Image.SCALE_SMOOTH), 360 * v, 0, null)
        }
        sg.dispose()
        ImageIO.write(sheet, "png", File(out, "${name}_sheet.png"))
        println("board $name done")
    }
}

/** `how <out dir> [seconds]`: the lessons of all kinds, four to a row, at that second of their loop. */
private fun howMain(args: Array<String>) {
    val out = File(args.getOrElse(1) { "/tmp/how" }); out.mkdirs()
    val t = args.getOrElse(2) { "1.6" }.toFloat()
    val n = com.pugroups.charara.MorePreviewApi.lessons()
    val img = BufferedImage(4 * 540, (n.size + 3) / 4 * 320, BufferedImage.TYPE_INT_ARGB)
    val g = graphics(img)
    val p = AwtPainter(g, 9999f, t)
    for (i in n.indices) com.pugroups.charara.MorePreviewApi.lesson(p, i, i % 4 * 540 + 270f, i / 4 * 320 + 160f, t)
    for (k in 0..1) { g.color = java.awt.Color(0x8cbf5a); g.fillRect(k * 1080 + 1080, 5 * 320, 1080, 320); com.pugroups.charara.MorePreviewApi.season(p, k, 1080f + k * 540f, 1600f, 540f, t) }
    g.dispose(); ImageIO.write(img, "png", File(out, "how_$t.png"))
}
