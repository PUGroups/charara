package com.pugroups.charara.logic

import kotlin.test.Test
import kotlin.test.assertTrue

class PlanksTest {
    @Test fun everyPlankLevelCanBeCleared() {
        for (ref in 0 until PlankCfg.COUNT) {
            val started = System.currentTimeMillis()
            val p = PlankGen.make(PlankCfg.of(ref))
            println("planks $ref: ${System.currentTimeMillis() - started} ms, ${p.joints.size} screws")
            val g = PlankGame(p)
            for ((j, h) in p.solution) assertTrue(g.tap(j, h), "level $ref: screw $j cannot move")
            assertTrue(g.won, "level $ref is not cleared")
        }
    }

    @Test fun aScrewPutAwayCanBeMovedAgain() {
        val p = PlankGen.make(PlankCfg.of(0))
        val g = PlankGame(p)
        val j = p.joints.first { g.reachable(it) }
        assertTrue(g.tap(j, -1))
        assertTrue(g.parked(-1) && -1 !in g.freeHoles())
        assertTrue(g.tap(-1, -2))
        assertTrue(-1 in g.freeHoles() && -2 !in g.freeHoles())
        assertTrue(!g.tap(-1, -3), "there is no screw left in that hole")
        assertTrue(!g.screwed(j))
    }
}
