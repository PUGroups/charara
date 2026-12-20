package com.pugroups.charara

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Sound
import com.badlogic.gdx.utils.Disposable

/** Sound effects: the web game's synthesised sounds, rendered to WAV files (tools/export-sfx.js). */
class Sfx : Disposable {
    var muted = false
    private val sounds = HashMap<String, Sound?>()
    private var lastPlay = HashMap<String, Long>()

    private val names: List<String> = listOf("boat","chime","cloud","combo","found","heart","heartlose","jam","letter","lift","lose","miss","open","pop1","pop2","pop3","pop4","pop5","pop6","pop7","pop8","power","right","skystar","snap","star0","star1","star2","swap","tick","wheelnone","wheeltick","wheelwin","win","wrong")
    private var queue = ArrayDeque<String>()

    /** Loads the sounds a few at a time from the first frames, so the first play never waits for decoding or fails because the sound is not ready. */
    fun preload() { queue = ArrayDeque(names); }

    fun pump(perFrame: Int = 3) {
        var n = 0
        while (n < perFrame) { val k = queue.removeFirstOrNull() ?: break; get(k); n++ }
    }

    /** The audio device can be lost when the app is paused for a while (Android): drop the sounds and load them again. */
    fun reload() {
        for (s in sounds.values) try { s?.dispose() } catch (e: Exception) { }
        sounds.clear()
        preload()
    }

    private fun get(name: String): Sound? {
        sounds[name]?.let { return it }
        val s = try { Gdx.audio.newSound(Gdx.files.internal("sfx/$name.wav")) } catch (e: Exception) { null }
        if (s != null) sounds[name] = s
        return s
    }

    fun play(name: String, volume: Float = 0.8f) {
        if (muted) return
        val now = System.currentTimeMillis()
        if (now - (lastPlay[name] ?: 0L) < 25) return
        lastPlay[name] = now
        val s = get(name) ?: return
        // play() answers -1 when the sound pool is not ready or is full: try once more
        val id = try { s.play(volume) } catch (e: Exception) { -1L }
        if (id == -1L) try { s.play(volume) } catch (e: Exception) { }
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
