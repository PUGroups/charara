package com.pugroups.charara.logic

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

object Geo {
    /** Gear outline (teeth and roots) as x,y pairs, centred on 0,0. The same pitch for every size so gears look like a family. */
    fun gearPoints(r: Double): DoubleArray {
        val n = max(6, (r / 2.6).let { Math.floor(it + 0.5).toInt() })
        val s = 2 * PI / n
        val rb = r - 3.5
        val rt = r + 4
        val out = DoubleArray(n * 8)
        val shape = arrayOf(doubleArrayOf(rb, -0.30), doubleArrayOf(rt, -0.17), doubleArrayOf(rt, 0.17), doubleArrayOf(rb, 0.30))
        var k = 0
        for (i in 0 until n) {
            val a = i * s
            for (p in shape) {
                out[k++] = p[0] * cos(a + p[1] * s)
                out[k++] = p[0] * sin(a + p[1] * s)
            }
        }
        return out
    }

    fun dist(ax: Double, ay: Double, bx: Double, by: Double): Double = hypot(ax - bx, ay - by)
}
