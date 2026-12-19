package com.pugroups.charara.logic

/**
 * The game's seeded random numbers (mulberry32). Int arithmetic wraps exactly like `Math.imul` in the web version,
 * so a seed gives the same sequence on both, which the fixtures in the tests check.
 */
class Rng(seed: Int) {
    var s: Int = seed

    /** A float in [0, 1). */
    fun next(): Double {
        s += 0x6D2B79F5
        var t = (s xor (s ushr 15)) * (1 or s)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return ((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
    }

    fun int(n: Int): Int = (next() * n).toInt()

    fun <T> shuffle(a: MutableList<T>): MutableList<T> {
        for (i in a.size - 1 downTo 1) {
            val j = int(i + 1)
            val t = a[i]
            a[i] = a[j]
            a[j] = t
        }
        return a
    }
}

/** Text helpers shared by the word games. */
object Text {
    /** The string split into characters by code point (like JavaScript's Array.from). */
    fun chars(s: String): List<String> {
        val out = ArrayList<String>(s.length)
        var i = 0
        while (i < s.length) {
            val n = Character.charCount(s.codePointAt(i))
            out.add(s.substring(i, i + n))
            i += n
        }
        return out
    }

    /** Comparable Arabic: drops marks and tatweel, unifies alef forms and alef maqsura. */
    fun norm(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val c = ch.code
            if (c in 0x064B..0x065F || c == 0x0670 || c == 0x0640) continue
            sb.append(
                when (c) {
                    0x0622, 0x0623, 0x0625, 0x0671 -> '\u0627'
                    0x0649 -> '\u064A'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
