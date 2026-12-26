package com.pugroups.charara.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The progress inside a level: it is written, read again and played on, and never holds a bought place. */
class KeepTest {
    private fun again(k: Kept): J = J(Json.parse(Json.write(k)))

    @Test fun storeKeepsAndForgets() {
        val s = Store()
        s.keep("a", mapOf("d" to 3, "l" to listOf(1, 2), "f" to "101"))
        val r = Store.restore(s.toJson())
        assertEquals(listOf(1, 2), Keep.ints(J(r.kept["a"])["l"]))
        r.keep("a", emptyMap())
        assertTrue(r.kept.isEmpty())
        for (i in 0 until 60) r.keep("x$i", mapOf("d" to i))
        assertEquals(Store.MAX_KEPT, r.kept.size)
        assertTrue("x59" in r.kept && "x0" !in r.kept)
        r.keep("bad", mapOf("d" to 1))
        assertTrue(Store.restore(r.toJson().replace("{\"d\":1}", "7")).kept["bad"] == null)
    }

    @Test fun trailFindsTheLastGoodState() {
        for (n in 0..9) for (firstBad in 0..n) {
            val t = Trail()
            for (i in 0 until n) t.add(mapOf("d" to i))
            val b = t.best { (it["d"] as Int) < firstBad }
            if (firstBad == 0 || n == 0) assertTrue(b.isEmpty()) else assertEquals(firstBad - 1, b["d"])
        }
    }

    @Test fun trays() {
        val puzzles = (0 until 40 step 3).map { BandGen.make(BandCfg.of(it)).tray } + (0 until 40 step 3).map { TileGen.make(TileCfg.of(it)).tray }
        for (p in puzzles) {
            val g = TrayGame(p)
            for (i in p.solution.take(p.solution.size / 2)) g.take(i)
            val k = g.keep()!!
            assertTrue(g.good(k))
            val h = TrayGame(p).also { it.resume(again(k)) }
            assertEquals(g.tray, h.tray)
            assertEquals(p.room, h.room)
            for (i in p.solution.drop(p.solution.size / 2)) assertNotNull(h.take(i))
            assertTrue(h.won); assertNull(h.keep())
            // taken without a plan, with bought places: whatever is kept fits into the places there were
            val w = TrayGame(p); w.room += 2
            val trail = Trail()
            while (!w.lost && !w.won) { w.take((0 until w.n).first { w.free(it) }); trail.add(w.keep()) }
            val b = trail.best(w::good)
            if (b.isNotEmpty()) { val x = TrayGame(p).also { it.resume(again(b)) }; assertTrue(x.tray.size < p.room && x.solve() != null) }
        }
    }

    @Test fun buses() {
        for (r in 0 until 60 step 4) {
            val p = BusGen.make(BusCfg.of(r))
            val g = BusGame(p)
            for (id in p.solution.take(p.solution.size / 2)) { g.tap(id); while (g.board() != null) { } }
            val k = g.keep()!!
            assertTrue("$r", g.good(k))
            val h = BusGame(p).also { it.resume(again(k)) }
            assertEquals(g.left, h.left)
            for (id in p.solution.drop(p.solution.size / 2)) { assertTrue(h.tap(id) >= 0); while (h.board() != null) { } }
            assertTrue(h.won)
            // kept while the passengers were still getting on
            val m = BusGame(p); m.tap(p.solution[0])
            val c = m.keep()!!
            assertTrue("$r", m.good(c))
            // on a bought place nothing is kept
            val w = BusGame(p); repeat(3) { w.addSlot() }
            for (b in p.buses.indices) if (w.used <= p.cfg.slots) p.buses.firstOrNull { w.isOnLot(it.id) && w.clear(it.id) }?.let { w.tap(it.id) }
            if (w.used > p.cfg.slots) assertNull(w.keep())
        }
    }

