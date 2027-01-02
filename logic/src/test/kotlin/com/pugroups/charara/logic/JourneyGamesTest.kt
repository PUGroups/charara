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

    @Test fun everyCarpetCanBeWoven() {
        for (r in 0 until LoomCfg.COUNT) {
            val cfg = LoomCfg.of(r)
            val p = assertNotNull(Loom.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = LoomGame(p)
            assertEquals(p.solution.size, g.rest().size)
            // after two threads in the wrong order what is left still leads to the carpet
            g.lay(p.solution.last()); g.lay(p.solution[p.solution.size / 2])
            var n = 0
            while (!g.won && n++ < 40) { assertFalse(g.lost, "board $r"); assertTrue(g.lay(g.rest().first()), "board $r"); g.keep()?.let { k -> assertTrue(LoomGame(p).also { it.resume(back(k)) }.order == g.order) } }
            assertTrue(g.won, "board $r")
        }
    }

    @Test fun everyLockOpens() {
        for (r in 0 until LockCfg.COUNT) {
            val cfg = LockCfg.of(r)
            val p = assertNotNull(Locks.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            assertEquals(cfg.least, p.least)
            val g = LockGame(p)
            repeat(p.least) { assertFalse(g.won); g.next()!!.let { g.turn(it.first, it.second) }; g.keep()?.let { k -> assertTrue(g.good(k)) } }
            assertTrue(g.won && g.left == cfg.spare, "board $r")
        }
    }

    @Test fun everyClockworkTurns() {
        for (r in 0 until CogCfg.COUNT) {
            val cfg = CogCfg.of(r)
            val p = assertNotNull(Cogs.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = CogGame(p)
            assertFalse(g.won, "board $r")
            for (i in p.tray.indices) if (p.right[i] >= 0) { assertFalse(g.won, "board $r turns with fewer gears"); assertTrue(g.put(i, p.right[i]), "board $r gear $i"); g.keep()?.let { k -> assertTrue(g.good(k)) } }
            assertTrue(g.won && g.left == cfg.spare, "board $r")
            val h = CogGame(p); var n = 0
            while (!h.won && n++ < 20) assertTrue(h.help() >= 0)
            assertTrue(h.won && h.moved == 0, "board $r")
        }
    }

    @Test fun everyFloorCanBePainted() {
        for (r in 0 until FloorCfg.COUNT) {
            val cfg = FloorCfg.of(r)
            val p = assertNotNull(Floors.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = FloorGame(p)
            for (d in p.solution) { assertFalse(g.won); assertTrue(g.roll(d).isNotEmpty()); g.keep()?.let { k -> assertEquals(g.bare, FloorGame(p).also { it.resume(back(k)) }.bare) } }
            assertTrue(g.won && g.left == cfg.spare, "board $r")
            // there is no dead end: after some rolls anywhere the rest can still be painted
            val h = FloorGame(p); val rng = Rng(r)
            repeat(4) { h.roll(rng.int(4)) }
            assertNotNull(h.rest(), "board $r")
        }
    }

    @Test fun everyTowerCanBeTiled() {
        for (r in 0 until TowerCfg.COUNT) {
            val cfg = TowerCfg.of(r)
            val p = assertNotNull(Towers.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = TowerGame(p)
            for (i in p.tray.indices) if (p.right[i] >= 0) { assertTrue(g.can(i, p.right[i])); assertTrue(g.put(i, p.right[i]), "board $r"); g.keep()?.let { k -> assertTrue(g.good(k)); assertEquals(g.empty, TowerGame(p).also { it.resume(back(k)) }.empty) } }
            assertTrue(g.won && g.left == cfg.spare, "board $r")
            // whatever was laid before, the hints finish the tower
            val h = TowerGame(p); val rng = Rng(r)
            repeat(6) { val i = rng.int(p.tray.size); (0 until p.wall.size).filter { h.can(i, it) }.let { if (it.isNotEmpty() && h.left > 1) h.put(i, it[rng.int(it.size)]) } }
            var n = 0; while (!h.won && n++ < 40) assertTrue(h.help() >= 0, "board $r")
            assertTrue(h.won, "board $r")
        }
    }

    @Test fun everyJarCanBeMended() {
        for (r in 0 until PotCfg.COUNT) {
            val cfg = PotCfg.of(r)
            val p = assertNotNull(Pots.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = PotGame(p)
            assertFalse(g.won)
            for (i in p.shards.indices) if (!p.fast[i]) { assertTrue(g.put(i, p.homeY[i] * cfg.n + p.homeX[i]), "board $r"); g.keep()?.let { k -> assertTrue(g.good(k)); assertEquals(g.empty, PotGame(p).also { it.resume(back(k)) }.empty) } }
            assertTrue(g.won && g.left == cfg.spare, "board $r")
            val h = PotGame(p); var n = 0
            while (!h.won && n++ < 20) assertTrue(h.help() >= 0)
            assertTrue(h.won && h.moved == 0)
        }
    }

    @Test fun everyShipSails() {
        for (r in 0 until PortCfg.COUNT) {
            val cfg = PortCfg.of(r)
            val p = assertNotNull(Ports.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = PortGame(p)
            for (m in p.solution) { assertFalse(g.won); assertTrue(g.load(m / 100, m % 100), "board $r"); g.keep()?.let { k -> assertTrue(g.good(k)); assertEquals(g.pull, PortGame(p).also { it.resume(back(k)) }.pull) } }
            assertTrue(g.won && g.left == cfg.spare, "board $r")
        }
    }

    @Test fun everyBottleCanBeFilled() {
        for (r in 0 until SandCfg.COUNT) {
            val cfg = SandCfg.of(r)
            val p = assertNotNull(Sands.attempt(cfg, Rng(cfg.seed)), "board $r is not laid at the first try")
            val g = SandGame(p)
            repeat(50) { g.step() }
            assertFalse(g.won); assertTrue(g.short() < 0)
            assertTrue(Sands.proves(p), "board $r")
        }
    }

    @Test fun treasuresCanAllBeTaken() {
        for (r in 0 until HeapCfg.COUNT) {
            val p = Heaps.make(HeapCfg.of(r)); val g = HeapGame(p)
            assertTrue(p.things.groupBy { it.kind }.values.all { it.size % 3 == 0 })
            for (i in p.solution) { assertTrue(g.free(i), "$r"); g.take(i) }
            assertTrue(g.won, "$r")
            val h = HeapGame(p); for (i in p.solution.take(7)) h.take(i)
            val k = h.keep()!!; val b = HeapGame(p); b.resume(J(k)); assertEquals(h.tray, b.tray); assertEquals(h.left, b.left); assertTrue(b.good(k))
            val way = b.way()!!; for (i in way) b.take(i); assertTrue(b.won, "$r")
        }
    }
    @Test fun aCalmHandBringsTheBallHome() {
        for (r in 0 until TiltCfg.COUNT) {
            val p = Tilts.make(TiltCfg.of(r))
            assertTrue(Tilts.drive(p) > 0f, "$r")
            // it can not be pushed through a wall or off the board, however hard it is shaken
            val g = TiltGame(p); val rng = Rng(r + 1)
            repeat(40) { val ax = rng.next().toFloat() * 2f - 1f; val ay = rng.next().toFloat() * 2f - 1f
                repeat(90) { val a = g.y.toInt() * p.cfg.w + g.x.toInt(); g.step(ax, ay); val b = g.y.toInt() * p.cfg.w + g.x.toInt()
                    assertTrue(g.x > 0.2f && g.y > 0.2f && g.x < p.cfg.w - 0.2f && g.y < p.cfg.h - 0.2f)
                    if (b == a + 1) assertTrue(!p.right[a], "$r"); if (b == a - 1) assertTrue(!p.right[b], "$r"); if (b == a + p.cfg.w) assertTrue(!p.down[a], "$r"); if (b == a - p.cfg.w) assertTrue(!p.down[b], "$r") }
                if (g.fell >= 0 && !g.lost) { g.place(); val k = g.keep()!!; TiltGame(p).also { it.resume(J(k)); assertEquals(g.balls, it.balls); assertEquals(g.x, it.x, 0f) } } }
        }
    }
    @Test fun bridgesHold() {
        for (r in 0 until BridgeCfg.COUNT) {
            val p = Bridges.make(BridgeCfg.of(r))
            // the bare road does not hold, the known way does, and the hints lead to it from any mess
            assertTrue(BridgeGame(p).drive().last().falls, "$r")
            val g = BridgeGame(p); for (b in p.solution) assertTrue(g.add(b), "$r"); assertTrue(!g.drive().last().falls && g.won, "$r")
            val h = BridgeGame(p); val joints = (0..p.cfg.gap).flatMap { x -> (-p.cfg.down..p.cfg.up).map { Joint(x, it) } }; val rng = Rng(r + 9)
            repeat(300) { val a = joints[rng.int(joints.size)]; val b = joints[rng.int(joints.size)]; if (Bridges.near(a, b)) h.add(Bridges.beam(a, b)) }
            BridgeGame(p).also { it.resume(J(h.keep()!!)); assertEquals(h.beams, it.beams) }
            var n = 0; while (h.help() != null) assertTrue(n++ < 200)
            assertTrue(h.beams.containsAll(p.solution) && h.beams.size <= p.beams, "$r")
        }
    }
    @Test fun shadowsCanBeBuilt() {
        for (r in 0 until ShadeCfg.COUNT) {
            val p = Shades.make(ShadeCfg.of(r)); val g = ShadeGame(p)
            for (c in p.tall.indices) repeat(p.tall[c]) { assertTrue(g.add(c), "$r") }
            assertTrue(g.won && g.left == p.cfg.spare, "$r")
            // hints alone finish it, also from a heap of wrong cubes
            val h = ShadeGame(p); val rng = Rng(r + 3); repeat(p.cfg.spare) { h.add(rng.int(h.tall.size)) }
            ShadeGame(p).also { it.resume(J(h.keep()!!)); assertTrue(h.tall.contentEquals(it.tall)) }
            var n = 0; while (!h.won && h.help() >= 0) assertTrue(n++ < 60)
            assertTrue(h.won, "$r")
        }
    }
    @Test fun theyGrowHarder() {
        fun grows(f: (Int) -> Double) { val a = (0 until 48).map(f); for (i in 0..2) assertTrue(a.subList(i * 12, i * 12 + 12).average() < a.subList(i * 12 + 12, i * 12 + 24).average()) }
        grows { GoodsGen.make(GoodsCfg.of(it)).solution.size.toDouble() }
        grows { LightGen.make(LightCfg.of(it)).least.toDouble() }
        grows { LoomCfg.of(it).let { c -> c.w + c.h - c.spare * 0.5 } }
        grows { Locks.make(LockCfg.of(it)).least.toDouble() }
        grows { Cogs.make(CogCfg.of(it)).let { p -> p.least + p.pegs.size * 0.5 } }
        grows { Floors.make(FloorCfg.of(it)).solution.size.toDouble() }
        grows { Towers.make(TowerCfg.of(it)).gaps.toDouble() }
        grows { Ports.make(PortCfg.of(it)).tons.sum().toDouble() }
        grows { PotCfg.of(it).let { c -> c.n * c.rows - c.bands * 2.0 } }
        grows { Heaps.make(HeapCfg.of(it)).things.size.toDouble() }
        grows { Tilts.make(TiltCfg.of(it)).let { p -> p.way.size + p.cfg.holes.toDouble() } }
        grows { Bridges.make(BridgeCfg.of(it)).solution.size.toDouble() }
        grows { Shades.make(ShadeCfg.of(it)).cubes.toDouble() }
        grows { Canals.make(CanalCfg.of(it)).least.toDouble() }
    }
}
