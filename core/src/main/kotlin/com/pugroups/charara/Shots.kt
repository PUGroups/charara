package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.files.FileHandle
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.PixmapIO
import com.badlogic.gdx.utils.BufferUtils
import com.badlogic.gdx.utils.ScreenUtils
import com.pugroups.charara.logic.LevelType

/** What the CI screenshot run should capture, and where to write the PNG files. */
class ShotPlan(val dir: String)

/**
 * Drives the game through a fixed script and writes a PNG after each step. CI runs this under a virtual display with
 * software OpenGL; it is how the screens are checked without a phone. Nothing here runs in the normal game.
 */
class ShotRunner(private val app: CharaApp, private val plan: ShotPlan) {
    private class Step(val name: String, val wait: Int, val act: () -> Unit)

    private val steps = ArrayList<Step>()
    private var n = 0
    private var frames = 0
    private var started = false
    private var shotIndex = 0

    init {
        FileHandle(plan.dir).mkdirs()
        val d = app.data
        fun firstOf(t: LevelType) = d.levels.indexOfFirst { it.type == t }
        fun unlockTo(i: Int) { for (k in 0 until i) app.store.record(d.levels[k].id, 3) }
        fun demo(stage: Int) { (app.screen as? PlayScreen)?.demo(stage) }
        fun hubDemo(stage: Int) { (app.screen as? HubScreen)?.demo(stage) }
        step("welcome", 60) { }
        step("hub_empty", 60) { app.closeModal() }
        step("map", 8) { unlockTo(10); app.goMap() }
        step("match", 20) { val i = firstOf(LevelType.MATCH3); unlockTo(i); app.startLevel(i) }
        step("match_move", 9) { demo(0) }
        step("match_after", 80) { }
        step("words", 20) { val i = firstOf(LevelType.WORDS); unlockTo(i); app.startLevel(i) }
        step("words_typing", 6) { demo(0) }
        step("words_found", 70) { demo(1) }
        step("riddle", 20) { val i = firstOf(LevelType.RIDDLE); unlockTo(i); app.startLevel(i) }
        step("riddle_typing", 6) { demo(0) }
        step("riddle_solved", 70) { demo(1) }
        step("attic_intro", 15) { val i = firstOf(LevelType.ATTIC); unlockTo(i); app.restartLevel(i) }
        step("attic", 20) { demo(0) }
        step("attic_found", 14) { demo(1) }
        step("attic_stage", 40) { demo(2) }
        step("attic_gears", 15) { demo(3) }
        step("attic_power", 60) { demo(4) }
        step("attic_lock", 25) { demo(5) }
        step("attic_riddle", 35) { demo(6) }
        step("attic_open", 100) { demo(7) }
        step("hidden", 40) { val i = firstOf(LevelType.HIDDEN); unlockTo(i); app.startLevel(i) }
        step("pause", 10) { app.pauseMenu(firstOf(LevelType.HIDDEN)) }
        step("hub", 60) { app.goHub() }
        step("hub_buy", 45) { hubDemo(1) }
        step("hub_decor", 45) { hubDemo(2) }
        step("hub_look", 30) { hubDemo(3) }
        step("hub_room", 60) { hubDemo(4) }
        step("hub_locked", 20) { hubDemo(5) }
    }

    private fun step(name: String, wait: Int, act: () -> Unit) { steps.add(Step(name, wait, act)) }

    /** Called after every rendered frame. */
    fun frame() {
        if (n >= steps.size) { Gdx.app.exit(); return }
        val s = steps[n]
        if (!started) { started = true; frames = 0; try { s.act() } catch (e: Throwable) { Gdx.app.error("shots", "step ${s.name} failed", e) } ; return }
        frames++
        if (frames >= s.wait) {
            capture(s.name)
            n++
            started = false
        }
    }

    private fun capture(name: String) {
        val w = Gdx.graphics.backBufferWidth
        val h = Gdx.graphics.backBufferHeight
        val px = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true)
        var i = 3
        while (i < px.size) { px[i] = -1; i += 4 }
        val pm = Pixmap(w, h, Pixmap.Format.RGBA8888)
        BufferUtils.copy(px, 0, pm.pixels, px.size)
        shotIndex++
        PixmapIO.writePNG(FileHandle(plan.dir + "/" + String.format("%02d", shotIndex) + "_" + name + ".png"), pm)
        pm.dispose()
    }
}
