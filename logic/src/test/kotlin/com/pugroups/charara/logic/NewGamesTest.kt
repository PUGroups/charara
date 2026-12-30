package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Rubber bands, tiles in a pile, cubes with arrows and wool. */
class NewGamesTest {
    private fun clears(p: TrayPuzzle, name: String) {
        val count = p.kinds.toList().groupingBy { it }.eachCount()
        assertTrue(count.values.all { it % 3 == 0 }, "$name: not in threes $count")
        val g = TrayGame(p)
        for (i in p.solution) assertNotNull(g.take(i), "$name: $i cannot be taken")
        assertTrue(g.won && g.tray.isEmpty(), "$name is not cleared")
        assertNotNull(TrayGame(p).solve(), "$name: no hint at the start")
    }

    @Test fun everyBandLevelCanBeCleared() { for (r in 0 until BandCfg.COUNT) clears(BandGen.make(BandCfg.of(r)).tray, "bands $r") }

    @Test fun everyTileLevelCanBeCleared() {
        for (r in 0 until TileCfg.COUNT) {
            val p = TileGen.make(TileCfg.of(r))
            assertEquals(p.cfg.count, p.tiles.size)
            clears(p.tray, "tiles $r")
        }
    }

    @Test fun threeOfAKindVanishAndAFullTrayLoses() {
        val none = List(7) { IntArray(0) }
        val g = TrayGame(TrayPuzzle(intArrayOf(0, 1, 0, 0, 2, 3, 4), none, 5, emptyList()))
        g.take(0); g.take(1); g.take(2)
        assertEquals(listOf(0, 2, 1), g.tray, "a kind stays together")
        assertEquals(listOf(0, 2, 3), g.take(3))
        assertEquals(listOf(1), g.tray)
        assertTrue(g.putBack(1) && g.tray.isEmpty() && g.free(1))
        val h = TrayGame(TrayPuzzle(intArrayOf(0, 1, 2, 3, 4, 5), none.take(6), 5, emptyList()))
        for (i in 0 until 5) h.take(i)
        assertTrue(h.lost)
        assertNull(h.take(5))
    }

    @Test fun shufflingKeepsThePileSolvable() {
        val g = TrayGame(TileGen.make(TileCfg.of(9)).tray)
        for (i in g.puzzle.solution.take(10)) g.take(i)
        val before = g.kinds.sorted()
        assertTrue(g.shuffle(Rng(5)))
        assertEquals(before, g.kinds.sorted())
        for (i in g.solve()!!) g.take(i)
        assertTrue(g.won)
    }

    @Test fun whatLiesUnderneathCannotBeTaken() {
        val g = TrayGame(TrayPuzzle(intArrayOf(0, 0, 0), listOf(intArrayOf(1), intArrayOf(), intArrayOf()), 5, emptyList()))
        assertNull(g.take(0))
        g.take(1)
        assertNotNull(g.take(0))
    }

    @Test fun everyCubeLevelCanBeCleared() {
        for (r in 0 until CubeCfg.COUNT) {
            val p = CubeGen.make(CubeCfg.of(r))
            assertTrue(p.cubes.size >= 4)
            val g = CubeGame(p)
            for (i in p.solution) assertTrue(g.tap(i), "cubes $r: $i is blocked")
            assertTrue(g.won)
            // any order of free cubes clears it too
            val h = CubeGame(p)
            while (!h.won) assertTrue(h.tap(h.hint()))
        }
    }

    @Test fun aCubeInTheWayStopsAnother() {
        val g = CubeGame(CubePuzzle(CubeCfg(4, 1, 1, 'f', 1), listOf(Cube(0, 0, 0, 0), Cube(3, 0, 0, 2)), emptyList()))
        assertEquals(2, g.room(0))
        assertFalse(g.tap(0))
        assertTrue(g.tap(1) && g.tap(0) && g.won)
    }

    @Test fun everyWoolLevelCanBeCleared() {
        for (r in 0 until WoolCfg.COUNT) {
            val p = WoolGen.make(WoolCfg.of(r))
            assertEquals(p.cfg.boxes * 3, p.layers.sumOf { it.size })
            val g = WoolGame(p)
            for (i in p.solution) { assertFalse(g.lost); assertNotNull(g.tap(i), "wool $r") }
            assertTrue(g.won && g.boxesLeft == 0, "wool $r")
            assertNotNull(WoolGame(p).solve(), "wool $r: no hint at the start")
        }
    }

    @Test fun woolWaitsOnAPegUntilItsBoxComes() {
        val p = WoolPuzzle(WoolCfg(0, 3, 3, 1, 1), listOf(intArrayOf(2, 0, 0), intArrayOf(0, 2, 1), intArrayOf(1, 1, 2)), intArrayOf(0, 1, 2), emptyList())
        val g = WoolGame(p)
        assertEquals(-1, g.tap(0)!!.box)
        assertEquals(listOf(2), g.waiting.toList())
        g.tap(0); g.tap(0)
        assertEquals(listOf(0), g.tap(1)!!.done, "the first box is full and goes")
        assertTrue(g.waiting.isEmpty(), "the next box took what waited")
        assertEquals(1, g.filled[0])
    }

