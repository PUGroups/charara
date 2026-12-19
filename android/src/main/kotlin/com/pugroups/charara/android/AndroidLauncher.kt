package com.pugroups.charara.android

import android.os.Bundle
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.pugroups.charara.CharaApp

/** Starts the libGDX game full screen in portrait. */
class AndroidLauncher : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config = AndroidApplicationConfiguration()
        config.useImmersiveMode = true
        config.depth = 24
        config.useAccelerometer = false
        config.useCompass = false
        initialize(CharaApp(), config)
    }
}
