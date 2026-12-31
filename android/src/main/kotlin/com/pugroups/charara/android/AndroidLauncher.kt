package com.pugroups.charara.android

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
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

        // the debug APK is debuggable, the one built for a tag (assembleRelease) is not
        override val trial: Boolean get() = (applicationContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        override fun writeMail(to: String, subject: String, body: String): Boolean = try {
            // "mailto:" is answered by mail apps only
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + to + "?subject=" + Uri.encode(subject) + "&body=" + Uri.encode(body))))
            true
        } catch (e: Exception) {
            false
        }

        override val about: String get() {
            val v = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (e: Exception) { null }
            return "${v ?: "?"} · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}"
        }

        override fun heartReminder(delayMs: Long) {
            try {
                HeartReceiver.schedule(applicationContext, delayMs)
            } catch (e: Exception) {
                // no reminder then; the heart still comes back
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
        // Android 13 and newer shows notifications only after the player allows them
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        }
        val config = AndroidApplicationConfiguration()
        config.useImmersiveMode = true
        config.depth = 24
        // smooth edges on the solid shapes; a phone that cannot do it goes without
        config.numSamples = 2
        config.useAccelerometer = false
        config.useCompass = false
        initialize(CharaApp(null, AndroidPlatform()), config)
    }

    override fun onDestroy() {
        try { multicast?.let { if (it.isHeld) it.release() } } catch (e: Exception) { }
        super.onDestroy()
    }
}
