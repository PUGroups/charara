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
}
