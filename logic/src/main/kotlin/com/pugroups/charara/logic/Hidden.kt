package com.pugroups.charara.logic

import kotlin.math.hypot
import kotlin.math.max

class HiddenState(n: Int) {
    val found = BooleanArray(n)
    var misses = 0
    var hints = 0
    var lastHint = -1_000_000_000L
}

/** r: "found", "again" or "miss". */
class HiddenTap(val r: String, val i: Int)

/** r: "ok" (i, x, y say where), "cool" (left ms) or "none". */
class HiddenHint(val r: String, val i: Int = -1, val x: Double = 0.0, val y: Double = 0.0, val left: Long = 0)

/** The "lost things" levels: a tap either hits a thing, repeats one, or misses. Time comes in as an argument (hints have a cooldown). */
object Hidden {
    const val HINT_COOLDOWN = 10000L

    /** Targets with their final positions: y puts the lowest point of the thing on its row. */
    fun place(level: HiddenScene, things: Map<String, Thing>): List<Placed> = level.targets.map { t ->
        val th = things[t.id] ?: throw IllegalArgumentException("unknown thing " + t.id)
        val row = level.rows[t.row]
        Placed(t.id, th.name, t.x, row.y - th.base * t.s, t.rot, t.s, max(38.0, th.r * t.s + 6))
    }

    fun create(level: HiddenScene) = HiddenState(level.targets.size)

    /** A tap at scene point (x, y). The nearest thing within reach wins. */
    fun tap(state: HiddenState, level: HiddenScene, things: Map<String, Thing>, x: Double, y: Double): HiddenTap {
        val ts = place(level, things)
        var best = -1
        var bd = 1e9
        ts.forEachIndexed { i, t ->
            val d = hypot(t.x - x, t.y - y)
            if (d <= t.r && d < bd) { bd = d; best = i }
        }
        if (best < 0) { state.misses++; return HiddenTap("miss", -1) }
        if (state.found[best]) return HiddenTap("again", best)
        state.found[best] = true
        return HiddenTap("found", best)
    }

    /** Shows where the first thing still missing is. */
    fun hint(state: HiddenState, level: HiddenScene, things: Map<String, Thing>, now: Long): HiddenHint {
        val i = state.found.indexOfFirst { !it }
        if (i < 0) return HiddenHint("none")
        val wait = state.lastHint + HINT_COOLDOWN - now
        if (wait > 0) return HiddenHint("cool", left = wait)
        state.lastHint = now
        state.hints++
        val t = place(level, things)[i]
        return HiddenHint("ok", i, t.x, t.y)
    }

    fun done(state: HiddenState) = state.found.all { it }
    fun left(state: HiddenState) = state.found.count { !it }

    /** Misses count 1, hints 3. */
    fun penalty(state: HiddenState) = state.misses + state.hints * 3

    /** Stars still within reach: 3 up to 8 penalty points, 2 up to 20, then 1. */
    fun potential(state: HiddenState): Int {
        val p = penalty(state)
        return if (p <= 8) 3 else if (p <= 20) 2 else 1
    }

    fun stars(state: HiddenState) = if (done(state)) potential(state) else 0

    /** Data check for tests. */
    fun validate(level: HiddenScene, things: Map<String, Thing>): List<String> {
        val errs = ArrayList<String>()
        val names = HashSet<String>()
        if (level.targets.size < 6) errs.add("fewer than six targets")
        level.rows.forEachIndexed { i, r ->
            if (i > 0 && r.y <= level.rows[i - 1].y) errs.add("rows must go down the scene")
            if (r.y > level.h || r.x0 < 0 || r.x1 > level.w) errs.add("row $i outside the scene")
        }
        level.targets.forEachIndexed { i, t ->
            val th = things[t.id]
            val row = level.rows.getOrNull(t.row)
            if (th == null) { errs.add("target $i: unknown thing ${t.id}"); return@forEachIndexed }
            if (row == null) { errs.add("target ${t.id}: no row ${t.row}"); return@forEachIndexed }
            if (names.contains(th.name)) errs.add("duplicate name ${th.name}")
            names.add(th.name)
            if (t.x - th.r * t.s < row.x0 || t.x + th.r * t.s > row.x1) errs.add("target ${t.id} leaves its row")
            if (row.y - th.base * t.s - 50 < 0) errs.add("target ${t.id} is above the scene")
        }
        if (errs.isNotEmpty()) return errs
        val placed = place(level, things)
        placed.forEachIndexed { i, a ->
            placed.forEachIndexed { j, b ->
                if (i < j && hypot(a.x - b.x, a.y - b.y) < (a.r + b.r) * 0.75) errs.add("${a.id} and ${b.id} overlap")
            }
        }
        return errs
    }
}
