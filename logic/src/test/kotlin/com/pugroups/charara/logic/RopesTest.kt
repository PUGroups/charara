package com.pugroups.charara.logic

import kotlin.test.Test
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
}
