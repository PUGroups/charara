package com.pugroups.charara.android

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.WindowManager
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.pugroups.charara.CharaApp
import com.pugroups.charara.Platform

/** Starts the libGDX game full screen in portrait. */
class AndroidLauncher : AndroidApplication() {
    private var multicast: WifiManager.MulticastLock? = null

    /**
     * What only an Android phone can do for the friends challenge: many phones drop the broadcast packets that the rooms call out
     * with unless an app holds a multicast lock, so the game holds one while a room is open or being looked for.
     */
    private inner class AndroidPlatform : Platform() {
        override fun wifiBroadcast(on: Boolean) {
            try {
                if (on) {
                    if (multicast == null) {
                        val wifi = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                        multicast = wifi?.createMulticastLock("charara")?.also { it.setReferenceCounted(false) }
                    }
                    multicast?.acquire()
                } else {
                    multicast?.let { if (it.isHeld) it.release() }
                }
            } catch (e: Exception) {
                // without the lock the rooms may not be found by themselves; the owner's address and code still work
            }
        }

        override fun keepAwake(on: Boolean) {
            runOnUiThread {
                try {
                    if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } catch (e: Exception) {
                    // the screen may then go dark by itself; the game still works while it is on
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config = AndroidApplicationConfiguration()
        config.useImmersiveMode = true
        config.depth = 24
        config.useAccelerometer = false
        config.useCompass = false
        initialize(CharaApp(null, AndroidPlatform()), config)
    }

    override fun onDestroy() {
        try { multicast?.let { if (it.isHeld) it.release() } } catch (e: Exception) { }
        super.onDestroy()
    }
}
