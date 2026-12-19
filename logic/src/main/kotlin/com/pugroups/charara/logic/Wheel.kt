package com.pugroups.charara.logic

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class Pt(val x: Double, val y: Double)

/**
 * Letter wheel selection model (swipe or tap), plus its geometry. The view only converts pointer positions into tile ids and
 * calls down/move/up.
 */
class Wheel(letters: List<String>) {
    val letters: List<String> = letters.toList()
    val order: MutableList<Int> = letters.indices.toMutableList()   // order[slot] = letter index
    val sel = ArrayList<Int>()                                       // selected letter indexes, in order
    var tap = false                                                   // true after a single tap: taps now add letters
    var drag = false
    var max = 99                                                      // longest selection allowed (a riddle's answer length, for instance)

    fun word(): String = sel.joinToString("") { letters[it] }

    fun clear() { sel.clear(); tap = false; drag = false }

    fun shuffle(rng: Rng) { rng.shuffle(order); clear() }

    /** Returns true when a drag started. */
    fun down(id: Int?): Boolean {
        if (tap) {
            if (id == null) return false
            val i = sel.indexOf(id)
            if (i == sel.size - 1) {
                sel.removeAt(sel.size - 1)
                if (sel.isEmpty()) tap = false
            } else if (i < 0 && sel.size < max) sel.add(id)
            return false
        }
        if (id == null) return false
        drag = true
        sel.clear()
        sel.add(id)
        return true
    }

    /** Returns true when the selection changed. */
    fun move(id: Int?): Boolean {
        if (!drag || id == null) return false
        val i = sel.indexOf(id)
        if (i < 0) {
            if (sel.size >= max) return false
            sel.add(id)
            return true
        }
        if (i == sel.size - 2) { sel.removeAt(sel.size - 1); return true }
        return false
    }

    /** Returns true when the pointer was released after a swipe: the selection is a word to submit. */
    fun up(): Boolean {
        if (!drag) return false
        drag = false
        if (sel.size == 1) { tap = true; return false }
        return true
    }

    /** Keyboard: add the first unused tile showing this letter (ok(i) can veto a tile, e.g. a locked one). */
    fun key(ch: String, ok: ((Int) -> Boolean)? = null): Boolean {
        if (sel.size >= max) return false
        val i = letters.indices.firstOrNull { j -> letters[j] == ch && !sel.contains(j) && (ok == null || ok(j)) } ?: return false
        tap = true
        sel.add(i)
        return true
    }

    fun backspace() {
        if (sel.isNotEmpty()) sel.removeAt(sel.size - 1)
        if (sel.isEmpty()) tap = false
    }

    fun tileSize(size: Double): Double = size * (if (order.size > 6) 0.2 else 0.22)

    /** Tile centres indexed by letter index. */
    fun centers(size: Double): List<Pt> {
        val n = order.size
        val R = (size - tileSize(size)) / 2 - 6
        val out = arrayOfNulls<Pt>(n)
        order.forEachIndexed { k, li ->
            val a = -PI / 2 + 2 * PI * k / n
            out[li] = Pt(size / 2 + R * cos(a), size / 2 + R * sin(a))
        }
        return out.map { it!! }
    }

    /** The letter index under the point, or null. */
    fun tileAt(centers: List<Pt>, size: Double, x: Double, y: Double): Int? {
        val lim = tileSize(size) * 0.52
        var best = -1
        var bd = 1e9
        centers.forEachIndexed { i, c ->
            val d = hypot(c.x - x, c.y - y)
            if (d < lim && d < bd) { bd = d; best = i }
        }
        return if (best < 0) null else best
    }
}
