package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RopesTest {
    @Test fun everyTangleCanBeUndone() {
        for (ref in 0 until RopeCfg.COUNT) {
            val p = RopeGen.make(RopeCfg.of(ref))
            val g = RopeGame(p)
            for (r in 0 until p.cfg.ropes) assertTrue(g.tangled(r), "level $ref: rope $r starts free")
            for ((peg, hole) in p.solution) assertTrue(g.move(peg, hole) != null)
            assertTrue(g.won, "level $ref is not undone")
        }
        assertTrue(RopeGame.crosses(0, 5, 1, 4, 4))
        assertFalse(RopeGame.crosses(0, 1, 4, 5, 4))
    }

    private fun two(pegs: List<Int>, turns: Int, top: Int) = RopeGame(RopePuzzle(RopeCfg(2, 0, 1), pegs, listOf(Twist(0, 1, turns, top)), emptyList()))
    private fun h(x: Int, y: Int) = y * 4 + x

    /** The second level of the video: the lower rope hooks the upper one, comes back, and then the upper one lifts away. */
    @Test fun aRopeUnderneathWrapsRoundTheOther() {
        // 0 (orange) lies over 1 (yellow)
        val g = two(listOf(h(0, 2), h(3, 3), h(0, 3), h(3, 2)), 1, 0)
        assertEquals(emptyList(), g.move(3, h(2, 5)), "it does not come free although the lines no longer cross")
        assertFalse(g.crosses(0, 1))
        assertEquals(2, g.turns(0, 1))
        assertEquals(emptyList(), g.move(3, h(2, 1)))
        assertEquals(1, g.turns(0, 1))
        assertEquals(0, g.topAt(0, 1, 0))
        assertEquals(listOf(0, 1), g.move(0, h(3, 2)))
        assertTrue(g.won)
    }

    /** The third level: two ropes that start out hooked. */
    @Test fun aHookOpensFromTheEndThatLiesOnTop() {
        // 0 (red) on the left is on top beside its upper peg; 1 (orange) on the right is on top beside its lower peg
        val g = two(listOf(h(1, 1), h(1, 3), h(2, 2), h(2, 4)), 2, 0)
        assertEquals(emptyList(), g.move(1, h(0, 3)))
        assertEquals(2, g.turns(0, 1))
        assertEquals(emptyList(), g.move(3, h(0, 2)))
        assertEquals(1, g.turns(0, 1))
        assertEquals(0, g.topAt(0, 1, 0), "red is left on top")
        assertEquals(listOf(0, 1), g.move(1, h(3, 2)))
    }

    /** Whatever is played, the turns stay odd exactly where the lines cross. */
    @Test fun turnsAndCrossingsAgree() {
        val rng = Rng(3)
        for (ref in 0 until RopeCfg.COUNT) {
            val g = RopeGame(RopeGen.make(RopeCfg.of(ref)))
            for (k in 0 until 60) {
                if (g.won) break
                g.move(rng.int(g.pegs.size), rng.int(g.holes))
                for (a in g.gone.indices) for (b in a + 1 until g.gone.size)
                    if (!g.gone[a] && !g.gone[b]) assertEquals(g.crosses(a, b), g.turns(a, b) % 2 == 1)
            }
        }
    }

    /** A peg that is carried somewhere and straight back leaves everything as it was. */
    @Test fun aMoveCanBeTakenBack() {
        val rng = Rng(11)
        fun look(g: RopeGame) = g.gone.indices.flatMap { a -> (a + 1 until g.gone.size).map { b -> if (g.turns(a, b) == 0) "0" else "${g.turns(a, b)} ${g.topAt(a, b, 0)}" + if (g.turns(a, b) % 2 == 0) " ${g.crossed(a, b)}" else "" } }
        for (ref in 0 until RopeCfg.COUNT) {
            val g = RopeGame(RopeGen.make(RopeCfg.of(ref)))
            for (k in 0 until 40) {
                if (g.won) break
                val peg = rng.int(g.pegs.size); val hole = rng.int(g.holes)
                if (g.gone[peg / 2] || !g.empty(hole)) continue
                val was = look(g); val from = g.pegs[peg]
                if (g.move(peg, hole)!!.isNotEmpty()) continue
                g.move(peg, from)
                assertEquals(was, look(g), "level $ref, peg $peg from $from to $hole")
                g.move(peg, hole)
            }
        }
    }

    /** A rope whose ends change places stays hooked by one turn, and its end beside the upper strand is the other one then. */
    @Test fun aHookTurnsWithItsRope() {
        val g = two(listOf(h(0, 1), h(0, 3), h(1, 1), h(1, 3)), 2, 0)
        g.move(2, h(3, 5)); g.move(3, h(1, 0))
        assertEquals(2, g.turns(0, 1))
        assertTrue(g.crossed(0, 1))
        assertEquals(0, g.topAt(0, 1, 0))
    }
}
