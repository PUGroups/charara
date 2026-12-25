package com.pugroups.charara.desktop

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.pugroups.charara.CharaApp
import com.pugroups.charara.ShotPlan

/**
 * Runs the game in a phone-shaped window. Run from the assets folder (the Gradle `run` task does that).
 * `--shots <dir> [width height]` plays a fixed script and writes screenshots (used by CI under a virtual display).
 */
fun main(args: Array<String>) {
    val config = Lwjgl3ApplicationConfiguration()
    config.setTitle("Qasr Sharara")
    var plan: ShotPlan? = null
    var w = 450
    var h = 800
    val at = args.indexOf("--shots")
    if (at >= 0 && at + 1 < args.size) {
        plan = ShotPlan(args[at + 1])
        w = args.getOrNull(at + 2)?.toIntOrNull() ?: 720
        h = args.getOrNull(at + 3)?.toIntOrNull() ?: 1280
        config.disableAudio(true)
        config.setDecorated(false)
        config.setResizable(false)
    }
    config.setBackBufferConfig(8, 8, 8, 8, 24, 0, 0)
    config.setWindowedMode(w, h)
    config.useVsync(plan == null)
    config.setForegroundFPS(60)
    Lwjgl3Application(CharaApp(plan, object : com.pugroups.charara.Platform() { override val trial: Boolean get() = true }), config)
}
