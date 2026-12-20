package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.PixmapPacker
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter
import com.badlogic.gdx.utils.Disposable
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max

/**
 * Tajawal in three weights, rasterised by FreeType on demand (so any shaped Arabic glyph is found when first drawn).
 * Fonts are made at a few base sizes and scaled a little, they are drawn at twice the screen resolution because libGDX rounds
 * every advance to whole pixels (joined Arabic letters would show hairline gaps otherwise), and they all share one atlas.
 */
class Fonts : Disposable {
    /** Screen pixels per design unit; set by the UI when the window size is known. */
    var pxPerUnit = 1f

    private val gens = arrayOfNulls<FreeTypeFontGenerator>(3)
    private val fonts = HashMap<Int, BitmapFont>()
    private val packer = PixmapPacker(1024, 1024, Pixmap.Format.RGBA8888, 2, false, PixmapPacker.GuillotineStrategy())

    private fun gen(weight: Int): FreeTypeFontGenerator {
        var g = gens[weight]
        if (g == null) {
            g = FreeTypeFontGenerator(Gdx.files.internal("fonts/" + NAMES[weight] + ".ttf"))
            gens[weight] = g
        }
        return g
    }

    /** A font whose em is `size` design units tall when drawn. The returned font is only valid until the next call. */
    fun get(weight: Int, size: Float): BitmapFont {
        val want = max(8f, size * pxPerUnit * OVER)
        var base = LADDER[0]
        for (b in LADDER) if (abs(ln(b / want)) < abs(ln(base / want))) base = b
        val key = weight * 10000 + base
        var f = fonts[key]
        if (f == null) {
            val p = FreeTypeFontParameter()
            p.size = base
            p.hinting = FreeTypeFontGenerator.Hinting.None
            p.minFilter = Texture.TextureFilter.Linear
            p.magFilter = Texture.TextureFilter.Linear
            p.incremental = true
            p.packer = packer
            p.kerning = false
            f = gen(weight).generateFont(p)
            f.setUseIntegerPositions(false)
            f.data.markupEnabled = false
            fonts[key] = f
        }
        // libGDX refuses a scale of exactly 0 (an animation whose first frame has size 0 used to close the app), so never go below a hair
        f.data.setScale(max(size, 0.5f) / base)
        return f
    }

    override fun dispose() {
        for (f in fonts.values) f.dispose()
        fonts.clear()
        for (g in gens) g?.dispose()
        packer.dispose()
    }

    companion object {
        const val OVER = 2f
        const val REG = 0
        const val MED = 1
        const val BOLD = 2
        private val NAMES = arrayOf("Tajawal-Regular", "Tajawal-Medium", "Tajawal-Bold")
        private val LADDER = intArrayOf(24, 34, 48, 68, 96, 136, 192, 272)
    }
}
