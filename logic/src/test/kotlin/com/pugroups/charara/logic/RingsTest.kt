package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RingsTest {
    @Test fun everyRingLevelCanBeCleared() {
        for (ref in 0 until RingCfg.COUNT) {
            val p = RingGen.make(RingCfg.of(ref))
            val g = RingGame(p)
            assertTrue(g.left == p.rings.size, "a ring is loose at the start of level $ref")
            for (m in p.solution) assertTrue(g.turn(m.id, m.by) != null, "level $ref: ring ${m.id} cannot turn")
            assertTrue(g.won && g.left == 0, "level $ref is not cleared")
        }
    }

    /** Three in a row: 1 holds 0, and 2 holds 1. */
    private fun row() = RingPuzzle(RingCfg(3, 1, 3, 0, 1), listOf(
        Ring(0, 0, 0, false, 2, -1), Ring(1, 1, 0, false, 0, -1), Ring(2, 2, 0, true, 0, -1)
    ), listOf(Link(1, 0, 1), Link(2, 1, 1)), emptyList())

    @Test fun aRingTurnsBothWays() {
        val g = RingGame(row())
        assertEquals(listOf(0), g.turn(0, -1), "from down to the right against the clock takes the clip off")
    }

    @Test fun theRodOfAClipThatCameOffStaysOnItsRing() {
        val g = RingGame(row())
        assertNull(g.turn(1, 1), "it holds another")
        g.turn(0, -1)
        assertFalse(g.present(0))
        assertTrue(g.hasRod(1, 3))
        assertEquals(listOf(1), g.turn(1, 1))
        assertTrue(g.hasRod(1, 0), "the rod turned with it")
        assertTrue(g.won)
    }

    @Test fun aLooseRodStopsAtANeighbour() {
        // ring 0 has a rod pointing up; turning right it would hit ring 1, whose gap looks away
        val p = RingPuzzle(RingCfg(2, 2, 4, 0, 1), listOf(
            Ring(0, 0, 0, false, 3, 0), Ring(1, 1, 0, true, 0, -1), Ring(2, 0, 1, true, 0, -1), Ring(3, 1, 1, false, 1, -1)
        ), listOf(Link(2, 0, 2), Link(1, 3, 0)), emptyList())
        val g = RingGame(p)
        assertFalse(g.canTurn(0, 1))
        assertTrue(g.canTurn(0, -1))
    }
}
