package com.pugroups.charara

import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import kotlin.math.ceil

/**
 * The picture of one country's map that never changes (`CountryArt`), drawn once into a few textures ("tiles", one above the other).
 * Scrolling the map is then only a few images instead of thousands of shapes, which is what made the old map slow.
 */
internal class MapCache(val L: CountryLayout) {
    private class Tile(val fb: FrameBuffer, val top: Float)

    private val tiles = ArrayList<Tile>()
    private var scale = 0f
    private var ruins: Map<String, Int> = emptyMap()
    private var broken = false
    private var painter: UiPainter? = null
    private val count = ceil(L.h / TILE_H).toInt()

    /** True when the tiles exist at the scale this screen needs. */
    fun fits(ui: Ui): Boolean = broken || (tiles.isNotEmpty() && scale == scaleFor(ui) && ruins == L.ruins)

    fun bake(ui: Ui) {
        release()
        scale = scaleFor(ui)
        ruins = L.ruins
        val pp = UiPainter(ui)
        painter = pp
        val pw = Math.round(W * scale)
        val ph = Math.round((TILE_H + OVERLAP) * scale)
        try {
            for (k in 0 until count) {
                val fb = FrameBuffer(Pixmap.Format.RGBA8888, pw, ph, false)
                tiles.add(Tile(fb, k * TILE_H))
                fb.colorBufferTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
                val top = k * TILE_H
                ui.renderTo(fb, W, TILE_H + OVERLAP, scale) {
                    pp.ox = 0f
                    pp.oy = -top
                    CountryArt.drawStatic(pp, L)
                }
            }
        } catch (e: Throwable) {
            // a phone that cannot make the textures still gets the map, drawn the slow way
            release()
            broken = true
        }
        pp.ox = 0f
        pp.oy = 0f
    }

    /** Draws the map picture for the view that starts `offset` units down the map, `ox` units to the right of its usual place. */
    fun draw(ui: Ui, ox: Float, offset: Float) {
        if (broken) {
            val pp = painter ?: UiPainter(ui).also { painter = it }
            pp.ox = ox
            pp.oy = -offset
            CountryArt.drawStatic(pp, L)
            return
        }
        val th = TILE_H + OVERLAP
        for (t in tiles) {
            val y = t.top - offset
            if (y > ui.h + 2f || y + th < -2f) continue
            val tex = t.fb.colorBufferTexture
            // frame buffer textures have their rows the other way up: v = 1 is the top
            ui.image(tex, ox, y, W, th, Pal.WHITE, 1f, 0f, 1f, 1f, 0f)
            if (ui.ox > 0.5f) {
                // a wide screen: the outer columns of the picture are stretched sideways to fill the sides
                val e = 1f / tex.width
                ui.image(tex, ox - ui.ox, y, ui.ox, th, Pal.WHITE, 1f, 0f, 1f, e, 0f)
                ui.image(tex, ox + W, y, ui.ox, th, Pal.WHITE, 1f, 1f - e, 1f, 1f, 0f)
            }
        }
    }

    fun release() {
        for (t in tiles) t.fb.dispose()
        tiles.clear()
    }

    companion object {
        const val W = CountryLayout.W
        const val TILE_H = 560f
        const val OVERLAP = 4f

        /** Pixels per design unit of the tiles: the screen's own, in steps of a quarter, between 1 and 1.5 (a bigger one costs memory, not looks). */
        fun scaleFor(ui: Ui): Float = (Math.round(ui.fonts.pxPerUnit * 4f) / 4f).coerceIn(1f, 1.5f)
    }
}

/** The layouts of the countries (they never change, so they are made once) and the few picture caches that are kept at a time. */
internal class MapCaches {
    private val layouts = HashMap<String, CountryLayout>()
    private val caches = LinkedHashMap<String, MapCache>()

    fun layout(th: Theme, n: Int): CountryLayout = layouts.getOrPut(th.id + "/" + n) { CountryLayout(th, n) }

    /** The cache of a country's picture, made now when it is missing. The two used last are kept. */
    fun cache(ui: Ui, L: CountryLayout): MapCache {
        val key = L.th.id + "/" + L.n
        var c = caches.remove(key)
        if (c == null || !c.fits(ui)) {
            c?.release()
            c = MapCache(L)
            c.bake(ui)
        }
        caches[key] = c
        while (caches.size > 2) {
            val k = caches.keys.first()
            caches.remove(k)?.release()
        }
        return c
    }

    /** The textures are gone (the phone lost its graphics context): they are made again when needed. */
    fun invalidate() {
        for (c in caches.values) c.release()
        caches.clear()
    }

    fun dispose() = invalidate()
}
