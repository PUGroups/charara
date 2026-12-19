package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Disposable
import com.pugroups.charara.logic.J
import com.pugroups.charara.logic.Json

/**
 * The pictures: small sprites live in one atlas (assets/art/atlas.png + atlas.json, made by tools/pack-atlas.py);
 * the big scenes are single images loaded when a level needs them.
 */
class Art : Disposable {
    private lateinit var atlas: Texture
    private val regions = HashMap<String, TextureRegion>()
    private val halves = HashMap<String, Float>()
    private val bigs = HashMap<String, Texture>()

    fun load() {
        atlas = Texture(Gdx.files.internal("art/atlas.png"))
        atlas.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
        val j = J(Json.parse(Gdx.files.internal("art/atlas.json").readString("UTF-8")))
        val sp = j["sprites"]
        for (name in sp.keys) {
            val r = sp[name]["r"].ints()
            regions[name] = TextureRegion(atlas, r[0], r[1], r[2], r[3])
            if (sp[name].has("half")) halves[name] = sp[name]["half"].dbl(0.0).toFloat()
        }
    }

    fun has(name: String) = regions.containsKey(name)

    fun r(name: String): TextureRegion = regions[name] ?: throw IllegalArgumentException("no sprite $name")

    /** Half of the drawing's width in the units it was drawn in (gears: radius plus teeth). */
    fun half(name: String): Float = halves[name] ?: 0f

    /** A whole image from assets/art, loaded on first use and kept until [free]. */
    fun big(name: String): Texture {
        var t = bigs[name]
        if (t == null) {
            t = Texture(Gdx.files.internal("art/$name.png"))
            t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
            bigs[name] = t
        }
        return t
    }

    fun free(prefix: String) {
        val it = bigs.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (e.key.startsWith(prefix)) { e.value.dispose(); it.remove() }
        }
    }

    override fun dispose() {
        atlas.dispose()
        for (t in bigs.values) t.dispose()
        bigs.clear()
    }
}
