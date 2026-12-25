package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RingsTest {
    @Test fun everyRingLevelCanBeClearedDegreeByDegree() {
        for (ref in 0 until RingCfg.COUNT) {
            val p = RingGen.make(RingCfg.of(ref))
            val g = RingGame(p)
            assertTrue(g.release().isEmpty(), "level $ref: a ring is loose at the start")
            for (m in p.solution) {
                assertTrue(g.canTurn(m.id), "level $ref: ring ${m.id} cannot turn")
                repeat(kotlin.math.abs(m.by)) { assertTrue(g.step(m.id, if (m.by > 0) 1 else -1), "level $ref: ring ${m.id} is stopped") }
                g.release()
            }
            assertTrue(g.won, "level $ref is not cleared")
        }
    }

    private fun game(vararg rings: Ring) = RingGame(RingPuzzle(RingCfg(3, 3, rings.size, 0, 1), rings.toList(), emptyList()))

    /** Ring 1, on the right, holds ring 0, whose gap looks to the left. */
    private fun pair() = game(Ring(0, 0.0, 0.0, 180, emptyList()), Ring(1, 1.0, 0.0, 0, listOf(180)))

    @Test fun aRingTurnsFreelyBothWaysAndStaysWhereItIsLeft() {
        val g = pair()
        repeat(17) { assertTrue(g.step(0, 1)) }
        assertTrue(g.release().isEmpty())
        assertEquals(17, g.turned[0])
        repeat(400) { assertTrue(g.step(0, -1)) }
        assertEquals(-383, g.turned[0])
    }

    @Test fun theClipIsOutOnlyWhenTheRingIsLetGoWithItInTheGap() {
        val g = pair()
        repeat(180) { g.step(0, 1) }
        assertFalse(g.grips(1, 0, 0))
        // turned on without letting go: the clip closes on the rim again
        repeat(90) { assertTrue(g.step(0, 1)) }
        assertTrue(g.grips(1, 0, 0))
        assertTrue(g.release().isEmpty())
        repeat(90) { g.step(0, -1) }
        assertEquals(listOf(0, 1), g.release(), "both are joined to nothing now")
        assertTrue(g.won)
    }

    @Test fun aRingThatHoldsAnotherDoesNotTurn() {
        val g = pair()
        assertFalse(g.canTurn(1))
        assertFalse(g.step(1, 1))
    }

    @Test fun aRodStopsWhereItHitsARing() {
        // ring 0 is held from the right and has a rod that points up; ring 2 stands below it, closed on this side
        val g = game(Ring(0, 0.0, 0.0, 180, listOf(-90)), Ring(1, 1.0, 0.0, 0, listOf(180, 90)), Ring(2, 0.0, 1.0, 90, emptyList()), Ring(3, 1.0, 1.0, 90, listOf(180)))
        var n = 0
        while (n < 400 && g.step(0, -1)) n++
        assertTrue(n in 140..175, "it goes round to just before the ring below: $n")
        assertTrue(g.hitY > 0.4)
        // back the other way it is free until the other side of the same ring or the clip's ring
        assertTrue(g.step(0, 1))
    }

    @Test fun aRodPassesThroughAGapThatFacesIt() {
        val g = game(Ring(0, 0.0, 0.0, 180, listOf(-90)), Ring(1, 1.0, 0.0, 0, listOf(180, 90)), Ring(2, 0.0, 1.0, -90, emptyList()), Ring(3, 1.0, 1.0, 90, listOf(180)))
        repeat(200) { assertTrue(g.step(0, -1), "stopped after $it") }
    }
}