    /** What is offered to a player who has run out of places must really save the level. */
    @Test fun aBoughtPlaceSavesTheLevel() {
        var saved = 0
        for (r in 4 until BandCfg.COUNT step 5) {
            val g = TrayGame(BandGen.make(BandCfg.of(r)).tray)
            while (!g.won && !g.lost) g.take((0 until g.n).filter { g.free(it) }.minByOrNull { i -> g.tray.count { g.kinds[it] == g.kinds[i] } }!!)
            val n = g.rescue(BandCfg.MORE)
            if (n == 0) continue
            g.room += n
            for (i in g.solve()!!) assertNotNull(g.take(i))
            assertTrue(g.won); saved++
        }
        assertTrue(saved > 3, "bands saved $saved")
        saved = 0
        for (r in 4 until WoolCfg.COUNT step 5) {
            val g = WoolGame(WoolGen.make(WoolCfg.of(r)))
            while (!g.won && !g.lost) { val all = g.puzzle.layers.indices.filter { g.color(it) >= 0 }; g.tap(all.firstOrNull { g.boxFor(g.color(it)) < 0 && g.waiting.size < g.pegs } ?: all.first { g.boxFor(g.color(it)) >= 0 }) }
            val n = g.rescue(WoolCfg.MORE)
            if (n == 0) continue
            g.pegs += n
            for (i in g.solve()!!) assertNotNull(g.tap(i))
            assertTrue(g.won); saved++
        }
        assertTrue(saved > 3, "wool saved $saved")
    }

    /** How often of 100 a player who looks only one step ahead, and errs now and then, fills the tray. */
    @Test fun theLevelsGrowHarder() {
        val bands = (0 until BandCfg.COUNT).map { Bots.tray(BandGen.make(BandCfg.of(it)).tray) }
        val tiles = (0 until TileCfg.COUNT).map { Bots.tray(TileGen.make(TileCfg.of(it)).tray) }
        val wool = (0 until WoolCfg.COUNT).map { Bots.wool(WoolGen.make(WoolCfg.of(it))) }
        println("lost of 100: bands $bands tiles $tiles wool $wool")
        for (l in listOf(bands, tiles, wool)) {
            assertTrue(l.take(2).all { it <= 5 }, "the first two are easy: $l")
            assertTrue(l.take(7).average() < l.drop(7).take(8).average() && l.drop(7).take(8).average() < l.drop(15).average(), "$l")
            assertTrue(l.all { it <= 65 }, "none is hopeless: $l")
        }
        // on the journey the boards lie from easy to hard: no country is a clear step back from the one before it
        val d = Cases.data
        for ((type, lost) in listOf(LevelType.BANDS to bands, LevelType.TILES to tiles, LevelType.WOOL to wool)) {
            val way = (0 until d.chapters).map { ch -> d.levels.filter { it.ch == ch && it.type == type }.map { lost[it.ref] }.average() }
            assertTrue(way.zipWithNext().all { (a, b) -> b >= a - 4 }, "$type steps back: $way")
            assertTrue(way.last() >= way.first() + 25, "$type hardly grows: $way")
        }
    }
}

/** Players for the tests and for choosing levels. */
object Bots {
    fun tray(p: TrayPuzzle, plays: Int = 100): Int {
        var lost = 0
        val rng = Rng(77)
        repeat(plays) {
            val g = TrayGame(p)
            while (!g.won && !g.lost) {
                val open = (0 until g.n).filter { g.free(it) }
                val tray = g.tray.groupingBy { g.kinds[it] }.eachCount()
                val near = open.groupingBy { g.kinds[it] }.eachCount()
                g.take(if (rng.next() < 0.1) open[rng.int(open.size)] else open.maxByOrNull { i ->
                    val k = g.kinds[i]
                    val have = tray[k] ?: 0
                    have * 2.0 + (if (have + near[k]!! >= 3) 3.0 else 0.0) + rng.next()
                }!!)
            }
            if (g.lost) lost++
        }
        return lost * 100 / plays
    }

    fun wool(p: WoolPuzzle, plays: Int = 100): Int {
        var lost = 0
        val rng = Rng(78)
        repeat(plays) {
            val g = WoolGame(p)
            while (!g.won && !g.lost) {
                val open = p.layers.indices.filter { g.color(it) >= 0 && (g.waiting.size < g.pegs || g.boxFor(g.color(it)) >= 0) }
                g.tap(if (rng.next() < 0.1) open[rng.int(open.size)] else open.maxByOrNull { (if (g.boxFor(g.color(it)) >= 0) 2.0 else 0.0) + rng.next() }!!)
            }
            if (g.lost) lost++
        }
        return lost * 100 / plays
    }
}
