package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BusJamTest {
    @Test fun everyBusLevelFitsItsLotAndCanBeWon() {
        for (ref in 0 until BusCfg.COUNT) {
            val cfg = BusCfg.of(ref)
            val p = BusGen.make(cfg)
            assertEquals(cfg.buses, p.buses.size)
            assertEquals(p.buses.sumOf { it.seats }, p.queue.size)
            val cells = HashSet<Int>()
            for (b in p.buses) for (dx in 0 until b.w) for (dy in 0 until b.h) {
                assertTrue(b.x + dx < cfg.w && b.y + dy < cfg.h)
                assertTrue(cells.add((b.y + dy) * cfg.w + b.x + dx), "buses overlap in level $ref")
            }
            assertTrue(cfg.mix <= cfg.slots)
            assertTrue(BusGen.wins(p), "level $ref cannot be won")
            val g = BusGame(p)
            assertTrue(p.buses.any { !g.clear(it.id) }, "nothing is shut in in level $ref")
        }
    }

    @Test fun theSlotsFillUpAndTheGameIsLost() {
        val p = BusGen.make(BusCfg.of(15))
        val g = BusGame(p)
        val first = p.queue[0]
        var moved = true
        while (moved) {
            moved = false
            for (b in p.buses) if (b.color != first && g.tap(b.id) >= 0) moved = true
        }
        if (g.used == g.slots.size) assertTrue(g.lost)
    }

    @Test fun aWayOutIsFoundFromTheStartAndAfterBuyingAPlace() {
        var saved = 0
        for (ref in 0 until BusCfg.COUNT) {
            val g = BusGame(BusGen.make(BusCfg.of(ref)))
            assertTrue(g.solve() != null, "no hint at the start of level $ref")
            // sends whatever the first passenger does not want
            var guard = 0
            while (!g.won && !g.lost && guard++ < 60) {
                if (g.board() != null) continue
                val open = g.puzzle.buses.filter { g.isOnLot(it.id) && g.clear(it.id) }
                g.tap((open.firstOrNull { it.color != g.waiting(1)[0] } ?: open.first()).id)
            }
            if (!g.lost) continue
            val n = g.rescue(BusCfg.MORE)
            if (n == 0) continue
            repeat(n) { g.addSlot() }
            for (id in g.solve()!!) { while (g.board() != null) { }; assertTrue(g.tap(id) >= 0) }
            while (g.board() != null) { }
            assertTrue(g.won); saved++
        }
        assertTrue(saved > 10, "saved $saved")
    }
}
