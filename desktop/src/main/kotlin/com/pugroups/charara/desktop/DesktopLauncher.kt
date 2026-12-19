package com.pugroups.charara.desktop

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.pugroups.charara.CharaApp

/** Runs the game in a phone-shaped window. Run from the assets folder (the Gradle `run` task does that). */
fun main(args: Array<String>) {
    val config = Lwjgl3ApplicationConfiguration()
    config.setTitle("Qasr Sharara")
    config.setWindowedMode(450, 800)
    config.useVsync(true)
    config.setForegroundFPS(60)
    Lwjgl3Application(CharaApp(), config)
}
