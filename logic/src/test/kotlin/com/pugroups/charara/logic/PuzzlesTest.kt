package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PuzzlesTest {
    private val data get() = Cases.data

    // ---------- number rectangles ----------
    @Test fun shikakuIsMadeFromARealCut() {
        for ((w, h) in listOf(4 to 4, 5 to 5, 6 to 6, 7 to 7, 5 to 4)) for (seed in 1..8) {
            val s = ShikakuGen.make(w, h, seed * 131)
            assertEquals(w * h, s.clue.sum(), "the numbers must add up to the grid ($w x $h seed $seed)")
            val cover = IntArray(w * h)
            for (b in s.reference) {
                assertEquals(BoxCheck.OK, s.check(b), "reference block $b is not allowed")
                for (r in b.r0..b.r1) for (c in b.c0..b.c1) cover[r * w + c]++
            }
            assertTrue(cover.all { it == 1 }, "the reference must cover every cell once")
            for (b in s.reference) assertTrue(s.place(b) != null)
            assertTrue(s.solved)
        }
    }

    @Test fun shikakuMostlyHasOneSolution() {
        var unique = 0
        var total = 0
        for (seed in 1..12) {
            val s = ShikakuGen.make(5, 5, seed * 17)
            total++
            if (ShikakuGen.countSolutions(5, 5, s.clue) == 1) unique++
        }
        assertTrue(unique >= 9, "only $unique of $total 5x5 puzzles had one solution")
    }

    @Test fun shikakuChecksBlocks() {
        // 3 . .
        // . . 2     (areas: 3 and 2, plus a 1 to fill)
        val s = Shikaku(3, 2, intArrayOf(3, 0, 0, 0, 0, 2), emptyList())
        assertEquals(BoxCheck.OK, s.check(Box(0, 0, 0, 2)))
        assertEquals(BoxCheck.WRONG_SIZE, s.check(Box(0, 0, 1, 1)))
        assertEquals(BoxCheck.NO_NUMBER, s.check(Box(1, 0, 1, 1)))
        assertEquals(BoxCheck.TWO_NUMBERS, s.check(Box(0, 0, 1, 2)))
        assertNull(s.place(Box(0, 0, 1, 1)))
        assertNotNull(s.place(Box(0, 0, 0, 2)))
        assertEquals(3, s.covered())
        assertTrue(s.undo())
        assertEquals(0, s.covered())
    }

    @Test fun shikakuNewBlockTakesThePlaceOfTheOneItOverlaps() {
        val s = Shikaku(4, 1, intArrayOf(2, 0, 2, 0), emptyList())
        assertNotNull(s.place(Box(0, 0, 0, 1)))
        assertNotNull(s.place(Box(0, 2, 0, 3)))
        assertTrue(s.solved)
        // 2 at index 2 may also be drawn as columns 1..2: that takes over cell 1 and frees cell 3
        val gone = s.place(Box(0, 1, 0, 2))!!
        assertEquals(2, gone.size)
        assertEquals(2, s.covered())
        assertTrue(s.undo())
        assertTrue(s.solved)
    }

    @Test fun shikakuHintIsASolutionBlock() {
        val s = ShikakuGen.make(5, 5, 99)
        val h = assertNotNull(s.hint())
        assertTrue(s.reference.contains(h))
    }

    // ---------- arrows ----------
    private fun solveByGreed(b: ArrowBoard): Boolean {
        var guard = 0
        while (!b.solved && guard++ < 10000) {
            val f = b.freeIds()
            if (f.isEmpty()) return false
            b.exit(f.first())
        }
        return b.solved
    }

    @Test fun arrowMazesCanBeSolved() {
        for (cfg in data.puzzles.arrows) for (seed in 0..5) {
            val b = ArrowGen.make(cfg.w, cfg.h, cfg.seed + seed, cfg.fill, cfg.minLen, cfg.maxLen)
            assertTrue(b.arrows.size >= 6, "too few arrows: ${b.arrows.size}")
            // arrows do not share cells, are made of side-by-side cells, and the head points the way of the last step
            val seen = HashSet<Int>()
            for (a in b.arrows) {
                for ((i, c) in a.cells.withIndex()) {
                    assertTrue(seen.add(c), "cell $c is used twice")
                    if (i > 0) assertEquals(1, Math.abs(c / b.w - a.cells[i - 1] / b.w) + Math.abs(c % b.w - a.cells[i - 1] % b.w))
                }
                val p = a.cells[a.cells.size - 2]
                val d = when { a.head / b.w < p / b.w -> 0; a.head % b.w > p % b.w -> 1; a.head / b.w > p / b.w -> 2; else -> 3 }
                assertEquals(d, a.dir)
            }
            assertTrue(b.filledCells() >= (b.w * b.h * 0.45).toInt(), "the maze is too empty: ${b.filledCells()} of ${b.w * b.h}")
            assertTrue(b.freeIds().size < b.arrows.size, "every arrow is free at the start, so there is nothing to solve")
            assertTrue(solveByGreed(b), "the maze ${cfg.name} seed $seed cannot be solved")
        }
    }

    @Test fun arrowHeartsAndStars() {
        val b = ArrowGen.make(7, 9, 5)
        val blocked = b.arrows.first { !b.canExit(it.id) }.id
        val g = ArrowsGame(b)
        assertTrue(g.tap(blocked) is ArrowsGame.Tap.Blocked)
        assertEquals(2, g.hearts)
        assertFalse(g.lost)
        val free = b.freeIds().first()
        assertTrue(g.tap(free) is ArrowsGame.Tap.Out)
        // finish with the hint
        var guard = 0
        while (!g.won && guard++ < 500) g.tap(b.hint())
        assertTrue(g.won)
        assertEquals(2, g.stars())
    }

    @Test fun threeMistakesLoseTheLevel() {
        val b = ArrowGen.make(7, 9, 6)
        val blocked = b.arrows.first { !b.canExit(it.id) }.id
        val g = ArrowsGame(b)
        repeat(3) { g.tap(blocked) }
        assertTrue(g.lost)
        assertTrue(g.tap(b.freeIds().first()) is ArrowsGame.Tap.Nothing)
    }

    // ---------- blocks ----------
    @Test fun fullLinesClear() {
        val b = BlockBoard(8)
        for (c in 0 until 7) b.g[0][c] = 1
        val dot = Piece(Shapes.all[0])
        val cl = b.put(dot, 0, 7)
        assertEquals(listOf(0), cl.rows)
        assertTrue(cl.cols.isEmpty())
        assertEquals(0, b.filled())
    }

    @Test fun aRowAndAColumnClearTogether() {
        val b = BlockBoard(8)
        for (i in 0 until 8) { b.g[3][i] = 2; b.g[i][5] = 2 }
        b.g[3][5] = 0
        val cl = b.put(Piece(Shapes.all[0]), 3, 5)
        assertEquals(listOf(3), cl.rows)
        assertEquals(listOf(5), cl.cols)
        assertEquals(15, cl.cells.size)
        assertEquals(0, b.filled())
    }

    @Test fun everyShapeHasItsCellsInsideItsBox() {
        for (s in Shapes.all) {
            assertTrue(s.cells.isNotEmpty())
            for (c in s.cells) { assertTrue(c[0] in 0 until s.h && c[1] in 0 until s.w) }
            assertTrue(s.cells.any { it[0] == 0 } && s.cells.any { it[1] == 0 }, "shape ${s.rows} is not tight to its box")
        }
    }

    @Test fun blocksScoreAndStreak() {
        val g = BlocksGame(10000, 7)
        // one line of 7 + the dot that completes it, by hand
        for (c in 0 until 7) g.board.g[7][c] = 1
        g.tray[0] = Piece(Shapes.all[0])
        val p = assertNotNull(g.place(0, 7, 7))
        assertEquals(1, p.lines)
        assertEquals(1 + 20 * 1 * 1 * 1, p.gained)
        assertEquals(1, g.streak)
        for (c in 0 until 7) g.board.g[7][c] = 1
        g.tray[1] = Piece(Shapes.all[0])
        val q = assertNotNull(g.place(1, 7, 7))
        assertEquals(1 + 20 * 1 * 1 * 2, q.gained)
        assertEquals(2, g.streak)
    }

    private fun botPlay(target: Int, seed: Int, prefill: Int): BlocksGame {
        val g = BlocksGame(target, seed, prefill)
        var guard = 0
        while (!g.won && !g.over && guard++ < 600) {
            val h = g.hint() ?: break
            assertNotNull(g.place(h.slot, h.r, h.c))
        }
        return g
    }

    @Test fun aGreedyPlayerReachesTheGoalsOfTheLevels() {
        for (cfg in data.puzzles.blocks) {
            var ok = 0
            val n = 20
            for (k in 0 until n) if (botPlay(cfg.target, cfg.seed + k * 7, cfg.prefill).won) ok++
            assertTrue(ok >= n * 8 / 10, "${cfg.name}: the greedy player reached ${cfg.target} only $ok of $n times")
        }
    }

    @Test fun parIsReasonable() {
        for (cfg in data.puzzles.blocks) {
            val used = (0 until 15).map { botPlay(cfg.target, cfg.seed + it * 3, cfg.prefill) }.filter { it.won }.map { it.placements }.sorted()
            val median = used[used.size / 2]
            assertTrue(cfg.par >= median * 8 / 10 && cfg.par <= median * 14 / 10, "${cfg.name}: par ${cfg.par} but the greedy player needs about $median pieces")
        }
    }

    @Test fun theTrayAlwaysStartsPlayable() {
        for (seed in 1..60) {
            val g = BlocksGame(500, seed, 8)
            assertFalse(g.over, "seed $seed starts with no move")
        }
    }

    // ---------- picture search ----------
    @Test fun pictureSearchHidesEveryWord() {
        for (cfg in data.puzzles.pics) {
            val b = PicsBoard(cfg)
            assertEquals(cfg.w * cfg.h, b.letters.size)
            for (i in cfg.words.indices) {
                val cells = b.spots[i]
                val want = Text.chars(PicsBoard.bare(cfg.words[i].word))
                assertEquals(want.size, cells.size, "${cfg.name}: ${cfg.words[i].word} was not placed")
                for ((k, c) in cells.withIndex()) assertEquals(want[k], b.letters[c])
            }
            // every word is found by dragging from its first cell to its last, or the other way round
            for (i in cfg.words.indices) {
                val cells = b.spots[i]
                val a = cells.first()
                val z = cells.last()
                val got = if (i % 2 == 0) b.select(a, z) else b.select(z, a)
                assertEquals(i, got, "${cfg.name}: ${cfg.words[i].word} was not found")
            }
            assertTrue(b.done)
            assertEquals(3, b.stars())
        }
    }

    @Test fun pictureSearchLines() {
        val b = PicsBoard(data.puzzles.pics[0])
        assertNull(b.line(0, 1 + b.w * 2))                      // a knight's move is no line
        assertEquals(listOf(0, 1, 2), b.line(0, 2)!!.toList())
        assertEquals(listOf(0, b.w + 1, 2 * b.w + 2), b.line(0, 2 * b.w + 2)!!.toList())
        assertEquals(-1, b.select(0, 1 + b.w * 2))
        assertEquals(0, b.wrong)                                // not a line: the screen turns it into the nearest line first
        assertEquals(-1, b.select(0, 2))                       // a line that is no word
        assertTrue(b.wrong >= 1 || b.select(0, 2) != -1)
    }

    @Test fun pictureSearchGridsAreTheSameEveryTime() {
        val a = PicsBoard(data.puzzles.pics[1])
        val b = PicsBoard(data.puzzles.pics[1])
        assertEquals(a.letters, b.letters)
    }

    // ---------- the saying ----------
    @Test fun everySayingFillsItsGridAndHasOnlyOnePath() {
        for (cfg in data.puzzles.proverbs) {
            val b = ProverbBoard(cfg)
            assertTrue(b.letters.none { it.isEmpty() }, "${cfg.name}: the grid has an empty cell")
            assertTrue(b.ambiguity <= 2, "${cfg.name}: ${b.ambiguity} extra ways to read the words")
            for ((i, cells) in b.spots.withIndex()) {
                if (i in cfg.reveal) { assertEquals(0, cells.size); continue }
                assertTrue(b.connected(cells))
            }
            // find every word by swiping its cells
            for (i in cfg.words.indices) {
                if (i in cfg.reveal) continue
                val got = b.swipe(b.spots[i])
                assertNotNull(got, "${cfg.name}: ${cfg.words[i]} was not accepted")
                assertEquals(i, b.lastWord)
            }
            assertTrue(b.done)
            assertEquals(3, b.stars())
        }
    }

    /** Every way to read a word in a grid, as lists of cells. */
    private fun readings(b: ProverbBoard, word: Int): List<IntArray> {
        val ws = Text.chars(b.words[word]).map { Text.norm(it) }
        val out = ArrayList<IntArray>()
        val trail = ArrayList<Int>()
        fun go(cell: Int, k: Int) {
            if (Text.norm(b.letters[cell]) != ws[k] || cell in trail) return
            trail.add(cell)
            if (k == ws.size - 1) out.add(trail.toIntArray())
            else for (d in 0 until 4) {
                val r = cell / b.w + Dirs.DR[d]
                val c = cell % b.w + Dirs.DC[d]
                if (r in 0 until b.h && c in 0 until b.w) go(r * b.w + c, k + 1)
            }
            trail.removeAt(trail.size - 1)
        }
        for (i in b.letters.indices) go(i, 0)
        return out
    }

    @Test fun anyWayOfReadingAWordLeavesTheSayingFinishable() {
        for (cfg in data.puzzles.proverbs) {
            val probe = ProverbBoard(cfg)
            for (i in cfg.words.indices) {
                if (i in cfg.reveal) continue
                for (path in readings(probe, i)) {
                    val b = ProverbBoard(cfg)
                    val locked = assertNotNull(b.swipe(path), "${cfg.name}: ${cfg.words[i]} not accepted")
                    assertEquals(path.size, locked.size)
                    assertTrue(b.completable(), "${cfg.name}: reading ${cfg.words[i]} one way left the saying unfinishable")
                }
            }
        }
    }

    @Test fun aWrongSwipeCostsNothingButIsCounted() {
        val b = ProverbBoard(data.puzzles.proverbs[2])
        assertNull(b.swipe(intArrayOf(0, 1, 2)))
        assertNull(b.swipe(intArrayOf(0, 5)))                    // not side by side
        assertEquals(1, b.wrong)
        assertFalse(b.done)
    }

    @Test fun sayingWordsMayBeSwipedBackwards() {
        val cfg = data.puzzles.proverbs[1]
        val b = ProverbBoard(cfg)
        val got = b.swipe(b.spots[0].reversedArray())
        assertNotNull(got)
        assertEquals(0, b.lastWord)
    }

    @Test fun theWholeCampaignIsInOrderAndUnlocksOneByOne() {
        val camp = Campaign(data.levels)
        assertEquals(3069, data.levels.size)
        for (ch in 0 until 31) assertEquals(if (ch < 22) 101 else if (ch < 29) 91 else 105, camp.chapterSize(ch))
        val s = Store()
        assertTrue(camp.unlocked(s, 0))
        assertFalse(camp.unlocked(s, 1))
        for ((i, l) in data.levels.withIndex()) {
            assertTrue(camp.unlocked(s, i), "level ${l.id} should be open after the ones before it")
            s.record(l.id, 3)
        }
        assertEquals(3069 * 3, camp.totalStars())
        // the ids of the old levels did not move, so saved games keep their stars
        assertEquals((1..32).map { "L$it" }, data.levels.map { it.id }.filter { it.startsWith("L") })
        // every kind of puzzle appears in at least two countries, and no two levels in a row have the same kind
        for (t in listOf(LevelType.WATER, LevelType.NUTS, LevelType.RECTS, LevelType.ARROWS, LevelType.BLOCKS, LevelType.PICS, LevelType.PROVERB))
            assertTrue(data.levels.filter { it.type == t }.map { it.ch }.toSet().size >= 2, "$t is in one country only")
        for (i in 1 until data.levels.size) assertTrue(data.levels[i].type != data.levels[i - 1].type || data.levels[i].ch != data.levels[i - 1].ch)
    }

    @Test fun theTestSwitchOpensEveryLevelAndIsSaved() {
        val camp = Campaign(data.levels)
        val s = Store()
        assertFalse(s.openAll)
        assertFalse(camp.unlocked(s, data.levels.size - 1))
        s.openAll = true
        for (i in data.levels.indices) assertTrue(camp.unlocked(s, i), "level $i should be open in the test mode")
        for (ch in 0 until camp.chapterCount()) assertTrue(camp.roomOpen(s, ch))
        // it survives saving and loading, and a fresh game starts with it off
        assertTrue(Store.restore(s.toJson()).openAll)
        assertFalse(Store.restore(Store().toJson()).openAll)
        // levels that were not played are still not done: nothing is awarded
        assertEquals(0, s.earned())
        assertEquals(0, camp.current(s))
    }

    @Test fun dataPointsAtRealThings() {
        val things = data.things.keys
        // drawn by the game itself (core/BoardIcons2.kt)
        val drawn = java.io.File("../core/src/main/kotlin/com/pugroups/charara/BoardIcons2.kt").let { if (it.exists()) it else java.io.File("core/src/main/kotlin/com/pugroups/charara/BoardIcons2.kt") }.readText()
        for (cfg in data.puzzles.pics) for (w in cfg.words) assertTrue(w.pic in things || "\"" + w.pic + "\" -> {" in drawn, "no picture for ${w.pic}")
        val all = drawn + java.io.File(if (java.io.File("../core").exists()) "../core/src/main/kotlin/com/pugroups/charara/BoardIcons.kt" else "core/src/main/kotlin/com/pugroups/charara/BoardIcons.kt").readText()
        for (cfg in data.puzzles.proverbs) for (i in cfg.icons) assertTrue("\"" + i + "\"" in all, "no picture for $i")
        // a level must not carry the saying in its title
        for (l in data.levels) if (l.type == LevelType.PROVERB) assertTrue(l.name != data.puzzles.proverbs[l.ref].name, l.id)
    }
}
