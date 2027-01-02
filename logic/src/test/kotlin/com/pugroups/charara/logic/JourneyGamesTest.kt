package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The goods, the light and the canals: every board can be won with the moves it gives, and progress can be put down and taken up. */
class JourneyGamesTest {
    private fun back(k: Kept?) = J(Json.parse(Json.write(k)))

    @Test fun everyShelfCanBeCleared() {
        for (r in 0 until GoodsCfg.COUNT) {
            val cfg = GoodsCfg.of(r)
            val p = assertNotNull(GoodsGen.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = GoodsGame(p)
            assertEquals(cfg.threes * 3, g.left)
            for ((n, m) in p.solution.withIndex()) {
                assertFalse(g.lost, "board $r step $n")
                assertTrue(g.can(m / 64, m % 64), "board $r step $n")
                g.move(m / 64, m % 64)
                if (n == p.solution.size / 2) {
                    val k = g.keep()
                    val h = GoodsGame(p).also { it.resume(back(k)) }
                    assertEquals(g.front.toList(), h.front.toList()); assertEquals(g.left, h.left); assertEquals(g.movesLeft, h.movesLeft)
                }
            }
            assertTrue(g.won && g.moved < p.moves, "board $r")
            assertNull(g.keep())
        }
    }

    @Test fun aFullShelfTakesNothingAndABoughtOneDoes() {
        val g = GoodsGame(GoodsGen.make(GoodsCfg.of(5)))
        val from = g.front.indices.first { g.front[it] >= 0 }
        assertFalse(g.can(from, from / 3 * 3 + (from + 1) % 3))
        val room = g.room
        g.addShelf()
        assertEquals(room + 3, g.room)
        assertTrue(g.can(from, g.front.size - 1))
        assertNull(g.keep())
    }

    @Test fun everyLampCanBeLit() {
        for (r in 0 until LightCfg.COUNT) {
            val cfg = LightCfg.of(r)
            val p = assertNotNull(LightGen.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = LightGame(p)
            assertFalse(g.won)
            val way = g.way()!!
            assertEquals(p.least, way.size)
            for (c in way) { assertFalse(g.won, "board $r"); assertTrue(g.turn(c)); g.keep()?.let { k -> assertEquals(g.left, LightGame(p).also { it.resume(back(k)) }.left) } }
            assertTrue(g.won && g.left >= 2, "board $r")
        }
    }

    @Test fun everyBedCanBeWatered() {
        for (r in 0 until CanalCfg.COUNT) {
            val p = Canals.make(CanalCfg.of(r))
            val g = CanalGame(p)
            assertFalse(g.won, "board $r")
            for (c in 0 until p.n) while (!g.won && Canals.need(p.arms[c], g.turn[c]) > 0) { assertTrue(g.tap(c)); g.keep()?.let { k -> assertTrue(g.good(k)) } }
            assertTrue(g.won && g.left >= 3, "board $r")
            // the hint lays stone after stone right, and costs no turn
            val h = CanalGame(p)
            var n = 0
            while (!h.won && n++ < p.n) assertTrue(h.help() >= 0)
            assertTrue(h.won && h.turned == 0)
        }
    }

    @Test fun theyGrowHarder() {
        fun grows(f: (Int) -> Double) { val a = (0 until 48).map(f); for (i in 0..2) assertTrue(a.subList(i * 12, i * 12 + 12).average() < a.subList(i * 12 + 12, i * 12 + 24).average()) }
        grows { GoodsGen.make(GoodsCfg.of(it)).solution.size.toDouble() }
        grows { LightGen.make(LightCfg.of(it)).least.toDouble() }
        grows { Canals.make(CanalCfg.of(it)).least.toDouble() }
    }
}