    @Test fun wool() {
        for (r in 0 until 60 step 4) {
            val p = WoolGen.make(WoolCfg.of(r))
            val g = WoolGame(p)
            for (i in p.solution.take(p.solution.size / 2)) g.tap(i)
            val k = g.keep()!!
            assertTrue("$r", g.good(k))
            val h = WoolGame(p).also { it.resume(again(k)) }
            assertEquals(g.waiting, h.waiting); assertEquals(WoolCfg.PEGS, h.pegs)
            for (i in p.solution.drop(p.solution.size / 2)) assertNotNull(h.tap(i))
            assertTrue(h.won)
        }
    }

    @Test fun planks() {
        for (r in 0 until 60 step 4) {
            val p = PlankGen.make(PlankCfg.of(r))
            val g = PlankGame(p)
            val way = g.solve()!!
            for ((j, h) in way.take(way.size / 2)) g.tap(j, h)
            val k = g.keep()!!
            val h = PlankGame(p).also { it.resume(again(k)) }
            assertEquals(g.moved, h.moved)
            assertEquals(g.angle.toList(), h.angle.toList())
            assertEquals(p.cfg.spare, h.spare)
            for ((j, x) in way.drop(way.size / 2)) assertTrue(h.tap(j, x))
            assertTrue(h.won)
            // a screw in a bought hole
            val w = PlankGame(p); w.spare++
            if (w.tap(way[0].first, -w.spare)) assertNull(w.keep())
        }
    }

    @Test fun stacks() {
        val d = Cases.data
        for ((single, list) in listOf(false to d.puzzles.water, true to d.puzzles.nuts)) for (c in list.take(60).filterIndexed { i, _ -> i % 6 == 0 }) {
            fun fresh() = StackGen.make(c.colors, c.cap, c.empties, single, c.seed, c.scramble)
            val base = c.colors + c.empties
            val g = fresh()
            assertEquals(base, g.count)
            repeat(5) { g.hint()?.let { m -> g.move(m.from, m.to) } }
            val h = fresh().also { it.resume(again(g.keep(base)!!)) }
            assertEquals((0 until base).map { g.cells(it) }, (0 until base).map { h.cells(it) })
            assertEquals(g.moves, h.moves); assertTrue(h.canUndo)
            // a bought tube in use, then empty again
            h.addTube()
            val a = (0 until base).first { h.cells(it).isNotEmpty() && !h.isDone(it) }
            h.move(a, base)
            assertNull(h.keep(base))
            h.undo()
            val k = fresh().also { it.resume(again(h.keep(base)!!)) }
            assertEquals(base, k.count); assertEquals(h.moves, k.moves); assertFalse(k.canUndo)
        }
    }

    @Test fun arrowsAndContests() {
        val c = Cases.data.puzzles.arrows[5]
        fun fresh() = ArrowsGame(ArrowGen.make(c.w, c.h, c.seed, c.fill, c.minLen, c.maxLen))
        val g = fresh()
        repeat(4) { g.tap(g.board.hint()) }
        val out = BooleanArray(g.board.arrows.size) { g.board.isGone(it) }
        val h = fresh(); h.resume(Keep.bits(out), 3, 1)
        while (!h.won) assertTrue(h.tap(h.board.hint()) is ArrowsGame.Tap.Out)
        assertEquals(2, h.stars())

        val t = Trivia.create(Cases.data.trivia[0], 3)
        assertTrue(Trivia.keep(t).isEmpty())
        Trivia.pick(t, Trivia.rightPlace(t)); Trivia.next(t)
        Trivia.pick(t, (0 until 4).first { it != Trivia.rightPlace(t) })
        val u = Trivia.create(Cases.data.trivia[0], 3)
        Trivia.resume(u, again(Trivia.keep(t)))
        assertEquals(1, u.at); assertEquals(1, u.wrong); assertEquals(t.out.toList(), u.out.toList())
        assertEquals(Trivia.rightPlace(t), Trivia.rightPlace(u))
    }

    @Test fun marksTellBoardsApart() {
        val d = Cases.data
        for ((type, all) in d.levels.groupBy { it.type }) {
            if (type in setOf(LevelType.MATCH3, LevelType.PATH, LevelType.ROPES, LevelType.ATTIC)) continue
            val refs = all.distinctBy { it.ref }
            assertEquals("$type", refs.size, refs.map { Keep.mark(it, d) }.toSet().size)
        }
    }
}
