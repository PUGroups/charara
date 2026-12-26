package com.pugroups.charara.logic

/**
 * How much of the top of the screen is left empty for the phone's camera. The setting belongs to the phone and not to the player's
 * progress, so it is kept apart from the [Store] and never travels in a backup.
 */
object Notch {
    /** As much as the phone says that its camera takes. */
    const val AUTO = -1
    /** Nothing: the game fills the whole screen. */
    const val FULL = 0
    /** The largest strip that can be set by hand. */
    const val MAX = 12
    /** One step by hand is this part of the screen's height; the largest strip is then 9 % of it. */
    private const val STEP = 0.0075f

    /** A saved setting, or [AUTO] when it makes no sense. */
    fun valid(mode: Int): Int = if (mode in AUTO..MAX) mode else AUTO

    /** The height of the strip in pixels. `phone`: what the phone reports; `height`: the whole screen. */
    fun inset(mode: Int, phone: Int, height: Int): Int = when (val m = valid(mode)) {
        AUTO -> phone.coerceIn(0, maxOf(0, height / 8))
        else -> Math.round(m * STEP * height)
    }

    /** One step up or down by hand; from [AUTO] it goes on from the strip that is there now. */
    fun step(mode: Int, by: Int, phone: Int, height: Int): Int {
        val now = if (valid(mode) == AUTO) (if (height > 0) Math.round(inset(AUTO, phone, height) / (STEP * height)) else 0) else mode
        return (now + by).coerceIn(FULL, MAX)
    }
}
