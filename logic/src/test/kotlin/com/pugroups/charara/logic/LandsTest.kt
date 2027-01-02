package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The games of single countries: every board can be done, from the start and from wherever one is, and can be put down and taken up. */
class LandsTest {
    init { Lands.LOUD = true }
    private val all = LevelType.entries.filter { Lands.has(it) }.flatMap { t -> (0 until Lands.EACH).map { t to it } }

    @Test fun everyBoardCanBeDone() {
        for ((t, r) in all) {
            val began = System.nanoTime(); val l = Lands.of(t, r); val ms = (System.nanoTime() - began) / 1000000
            val g = LandGame(l); val half = l.way.size / 2
            for (m in l.way.take(half)) assertEquals(1, g.play(m), "$t $r move $m")
            val k = g.keep()!!; val b = LandGame(l); b.resume(J(k)); assertTrue(b.s.contentEquals(g.s) && b.used == g.used, "$t $r"); assertTrue(b.good(k), "$t $r")
            for (m in l.way.drop(half)) assertEquals(1, g.play(m), "$t $r move $m")
            assertTrue(g.won && !g.lost, "$t $r")
            println("$t $r: ${l.way.size} of ${l.budget}, made in $ms ms")
        }
    }
    /** Hints lead to the end, also from a place where the player has lost his way. */
    @Test fun hintsLeadOut() {
        for ((t, r) in all) { val l = Lands.of(t, r); if (l.strikes || t == LevelType.FALAJ) continue // what has run into a basin does not come back
            val g = LandGame(l); val rng = Rng(5 + r)
            repeat(3) { val m = (0 until 99).filter { l.step(g.s, it) != null }; if (m.isNotEmpty() && !g.won) g.play(m[rng.int(m.size)], true) }
            var n = 0; while (!g.won) { val way = g.rest(); assertTrue(way != null && way.isNotEmpty() && n++ < 200, "$t $r stuck"); assertEquals(1, g.play(way[0], true)) } }
    }
    @Test fun mistakesCount() {
        for ((t, r) in all) { val l = Lands.of(t, r) as? SetLand ?: continue; val g = LandGame(l); val c = l.start.indexOfFirst { it < 0 }
            repeat(l.budget) { assertTrue(!g.lost); assertEquals(-1, g.play(c * 32 + (l.answer[c] + 1) % 32)) }; assertTrue(g.lost) }
    }

    /** A careful player wins the games against the clock, and one who does nothing loses them. */
    @Test fun theClockCanBeBeaten() {
        for (t in LevelType.entries.filter { Live.has(it) }) for (k in 0 until Lands.EACH) for (seed in 1..6) {
            val g = Live.make(t, k, seed * 100); var n = 0
            while (!g.won && !g.lost && n++ < 60 * 400) { g.bot(); repeat(2) { g.tick(1f / 120f) } }
            assertTrue(g.won, "$t $k seed $seed: ${g.score} of ${g.goal}, lives ${g.lives}")
            if (seed == 1) println("$t $k: ${g.time.toInt()} s, lives ${g.lives}")
            val idle = Live.make(t, k, seed * 100); n = 0; while (!idle.won && !idle.lost && n++ < 120 * 90) idle.tick(1f / 120f); assertTrue(!idle.won, "$t $k wins by itself")
        }
    }
}
