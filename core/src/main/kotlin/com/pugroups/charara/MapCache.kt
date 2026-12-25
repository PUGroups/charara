package com.pugroups.charara

import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import kotlin.math.ceil

/**
 * The picture of one country's map that never changes (`CountryArt`), drawn once into textures ("tiles", one above the other).
 * Scrolling the map is then only a few images instead of thousands of shapes, which is what made the old map slow. A map can be
 * very long, so only the tiles near the view exist: they are drawn when they come close and let go when they are far.
 */
internal class MapCache(val L: CountryLayout) {
    private val count = ceil(L.h / TILE_H).toInt()
    private val tiles = arrayOfNulls<FrameBuffer>(count)
    private var scale = 0f
    private var ruins: Map<String, Int> = emptyMap()
    private var broken = false
    private var painter: UiPainter? = null

    /** True when the tiles are made for the scale this screen needs. */
    fun fits(ui: Ui): Boolean = broken || (scale == scaleFor(ui) && ruins == L.ruins)

    /** Starts anew: every tile is drawn again when it is needed. */
    fun bake(ui: Ui) {
        release()
        scale = scaleFor(ui)
        ruins = L.ruins
        painter = UiPainter(ui)
    }

    private fun make(ui: Ui, k: Int) {
        val pp = painter ?: UiPainter(ui).also { painter = it }
        try {
            val fb = FrameBuffer(Pixmap.Format.RGBA8888, Math.round(W * scale), Math.round((TILE_H + OVERLAP) * scale), false)
            tiles[k] = fb
            fb.colorBufferTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            ui.renderTo(fb, W, TILE_H + OVERLAP, scale) {
                pp.ox = 0f
                pp.oy = -k * TILE_H
                CountryArt.drawStatic(pp, L)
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
        val th = TILE_H + OVERLAP
        val first = ((offset - 2f) / TILE_H).toInt().coerceIn(0, count - 1)
        val last = ((offset + ui.h + 2f) / TILE_H).toInt().coerceIn(0, count - 1)
        if (!broken) {
            for (k in tiles.indices) if (k < first - 2 || k > last + 2) { tiles[k]?.dispose(); tiles[k] = null }
            var made = 0
            for (k in first..last) if (tiles[k] == null && !broken) { make(ui, k); made++ }
            // one neighbour in each frame that has time for it, so that the next tile is there before it is seen
            if (made == 0 && !broken) (if (last + 1 < count && tiles[last + 1] == null) last + 1 else if (first > 0 && tiles[first - 1] == null) first - 1 else -1).let { if (it >= 0) make(ui, it) }
        }
        if (broken) {
            val pp = painter ?: UiPainter(ui).also { painter = it }
            pp.ox = ox
            pp.oy = -offset
            CountryArt.drawStatic(pp, L)
            return
        }
        for (k in first..last) {
            val y = k * TILE_H - offset
            val tex = tiles[k]?.colorBufferTexture ?: continue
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
        for (k in tiles.indices) { tiles[k]?.dispose(); tiles[k] = null }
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
