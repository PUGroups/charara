package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Disposable

/** Sound effects: the web game's synthesised sounds, rendered to WAV files (tools/export-sfx.js). */
class Sfx : Disposable {
    var muted = false
    private val sounds = HashMap<String, Sound?>()
    private var lastPlay = HashMap<String, Long>()

    private fun get(name: String): Sound? = sounds.getOrPut(name) {
        try { Gdx.audio.newSound(Gdx.files.internal("sfx/$name.wav")) } catch (e: Exception) { null }
    }

    fun play(name: String, volume: Float = 0.8f) {
        if (muted) return
        val now = System.currentTimeMillis()
        if (now - (lastPlay[name] ?: 0L) < 25) return
        lastPlay[name] = now
        get(name)?.play(volume)
    }

    fun found() = play("found")
    fun miss() = play("miss")
    fun tick() = play("tick", 0.6f)
    fun snap() = play("snap")
    fun lift() = play("lift")
    fun jam() = play("jam")
    fun power() = play("power")
    fun letter() = play("letter")
    fun right() = play("right")
    fun wrong() = play("wrong")
    fun swap() = play("swap")
    fun pop(chain: Int) = play("pop" + chain.coerceIn(1, 8))
    fun combo() = play("combo")
    fun chime() = play("chime")
    fun star(i: Int) = play("star" + i.coerceIn(0, 2))
    fun win() = play("win")
    fun lose() = play("lose")
    fun open() = play("open")
    fun cloud() = play("cloud", 0.7f)
    fun boat() = play("boat", 0.65f)
    fun skyStar() = play("skystar", 0.85f)
    fun heart() = play("heart")
    fun heartLose() = play("heartlose")
    fun wheelTick() = play("wheeltick", 0.55f)
    fun wheelWin() = play("wheelwin")
    fun wheelNone() = play("wheelnone")

    override fun dispose() {
        for (s in sounds.values) s?.dispose()
        sounds.clear()
    }
}
