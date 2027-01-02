package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The games of single countries: every board can be done, from the start and from wherever one is, and can be put down and taken up. */
class LandsTest {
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
        for ((t, r) in all) { val l = Lands.of(t, r); if (l.strikes) continue
            val g = LandGame(l); val rng = Rng(5 + r)
            repeat(3) { val m = (0 until 99).filter { l.step(g.s, it) != null }; if (m.isNotEmpty() && !g.won) g.play(m[rng.int(m.size)], true) }
            var n = 0; while (!g.won) { val way = g.rest(); assertTrue(way != null && way.isNotEmpty() && n++ < 200, "$t $r stuck"); assertEquals(1, g.play(way[0], true)) } }
    }
    @Test fun mistakesCount() {
        for ((t, r) in all) { val l = Lands.of(t, r) as? SetLand ?: continue; val g = LandGame(l); val c = l.start.indexOfFirst { it < 0 }
            repeat(l.budget) { assertTrue(!g.lost); assertEquals(-1, g.play(c * 32 + (l.answer[c] + 1) % 32)) }; assertTrue(g.lost) }
    }
}
