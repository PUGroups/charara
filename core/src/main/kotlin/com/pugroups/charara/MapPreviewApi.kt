package com.pugroups.charara

import com.pugroups.charara.logic.LevelType

/** What the desktop tool tools/mappreview needs from the map code, so that a country's map can be looked at without building the game. */
object MapPreviewApi {
    fun themeCount(): Int = Themes.all.size
    fun themeId(i: Int): String = Themes.all[i].id

    /** The whole map of country `i` with `n` levels, the first `done` of them finished, as it looks `time` seconds after opening. */
    fun render(p: Painter, i: Int, n: Int, done: Int, time: Float, staticOnly: Boolean = false): Float {
        val L = CountryLayout(Themes.all[i], n)
        CountryArt.drawStatic(p, L)
        val types = Array(n) { LevelType.values()[it % LevelType.values().size] }
        val st = MapState(types, IntArray(n) { if (it < done) 1 + it % 3 else 0 }, BooleanArray(n) { it < done }, if (done < n) done else -1)
        val sky = Sky(L)
        sky.warm(0f, L.h)
        var t = 0f
        while (t < time) { sky.update(0.05f, 0f, L.h); t += 0.05f }
        if (!staticOnly) { sky.drawBack(p); sky.drawClouds(p) }
        MapNodes.draw(p, L, st)
        if (!staticOnly) sky.drawFront(p)
        return L.h
    }

    fun mapHeight(n: Int): Float = CountryLayout.TOP + (n - 1) * CountryLayout.STEP + CountryLayout.BOTTOM

    fun birdNames(): List<String> = Birds.kinds.map { it.name }
    fun bird(p: Painter, kind: Int, x: Float, y: Float, dir: Float, s: Float, phase: Float) = Birds.draw(p, Birds.kinds[kind], x, y, dir, s, phase)
}
