package com.pugroups.charara.logic

import kotlin.math.PI
import kotlin.math.sin

/**
 * How the sky looks at a time of day. `day` goes from 0 (night) to 1 (full daylight), `glow` is the warmth of sunrise and
 * sunset (0..1), and `arc` is where the sun (by day) or the moon (by night) is on its way across the sky: 0 rising, 1 setting.
 */
class DaySky(val day: Float, val glow: Float, val sun: Boolean, val arc: Float) {
    companion object {
        private const val RISE = 6f * 60
        private const val SET = 18.5f * 60
        /** Half the length of sunrise and of sunset, in minutes. */
        private const val DUSK = 60f

        /** `minute` = minutes since midnight on the phone's clock. */
        fun at(minute: Int): DaySky {
            val m = ((minute % 1440) + 1440) % 1440
            fun smooth(x: Float): Float { val c = x.coerceIn(0f, 1f); return c * c * (3f - 2f * c) }
            val day = smooth((m - (RISE - DUSK)) / (2 * DUSK)) * (1f - smooth((m - (SET - DUSK)) / (2 * DUSK)))
            val glow = sin(PI.toFloat() * day.coerceIn(0f, 1f))
            val sun = m >= RISE && m < SET
            val arc = if (sun) (m - RISE) / (SET - RISE) else ((m - SET + 1440) % 1440) / (1440 - SET + RISE)
            return DaySky(day, glow, sun, arc)
        }
    }
}
